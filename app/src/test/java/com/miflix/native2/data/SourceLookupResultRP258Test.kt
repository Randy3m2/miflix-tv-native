package com.miflix.native2.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

class SourceLookupResultRP258Test {
    @Test fun incompleteRowsAreDisplayedButNeverCachedAsComplete() {
        val cache = PlaybackLinkCache<String, SourceLookupResultRP258<String>>(4) { 100L }
        val partial = SourceLookupResultRP258(listOf("fast"), complete = false)
        partial.cacheIfComplete(cache, "movie")
        assertEquals(listOf("fast"), partial.rows)
        assertNull(cache.get("movie"))
        SourceLookupResultRP258(listOf("fast", "slow"), complete = true)
            .cacheIfComplete(cache, "movie")
        assertEquals(listOf("fast", "slow"), cache.get("movie")?.rows)
    }

    @Test fun emptyCompleteSearchIsNotCached() {
        val cache = PlaybackLinkCache<String, SourceLookupResultRP258<String>>(4) { 100L }
        SourceLookupResultRP258(emptyList<String>(), complete = true).cacheIfComplete(cache, "movie")
        assertNull(cache.get("movie"))
    }

    @Test fun failedProviderCanReturnOnReopeningPicker() = runBlocking {
        var failSlow = true
        val repo = StreamRepository("https://fast.test/manifest.json") { url, _ ->
            if (url.contains("slow.test") && failSlow) throw IOException("Simulated unavailable provider")
            val label = if (url.contains("slow.test")) "slow" else "fast"
            """{"streams":[{"name":"$label","title":"Test 1080p","url":"https://video.test/$label"}]}"""
        }
        repo.addManifest("https://slow.test/manifest.json")
        val cache = PlaybackLinkCache<String, SourceLookupResultRP258<String>>(4) { 100L }
        suspend fun lookup(): SourceLookupResultRP258<String> {
            var complete = true
            val rows = repo.resolve("tt1", "movie", onProviderFailure = { complete = false }) {}
            return SourceLookupResultRP258(rows.map { it.name }, complete)
        }
        val first = lookup()
        assertFalse(first.complete)
        assertEquals(listOf("fast"), first.rows)
        first.cacheIfComplete(cache, "movie")
        assertNull(cache.get("movie"))

        failSlow = false
        val second = lookup()
        assertTrue(second.complete)
        assertEquals(setOf("fast", "slow"), second.rows.toSet())
        second.cacheIfComplete(cache, "movie")
        assertEquals(setOf("fast", "slow"), cache.get("movie")!!.rows.toSet())
    }
}
