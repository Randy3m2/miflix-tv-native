package com.miflix.native2.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

/** The native engine must list what it can and say why the rest is missing. */
class NativeSearchRP297Test {
    private fun hash(n:Int)=n.toString(16).padStart(40,'0')
    private fun hits(count:Int,label:String="")=(1..count).joinToString(",","{\"hits\":[","]}") {"{\"hash\":\"${hash(it)}\",\"title\":\"Example.Movie.2020.$label.1080p\"}"}
    private fun cached(url:String,label:String="",size:Long=1000)=url.substringAfter("hash=").substringBefore('&').split(',')
        .joinToString(",","{\"success\":true,\"data\":{","}}") {"\"$it\":{\"files\":[{\"name\":\"Example.Movie.2020.$label.1080p.mkv\",\"size\":$size}]}"}
    private suspend fun NativeSourceRepository.find(max:Long=0,strict:Boolean=false)=
        searchCounted("a","key",listOf("Example Movie"),"movie","2020",0,0,max,"es",spanishOnly=strict)

    @Test fun availabilityIsCheckedInSmallGroupsAndNothingIsLost() = runBlocking {
        val sizes=mutableListOf<Int>()
        val repo=NativeSourceRepository {url,service,_,_,_ -> if(service=="Knaben") hits(45) else {
            synchronized(sizes) {sizes.add(url.substringAfter("hash=").substringBefore('&').split(',').size)};cached(url)
        }}
        assertEquals(45,repo.find().rows.size)
        assertEquals(listOf(5,20,20),sizes.sorted())
    }
    @Test fun oneFailedGroupKeepsTheOthersAndIsAskedAgainNextTime() = runBlocking {
        var broken=true
        val repo=NativeSourceRepository {url,service,_,_,_ -> if(service=="Knaben") hits(45) else {
            check(!broken || !url.contains(hash(45))) {"TorBox · response too large"};cached(url)
        }}
        assertEquals(40,repo.find().rows.size)
        broken=false
        assertEquals(45,repo.find().rows.size)
    }
    @Test fun failureIsReportedWhenEveryGroupFails() = runBlocking {
        val repo=NativeSourceRepository {_,service,_,_,_ -> if(service=="Knaben") hits(45) else error("TorBox · HTTP 403")}
        val problem=runCatching {repo.find()}.exceptionOrNull() as Exception
        assertEquals(SourceProviderReport.State.KEY,SourceProviderReport.failure(problem).state)
    }
    @Test fun aSlowIndexQueryDoesNotDiscardTheQuickOnes() = runBlocking {
        val repo=NativeSourceRepository {url,service,_,body,_ -> if(service!="Knaben") cached(url)
            else {if(body.orEmpty().contains("latino")) delay(60_000);hits(2)}}
        assertEquals(2,repo.find().rows.size)
    }
    @Test fun hiddenFilesAreCountedByReason() = runBlocking {
        val english=NativeSourceRepository {url,service,_,_,_ -> if(service=="Knaben") hits(3,"English") else cached(url,"English")}
        val language=english.find(strict=true)
        assertTrue(language.rows.isEmpty())
        assertEquals(NativeSearchCounts(releases=3,cached=3,hiddenByLanguage=3),language.counts)
        assertEquals(3,english.find(strict=false).rows.size)
        val large=english.find(max=500)
        assertEquals(NativeSearchCounts(releases=3,cached=3,hiddenBySize=3),large.counts)
        val absent=NativeSourceRepository {_,service,_,_,_ -> if(service=="Knaben") hits(3) else """{"success":true,"data":{}}"""}
        assertEquals(NativeSearchCounts(releases=3),absent.find().counts)
    }
    @Test fun failuresAreNamedWithoutTheirText() {
        fun state(text:String)=SourceProviderReport.failure(IllegalStateException(text))
        assertEquals(SourceProviderReport.State.KEY,state("TorBox · BAD_TOKEN").state)
        assertEquals(SourceProviderReport.State.KEY,state(SourceProviderReport.NATIVE_KEY_MISSING).state)
        assertEquals(503,state("Knaben · HTTP 503").httpCode)
        assertEquals(SourceProviderReport.State.NETWORK,state("TorBox · connection unavailable").state)
        assertEquals(SourceProviderReport.State.FAILED,state("something else").state)
    }
    @Test fun aRepeatedSubtitleMayBeMissingFromTheRelease() {
        val film=NativeSourceMatching.Identity(listOf("Example: Storm Part 1: Storm"),"movie","2026",0,0)
        assertTrue(film.releaseMatches("Example.Storm.Part.1.2026.1080p"))
        assertTrue(film.releaseMatches("Example.Storm.Part.1.Storm.2026.1080p"))
        assertFalse(film.releaseMatches("Example.Storm.Part.2.2026.1080p"))
        assertFalse(film.releaseMatches("Example.Storm.2026.1080p"))
        assertNull(NativeSourceMatching.withoutRepeatedSubtitle("Example: Another Story"))
        assertNull(NativeSourceMatching.withoutRepeatedSubtitle("Example"))
    }
}
