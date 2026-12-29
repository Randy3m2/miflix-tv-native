package com.miflix.native2.player

import org.junit.Assert.*
import org.junit.Test

class VodClockRP271Test {
    @Test fun twoSecondsOfPlaybackAfterResumeThenBuffering() {
        val guard=VodClockRP271()
        for(t in 0L..22_000L step 500L) {
            val at=60_000L+minOf(t,2000L)
            assertEquals(t==22_000L,guard.tick(t,at,true,t>=2000,true))
            assertEquals(t==10_000L,guard.retryResume(t,60_000,at,t>=2000))
        }
    }
    @Test fun firstPictureThenBothTracksStop() {
        for(buffering in listOf(false,true)) {
            val guard=VodClockRP271()
            for(t in 0L..20_000L step 500L) {
                val expired=guard.tick(t,62_000,true,buffering,true)
                assertEquals(buffering && t==20_000L,expired)
            }
            assertEquals(!buffering,guard.tick(20_500,62_000,true,buffering,true))
        }
    }
    @Test fun startupPauseMenusAndProgress() {
        val guard=VodClockRP271()
        assertFalse(guard.tick(0,0,false,true,true))
        assertTrue(guard.tick(12_000,0,false,true,true))
        for(t in 13_000L..75_000L step 500L) assertFalse(guard.tick(t,t,true,false,true))
        assertFalse(guard.tick(76_000,75_000,true,true,true))
        assertFalse(guard.tick(95_000,75_000,true,true,false))
        assertFalse(guard.tick(180_000,75_000,true,true,true))
        guard.reset()
        assertFalse(guard.tick(201_000,75_000,true,true,true))
    }
}
