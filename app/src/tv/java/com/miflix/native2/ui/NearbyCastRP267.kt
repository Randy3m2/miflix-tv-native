package com.miflix.native2.ui

// TV shares the mobile controls source but has no Google Cast sender dependency.
@androidx.compose.runtime.Composable
internal fun NearbyCastRP267(request:PlayerRequest,player:androidx.media3.exoplayer.ExoPlayer?,close:()->Unit) {
    RokuCastSheetRP182(request,close)
}

internal fun initializeCastRP267(context:android.content.Context) = Unit
