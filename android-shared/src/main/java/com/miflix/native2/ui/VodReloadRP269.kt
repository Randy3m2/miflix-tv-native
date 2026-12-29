package com.miflix.native2.ui

import androidx.media3.common.Player

/** Reuse the existing source and timeline, including request headers and subtitles. */
internal fun Player.reloadVodRP269() {
    if(playbackState==Player.STATE_BUFFERING) stop()
    prepare()
}
