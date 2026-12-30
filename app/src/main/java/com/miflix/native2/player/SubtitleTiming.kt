package com.miflix.native2.player

import android.content.Context
import android.os.Looper
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.text.TextOutput

/** Subtitle timing and optional residual Bluetooth correction are independent. */
class SubtitleTiming {
    internal val autoSyncRP206=SubtitleAutoSyncRP206()
    @Volatile var delayMs: Long = 0
    @Volatile internal var bluetoothDelayMsRP300: Long = 0
    fun positionUs(position: Long): Long = position - delayMs.coerceIn(-120_000L,120_000L)*1000L
}

@UnstableApi
class TimedTextRenderers(context: Context, private val timing: SubtitleTiming) : DefaultRenderersFactory(context) {
    override fun buildAudioSink(context: Context, enableFloatOutput: Boolean,
        enableAudioOutputPlaybackParams: Boolean): androidx.media3.exoplayer.audio.AudioSink =
        headphoneAwareAudioSink(context,timing.autoSyncRP206) {timing.bluetoothDelayMsRP300}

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
