package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import com.miflix.native2.model.SubtitleChoice
import com.miflix.native2.player.SourceFallbackBudget
import com.miflix.native2.player.InstantStartupWatchdogRP287
import org.junit.Assert.*
import org.junit.Test

class InstantPlayRP287Test {
    @Test fun previewUsesMobilePolicyAndFamilyModesAreExcluded() {
        assertTrue(InstantPlayRP287.mobile("com.brunio.mobile.preview"))
        assertTrue(InstantPlayRP287.mobile("com.brunio.mobile"))
        assertFalse(InstantPlayRP287.mobile("com.miflix.native2"))
        assertTrue(InstantPlayRP287.enabled(false,false,false))
        assertFalse(InstantPlayRP287.enabled(true,false,false))
        assertFalse(InstantPlayRP287.enabled(false,true,false))
        assertFalse(InstantPlayRP287.enabled(false,false,true))
    }
    @Test fun earlyResultsRequirePlayableDirectUrlsAndThePreferredLanguage() {
        val good=StreamChoice("Comet","https://example.invalid/video","1080p",audioLanguages=listOf("es"))
        val wrong=good.copy(url="https://example.invalid/other",audioLanguages=listOf("en"))
        val unknown=good.copy(url="https://example.invalid/unknown",audioLanguages=emptyList())
        val unresolved=good.copy(url="brunio-native://abc/file",nativeSource=NativeSource("abc","file",10))
        assertEquals(listOf(good),InstantPlayRP287.earlyRows(listOf(wrong,unknown,unresolved,good),"es"))
        assertTrue(InstantPlayRP287.earlyRows(listOf(wrong),"es").isEmpty())
        assertEquals(listOf(unknown),InstantPlayRP287.earlyRows(listOf(wrong,unknown),"es"))
    }
    @Test fun nativeDescriptorIsWarmableButNeverDirectAndCacheHitIsRecorded() {
        val hash="a".repeat(40)
        val row=StreamChoice("BruniO Native","brunio-native://$hash/file","1080p",nativeSource=NativeSource(hash,"file",100))
        assertTrue(InstantPlayRP287.nativeWarmable(row))
        assertFalse(InstantPlayRP287.direct(row))
        val trace=InstantPlayTraceRP287(1000)
        trace.sourcesReady(1000);trace.markWarm();trace.linkReady(1010,false)
        assertTrue(trace.snapshot().warmed)
    }
    @Test fun subtitleSidecarsAreBoundedAndCanBeDisabled() {
        val spanish=SubtitleChoice("https://example.invalid/es","es","Español")
        val english=SubtitleChoice("https://example.invalid/en","en","English")
        assertEquals(listOf(spanish),InstantPlayRP287.initialSubtitles(listOf(english,spanish,spanish.copy(url="https://example.invalid/es2")),"es"))
        assertTrue(InstantPlayRP287.initialSubtitles(listOf(spanish),"off").isEmpty())
    }
    @Test fun lateCandidatesExtendWithoutResettingAttemptBudget() {
        val budget=SourceFallbackBudget(2)
        assertEquals(1,budget.nextIndex());assertEquals(-1,budget.nextIndex())
        budget.extend(4)
        assertEquals(2,budget.nextIndex());assertEquals(3,budget.nextIndex())
        budget.extend(100)
        assertEquals((4..9).toList(),(1..6).map {budget.nextIndex()})
        assertEquals(-1,budget.nextIndex())
    }
    @Test fun startupWatchdogDistinguishesRealProgressAndDeadLinks() {
        val watchdog=InstantStartupWatchdogRP287()
        assertFalse(watchdog.shouldAdvance(0,0,false,true))
        assertFalse(watchdog.shouldAdvance(8000,500,false,true))
        assertFalse(watchdog.shouldAdvance(14000,1000,false,true))
        assertTrue(watchdog.shouldAdvance(22500,1000,false,true))
        assertFalse(watchdog.shouldAdvance(23000,1000,true,true))
        assertFalse(watchdog.shouldAdvance(80000,1000,false,false))
        assertFalse(watchdog.shouldAdvance(90000,1000,false,true))
    }
    @Test fun prebufferAvoidsLowMemoryAndMeteredDevices() {
        val mib=1024L*1024
        assertTrue(InstantPlayRP287.canPrebuffer(false,false,256,200*mib,60*mib,true))
        assertFalse(InstantPlayRP287.canPrebuffer(true,false,256,200*mib,60*mib,true))
        assertFalse(InstantPlayRP287.canPrebuffer(false,false,128,200*mib,60*mib,true))
        assertFalse(InstantPlayRP287.canPrebuffer(false,false,256,200*mib,60*mib,false))
    }
    @Test fun tvCanWarmLinksWithoutEnoughMemoryForTwoDecoders() {
        val mib=1024L*1024
        assertTrue(InstantPlayRP287.canWarmTvLink(false,96*mib,24*mib,true))
        assertFalse(InstantPlayRP287.canWarmTvLink(true,96*mib,24*mib,true))
        assertFalse(InstantPlayRP287.canWarmTvLink(false,96*mib,24*mib,false))
        assertFalse(InstantPlayRP287.canPrebufferTvNext(true,false,256,300*mib,80*mib))
        assertFalse(InstantPlayRP287.canPrebufferTvNext(false,false,256,200*mib,80*mib))
        assertTrue(InstantPlayRP287.canPrebufferTvNext(false,false,256,300*mib,80*mib))
    }
    @Test fun startupTraceMeasuresStagesWithoutOverwritingFirstFrame() {
        val trace=InstantPlayTraceRP287(1000)
        trace.sourcesReady(1300);trace.linkReady(1600,true);trace.playerReady(2000);trace.retry()
        assertTrue(trace.mayRetry(2000));assertFalse(trace.mayRetry(46000))
        trace.firstFrame(2400);assertTrue(trace.mayRetry(60000));trace.firstFrame(9000)
        assertEquals(InstantPlayTraceRP287.Snapshot(300,300,400,1400,1,true),trace.snapshot())
    }
}
