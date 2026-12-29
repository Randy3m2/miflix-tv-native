package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import org.junit.Assert.*
import org.junit.Test

class MobileNativeSourcePresentationTest {
    private fun source(release:String,bytes:Long=0,provider:String="BruniO Native") =
        StreamChoice(provider, "https://example.invalid/${release.hashCode()}",release,videoSize=bytes,addonName=provider)

    @Test fun parsesResolutionAudioAndSizeWithoutRawProviderName() {
        val row=source("Example.Show.S01E02.2160p.HMAX.WEB-DL.DDP5.1.ENG.Atmos.ITA.H265-TBK",3_750_000_000)
        val info=MobileNativeSourcePresentation.info(row)
        assertEquals("4K",info.qualityLabel)
        assertEquals("3.75 GB",info.sizeLabel)
        assertEquals(listOf("HEVC"),info.video)
        assertEquals(listOf("Dolby Atmos","Dolby Digital Plus","5.1"),info.audio)
        assertEquals(listOf("EN","IT"),info.languages)
        assertEquals("WEB-DL",info.source)
        assertEquals("Example Show S01E02",info.title)
        assertEquals(row.title,info.release)
    }

    @Test fun parsesDolbyVisionHdrAndRegionalSpanish() {
        val info=MobileNativeSourcePresentation.info(source("Example.S01E02.2160p.WEB.DV.HDR10+.MULTi.LAT.FRE.ITA.RUS.UKR.POR.JAP.CAS-BTM"))
        assertEquals(listOf("Dolby Vision","HDR10+"),info.video)
        assertTrue(info.languages.containsAll(listOf("ES-LAT","ES-ES","FR","IT","RU","UK","PT","JA","MULTI")))
        assertTrue(info.audio.isEmpty())
        assertEquals("",info.sizeLabel)
    }

    @Test fun sortsOnlyNativeRowsAndUnknownSizesLast() {
        val a=source("Example.2160p",3_750_000_000)
        val b=source("Example.1080p",8_000_000_000)
        val c=source("Example.2160p.WEB",10_250_000_000)
        val unknown=source("Example.1080p.WEB")
        val other=source("Comet",30_000_000_000,"Comet")
        val rows=listOf(other,a,b,c,unknown)
        with(MobileNativeSourcePresentation) {
            assertEquals(listOf(c,a,b,unknown,other),visible(rows,MobileNativeSourcePresentation.Sort.QUALITY))
            assertEquals(listOf(c,b,a,unknown,other),visible(rows,MobileNativeSourcePresentation.Sort.SIZE_DESC))
            assertEquals(listOf(a,b,c,unknown,other),visible(rows,MobileNativeSourcePresentation.Sort.SIZE_ASC))
            assertEquals(listOf("BruniO Native","Comet","Other"),addons(listOf("Comet","BruniO Native","Other","Comet")))
        }
    }

    @Test fun doesNotGuessFromTitleOrOtherUnknownMetadata() {
        val info=MobileNativeSourcePresentation.info(source("Atmos.Dual.Show.S01E02.1080p"))
        assertEquals("1080p",info.qualityLabel)
        assertTrue(info.audio.isEmpty())
        assertTrue(info.languages.isEmpty())
        assertTrue(info.video.isEmpty())
        assertEquals("",info.source)
    }
}
