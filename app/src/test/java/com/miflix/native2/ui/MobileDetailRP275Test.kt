package com.miflix.native2.ui

import com.miflix.native2.model.*
import org.junit.Assert.*
import org.junit.Test

class MobileDetailRP275Test {
    private val item=MediaSummary(1,"series","FROM","",null,null,8.04,"2022")
    private val ep=EpisodeSummary(1,2,"Two","",null,0.0,"")

    @Test fun metaSkipsWhatIsUnknown() {
        assertEquals("2022  ·  ★ 8.0",MobileDetailFormatRP275.meta(item,null))
        assertEquals("Terror  ·  2022  ·  52 min  ·  ★ 8.0",MobileDetailFormatRP275.meta(item,MediaDetails(item,null,"52 min",listOf("Terror","Drama"))))
    }

    @Test fun playLabelNamesTheResumedEpisode() {
        val before=UiLanguage.code
        try {
            UiLanguage.code="es"
            fun label(series:Boolean,p:PlaybackProgress?)=MobileDetailFormatRP275.playLabel(series,p,p?.season ?: 1,p?.episode ?: 1)
            assertEquals("Reproducir",label(true,null))
            assertEquals("Continuar T2 E9",label(true,PlaybackProgress(40.0,1,2,1,2,9)))
            assertEquals("Reproducir T2 E9",label(true,PlaybackProgress(98.0,1,2,1,2,9)))
            assertEquals("Continuar",label(false,PlaybackProgress(40.0,1,2,1)))
        } finally {UiLanguage.code=before}
    }

    @Test fun episodeProgressPrefersItsOwnRecord() {
        val own=PlaybackProgress(20.0,1,5,1,1,2);val last=PlaybackProgress(50.0,1,2,1,1,2)
        assertEquals(own,MobileDetailFormatRP275.episodeProgress(mapOf("${item.cloudId}:s1e2" to own,item.cloudId to last),item.cloudId,ep))
        assertEquals(last,MobileDetailFormatRP275.episodeProgress(mapOf(item.cloudId to last),item.cloudId,ep))
        assertNull(MobileDetailFormatRP275.episodeProgress(mapOf(item.cloudId to last.copy(episode=3)),item.cloudId,ep))
        assertEquals(40,MobileDetailFormatRP275.number(ep.copy(absoluteEpisodeRP102=40)))
    }
}