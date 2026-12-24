package com.miflix.native2.data

import com.miflix.native2.model.WatchParty
import com.miflix.native2.data.PartyFramesRP265.Action
import org.junit.Assert.*
import org.junit.Test

class PartyPlaybackRP265Test {
    private fun host(at:Long,stamp:Long,playing:Boolean=true)=WatchParty("room","host","tmdb:movie:1",0,0,at,playing,stamp)
    @Test fun hostDoesNotTurnAShortBufferIntoRoomPauses() {
        val clock=PartyHostClockRP265()
        assertNull(clock.publish(0,true,false,true))
        assertNull(clock.publish(2200,true,false,true))
        assertEquals(true,clock.publish(2400,true,true,false))
        assertNull(clock.publish(3000,true,false,true))
        assertEquals(false,clock.publish(3200,false,false,true))
        assertNull(clock.publish(3400,true,false,true))
        assertEquals(false,clock.publish(6000,true,false,true))
    }

    @Test fun rewindOnceEvenWhenPollsOutrunTheDecoder() {
        val clock=PartyGuestClockRP265()
        fun sync(at:Long,t:Long,ready:Boolean=true)=clock.adjust(host(at,t),at,20_000,t,ready)
        assertNull(sync(20_000,0)?.seekMs)
        assertEquals(10_000L,sync(10_000,500)?.seekMs)
        for(t in 1000L..5500L step 500L) assertNull(sync(9500+t,t,false)?.seekMs)
        assertNull(clock.adjust(host(10_000,500,false),10_000,20_000,5900,true))
        // Ready after a slow seek is not proof the decoder has caught up.
        assertNull(sync(15_500,6000)?.seekMs)
        assertNull(clock.adjust(host(15_500,6000),15_500,20_000,12_000,true)?.seekMs)
    }

    @Test fun pauseCanBeRepositionedButDoesNotSeekOnEachPoll() {
        val clock=PartyGuestClockRP265()
        fun settle(p:Long,t:Long,ready:Boolean=true)=clock.adjust(host(p,t,false),p,20_000,t,ready)
        assertNull(settle(8000,0,false)?.seekMs)
        assertEquals(8000L,settle(8000,500)?.seekMs)
        assertNull(settle(8000,1000)?.seekMs)
        assertEquals(4000L,settle(4000,2000)?.seekMs)
        assertNull(settle(4000,450_000)?.seekMs)
        assertEquals(1f,clock.adjust(host(4000,451_000),4000,4000,451_000,true)!!.speed)
    }

    @Test fun networkJitterDoesNotFlushTheDecoder() {
        val c=PartyGuestClockRP265()
        assertNull(c.adjust(host(10_000,0),10_000,8900,0,true)?.seekMs)
        assertNull(c.adjust(host(10_500,500),10_500,10_400,500,true)?.seekMs)
        assertEquals(.98f,c.adjust(host(11_000,1000),11_000,11_300,1000,true)!!.speed)
        assertEquals(1.02f,c.adjust(host(11_500,1500),11_500,11_100,1500,true)!!.speed)
    }

    @Test fun advancingAudioWithFrozenVideoHasBoundedLocalRecovery() {
        val frames=PartyFramesRP265()
        frames.discontinuity(0)
        val actions=(0L..40_000L step 500L).mapNotNull {t->
            frames.sample(t,t,30,true,true,false,true).takeUnless {it==Action.NONE}
        }
        assertEquals(listOf(Action.REBIND,Action.REPREPARE,Action.EXHAUSTED),actions)
        for(t in 40_500L..55_000L step 500L) {
            assertEquals(Action.NONE,frames.sample(t,t,t.toInt(),true,true,false,true))
        }
        assertTrue(frames.canCorrect(55_001))
        assertTrue((55_500L..60_000L step 500L).any {t->
            frames.sample(t,t,55_000,true,true,false,true)==Action.REBIND
        })
    }

    @Test fun neverTreatAPauseBufferingOrAudioOnlyAsFrozenVideo() {
        val f=PartyFramesRP265()
        for(t in 0L..90_000L step 500L) {
            assertEquals(Action.NONE,f.sample(t,t,0,true,true,false,false))
            assertEquals(Action.NONE,f.sample(t,90_000,100,true,false,false,true))
            assertEquals(Action.NONE,f.sample(t,90_000,100,true,false,true,true))
        }
        val longPause=PartyFramesRP265()
        assertEquals(Action.NONE,longPause.sample(0,5000,12,true,false,true,true))
        assertEquals(Action.NONE,longPause.sample(600_000,5000,12,true,false,false,true))
        assertEquals(Action.REBIND,longPause.sample(601_000,5000,12,true,true,false,true))
        assertEquals(Action.NONE,longPause.sample(601_500,5500,23,true,true,false,true))
    }

    @Test fun healthyPeerDoesNotRebindOrSeekWhenTheOtherPlayerIsRecovering() {
        val healthy=PartyFramesRP265()
        val guest=PartyFramesRP265()
        for(viewer in listOf(healthy,guest)) viewer.sample(0,8000,25,true,false,true,true)
        assertEquals(Action.NONE,healthy.sample(31_000,8300,32,true,true,false,true))
        assertEquals(Action.REBIND,guest.sample(31_000,8300,25,true,true,false,true))
        assertTrue(healthy.canCorrect(31_100))
        assertFalse(guest.canCorrect(31_100))
        assertTrue(guest.canCorrect(35_000))
    }

    @Test fun pcSourceResetDoesNotPauseOrFlushIndependentGuest() {
        val c=PartyGuestClockRP265()
        fun sample(p:Long,t:Long,now:Long=t,play:Boolean=true,ready:Boolean=true)=
            c.adjust(host(p,t,play),p,600_000+now,now,ready)
        assertNull(sample(600_000,0)?.seekMs)
        assertNull(sample(0,1000,play=false,ready=false))
        assertNull(sample(0,1000,3000,false))
        assertNull(sample(200,3250))
        assertNull(sample(100_000,3500))
        assertNull(sample(604_000,4000)!!.seekMs)
        assertNull(sample(0,1000,5000,false))
        assertNull(sample(604_000,4000,12_000)!!.seekMs)
    }

    @Test fun realRestartAndLargeSeekAreStillPossible() {
        for(play in listOf(true,false)) {
            val c=PartyGuestClockRP265()
            c.adjust(host(600_000,0),600_000,600_000,0,true)
            assertNull(c.adjust(host(0,500,play),0,600_500,500,true))
            assertNull(c.adjust(host(0,500,play),0,600_500,1500,true))
            val p=if(play) 2250L else 0L
            assertEquals(p,c.adjust(host(p,2750,play),p,602_750,2750,true)?.seekMs)
            assertNull(c.adjust(host(p,2750,play),p,p,3250,true)?.seekMs)
            assertNull(c.adjust(host(90_000,6000),90_000,p,6000,true))
            assertEquals(92_250L,c.adjust(host(92_250,8250),92_250,p,8250,true)?.seekMs)
        }
    }

    @Test fun windowsJoinSlowDecoderDoesNotChaseEveryPublication() {
        for(skew in listOf(-60_000L,0L,60_000L)) {
            val c=PartyGuestClockRP265()
            var local=15_000L
            var blockedUntil=0L
            var seeks=0
            var moving=0L
            for(t in 0L..24_000L step 250L) {
                val stamp=t/2250L*2250L
                val r=host(23_000L+stamp,stamp)
                val target=c.project(r,t,t+skew)
                assertEquals(23_000L+t,target)
                val ready=t>=blockedUntil
                val update=c.adjust(r,target,local,t,ready)!!
                val seek=update.seekMs
                if(seek!=null) {
                    seeks++
                    local=seek
                    blockedUntil=t+4_000L
                } else if(ready) {
                    local+=(250*update.speed).toLong()
                    moving+=250
                }
            }
            assertEquals(1,seeks)
            assertTrue(moving>=20_000L)
            assertEquals(37_000L,c.adjust(host(37_000,24_500),37_000,local,24_500,true)?.seekMs)
        }
    }

    @Test fun driftCanBeCorrectedAgainAfterStablePlayback() {
        val c=PartyGuestClockRP265()
        fun sync(t:Long,lag:Long)=c.adjust(host(20_000+t,t),20_000+t,20_000+t-lag,t,true)
        assertEquals(20_000L,sync(0,5000)?.seekMs)
        for(t in 500L..6000L step 500L) assertNull(sync(t,0)?.seekMs)
        assertEquals(32_000L,sync(12_000,5000)?.seekMs)
    }
}
