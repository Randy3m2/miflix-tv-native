package com.miflix.native2.data

import org.junit.Assert.*
import org.junit.Test

class MobilePerformancePolicyTest {
    private val mib=1024L*1024
    private val healthy=MobilePerformancePolicy.Resources(true,true,false,0,80,false,false,false,500*mib,100*mib)
    @Test fun speculativeWorkRequiresSafeBatteryNetworkAndMemory() {
        val p=MobilePerformancePolicy
        assertTrue(p.allowArtwork(healthy))
        assertTrue(p.allowSourceWarmup(healthy))
        for(r in listOf(healthy.copy(unmetered=false),healthy.copy(validated=false),healthy.copy(powerSave=true),
            healthy.copy(thermalStatus=2),healthy.copy(batteryPercent=10),healthy.copy(lowMemory=true),
            healthy.copy(availableMemory=90*mib),healthy.copy(heapHeadroom=20*mib))) {
            assertFalse(p.allowArtwork(r));assertFalse(p.allowSourceWarmup(r))
        }
        assertFalse(p.allowSourceWarmup(healthy.copy(lowRam=true)))
        assertFalse(p.allowSourceWarmup(healthy.copy(batteryPercent=25)))
        assertTrue(p.allowArtwork(healthy.copy(batteryPercent=25)))
        assertTrue(p.allowSourceWarmup(healthy.copy(batteryPercent=10,charging=true)))
    }
    @Test fun linkWarmupDoesNotRequireSecondDecoderBudget() {
        val modest=healthy.copy(lowRam=true,batteryPercent=25,availableMemory=120*mib,heapHeadroom=30*mib)
        assertTrue(MobilePerformancePolicy.allowLinkWarmup(modest))
        assertFalse(MobilePerformancePolicy.allowSourceWarmup(modest))
        assertFalse(MobilePerformancePolicy.allowLinkWarmup(modest.copy(unmetered=false)))
        assertFalse(MobilePerformancePolicy.allowLinkWarmup(modest.copy(lowMemory=true)))
    }
    @Test fun nextEpisodeNeedsStableBufferAndLimitedTimeWindow() {
        val p=MobilePerformancePolicy
        assertTrue(p.allowNextWindow(600_000,560_000,570_000))
        assertFalse(p.allowNextWindow(600_000,560_000,562_000))
        assertFalse(p.allowNextWindow(600_000,400_000,420_000))
        assertFalse(p.allowNextWindow(600_000,597_000,600_000))
        assertFalse(p.allowNextWindow(120_000,100_000,110_000))
    }
    @Test fun imageBudgetCapsLargeHeaps() {
        val p=MobilePerformancePolicy
        assertEquals(.15,p.memoryFraction(128*mib,false),.0001)
        assertEquals(.0625,p.memoryFraction(1024*mib,false),.0001)
        assertEquals(.03125,p.memoryFraction(1024*mib,true),.0001)
    }
    @Test fun onlyKnownTmdbVariantsAreDownscaled() {
        val p=MobilePerformancePolicy
        val poster="https://image.tmdb.org/t/p/w500/poster.jpg"
        val backdrop="https://image.tmdb.org/t/p/w1280/backdrop.jpg"
        assertEquals("https://image.tmdb.org/t/p/w342/poster.jpg",p.cardArtwork(poster,300,false))
        assertEquals(poster,p.cardArtwork(poster,400,false))
        assertEquals("https://image.tmdb.org/t/p/w780/backdrop.jpg",p.cardArtwork(backdrop,610,true))
        assertEquals("https://other.example/poster.jpg",p.cardArtwork("https://other.example/poster.jpg",100,false))
        assertEquals("$poster?token=x",p.cardArtwork("$poster?token=x",100,false))
    }
    @Test fun customCacheTtlDoesNotChangeTvDefault() {
        var time=0L
        val mobile=PlaybackLinkCache<String,String>(8,300_000L) {time}
        val tv=PlaybackLinkCache<String,String>(12) {time}
        mobile.put("a","url");tv.put("a","url")
        time=300_000L
        assertNull(mobile.get("a"));assertEquals("url",tv.get("a"))
    }
}
