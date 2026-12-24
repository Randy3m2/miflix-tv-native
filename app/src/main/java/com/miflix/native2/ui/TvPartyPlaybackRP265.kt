package com.miflix.native2.ui

import android.view.SurfaceView
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.miflix.native2.data.PartyFramesRP265
import com.miflix.native2.data.PartyGuestClockRP265
import com.miflix.native2.model.WatchParty

/** Main thread only. Never use playback position alone as a proxy for video progress. */
internal fun ExoPlayer.checkPartyVideoRP265(
    guard:PartyFramesRP265,view:PlayerView?,now:Long,
):PartyFramesRP265.Action {
    val video=currentTracks.isTypeSelected(C.TRACK_TYPE_VIDEO)
    val output=view?.videoSurfaceView
    val valid=view!=null && view.player===this && view.isAttachedToWindow && output!=null &&
        (output !is SurfaceView || output.holder.surface?.isValid==true)
    val counters=videoDecoderCounters
    counters?.ensureUpdated()
    return guard.sample(now,currentPosition,counters?.renderedOutputBufferCount ?: -1,valid,
        isPlaying,!playWhenReady,video)
}

/** Repair the affected display only. Do not replace the source, change play intent, or publish a command. */
internal fun ExoPlayer.repairPartyVideoRP265(
    action:PartyFramesRP265.Action,rebind:()->Unit,failed:()->Unit,
) {
    when(action) {
        PartyFramesRP265.Action.NONE -> Unit
        PartyFramesRP265.Action.REBIND -> rebind()
        PartyFramesRP265.Action.REPREPARE -> {
            // stop retains the timeline. Recreate the decoder at the current clock, including
            // the current MediaItem's subtitles and the player's headers and track preferences.
            val at=currentPosition.coerceAtLeast(0L)
            val seekable=isCurrentMediaItemSeekable
            stop()
            if(seekable) seekTo(at)
            prepare()
        }
        PartyFramesRP265.Action.EXHAUSTED -> failed()
    }
}

internal fun ExoPlayer.restorePartyPictureRP266(rebind:()->Unit) {
    if(currentMediaItem==null || playbackState==Player.STATE_ENDED) return
    rebind()
    repairPartyVideoRP265(PartyFramesRP265.Action.REPREPARE,{}, {})
}

internal fun ExoPlayer.applyPartyGuestRP265(
    remote:WatchParty,clock:PartyGuestClockRP265,frames:PartyFramesRP265,now:Long,
    wall:Long=System.currentTimeMillis()
) {
    val end=duration.takeIf {it>0L}?.minus(1L) ?: Long.MAX_VALUE
    // Different cuts can have different durations. Never force the guest to
    // the final frame or trigger autoplay because the host has a longer file.
    val target=partyTargetPosition(remote,wall)
    if(target<0L || target>=end) return
    val ready=isCurrentMediaItemSeekable && (playbackState==Player.STATE_READY || playbackState==Player.STATE_ENDED) &&
        (frames.canCorrect(now) || !remote.playing)
    val change=clock.adjust(remote,target,currentPosition,now,ready) ?: return
    if(!remote.playing && playWhenReady) pause()
    if(playbackParameters.speed!=change.speed) setPlaybackSpeed(change.speed)
    change.seekMs?.let {seekTo(it)}
    if(remote.playing && !playWhenReady) play()
}
