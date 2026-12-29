package com.miflix.native2.data

import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.media.MediaCodecList
import android.view.Display
import com.miflix.native2.model.StreamChoice
import com.miflix.native2.player.hasHeadphoneOutput

/** Heuristic preference, never a hard filter: filenames may be inaccurate. */
internal data class DevicePlaybackRP290(val height:Int,val decoderHeights:Map<String,Int>,val headphones:Boolean) {
    fun penalty(row:StreamChoice):Int {
        val label="${row.name} ${row.title} ${row.filename}"
        val codec=when {
            HEVC.containsMatchIn(label)->"video/hevc"
            AVC.containsMatchIn(label)->"video/avc"
            AV1.containsMatchIn(label)->"video/av01"
            VP9.containsMatchIn(label)->"video/x-vnd.on2.vp9"
            else->null
        }
        val q=StreamOrdering.quality(row)
        val codecHeight=codec?.let {decoderHeights[it]} ?: Int.MAX_VALUE
        return (if(codecHeight==0 || q>codecHeight) 8 else 0) +
            (if(q>height) 2 else 0) + (if(headphones && SURROUND.containsMatchIn(label)) 1 else 0)
    }
    companion object {
        private val HEVC=Regex("\\b(?:hevc|[xh][ ._-]?265)\\b",RegexOption.IGNORE_CASE)
        private val AVC=Regex("\\b(?:avc|[xh][ ._-]?264)\\b",RegexOption.IGNORE_CASE)
        private val AV1=Regex("\\bav1\\b",RegexOption.IGNORE_CASE)
        private val VP9=Regex("\\bvp9\\b",RegexOption.IGNORE_CASE)
        private val SURROUND=Regex("\\b(?:true[ ._-]?hd|dts(?:[ ._-]?hd)?|7[ .]1)\\b",RegexOption.IGNORE_CASE)
        private val codecs by lazy { runCatching {
                val list=MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filterNot {it.isEncoder}
                listOf("video/avc","video/hevc","video/av01","video/x-vnd.on2.vp9").associateWith {mime->
                    list.filter {it.supportedTypes.any {type->type.equals(mime,true)}}.maxOfOrNull {info->
                        runCatching {
                            val caps=info.getCapabilitiesForType(mime).videoCapabilities
                            listOf(4320,2160,1440,1080,720,480,360).firstOrNull {h->caps.isSizeSupported(h*16/9,h)} ?: 0
                        }.getOrDefault(Int.MAX_VALUE)
                    } ?: 0
                }
            }.getOrDefault(emptyMap()) }
        fun capture(context:Context):DevicePlaybackRP290 {
            val display=runCatching {context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)?.mode}.getOrNull()
            val height=display?.let {minOf(it.physicalWidth,it.physicalHeight)} ?: 1080
            val lowRam=runCatching {context.getSystemService(ActivityManager::class.java)?.isLowRamDevice==true}.getOrDefault(false)
            return DevicePlaybackRP290(if(lowRam) minOf(height,1080) else height,codecs,hasHeadphoneOutput(context))
        }
    }
}
