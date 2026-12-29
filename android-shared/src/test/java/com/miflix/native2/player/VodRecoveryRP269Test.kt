package com.miflix.native2.player

import com.miflix.native2.player.VodRecoveryRP269.Action
import org.junit.Assert.*
import org.junit.Test

class VodRecoveryRP269Test {
    @Test fun trickleCannotPostponeRecoveryForever() {
        val r=VodRecoveryRP269()
        r.confirm()
        for(t in 0L..54_000L step 1000L)
            assertEquals(Action.WAIT,r.tick(t,true,false,true,42_000L+t/10,null,null))
        assertEquals(Action.REBUFFER,r.tick(55_000L,true,false,true,47_500L,null,null))
    }
    @Test fun keepPlayingWhileBufferAdvancesAndPauseResetsDeadline() {
        val r=VodRecoveryRP269()
        r.confirm()
        fun sample(t:Long,end:Long=0L,eligible:Boolean=true)=r.tick(t,eligible,false,true,end,null,null)
        for(t in 0L..180_000L step 1000L) assertEquals(Action.WAIT,sample(t,t))
        assertEquals(Action.WAIT,sample(201_000))
        assertEquals(Action.WAIT,sample(225_000,eligible=false))
        assertEquals(Action.WAIT,sample(300_000))
        assertEquals(Action.REBUFFER,sample(345_000))
        assertEquals(Action.WAIT,sample(346_000))
        assertEquals(Action.REBUFFER,sample(391_000))
        assertEquals(Action.WAIT,sample(392_000))
        assertEquals(Action.ASK,sample(437_000))
        assertEquals(Action.WAIT,sample(440_000))
    }
    @Test fun retriesStayBoundedUntilHealthyPlayback() {
        val r=VodRecoveryRP269()
        fun error(t:Long,http:Int?=null)=r.tick(t,true,false,false,0,2002,http)
        assertEquals(Action.WAIT,error(0))
        assertFalse(r.started)
        r.confirm()
        assertEquals(Action.WAIT,error(0))
        assertEquals(Action.PREPARE,error(1000))
        assertEquals(Action.WAIT,error(1500,503))
        assertEquals(Action.WAIT,error(4000,503))
        assertEquals(Action.PREPARE,error(4500,503))
        assertEquals(Action.ASK,error(5000))
        assertEquals(Action.WAIT,error(5500))
        for(t in 6000L..36_000L step 500L) r.tick(t,true,true,false,0,null,null)
        assertEquals(Action.WAIT,error(37_000))
        assertEquals(Action.PREPARE,error(38_000))
        assertEquals(Action.ASK,error(39_000,403))
        r.reset()
        assertTrue(r.started)
        assertEquals(Action.ASK,error(40_000,404))
    }
}
