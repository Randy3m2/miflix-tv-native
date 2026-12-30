package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import com.miflix.native2.player.SubtitleTimingIdentityRP304
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SubtitleMatchingRP304Test {
    @Test fun sourceSearchRanksExplicitFileMatchAndRejectsWrongEpisode()=runBlocking {
        val stream=StreamChoice("test","https://example.org/video","Example",filename="Example.S01E06.1080p.mkv",videoHash="0000000000020000",videoSize=131072)
        val urls=mutableListOf<String>()
        val repo=SubtitleRepository("https://primary.example","https://fallback.example") {url->
            urls.add(url)
            if(url.contains("videoHash=")) """{"subtitles":[
            {"url":"https://sub.example/wrong","lang":"spa","filename":"Example.S01E07.srt"},
            {"url":"https://sub.example/exact","lang":"spa","videoHash":"0000000000020000","filename":"Example.S01E06.1080p.srt"},
            {"url":"https://sub.example/unknown","lang":"spa"}]}"""
            else """{"subtitles":[{"url":"https://sub.example/generic","lang":"spa"}]}"""
        }
        val rows=repo.resolve("tt1234567","series",1,6,stream,"es")
        assertEquals("https://sub.example/exact",rows.first().url)
        assertTrue(rows.first().source.endsWith("hash match"))
        assertFalse(rows.any {it.url.endsWith("/wrong")})
        assertTrue(rows.any {it.url.endsWith("/generic")})
        assertTrue(urls.any {it.contains("tt1234567:1:6") && it.contains("filename=")})
    }
    @Test fun hashUsesTwoLittleEndianRanges() {
        val first=ByteArray(65536);val last=ByteArray(65536)
        assertEquals("0000000000020000",SubtitleFileHashRP304.hash(131072L,first,last))
        first[0]=1
        assertEquals("0000000000020001",SubtitleFileHashRP304.hash(131072L,first,last))
        assertNull(SubtitleFileHashRP304.hash(10L,first,last))
    }
    @Test fun timingIsSpecificToEpisodeReleaseAndTrack() {
        fun key(episode:Int,source:String,track:String)=SubtitleTimingIdentityRP304.key("tmdb:series:1",1,episode,source,"file.mkv",100L,track,"Spanish","es","")
        assertEquals(key(6,"source1","a"),key(6,"source1","a"))
        assertNotEquals(key(6,"source1","a"),key(7,"source1","a"))
        assertNotEquals(key(6,"source1","a"),key(6,"source2","a"))
        assertNotEquals(key(6,"source1","a"),key(6,"source1","b"))
    }
    @Test fun exactEpisodeQueriesAreBounded() {
        assertEquals(listOf("Example S01E06","Ejemplo S01E06"),NativeSearchPlan.episodeQueries(listOf("Example","Ejemplo","Other"),1,6))
    }
}
