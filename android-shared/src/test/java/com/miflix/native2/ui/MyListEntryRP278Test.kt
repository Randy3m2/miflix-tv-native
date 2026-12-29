package com.miflix.native2.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class MyListEntryRP278Test {
    @Test fun seriesWinsEvenWhenMoviesAreReady() {
        assertEquals(MyListEntryTargetRP278.SERIES,myListEntryTargetRP278(true,true,false,false))
        assertEquals(MyListEntryTargetRP278.WAIT,myListEntryTargetRP278(false,true,true,false))
        assertEquals(MyListEntryTargetRP278.SERIES,myListEntryTargetRP278(true,true,true,false))
    }
    @Test fun noSeriesUsesMovieAndTimeoutHasSafeFallback() {
        assertEquals(MyListEntryTargetRP278.MOVIES,myListEntryTargetRP278(false,true,false,false))
        assertEquals(MyListEntryTargetRP278.MOVIES,myListEntryTargetRP278(false,true,true,true))
        assertEquals(MyListEntryTargetRP278.FALLBACK,myListEntryTargetRP278(false,false,true,true))
        assertEquals(MyListEntryTargetRP278.WAIT,myListEntryTargetRP278(false,false,false,false))
    }
}
