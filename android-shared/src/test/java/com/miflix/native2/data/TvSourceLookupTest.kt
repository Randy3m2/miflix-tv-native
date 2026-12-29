package com.miflix.native2.data

import com.miflix.native2.data.SourceProviderReport.State
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.StreamChoice
import com.miflix.native2.ui.SourceSelection
import com.miflix.native2.ui.sourceProviderStatus
import java.net.SocketTimeoutException
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class TvSourceLookupTest {
    private val manifest = "https://provider.test/private-path/manifest.json"
    private val key = SourcePickerGroupingRP259.installedKey(AddonPriorityRP2.id(manifest))
    private val movie = MediaSummary(1, "movie", "Sample", "", null, null, 0.0, "2019")
    private val sample = StreamChoice("Sample", "https://example.test/1", "Sample.2019.1080p")

    @Test fun manyRowsRetainedBeforeRankingForBothMovieIds() = runBlocking {
        for ((id, year) in listOf("tt4154796" to "2019", "tt4154756" to "2018")) {
            val json = (1..1000).joinToString(",", """{"streams":[""", "]}") { index ->
                val lang = if (index % 3 == 0) "Latino" else "English"
                """{"name":"[TB+] Sample","url":"https://video.test/$index","title":"Sample.$year.1080p.$lang $index MB"}"""
            }
            var calls = 0
            val repo = StreamRepository(manifest) { url, _ ->
                assertTrue(url.endsWith("/stream/movie/$id.json"))
                calls++
                json
            }
            val lookup = TvSourceLookup()
            var sorts = 0
            val started = System.nanoTime()
            val result = lookup.run(fetch = {
                repo.resolveForTv(lookup, id, "movie", 0, 0, year, 0L, "Sample")
            }, rank = { rows ->
                val received = System.nanoTime()
                assertEquals(1000, lookup.batches.value.size)
                sorts++
                val sorted = StreamOrdering.sorted(rows, "es", secondaryAudio = "en")
                println("Synthetic TV · 1000 rows · receive and filter ${(received - started)/1_000_000} ms · sort ${(System.nanoTime() - received)/1_000_000} ms")
                sorted
            })
            assertEquals(1, calls)
            assertEquals(1, sorts)
            assertTrue(result.complete)
            assertEquals(1000, result.rows.size)
            assertEquals(1000, result.reports.getValue(key).accepted)
            assertTrue(result.rows.first().title.contains("Latino"))
            assertEquals(result.rows, SourcePickerGroupingRP259.filtered(result.rows, key))
            assertFalse(result.reports.toString().contains("private-path"))
        }
    }

    @Test fun onlyTheUnfinishedProviderHitsTheDeadline() = runBlocking {
        val lookup = TvSourceLookup()
        val result = lookup.run(deadlineMs = 100, fetch = {
            lookup.provider("fast") { ProviderBatch(listOf(sample), 1) }
            lookup.provider("slow") { awaitCancellation() }
        }, rank = { it })
        assertFalse(result.complete)
        assertEquals(listOf(sample), result.rows)
        assertEquals(State.READY, result.reports.getValue("fast").state)
        assertEquals(State.DEADLINE, result.reports.getValue("slow").state)
        val cache = PlaybackLinkCache<String, SourceLookupResultRP258<StreamChoice>>(2) { 100L }
        result.cacheIfComplete(cache, "film")
        assertNull(cache.get("film"))
    }

    @Test fun sortingHasNoEffectOnProviderDeadline() = runBlocking {
        val lookup = TvSourceLookup()
        val result = lookup.run(deadlineMs = 100, fetch = {
            lookup.provider(key) { ProviderBatch(listOf(sample), 1) }
        }, rank = { rows -> delay(150); rows })
        assertTrue(result.complete)
        assertEquals(listOf(sample), result.rows)
        val cache = PlaybackLinkCache<String, SourceLookupResultRP258<StreamChoice>>(2) { 100L }
        result.cacheIfComplete(cache, "film")
        assertEquals(result.reports, cache.get("film")?.reports)
    }

    @Test fun onlyTransientFailuresRetryOnceAndSuccessIsComplete() = runBlocking {
        val budgets = mutableListOf<Int>()
        val lookup = TvSourceLookup()
        val result = lookup.run(fetch = {
            lookup.provider(key) { timeout ->
                budgets.add(timeout)
                if (budgets.size == 1) throw SocketTimeoutException("private-path")
                ProviderBatch(listOf(sample), 1)
            }
        }, rank = { it })
        assertTrue(result.complete)
        assertEquals(listOf(15000, 20000), budgets)
        assertEquals(2, result.reports.getValue(key).attempts)
        assertEquals(listOf(sample), lookup.batches.value)
        assertFalse(result.reports.toString().contains("private-path"))
    }

    @Test fun timeoutsStopAfterTwoAttemptsAndAreNotEmptyResults() = runBlocking {
        val lookup = TvSourceLookup()
        var calls = 0
        val result = lookup.run(fetch = {
            lookup.provider(key) { calls++; throw SocketTimeoutException() }
        }, rank = { it })
        assertEquals(2, calls)
        assertFalse(result.complete)
        assertEquals(State.TIMEOUT, result.reports.getValue(key).state)
    }

    @Test fun noRetriesForAuthRateLimitsMalformedBodiesOrOversizedResponses() = runBlocking {
        for ((failure, expected) in listOf(
            AddonHttpFailureRP12(401) to State.HTTP,
            AddonHttpFailureRP12(429) to State.HTTP,
            AddonTransportFailure(State.TOO_LARGE) to State.TOO_LARGE,
            org.json.JSONException("private-path") to State.INVALID
        )) {
            val lookup = TvSourceLookup()
            var calls = 0
            val result = lookup.run(fetch = { lookup.provider(key) { calls++; throw failure } }, rank = { it })
            assertEquals(1, calls)
            assertFalse(result.complete)
            assertEquals(expected, result.reports.getValue(key).state)
            assertFalse(result.reports.toString().contains("private-path"))
        }
    }

    @Test fun emptyMalformedAndFilteredProvidersAreDistinguished() = runBlocking {
        val bodies = listOf("""{"streams":[]}""", """{"error":"private-path"}""",
            """{"streams":[{"url":"https://video.test/1","name":"[TB Download]","title":"2019"},
               {"url":"https://video.test/2","title":"Sample.2018.1080p"},
               {"url":"https://video.test/3","title":"Sample.2019.1080p 8 GB"},
               {"infoHash":"ignored"}]}""")
        for ((index, json) in bodies.withIndex()) {
            val repo = StreamRepository(manifest) { _, _ -> json }
            val lookup = TvSourceLookup()
            val result = lookup.run(fetch = {
                repo.resolveForTv(lookup, "tt1", "movie", 0, 0, "2019", 5_000_000_000L, "Sample")
            }, rank = { it })
            assertTrue(result.rows.isEmpty())
            val report = result.reports.getValue(key)
            assertEquals(if (index == 1) State.INVALID else State.READY, report.state)
            assertEquals(if (index == 2) 3 else 0, report.direct)
            assertEquals(0, report.accepted)
            assertEquals(if (index == 2) 1 else 0, report.torrents)
        }
    }

    @Test fun selectedGroupNeverInheritsAnotherProvidersFailure() {
        val groups = listOf(SourcePickerGroupingRP259.Group(key, "A"), SourcePickerGroupingRP259.Group("b", "B"))
        val selection = SourceSelection(movie, "tt1", 0, 0, listOf(sample), incomplete = true,
            providerReports = mapOf(key to SourceProviderReport(State.READY, 2, 1),
                "b" to SourceProviderReport(State.HTTP, httpCode = 403)))
        assertFalse(sourceProviderStatus(selection, key, groups, 1).contains("403"))
        assertTrue(sourceProviderStatus(selection, "b", groups, 0).contains("HTTP 403"))
        assertTrue(sourceProviderStatus(selection, "", groups, 1).contains("B · HTTP 403"))
    }

    @Test fun cancellingPickerWorkDoesNotRetryOrPublishStaleRows() = runBlocking {
        val lookup = TvSourceLookup()
        var attempts = 0
        val started = CompletableDeferred<Unit>()
        val job = launch {
            lookup.run(fetch = {
                lookup.provider(key) { attempts++; started.complete(Unit); awaitCancellation() }
            }, rank = { error("Cancelled work cannot rank rows") })
        }
        started.await()
        job.cancelAndJoin()
        assertEquals(1, attempts)
        assertTrue(lookup.batches.value.isEmpty())
    }
}
