package com.miflix.native2.ui

import org.junit.Assert.*
import org.junit.Test

class MobileMotionRP285Test {
    private val tabs=listOf(Screen.HOME,Screen.SEARCH,Screen.LIVE_TV,Screen.MY_LIST,Screen.FRIENDS)

    @Test fun tabsMoveInTheDirectionOfTheBar() {
        assertTrue(MobileMotionRP285.shift(Screen.HOME,Screen.LIVE_TV)!!.x>0f)
        assertTrue(MobileMotionRP285.shift(Screen.FRIENDS,Screen.SEARCH)!!.x<0f)
    }

    @Test fun openingATitleRisesAndComingBackSettles() {
        assertTrue(MobileMotionRP285.shift(Screen.HOME,Screen.DETAILS)!!.y>0f)
        val back=MobileMotionRP285.shift(Screen.DETAILS,Screen.HOME)!!
        assertEquals(0f,back.x,0f);assertEquals(0f,back.y,0f);assertTrue(back.scale>1f)
    }

    @Test fun firstPageVideoAndTheSameTabNeverMove() {
        assertNull(MobileMotionRP285.shift(null,Screen.HOME))
        assertNull(MobileMotionRP285.shift(Screen.DETAILS,Screen.PLAYER))
        assertNull(MobileMotionRP285.shift(Screen.LIVE_TV,Screen.MULTIVIEW))
        assertNull(MobileMotionRP285.shift(Screen.HOME,Screen.HOME))
        assertNull(MobileMotionRP285.shift(Screen.MY_LIST,Screen.DOWNLOADS))
        assertEquals(MobileShiftRP285(),MobileMotionRP285.shift(Screen.PLAYER,Screen.DETAILS))
    }

    @Test fun markerStartsWhereItWasAndEndsOnTheActiveTab() {
        val start=mapOf(Screen.HOME to .4f,Screen.SEARCH to .6f)
        val first=MobileMotionRP285.weights(start,tabs,Screen.FRIENDS,0f)
        assertEquals(.4f,first[Screen.HOME]!!,.001f);assertEquals(.6f,first[Screen.SEARCH]!!,.001f)
        assertEquals(1f,MobileMotionRP285.weights(start,tabs,Screen.FRIENDS,.5f).values.sum(),.001f)
        val last=MobileMotionRP285.weights(start,tabs,Screen.FRIENDS,1f)
        assertEquals(tabs.associateWith {if(it==Screen.FRIENDS) 1f else 0f},last)
    }

    @Test fun pageWithoutATabClearsTheMarker() {
        assertEquals(0f,MobileMotionRP285.weights(mapOf(Screen.HOME to 1f),tabs,null,1f).values.sum(),.001f)
    }
}