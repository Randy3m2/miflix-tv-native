package com.miflix.native2.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TvScreensRP287Test {
    @Test fun longerTitlesAreNeverDrawnBigger() {
        val sizes=listOf(4,16,17,26,27,44,45,90).map {tvHeroSizeRP287("x".repeat(it))}
        assertEquals(sizes.sortedDescending(),sizes);assertTrue(sizes.last()>=24)
        assertTrue(TvPlayerActionsRP287.titleSize("x".repeat(60))<TvPlayerActionsRP287.titleSize("Dune"))
    }
    @Test fun sportsOpenGamesAndOtherChannelsOpenTheList() {
        assertEquals("games",TvPlayerActionsRP287.liveMenu("sports"))
        for(provider in listOf("nauta","lidom",null)) assertEquals("channels",TvPlayerActionsRP287.liveMenu(provider))
    }
    @Test fun phonesNeverGetTheTvLook() {
        val before=TvSkinRP287.on
        try {
            TvSkinRP287.on=false
            val phone=androidx.compose.ui.graphics.Color(0xFF101010)
            assertEquals(phone,tvSurfaceRP287(phone));assertEquals(phone,tvFillRP287(phone));assertEquals(null,tvHeadRP287)
            TvSkinRP287.on=true
            assertEquals(TvSkinRP287.panel,tvSurfaceRP287(phone))
        } finally {TvSkinRP287.on=before}
    }
}
