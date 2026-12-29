package com.miflix.native2.ui

import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters

/** Recreate the media source, including its loader. Preserve headers via the player's factory.
 * External captions are still available on demand in CC. Embedded tracks stay in the stream. */
internal fun ExoPlayer.reopenResumeRP272(at:Long) {
    val media=requireNotNull(currentMediaItem).buildUpon().setSubtitleConfigurations(emptyList()).build()
    val playIntent=playWhenReady
    stop()
    setSeekParameters(SeekParameters.PREVIOUS_SYNC)
    setMediaItem(media,at)
    prepare()
    playWhenReady=playIntent
}
