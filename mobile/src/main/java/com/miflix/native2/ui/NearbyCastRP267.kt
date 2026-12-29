package com.miflix.native2.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import androidx.mediarouter.media.MediaRouter
import androidx.tv.material3.Text
import com.google.android.gms.cast.*
import com.google.android.gms.cast.framework.*
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import kotlinx.coroutines.*
import java.util.concurrent.Executors

class CastOptionsRP267:OptionsProvider {
    override fun getCastOptions(appContext:Context):CastOptions=CastOptions.Builder()
        .setReceiverApplicationId(CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID).build()
    override fun getAdditionalSessionProviders(appContext:Context):List<SessionProvider> = emptyList()
}

private val castInit by lazy { Executors.newSingleThreadExecutor() }

internal fun initializeCastRP267(context:Context) {
    // Register foreground activity callbacks before the first onStart.
    runCatching { CastContext.getSharedInstance(context,castInit) }
}

@Composable
internal fun NearbyCastRP267(request:PlayerRequest,player:ExoPlayer?,close:()->Unit) {
    val ctx=LocalContext.current.applicationContext
    val scope=rememberCoroutineScope()
    var roku by remember { mutableStateOf(false) }
    if(roku) { RokuCastSheetRP182(request) {roku=false};return }
    var revision by remember {mutableIntStateOf(0)}
    var busy by remember {mutableStateOf(false)}
    var message by remember {mutableStateOf("")}
    var unavailable by remember(revision) {mutableStateOf(false)}
    val targets=remember(revision) { mutableStateMapOf<String,Receiver267>() }
    var cast by remember(revision) { mutableStateOf<CastContext?>(null) }
    var routes by remember(revision) {mutableStateOf(emptyList<MediaRouter.RouteInfo>())}
    LaunchedEffect(revision) {
        try {
            val ready=CompletableDeferred<CastContext>()
            CastContext.getSharedInstance(ctx,castInit).addOnSuccessListener {ready.complete(it)}
                .addOnFailureListener {ready.completeExceptionally(it)}
            cast=withTimeoutOrNull(12000L) {ready.await()}
            unavailable=cast==null
        } catch(e:CancellationException) {throw e} catch(_:Exception) {unavailable=true}
    }
    DisposableEffect(cast,revision) {
        val router=MediaRouter.getInstance(ctx)
        val selector=cast?.mergedSelector
        fun update() {
            routes=if(selector==null) emptyList() else router.routes.filter {
                !it.isDefault && it.isEnabled && it.matchesSelector(selector)
            }.distinctBy {it.id}
        }
        val cb=object:MediaRouter.Callback(){
            override fun onRouteAdded(router:MediaRouter,route:MediaRouter.RouteInfo)=update()
            override fun onRouteChanged(router:MediaRouter,route:MediaRouter.RouteInfo)=update()
            override fun onRouteRemoved(router:MediaRouter,route:MediaRouter.RouteInfo)=update()
        }
        if(selector!=null) {
            router.addCallback(selector,cb,MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY or MediaRouter.CALLBACK_FLAG_PERFORM_ACTIVE_SCAN)
            update()
        }
        onDispose {router.removeCallback(cb)}
    }
    LaunchedEffect(revision) { discover267(ctx) {targets[it.id]=it} }
    val stream=request.stream
    val direct=stream.requestHeaders.isEmpty() && (stream.url.startsWith("https://") || stream.url.startsWith("http://")) &&
        stream.url.none {it<' '}
    fun send(block:suspend (Long)->Unit) {
        if(busy) return
        if(!direct) {
            message=tr("Este enlace requiere datos privados o no es directo. Prueba otro enlace o usa Roku Media Player.",
                "This source needs private headers or is not direct. Try another link or use Roku Media Player.")
            return
        }
        busy=true
        message=tr("Conectando…","Connecting…")
        scope.launch {
            try {
                val at=if(request.live) 0L else player?.currentPosition?.coerceAtLeast(0L) ?: request.resumeMs.coerceAtLeast(0L)
                val sent=withTimeoutOrNull(30000L) {block(at);true} ?: false
                ensureActive()
                check(sent)
                player?.pause()
                close()
            } catch(e:CancellationException) {throw e}
            catch(_:Exception) {message=tr("El dispositivo no aceptó la reproducción. Revisa el enlace o el emparejamiento.",
                "The receiver did not accept playback. Check the link or pairing.")}
            finally {busy=false}
        }
    }
    MobilePanelRP279(tr("Transmitir","Cast"),close) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(bottom=14.dp)) {
            item {MobileNoteRP276(tr("Buscando en tu red Wi-Fi · Google Cast, DLNA y AirPlay","Searching your Wi-Fi · Google Cast, DLNA and AirPlay"),Modifier.padding(horizontal=20.dp))}
            if(unavailable) item {MobileNoteRP276(tr("Google Cast no está disponible. Verifica Google Play Services.","Google Cast unavailable. Check Google Play Services."),Modifier.padding(horizontal=20.dp))}
            if(message.isNotBlank()) item {Text(message,color=androidx.compose.ui.graphics.Color.White,modifier=Modifier.padding(horizontal=20.dp,vertical=6.dp))}
            items(routes,key={it.id}) {route->
                MobileChoiceRP279(route.name,"Google Cast",enabled=!busy,icon="cast") {
                    send {at->
                        val sessions=checkNotNull(cast).sessionManager
                        val router=MediaRouter.getInstance(ctx)
                        val previous=sessions.currentCastSession
                        val switching=router.selectedRoute.id!=route.id
                        if(switching) route.select()
                        var client:RemoteMediaClient?=null
                        while(client==null) {
                            delay(200)
                            val session=sessions.currentCastSession
                            if(session?.isConnected==true && router.selectedRoute.id==route.id &&
                                (!switching || previous!==session)) client=session.remoteMediaClient
                        }
                        val path=stream.url.substringBefore('?').lowercase()
                        val mime=when {
                            path.endsWith(".m3u8") || request.liveMime.contains("mpegurl",true)->"application/x-mpegURL"
                            path.endsWith(".mpd")->"application/dash+xml"
                            path.endsWith(".mkv")->"video/x-matroska"
                            path.endsWith(".webm")->"video/webm"
                            else->"video/mp4"
                        }
                        val info=MediaInfo.Builder(stream.url).setContentType(mime)
                            .setStreamType(if(request.live) MediaInfo.STREAM_TYPE_LIVE else MediaInfo.STREAM_TYPE_BUFFERED)
                            .setMetadata(MediaMetadata(MediaMetadata.MEDIA_TYPE_MOVIE).apply {
                                putString(MediaMetadata.KEY_TITLE,request.item.title)
                            }).build()
                        val data=MediaLoadRequestData.Builder().setMediaInfo(info).setAutoplay(true)
                        if(at>0) data.setCurrentTime(at)
                        val result=CompletableDeferred<Boolean>()
                        client.load(data.build()).setResultCallback {result.complete(it.status.isSuccess)}
                        check(result.await())
                        val accepted=withTimeoutOrNull(8000L) {
                            while(client.mediaInfo?.contentId!=stream.url ||
                                client.playerState !in setOf(MediaStatus.PLAYER_STATE_PLAYING,MediaStatus.PLAYER_STATE_BUFFERING)) delay(200)
                            true
                        }==true
                        if(!accepted && client.mediaInfo?.contentId==stream.url) client.stop()
                        check(accepted)
                    }
                }
            }
            items(targets.values.sortedBy {it.name},key={it.id}) {device->
                MobileChoiceRP279(device.name,device.kind.toString(),enabled=!busy,icon="cast") {
                    send {at-> device.play(stream.url,at,player?.duration ?: 0L)}
                }
            }
            if(targets.values.any {it.kind=="AirPlay"}) item {
                MobileNoteRP276(tr("AirPlay requiere un receptor que acepte enlaces directos sin emparejamiento protegido.",
                    "AirPlay requires a receiver accepting direct links without protected pairing."),Modifier.padding(horizontal=20.dp))
            }
            item {MobileChoiceRP279("Roku Media Player",enabled=!busy,icon="cast") {roku=true}}
            item {MobileChoiceRP279(tr("Buscar de nuevo","Scan again"),enabled=!busy,icon="refresh") {message="";revision++}}
        }
    }
}
