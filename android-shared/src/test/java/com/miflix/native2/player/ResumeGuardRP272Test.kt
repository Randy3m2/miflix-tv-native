package com.miflix.native2.player

import org.junit.Assert.*
import org.junit.Test

class ResumeGuardRP272Test {
    @Test fun firstFrameAndCaptionsWithFrozenClock() {
        val r=ResumeGuardRP272(80_000)
        for(t in 0L..5000L step 500L) assertNull(r.sample(t,80_000,true,true,false))
        assertEquals(68_000L,r.sample(5500,80_000,true,true,false))
        assertEquals(80_000L,r.bookmark(68_000))
        assertNull(r.sample(6000,68_000,false,true,true))
        for(t in 0L..13000L step 500L) r.sample(6500+t,68_000+t,true,true,false)
        assertTrue(r.confirmed)
    }
    @Test fun earlyErrorRetriesSameLinkOnceEvenWhenPositionReset() {
        val r=ResumeGuardRP272(9000)
        assertEquals(0L,r.sample(500,0,false,true,true))
        assertNull(r.sample(2000,0,false,true,true))
        assertEquals(9000L,r.bookmark(0))
    }
    @Test fun pauseBackgroundAndUserSeekNeverTriggerRollback() {
        val r=ResumeGuardRP272(50_000)
        assertNull(r.sample(0,50_000,false,true,false))
        assertNull(r.sample(60_000,50_000,false,false,false))
        assertNull(r.sample(65_000,50_000,false,true,false))
        r.manualSeek()
        assertNull(r.sample(90_000,50_000,false,true,true))
    }
    @Test fun normalStartAndConfirmedPlaybackDoNotRewind() {
        for(start in listOf(0L,40_000L)) {
            val r=ResumeGuardRP272(start)
            for(t in 0L..5000L step 500L) assertNull(r.sample(t,start+t,true,true,false))
            assertTrue(r.confirmed)
            assertNull(r.sample(12_000,start+5000,false,true,true))
        }
    }
}
