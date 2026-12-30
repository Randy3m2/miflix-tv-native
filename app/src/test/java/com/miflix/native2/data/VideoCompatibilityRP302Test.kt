package com.miflix.native2.data
import com.miflix.native2.model.StreamChoice
import org.junit.Assert.*
import org.junit.Test

class VideoCompatibilityRP302Test {
    private fun row(title:String)=StreamChoice("source","https://example.test/file",title)
    private val hdr10=DevicePlaybackRP290(2160,mapOf("video/hevc" to 2160,"video/dolby-vision" to 0),false,setOf(2,4))
    @Test fun dolbyOnlyExcludedOnHdr10Tv() {
        assertFalse(hdr10.accepts(row("2160p Dolby Vision HEVC")))
        assertFalse(hdr10.accepts(row("2160p dvhe.05.06 HDR10")))
        assertTrue(hdr10.accepts(row("2160p DV HDR10 HEVC")))
        assertTrue(hdr10.accepts(row("2160p HDR10+ HEVC")))
        assertTrue(hdr10.accepts(row("1080p AVC SDR")))
        assertTrue(hdr10.accepts(row("Unknown release")))
    }
    @Test fun unknownAndManualOverride() {
        assertTrue(DevicePlaybackRP290(2160,emptyMap(),false).accepts(row("DV 2160p")))
        assertTrue(hdr10.copy(compatibility=VideoCompatibilityRP302.ALL).accepts(row("DV 2160p")))
        assertTrue(hdr10.copy(hdrTypes=setOf(1),decoderHeights=mapOf("video/dolby-vision" to 2160)).accepts(row("DV 2160p")))
    }
    @Test fun safeModePrefersSdr() {
        val safe=hdr10.copy(compatibility=VideoCompatibilityRP302.SAFE)
        assertTrue(safe.penalty(row("2160p HDR10 HEVC"))>safe.penalty(row("1080p SDR AVC")))
    }
}
