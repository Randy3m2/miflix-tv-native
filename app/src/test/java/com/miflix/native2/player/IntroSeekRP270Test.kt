package com.miflix.native2.player

import org.junit.Assert.*
import org.junit.Test

class IntroSeekRP270Test {
    @Test fun stalledIntroNeverPersistsUnplayedPosition() {
        val seek=IntroSeekRP270()
        assertFalse(seek.begin(13_000,90_000,60_000,true))
        assertFalse(seek.begin(13_000,90_000,600_000,false))
        assertTrue(seek.begin(13_000,90_000,600_000,true))
        assertNull(seek.sample(0,true,90_000,false,false))
        assertEquals(13_000L,seek.bookmark(90_000))
        assertNull(seek.sample(12_000,false,90_000,false,false))
        assertNull(seek.sample(60_000,true,90_000,false,false))
        assertEquals(13_000L,seek.sample(70_000,true,90_000,false,false))
        assertNull(seek.sample(90_000,true,90_000,false,false))
    }
    @Test fun completedSkipAndManualSeekDoNotRewind() {
        val seek=IntroSeekRP270()
        seek.begin(2000,30_000,600_000,true)
        seek.sample(500,true,30_500,true,false)
        assertEquals(31_000L,seek.bookmark(31_000))
        assertNull(seek.sample(15_000,true,31_000,false,true))
        seek.begin(2000,30_000,600_000,true)
        seek.cancel()
        assertNull(seek.sample(20_000,true,80_000,false,true))
    }
    @Test fun savedIntroDestinationGetsOnlyOneRecoveryOnReentry() {
        val r=IntroSeekRP270()
        assertNull(r.resumeFallback(0,true,92_000,20_000,92_000))
        assertNull(r.resumeFallback(8000,true,155_000,20_000,92_000))
        assertEquals(20_000L,r.resumeFallback(8500,true,92_000,20_000,92_000))
        assertNull(r.resumeFallback(20_000,true,92_000,20_000,92_000))
    }
    @Test fun growingBufferStillHasAnOuterDeadline() {
        val recovery=VodRecoveryRP269()
        recovery.confirm()
        for(t in 0L..209_000L step 1000L)
            assertEquals(VodRecoveryRP269.Action.WAIT,recovery.tick(t,true,false,true,t,null,null))
        assertEquals(VodRecoveryRP269.Action.REBUFFER,recovery.tick(210_000,true,false,true,210_000,null,null))
    }
}
