package com.miflix.native2.ui

import com.miflix.native2.model.EpisodeSummary
import org.junit.Assert.*
import org.junit.Test

class MobileTabletRP280Test {
    @Test fun phonesKeepTheirLayoutInBothDirections() {
        for((w,h) in listOf(320 to 640,390 to 844,480 to 1040,844 to 390,1040 to 480)) {
            assertFalse(MobileTabletRP280.tablet(w,h));assertFalse(MobileTabletRP280.split(w,h,1f));assertEquals(20,MobileTabletRP280.margin(w,h))
        }
    }

    @Test fun columnsNeedAWideScreen() {
        assertTrue(MobileTabletRP280.split(1402,876,1f))
        assertTrue(MobileTabletRP280.split(1402,876,1.5f))
        assertTrue(MobileTabletRP280.split(960,600,1f))
        assertFalse(MobileTabletRP280.split(960,600,1.5f))
        assertFalse(MobileTabletRP280.split(876,1402,1f))
        assertFalse(MobileTabletRP280.split(700,876,1f))
    }

    @Test fun heroLeavesRoomForTheFirstRow() {
        assertEquals(522,MobileTabletRP280.heroHeight(1402,876))
        assertEquals(330,MobileTabletRP280.heroHeight(960,600))
        assertEquals(639,MobileTabletRP280.heroHeight(876,1402))
    }

    @Test fun longTitlesGetSmallerType() {
        val sizes=listOf("FROM","Avatar: The Last Airbender","The Lord of the Rings: The Fellowship of the Ring").map {MobileTabletRP280.titleSize(it,1402,876)}
        assertEquals(66,sizes[0]);assertTrue(sizes[0]>sizes[1] && sizes[1]>sizes[2])
        assertEquals(52,MobileTabletRP280.titleSize("FROM",960,600))
    }

    @Test fun fullArtOnlyForSharpWideScreens() {
        val card="https://image.tmdb.org/t/p/w1280/a.jpg"
        assertEquals("https://image.tmdb.org/t/p/original/a.jpg",MobileTabletRP280.fullArt(card,3504))
        assertNull(MobileTabletRP280.fullArt(card,1280))
        assertNull(MobileTabletRP280.fullArt("https://example.com/a.jpg",3504))
        assertNull(MobileTabletRP280.fullArt(null,3504))
    }

    @Test fun onlyReleasedEpisodesDownload() {
        val ep=EpisodeSummary(1,2,"Two","",null,0.0,"")
        assertFalse(MobileTabletRP280.released(ep,"2026-12-29"))
        assertTrue(MobileTabletRP280.released(ep.copy(airDate="2026-12-29"),"2026-12-29"))
        assertFalse(MobileTabletRP280.released(ep.copy(airDate="2027-01-04"),"2026-12-29"))
    }
}
