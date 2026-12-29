package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import org.junit.Assert.*
import org.junit.Test

class DevicePlaybackRP290Test {
    private fun row(id:String,text:String)=StreamChoice("test","https://example.test/$id",text)
    @Test fun compatibleSourcesBeforeOversizedOrUnsupported() {
        val device=DevicePlaybackRP290(1080,mapOf("video/avc" to 1080,"video/hevc" to 2160,"video/av01" to 0),false)
        val hd=row("hd","1080p H264")
        val uhd=row("uhd","2160p HEVC")
        val av1=row("av1","1080p AV1")
        assertEquals(listOf(hd,uhd,av1),StreamOrdering.sorted(listOf(uhd,av1,hd),devicePenalty=device::penalty))
        assertEquals(3,StreamOrdering.sorted(listOf(uhd,av1,hd),devicePenalty=device::penalty).size)
    }
    @Test fun languageRemainsFirstAndManualSortingUnchanged() {
        val device=DevicePlaybackRP290(1080,emptyMap(),true)
        val en=row("en","1080p English AAC")
        val es=row("es","2160p Latino TrueHD")
        assertEquals(es,StreamOrdering.best(listOf(en,es),"es",devicePenalty=device::penalty))
        assertEquals(es,StreamOrdering.best(listOf(en,es)))
        assertTrue(device.penalty(es)>device.penalty(en))
    }
    @Test fun startupIsNotCountedAsRebuffering() {
        val trace=InstantPlayTraceRP287(100)
        trace.bufferState(200,true)
        trace.firstFrame(500)
        trace.bufferState(600,false)
        trace.bufferState(1000,true)
        trace.bufferState(1200,true)
        trace.bufferState(1500,false)
        trace.recordError()
        assertEquals(InstantPlayTraceRP287.Health(1,500,1),trace.health(2000))
    }
}
