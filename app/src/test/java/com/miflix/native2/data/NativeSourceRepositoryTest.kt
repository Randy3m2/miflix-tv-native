package com.miflix.native2.data

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class NativeSourceRepositoryTest {
    private val hash="a".repeat(40)
    private val title="Example.Show.S01.1080p"
    private fun hits()="""{"hits":[{"hash":"$hash","title":"$title"}]}"""
    private fun cached()="""{"success":true,"data":{"$hash":{"files":[{"name":"Example.Show.S01E01.mkv","size":1000},{"name":"Example.Show.S01E02.mkv","size":2000}]}}}"""
    @Test fun nativeSearchOnlyChecksCacheAndNeverSendsCredentialsToIndex() = runBlocking {
        val paths=mutableListOf<String>()
        val repo=NativeSourceRepository { url,service,headers,body,_ ->
            paths.add(url)
            if(service=="Knaben") { assertTrue(headers.isEmpty());assertFalse(body.orEmpty().contains("test-secret"));hits() }
            else { assertEquals("Bearer test-secret",headers["Authorization"]);cached() }
        }
        val rows=repo.search("account-a","test-secret",listOf("Example Show"),"series","2020",1,2,0)
        assertEquals(1,rows.size);assertEquals("Example.Show.S01E02.mkv",rows.single().filename)
        assertEquals(2000L,rows.single().videoSize);assertTrue(paths.none { it.contains("createtorrent") })
        assertTrue(repo.search("account-a","test-secret",listOf("Example Show"),"series","2020",1,2,1500).isEmpty())
    }
    @Test fun unavailableCacheIsExcluded() = runBlocking {
        val repo=NativeSourceRepository { _,service,_,_,_ -> if(service=="Knaben") hits() else """{"success":true,"data":{}}""" }
        assertTrue(repo.search("a","test-secret",listOf("Example Show"),"series","2020",1,2,0).isEmpty())
    }
    @Test fun selectedFileUsesReturnedIdAndResolvesOnlyOnPlayback() = runBlocking {
        var createCount=0
        val repo=NativeSourceRepository { url,service,_,_,_ -> when {
            service=="Knaben" -> hits()
            url.contains("checkcached") -> cached()
            url.contains("createtorrent") -> { createCount++;"""{"success":true,"data":{"torrent_id":42}}""" }
            url.contains("mylist") -> """{"success":true,"data":{"download_present":true,"files":[{"id":0,"name":"Example.Show.S01E02.mkv","size":2000}]}}"""
            url.contains("requestdl") -> { assertTrue(url.contains("file_id=0"));"""{"success":true,"data":"https://cdn.example.org/file"}""" }
            else -> error("Unexpected request")
        } }
        val choice=repo.search("a","test-secret",listOf("Example Show"),"series","2020",1,2,0).single()
        assertEquals(0,createCount)
        val resolved=repo.materialize(choice,"test-secret") { true }
        assertEquals(1,createCount);assertEquals("https://cdn.example.org/file",resolved.url);assertNull(resolved.nativeSource)
    }
    @Test fun warmedExactFileIsReusedWithoutASecondRegistration() = runBlocking {
        var registrations=0
        var requests=0
        val repo=NativeSourceRepository(cacheResolvedLinks=true) {url,service,_,body,_ ->
            when {
                service=="Knaben" -> hits()
                url.contains("checkcached") -> cached()
                url.contains("createtorrent") -> {
                    registrations++;assertTrue(body.orEmpty().contains("add_only_if_cached"))
                    """{"success":true,"data":{"torrent_id":42}}"""
                }
                url.contains("mylist") -> """{"success":true,"data":{"download_present":true,"files":[{"id":0,"name":"Example.Show.S01E02.mkv","size":2000}]}}"""
                url.contains("requestdl") -> {requests++;"""{"success":true,"data":"https://cdn.example.org/file"}"""}
                else -> error("Unexpected request")
            }
        }
        val choice=repo.search("a","test-secret",listOf("Example Show"),"series","2020",1,2,0).single()
        assertTrue(InstantPlayRP287.nativeWarmable(choice))
        assertNull(repo.cachedMaterialized(choice,"test-secret"))
        val warm=repo.materialize(choice,"test-secret") {true}
        var hit=false
        val play=repo.materializeTracked(choice,"test-secret",{true}) {hit=true}
        assertTrue(hit);assertEquals(warm.url,play.url)
        assertEquals(1,registrations);assertEquals(1,requests)
        assertNull(repo.cachedMaterialized(choice,"other-secret"))
        assertNull(repo.cachedMaterialized(choice.copy(nativeSource=choice.nativeSource!!.copy(fileSize=1000)),"test-secret"))
        repo.forgetResolvedLink(play.url)
        assertNull(repo.cachedMaterialized(choice,"test-secret"))
    }
    @Test fun cacheDoesNotCrossAccountsOrCredentials() = runBlocking {
        var indexCalls=0
        val repo=NativeSourceRepository { _,service,_,_,_ -> if(service=="Knaben") { indexCalls++;hits() } else cached() }
        suspend fun search(owner: String,key: String) { repo.search(owner,key,listOf("Example Show"),"series","2020",1,2,0) }
        search("a","key-a");search("a","key-a");assertEquals(2,indexCalls)
        search("b","key-b");assertEquals(4,indexCalls)
        search("b","replacement-key");assertEquals(6,indexCalls)
    }
    @Test fun stalePlaybackNeverRegistersATorrent() = runBlocking {
        var mutations=0
        val repo=NativeSourceRepository { url,service,_,_,_ ->
            if(url.contains("createtorrent")) mutations++
            if(service=="Knaben") hits() else cached()
        }
        val choice=repo.search("a","test-secret",listOf("Example Show"),"series","2020",1,2,0).single()
        assertTrue(runCatching { repo.materialize(choice,"test-secret") { false } }.isFailure)
        assertEquals(0,mutations)
    }
    @Test fun expiredCacheNeverRegistersATorrent() = runBlocking {
        var expired=false;var mutations=0
        val repo=NativeSourceRepository { url,service,_,_,_ ->
            if(url.contains("createtorrent")) mutations++
            if(service=="Knaben") hits() else if(expired) """{"success":true,"data":{}}""" else cached()
        }
        val choice=repo.search("a","test-secret",listOf("Example Show"),"series","2020",1,2,0).single()
        expired=true
        assertTrue(runCatching { repo.materialize(choice,"test-secret") { true } }.isFailure)
        assertEquals(0,mutations)
    }
    @Test fun wrongMovieYearIsRejectedBeforeCacheLookup() = runBlocking {
        var torboxCalls=0
        val repo=NativeSourceRepository { _,service,_,_,_ ->
            if(service=="Knaben") """{"hits":[{"hash":"$hash","title":"Example.Movie.1990.1080p"}]}"""
            else { torboxCalls++;cached() }
        }
        assertTrue(repo.search("a","test-secret",listOf("Example Movie"),"movie","2020",0,0,0).isEmpty())
        assertEquals(0,torboxCalls)
    }

    @Test fun alternateTitlesSearchConcurrently() = runBlocking {
        val barrier=kotlinx.coroutines.CompletableDeferred<Unit>();var started=0
        val repo=NativeSourceRepository { _,service,_,_,_ ->
            if(service=="Knaben") { started++;if(started==2) barrier.complete(Unit);kotlinx.coroutines.withTimeout(1000) { barrier.await() };hits() } else cached()
        }
        assertEquals(1,repo.search("a","key",listOf("Example Show","Ejemplo"),"series","2020",1,1,0).size)
        assertEquals(4,started)
    }
    @Test fun nextEpisodeReusesIndexButRechecksAvailability() = runBlocking {
        var indexCalls=0;var cacheChecks=0
        val repo=NativeSourceRepository { _,service,_,_,_ -> if(service=="Knaben") { indexCalls++;hits() } else { cacheChecks++;cached() } }
        repo.search("a","key",listOf("Example Show"),"series","2020",1,1,0)
        val next=repo.search("a","key",listOf("Example Show"),"series","2020",1,2,0)
        assertEquals(3,indexCalls);assertEquals(2,cacheChecks);assertEquals("Example.Show.S01E02.mkv",next.single().filename)
    }
    @Test fun failedAlternateTitleDoesNotDiscardGoodResults() = runBlocking {
        val repo=NativeSourceRepository { _,service,_,body,_ -> if(service=="Knaben") {
            if(body.orEmpty().contains("Ejemplo")) error("timeout") else hits()
        } else cached() }
        assertEquals(1,repo.search("a","key",listOf("Example Show","Ejemplo"),"series","2020",1,1,0).size)
    }

    @Test fun filtersWrongShowBeforeCacheAndWrongFilesInsideValidPack() = runBlocking {
        val wrong="b".repeat(40)
        var checked=""
        val repo=NativeSourceRepository { url,service,_,_,_ ->
            if(service=="Knaben") """{"hits":[{"hash":"$hash","title":"Example.Show.S01.1080p"},{"hash":"$wrong","title":"Example.Show.Spin.Off.S01E02.2160p"}]}"""
            else {
                checked=url
                """{"success":true,"data":{"$hash":{"files":[{"name":"Example.Show.Spin.Off.S01E02.2160p.mkv","size":9000},{"name":"Example.Show.S02E02.mkv","size":5000},{"name":"Example.Show.S01E02.1080p.mkv","size":2000}]}}}"""
            }
        }
        val row=repo.search("a","key",listOf("Example Show"),"series","2020",1,2,0).single()
        assertEquals("Example.Show.S01E02.1080p.mkv",row.filename)
        assertTrue(checked.contains(hash))
        assertFalse(checked.contains(wrong))
    }

    @Test fun movieReleaseCannotSubstituteAnUnrelatedOnlyVideo() = runBlocking {
        val repo=NativeSourceRepository { _,service,_,_,_ ->
            if(service=="Knaben") """{"hits":[{"hash":"$hash","title":"Example.Movie.2020.1080p"}]}"""
            else """{"success":true,"data":{"$hash":{"files":[{"name":"Example.Movie.Sequel.2020.1080p.mkv","size":9000}]}}}"""
        }
        assertTrue(repo.search("a","key",listOf("Example Movie"),"movie","2020",0,0,0).isEmpty())
    }

    @Test fun moviePackOnlyReturnsMatchingTitleAndYear() = runBlocking {
        val repo=NativeSourceRepository { _,service,_,_,_ ->
            if(service=="Knaben") """{"hits":[{"hash":"$hash","title":"Example.Movie.2020.1080p"}]}"""
            else """{"success":true,"data":{"$hash":{"files":[{"name":"Example.Movie.1990.2160p.mkv","size":9000},{"name":"Example.Movie.2020.1080p.mkv","size":2000}]}}}"""
        }
        assertEquals("Example.Movie.2020.1080p.mkv",repo.search("a","key",listOf("Example Movie"),"movie","2020",0,0,0).single().filename)
    }
}
