package com.miflix.native2.player

import org.junit.Assert.*
import org.junit.Test

class TvPlaybackProbeRP275Test {
    @Test fun reportUsesLastPlayingSampleBeforeErrorAndIncludesClockAndBuffer() {
        val p=TvPlaybackProbeRP275()
        p.observe(TvPlaybackProbeRP275.Sample(1000, 6000, 3, true, true, 0, 10, 3, true, true))
        p.audioClockStarted()
        p.observe(TvPlaybackProbeRP275.Sample(1000, 9000, 3, true, true, 0, 21, 5, true, true))
        p.observe(TvPlaybackProbeRP275.Sample(0, 0, 1, false, false, 0, -1, -1, false, false))
        p.loadError(503)
        val report=p.summary(true,false)
        for(t in listOf("TB PCM stereo","pos=1000ms","delta=0ms","buffer=8000ms","A=21","V=5","clock=1","HTTP 503")) {
            assertTrue(report,report.contains(t))
        }
        assertFalse(report.contains("http://"))
    }
    @Test fun resetRemovesPreviousAttemptAndAudioOffIsReported() {
        val p=TvPlaybackProbeRP275()
        p.audioClockStarted();p.loadError(403);p.reset()
        assertTrue(p.summary(false,true).contains("no samples"))
        p.observe(TvPlaybackProbeRP275.Sample(0,10000,3,true,true,0,-1,4,false,true))
        assertTrue(p.summary(false,true).contains("A=off V=4 clock=0"))
        assertFalse(p.summary(false,true).contains("HTTP 403"))
    }
}
