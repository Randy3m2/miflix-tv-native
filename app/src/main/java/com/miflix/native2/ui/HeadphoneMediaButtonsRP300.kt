package com.miflix.native2.ui
import android.content.Intent
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.Player
internal object HeadphoneKeysRP300 {
    fun rewind(code:Int)=code==KeyEvent.KEYCODE_MEDIA_NEXT || code==KeyEvent.KEYCODE_MEDIA_PREVIOUS || code==KeyEvent.KEYCODE_MEDIA_REWIND
    fun handled(code:Int)=rewind(code) || code==KeyEvent.KEYCODE_MEDIA_PLAY || code==KeyEvent.KEYCODE_MEDIA_PAUSE || code==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || code==KeyEvent.KEYCODE_HEADSETHOOK
    fun target(position:Long)=(position.coerceAtLeast(0L)-10_000L).coerceAtLeast(0L)
}
@Composable
@Suppress("DEPRECATION")
internal fun HeadphoneMediaButtonsRP300(player:Player,enabled:Boolean,play:(Boolean)->Unit,rewind:()->Unit) {
    val context=LocalContext.current
    val currentPlay by rememberUpdatedState(play)
    val currentRewind by rememberUpdatedState(rewind)
    DisposableEffect(player,enabled) {
        if(!enabled) return@DisposableEffect onDispose {}
        val session=MediaSession(context,"BruniO playback")
        fun publish() {
            val state=when {
                player.playbackState==Player.STATE_ENDED -> PlaybackState.STATE_STOPPED
                player.playbackState==Player.STATE_BUFFERING && player.playWhenReady -> PlaybackState.STATE_BUFFERING
                player.isPlaying -> PlaybackState.STATE_PLAYING
                else -> PlaybackState.STATE_PAUSED
            }
            val actions=PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_REWIND
            session.setPlaybackState(PlaybackState.Builder().setActions(actions).setState(state,player.currentPosition.coerceAtLeast(0L),if(player.isPlaying) player.playbackParameters.speed else 0f).build())
        }
        session.setFlags(MediaSession.FLAG_HANDLES_MEDIA_BUTTONS or MediaSession.FLAG_HANDLES_TRANSPORT_CONTROLS)
        session.setCallback(object:MediaSession.Callback() {
            override fun onPlay()=currentPlay(true)
            override fun onPause()=currentPlay(false)
            override fun onSkipToNext()=currentRewind()
            override fun onSkipToPrevious()=currentRewind()
            override fun onRewind()=currentRewind()
            override fun onMediaButtonEvent(mediaButtonIntent:Intent):Boolean {
                val event=mediaButtonIntent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT) ?: return false
                if(!HeadphoneKeysRP300.handled(event.keyCode)) return super.onMediaButtonEvent(mediaButtonIntent)
                if(event.action==KeyEvent.ACTION_DOWN && event.repeatCount==0) {
                    when {
                        HeadphoneKeysRP300.rewind(event.keyCode) -> currentRewind()
                        event.keyCode==KeyEvent.KEYCODE_MEDIA_PLAY -> currentPlay(true)
                        event.keyCode==KeyEvent.KEYCODE_MEDIA_PAUSE -> currentPlay(false)
                        else -> currentPlay(!player.playWhenReady)
                    }
                }
                return true
            }
        },Handler(Looper.getMainLooper()))
        val listener=object:Player.Listener {
            override fun onEvents(player:Player,events:Player.Events) {
                if(events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) || events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED) || events.contains(Player.EVENT_IS_PLAYING_CHANGED) || events.contains(Player.EVENT_POSITION_DISCONTINUITY) || events.contains(Player.EVENT_PLAYBACK_PARAMETERS_CHANGED)) publish()
            }
        }
        player.addListener(listener)
        publish()
        session.isActive=true
        onDispose {session.isActive=false;player.removeListener(listener);session.release()}
    }
}
