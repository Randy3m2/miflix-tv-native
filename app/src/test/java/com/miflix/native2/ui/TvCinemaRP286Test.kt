package com.miflix.native2.ui

import com.miflix.native2.model.PlaybackProgress
import org.junit.Assert.*
import org.junit.Test

class TvCinemaRP286Test {
    @Test fun firstRowStaysWholeUnderTheBannerOnATv() {
        val rail=960f-TvLookRP286.margin.value*2
        val row=TvLookRP286.cell(rail)*.5625f+68f
        val hero=TvLookRP286.hero(540f,row)
        assertTrue(TvLookRP286.top.value+hero+row<=540f)
        assertTrue("room for title, text and buttons: $hero",hero>=240f)
    }
    @Test fun bannerNeverCollapsesOnAShortScreen() {
        assertEquals(206f,TvLookRP286.hero(360f,190f),.01f)
        assertEquals(430f,TvLookRP286.hero(1080f,190f),.01f)
    }
    @Test fun cardsFillTheRowExactly() {
        for(width in listOf(500f,699f,700f,864f,1184f)) {
            val n=TvLookRP286.columns(width)
            assertEquals(width,TvLookRP286.cell(width)*n+TvLookRP286.GAP*(n-1),.01f)
        }
    }
    @Test fun captionShowsEpisodeOnlyForSeriesAndTimeOnlyWhenKnown() {
        val old=UiLanguage.code
        try {
            UiLanguage.code="es"
            val saved=PlaybackProgress(50.0,29*60_000L,58*60_000L,1,1,2)
            assertEquals("T1 E2 · Quedan 29 min",TvLookRP286.resumeCaption(saved,true))
            assertEquals("Quedan 29 min",TvLookRP286.resumeCaption(saved,false))
            assertEquals("",TvLookRP286.resumeCaption(null,true))
            assertEquals("",TvLookRP286.resumeCaption(PlaybackProgress(0.0,0,0,1),false))
            UiLanguage.code="en"
            assertEquals("S1 E2 · 29 min left",TvLookRP286.resumeCaption(saved,true))
        } finally {UiLanguage.code=old}
    }
}
