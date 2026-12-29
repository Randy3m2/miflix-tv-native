package com.miflix.native2.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class MobilePlayerRP279Test {
    private val f=MobilePlayerFormatRP279

    @Test fun timesShowHoursOnlyWhenNeeded() {
        assertEquals("0:00",f.time(-5))
        assertEquals("18:23",f.time(18*60_000L+23_900))
        assertEquals("1:02:03",f.time(3_723_000))
    }
    @Test fun speedsAndDelaysAreShort() {
        assertEquals(listOf("0.75×","1×","1.5×","2×"),listOf(.75f,1f,1.5f,2f).map(f::speed))
        assertEquals(listOf("+0.25 s","-1.00 s","+0.00 s"),listOf(250L,-1000L,0L).map(f::delay))
    }
    @Test fun languagesAreNamedInTheAppLanguage() {
        assertEquals("Japonés",f.language("ja","es"))
        assertEquals("Spanish",f.language("es_419","en"))
        assertEquals("",f.language("und","es"))
        assertEquals("",f.language(null,"es"))
    }
    @Test fun trackNamesDoNotRepeatTheLanguage() {
        assertEquals("Inglés" to "5.1",f.track(null,"en",6,0,"es"))
        assertEquals("Commentary" to "Inglés · 7.1",f.track("Commentary","en",8,1,"es"))
        assertEquals("Español Latino" to "5.1",f.track("Español Latino","es",6,2,"es"))
        assertEquals("",f.channels(0))
    }
}