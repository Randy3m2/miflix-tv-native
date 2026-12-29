package com.miflix.native2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** Small, local-only shell using the familiar Easy Mode screens and existing player. */
@Composable
internal fun LiteApp() {
    val activity=LocalContext.current
    val state=remember {AppState(activity.applicationContext)}
    val density=LocalDensity.current
    var ready by remember {mutableStateOf(false)}
    DisposableEffect(state,activity) {
        val lifecycle=generateSequence(activity as android.content.Context) {(it as? android.content.ContextWrapper)?.baseContext}
            .take(8).filterIsInstance<androidx.lifecycle.LifecycleOwner>().firstOrNull()?.lifecycle
        fun foreground() {state.appForeground=lifecycle?.currentState?.isAtLeast(Lifecycle.State.STARTED)==true}
        val observer=LifecycleEventObserver {_,_->foreground()}
        foreground();lifecycle?.addObserver(observer)
        onDispose {lifecycle?.removeObserver(observer);state.appForeground=false;state.disposeGuestRP150()}
    }
    LaunchedEffect(state) {
        try {state.bootstrap()}
        catch(e:CancellationException) {throw e} catch(_:Exception) {state.screen=Screen.HOME}
        ready=true
    }
    // No modal diagnostics. Leave the current screen usable after a failed operation.
    LaunchedEffect(state.error) {
        if(state.error!=null) {state.abortPlaybackLoading();state.busyMessage=null;state.error=null}
    }
    // Same as the main app: Back goes up to the bar first, then asks once more before closing.
    var leaving by remember {mutableStateOf(false)}
    LaunchedEffect(state.screen) {leaving=false}
    LaunchedEffect(leaving) {if(leaving) {delay(2200);leaving=false}}
    BackHandler(enabled=ready && state.screen==Screen.HOME) {
        if(leaving) (activity as? android.app.Activity)?.finish() else leaving=true
    }
    CompositionLocalProvider(LocalMobileBrunioRP133 provides false,LocalSimpleHome provides true,
        LocalDensity provides Density(density.density,maxOf(1.2f,density.fontScale))) {
        MaterialTheme {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                if(!ready) {
                    Text("BruniO Lite",color=Color.White,fontSize=32.sp,modifier=Modifier.align(Alignment.Center))
                } else {
                    TvFocusScopeRP163(enabled=true) {
                        if(state.screen==Screen.PLAYER) {
                            val request=state.playerRequest
                            if(request==null) LaunchedEffect(Unit) {state.screen=Screen.HOME}
                            else key(request.playbackId) {
                                CompositionLocalProvider(LocalPlayerMenuSide provides true) {
                                    PlayerScreen(state,request) {
                                        state.miniPlayer=false
                                        state.screen=request.returnScreen ?: if(request.live) Screen.LIVE_TV else Screen.DETAILS
                                    }
                                }
                            }
                        } else EasyScreenRP79(state,state.screen)
                    }
                    state.playbackLoading?.let {PlaybackLoadingCover(it,onCancel={state.cancelPlaybackStart()})}
                    if(leaving && state.screen==Screen.HOME) Text(tr("Pulsa Atrás otra vez para salir","Press Back again to exit"),color=Color.White,fontSize=18.sp,
                        modifier=Modifier.align(Alignment.BottomCenter).padding(bottom=32.dp).background(Color(0xF0222226),androidx.compose.foundation.shape.CircleShape).padding(horizontal=24.dp,vertical=14.dp))
                    if(state.playbackLoading==null && state.busyMessage!=null) {
                        Box(Modifier.align(Alignment.BottomCenter).padding(24.dp).background(Color(0xEE222222)).padding(16.dp)) {
                            Text("Cargando…",color=Color.White,fontSize=20.sp)
                        }
                    }
                }
            }
        }
    }
}
