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
            // Avoid the custom mixer/voice capture pipeline on the affected TV source.
            // Keep normal Media3 audio playback and manual subtitle timing.
            super.buildAudioSink(context, false, false)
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
