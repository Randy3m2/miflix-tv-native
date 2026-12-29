package com.miflix.native2.ui

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Text
import com.miflix.native2.data.LidomRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** RP200: native LIDOM Multiview tile; no embedded YouTube iframe. */
@OptIn(UnstableApi::class)
@Composable
internal fun LidomSplitYoutubeTileRP9(req:PlayerRequest,audible:Boolean,hd:Boolean,order:Int,pool:MultiPlayerPool,modifier:Modifier,click:()->Unit) {
    val context=LocalContext.current
    val video=LidomRepository.youtubeId(req.stream.url)
    var focused by remember(req.playbackId) {mutableStateOf(false)}
    var message by remember(req.playbackId) {mutableStateOf("")}
    var ready by remember(req.playbackId) {mutableStateOf(false)}
    val player = remember(req.playbackId) {
        val app = context.applicationContext
        ExoPlayer.Builder(app, DefaultRenderersFactory(app).setEnableDecoderFallback(true)).build()
    }
    val lifecycle=context.playbackActivity()?.lifecycle
    val running=lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED)!=false
    val readyState by rememberUpdatedState(ready)
    DisposableEffect(pool, player) {
        pool.add(req.playbackId, player)
        onDispose { if(pool.owns(req.playbackId, player)) pool.release(req.playbackId) }
    }
    LaunchedEffect(video) {
        if(video==null) {message=tr("Enlace de YouTube inválido","Invalid YouTube URL");return@LaunchedEffect}
        delay(250L + order * 300L)
        repeat(4) { attempt ->
            if (attempt > 0) {
                message = tr("Reconectando el directo…", "Reconnecting live stream…")
                delay(1_000L * attempt + order * 300L)
            }
            try {
                val source = NativeTrailerResolverRP200.get(video, live=true) ?: return@repeat
                player.setNativeYoutubeSource(source)
                ready = true
                message = ""
                awaitYoutubeLiveStall(player, stallMs=20_000L)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message = tr("Reconectando el directo…", "Reconnecting live stream…")
            } finally {
                if (pool.owns(req.playbackId, player)) {
                    ready = false
                    player.playWhenReady = false
                    player.stop()
                }
            }
        }
        message = tr("No se pudo recuperar el directo", "Could not recover live stream")
    }
    LaunchedEffect(player, hd) {
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setMaxVideoSize(if (hd) 1280 else 960, if (hd) 720 else 540)
            .setMaxVideoBitrate(if (hd) 3_000_000 else 1_500_000)
            .setMaxVideoFrameRate(30)
            .build()
    }
    LaunchedEffect(audible,running,ready) {
        pool.setAudible(req.playbackId,player,audible)
        player.playWhenReady=running && ready
    }
    DisposableEffect(lifecycle,player) {
        val observer=LifecycleEventObserver {_,event ->
            if(event==Lifecycle.Event.ON_STOP) player.playWhenReady=false
            else if(event==Lifecycle.Event.ON_START && readyState) player.playWhenReady=true
        }
        lifecycle?.addObserver(observer)
        onDispose {lifecycle?.removeObserver(observer)}
    }
    Box(modifier.onFocusChanged {focused=it.hasFocus}.tvClick(click).focusable()
        .border(if(focused) 3.dp else 1.dp,if(focused) TvInkRP287 else Color(0xFF444444))
        .padding(4.dp).background(Color.Black)) {
        AndroidView(
            factory={c->PlayerView(c).apply {useController=false;this.player=player;resizeMode=androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT}},
            modifier=Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().clickable(onClick=click))
        Text((if(audible) "♫  " else "")+req.item.title,color=Color.White,fontSize=15.sp,
            modifier=Modifier.align(Alignment.BottomStart).background(Color(0xB0000000)).padding(8.dp))
        if(message.isNotBlank()) Text(message+" · "+tr("OK para elegir otra fuente","OK to choose another source"),
            color=Color.White,modifier=Modifier.align(Alignment.Center).background(Color.Black).padding(12.dp))
    }
}
