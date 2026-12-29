package com.miflix.native2.player

import android.content.Context
import android.os.Looper
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.text.TextOutput

/** Positive delay means later subtitles. Audio/video clocks are never changed. */
class SubtitleTiming {
    internal val autoSyncRP206=SubtitleAutoSyncRP206()
    @Volatile var delayMs: Long = 0
    fun positionUs(position: Long): Long = position - delayMs.coerceIn(-30000L,30000L)*1000L
}

@UnstableApi
class TimedTextRenderers(context: Context, private val timing: SubtitleTiming,
    private val tvCompatibilityRP274: Boolean = false) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(context: Context, enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean): androidx.media3.exoplayer.audio.AudioSink? =
        if (tvCompatibilityRP274) {
            // The local probe proved that disabling audio restores video. Reject
            // encoded/direct/offloaded output and decode/downmix to PCM stereo.
            // Manual subtitle timing remains available; no voice capture.
            headphoneAwareAudioSink(context,forceStereoPcmRP276=true)
        } else headphoneAwareAudioSink(context,timing.autoSyncRP206)

    override fun buildTextRenderers(context: Context, output: TextOutput, outputLooper: Looper,
        extensionRendererMode: Int, out: ArrayList<Renderer>) {
        val text=ArrayList<Renderer>()
        super.buildTextRenderers(context,output,outputLooper,extensionRendererMode,text)
        text.forEach { out.add(TimedTextRenderer(it,timing)) }
    }
}

@UnstableApi
private class TimedTextRenderer(private val wrapped: Renderer, private val timing: SubtitleTiming) : Renderer by wrapped {
    override fun render(positionUs: Long, elapsedRealtimeUs: Long) {
        wrapped.render(timing.positionUs(positionUs),elapsedRealtimeUs)
    }
    override fun getDurationToProgressUs(positionUs: Long, elapsedRealtimeUs: Long): Long =
        wrapped.getDurationToProgressUs(timing.positionUs(positionUs),elapsedRealtimeUs)
}
