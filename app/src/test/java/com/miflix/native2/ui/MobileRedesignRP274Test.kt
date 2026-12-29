package com.miflix.native2.ui

import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.PlaybackProgress
import org.junit.Assert.*
import org.junit.Test

class MobileRedesignRP274Test {
    @Test fun dockKeepsKidsAndEasyLimits() {
        assertEquals(listOf(Screen.HOME,Screen.SEARCH,Screen.LIVE_TV,Screen.MY_LIST,Screen.FRIENDS),MobileDockPolicyRP274.screens(false,false))
        assertEquals(listOf(Screen.HOME,Screen.SEARCH,Screen.MY_LIST),MobileDockPolicyRP274.screens(true,false))
        assertEquals(listOf(Screen.HOME,Screen.SEARCH,Screen.LIVE_TV,Screen.MY_LIST),MobileDockPolicyRP274.screens(false,true))
    }

    @Test fun dockHighlightsTheOwningTab() {
        fun active(screen:Screen,from:Screen=Screen.HOME)=MobileDockPolicyRP274.active(screen,from)
        assertEquals(Screen.MY_LIST,active(Screen.DOWNLOADS))
        assertEquals(Screen.MY_LIST,active(Screen.DETAILS,Screen.DOWNLOADS))
        assertEquals(Screen.SEARCH,active(Screen.DETAILS,Screen.SEARCH))
        assertEquals(Screen.HOME,active(Screen.DETAILS,Screen.FRANCHISE))
        assertEquals(Screen.FRIENDS,active(Screen.WATCH_PARTY))
        assertEquals(Screen.LIVE_TV,active(Screen.LIDOM))
        assertNull(active(Screen.SETTINGS))
        assertNull(active(Screen.DETAILS,Screen.DETAILS))
    }

    @Test fun remainingMinutesOnlyWhenKnown() {
        fun left(position:Long,duration:Long)=MobileHomeFormatRP274.minutesLeft(PlaybackProgress(position=position,duration=duration))
        assertEquals(42L,left(18*60_000L,60*60_000L))
        assertEquals(1L,left(59_000L,60_000L))
        assertNull(left(0,60_000));assertNull(left(60_000,60_000));assertNull(left(10,0))
        assertNull(MobileHomeFormatRP274.minutesLeft(null))
    }

    @Test fun heroTextAndPosterSize() {
        val item=MediaSummary(1,"series","FROM","",null,"https://image.tmdb.org/t/p/w500/a.jpg",8.04,"2022")
        assertEquals("FROM  ·  2022  ·  ★ 8.0",MobileHomeFormatRP274.meta(item))
        assertEquals("2022  ·  ★ 8.0",MobileHomeFormatRP274.meta(item,title=false))
        assertEquals("FROM",MobileHomeFormatRP274.meta(item.copy(year="",rating=0.0)))
        assertEquals("https://image.tmdb.org/t/p/w780/a.jpg",MobileHomeFormatRP274.largePoster(item.poster))
        assertEquals("https://other.example/a.jpg",MobileHomeFormatRP274.largePoster("https://other.example/a.jpg"))
        assertNull(MobileHomeFormatRP274.largePoster(null))
    }
}
