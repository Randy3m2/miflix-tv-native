package com.miflix.native2.data

import com.miflix.native2.model.EpisodeSummary
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.StreamChoice
import org.junit.Assert.*
import org.junit.Test

class MobileExternalPlaybackTest {
    private val item=MediaSummary(42,"movie","Example movie","A synopsis",null,null,8.0,"2026")
    private fun stream(url:String,headers:Map<String,String> = emptyMap())=StreamChoice("Example",url,"Source",requestHeaders=headers)
    @Test fun onlyStandaloneHttpLinksAreExportable() {
        assertTrue(MobileExternalPlayback.exportable(stream("https://example.test/movie.mp4")))
        assertTrue(MobileExternalPlayback.exportable(stream("http://example.test/live.m3u8")))
        for(url in listOf("magnet:?xt=test","file:///movie.mp4","content://movie/42","https://user:password@example.test/file","https://example.test/file?api_key=secret","https://example.test/file?%61ccess_token=secret","https:/bad","")) {
            assertFalse(url,MobileExternalPlayback.exportable(stream(url)))
        }
        assertFalse(MobileExternalPlayback.exportable(stream("https://example.test/movie.mp4",mapOf("Authorization" to "private"))))
    }
    @Test fun movieCaptionIncludesYearSynopsisAndExactPlaybackLink() {
        val url="https://example.test/movie.mp4"
        assertEquals("Example movie (2026)\n\nA synopsis\n\nStreaming link:\n$url",
            MobileExternalPlayback.caption(item,MobileExternalPlayback.target(item,null),url,"Streaming link"))
    }
    @Test fun seriesCaptionIdentifiesTheSelectedEpisode() {
        val show=item.copy(type="series",title="Example show")
        val ep=EpisodeSummary(2,4,"Episode name","Episode synopsis",null,8.0,"2026-01-01")
        val target=MobileExternalPlayback.target(show,ep)
        assertEquals(2,target.season);assertEquals(4,target.episode)
        assertTrue(MobileExternalPlayback.caption(show,target,"https://example.test/ep.mp4","Streaming link").contains("S2E4 · Episode name\n\nEpisode synopsis"))
        assertEquals("S1E1",MobileExternalPlayback.target(show,null).episodeLabel)
    }
}
