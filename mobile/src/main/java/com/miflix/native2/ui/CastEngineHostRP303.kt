package com.miflix.native2.ui

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.mediarouter.media.MediaRouter
import com.google.android.gms.cast.*
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.UUID
import java.util.concurrent.Executors

private val castWorkerRP303 by lazy {Executors.newSingleThreadExecutor()}
private const val SCAN_MS=16000L

@Composable
internal fun CastEngineHostRP303(state:AppState) {
    val context=LocalContext.current.applicationContext
    val owner=state.localExtrasScope()
    val offline=OfflineModeRP291.active(state)
    val scope=rememberCoroutineScope()
    val engine=remember(state,owner) {ActiveCastRP303(context,state,scope)}
    DisposableEffect(engine) {
        CastBridgeRP291.engine=engine
        onDispose {engine.close();if(CastBridgeRP291.engine===engine) {CastBridgeRP291.engine=null;CastBridgeRP291.sheetOpen=false}}
    }
    LaunchedEffect(offline,state.watchParty!=null,state.kidsMode) {
        if(offline || state.watchParty!=null || state.kidsMode) engine.disconnect()
    }
    LaunchedEffect(state.playerRequest?.playbackId,state.screen,engine.ready,offline,state.watchParty!=null,state.kidsMode) {
        val req=state.playerRequest ?: return@LaunchedEffect
        if(state.screen==Screen.PLAYER && engine.ready!=null && !offline && state.watchParty==null && !state.kidsMode)
            engine.startPlayback(req)
    }
}

private class ActiveCastRP303(private val context:Context,private val state:AppState,private val scope:CoroutineScope):CastEngineRP291 {
    override val ui=MutableStateFlow(CastUiRP291())
    override val media=MutableStateFlow<CastMediaRP291?>(null)
    var ready by mutableStateOf<CastDeviceRP291?>(null); private set
    private var blocked by mutableStateOf<String?>(null)
    private var loadedId by mutableStateOf<String?>(null)
    private var localOfferId by mutableStateOf<String?>(null)
    private var localPosition:(()->Long)?=null
    private var active:PlayerRequest?=null
    private var scanJob:Job?=null
    private var connectJob:Job?=null
    private var watchJob:Job?=null
    private val routes=linkedMapOf<String,MediaRouter.RouteInfo>()
    private val lan=linkedMapOf<String,Receiver267>()
    private val nativeTargets=linkedMapOf<String,BrunioTargetRP303>()
    private var native:BrunioSessionRP303?=null
    private var pendingNative:CastDeviceRP291?=null
    private var cast:CastContext?=null
    private var session:CastSession?=null
    private var receiver:Receiver267?=null
    private var inFlight:String?=null
    private var closed=false
    private val router get()=MediaRouter.getInstance(context)
    private fun allowed()=!closed && !OfflineModeRP291.active(state) && state.watchParty==null && !state.kidsMode
    private fun message(text:String) {ui.value=ui.value.copy(message=text)}
    private fun list()=CastFormatRP291.ordered(routes.values.map {CastDeviceRP291("google:"+it.id,it.name,CastKindRP291.GOOGLE)}+
        lan.values.map {CastDeviceRP291(it.id,it.name,CastKindRP291.DLNA)}+nativeTargets.values.map {CastDeviceRP291(it.id,it.name,CastKindRP291.BRUNIO)}+listOfNotNull(ready))
    private fun publish(link:CastLinkRP291=ui.value.link,device:CastDeviceRP291?=ui.value.device,note:String=ui.value.message) {
        ui.value=CastUiRP291(link,list(),device,note,pendingNative!=null)
    }
    override fun offerLocal(request:PlayerRequest,position:()->Long) {
        if(loadedId!=request.playbackId) {localOfferId=request.playbackId;localPosition=position}
    }
    override fun intercept(request:PlayerRequest):Boolean =
        (loadedId==request.playbackId) ||
        (allowed() && ready!=null && blocked!=request.playbackId && localOfferId!=request.playbackId)

    private suspend fun context():CastContext {
        cast?.let {return it}
        val result=CompletableDeferred<CastContext>()
        CastContext.getSharedInstance(context,castWorkerRP303).addOnSuccessListener {result.complete(it)}
            .addOnFailureListener {result.completeExceptionally(it)}
        val value=withTimeout(8000L) {result.await()}
        cast=value;return value
    }
    override fun scan() {
        if(!allowed()) {publish(CastLinkRP291.UNAVAILABLE,note=tr("Desactiva el modo sin conexión o sal de la sala para transmitir.","Leave offline mode or Watch Party to cast."));return}
        stopScan()
        routes.clear();lan.clear();nativeTargets.clear()
        if(ready==null) publish(CastLinkRP291.SCANNING,null,"")
        else publish(CastLinkRP291.CONNECTED,ready,"")
        scanJob=scope.launch {
            try {
                withTimeoutOrNull(SCAN_MS) {
                    supervisorScope {
                        launch {
                            try {
                                val ctx=context();val selector=ctx.mergedSelector ?: return@launch
                                val r=router
                                fun update() {
                                    routes.clear()
                                    r.routes.filter { !it.isDefault && it.isEnabled && it.matchesSelector(selector) }.forEach {routes[it.id]=it}
                                    publish()
                                }
                                val cb=object:MediaRouter.Callback() {
                                    override fun onRouteAdded(router:MediaRouter,route:MediaRouter.RouteInfo)=update()
                                    override fun onRouteChanged(router:MediaRouter,route:MediaRouter.RouteInfo)=update()
                                    override fun onRouteRemoved(router:MediaRouter,route:MediaRouter.RouteInfo)=update()
                                }
                                r.addCallback(selector,cb,MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY or MediaRouter.CALLBACK_FLAG_PERFORM_ACTIVE_SCAN)
                                try {update();awaitCancellation()} finally {r.removeCallback(cb)}
                            } catch(e:CancellationException) {throw e} catch(_:Exception) { /* DLNA discovery still works. */ }
                        }
                        launch {
                            try {discoverBrunioRP303(context) {nativeTargets[it.id]=it;publish()}}
                            catch(e:CancellationException) {throw e} catch(_:Exception) {}
                        }
                        launch {
                            try {discover267(context) {if(it.kind=="DLNA") {lan[it.id]=it;publish()}}}
                            catch(e:CancellationException) {throw e} catch(_:Exception) {}
                        }
                    }
                }
            } finally {
                if(ui.value.link==CastLinkRP291.SCANNING) publish(CastLinkRP291.IDLE,null,"")
            }
        }
    }
    override fun stopScan() {scanJob?.cancel();scanJob=null;if(ui.value.link==CastLinkRP291.SCANNING) publish(CastLinkRP291.IDLE,null,"")}
    override fun connect(device:CastDeviceRP291) {
        if(!allowed() || connectJob?.isActive==true || inFlight!=null || ready?.id==device.id) return
        if(device.kind==CastKindRP291.BRUNIO) {
            if(nativeTargets[device.id]==null) {message(tr("Busca el dispositivo de nuevo.","Scan for the device again."));return}
            pendingNative=device;publish(CastLinkRP291.CONNECTING,device,tr("Introduce el código de la TV.","Enter the TV code."));return
        }
        pendingNative=null
        val route=routes[device.id.removePrefix("google:")]
        val target=lan[device.id]
        if(device.kind==CastKindRP291.GOOGLE && route==null || device.kind==CastKindRP291.DLNA && target==null || device.kind==CastKindRP291.BRUNIO) {
            message(tr("Busca el dispositivo de nuevo.","Scan for the device again."));return
        }
        connectJob=scope.launch {
            val previous=active;val previousPosition=media.value?.positionMs
            stopCurrent()
            publish(CastLinkRP291.CONNECTING,device,"")
            try {
                withTimeout(20000L) {
                    if(device.kind==CastKindRP291.GOOGLE) {
                        val sessions=context().sessionManager
                        val selected=checkNotNull(route)
                        val old=sessions.currentCastSession
                        val switching=router.selectedRoute.id!=selected.id
                        if(switching) selected.select()
                        while(true) {
                            val candidate=sessions.currentCastSession
                            if(candidate?.isConnected==true && router.selectedRoute.id==selected.id && (!switching || old!==candidate)) {
                                session=candidate;break
                            }
                            delay(200)
                        }
                    } else {
                        val dlna=checkNotNull(target)
                        dlna.status303()
                        receiver=dlna
                    }
                }
                ensureActive();ready=device;blocked=null
                publish(CastLinkRP291.CONNECTED,device,tr("Elige una película o serie para reproducirla en la TV.","Choose a movie or show to play on the TV."))
                if(previous!=null && state.screen!=Screen.PLAYER) {
                    state.playerRequest=previous.copy(resumeMs=previousPosition ?: previous.resumeMs,playbackId=UUID.randomUUID().toString())
                    state.miniPlayer=false;state.screen=Screen.PLAYER
                }
            } catch(e:CancellationException) {throw e}
            catch(_:Exception) {
                ready=null;session=null;receiver=null
                publish(CastLinkRP291.DISCONNECTED,device,tr("No se pudo conectar. Busca el dispositivo de nuevo.","Unable to connect. Scan for the device again."))
            }
        }
    }
    override fun pair(code:String) {
        val device=pendingNative ?: return
        val target=nativeTargets[device.id] ?: return
        if(connectJob?.isActive==true || !allowed()) return
        connectJob=scope.launch {
            try {
                val paired=withTimeout(10000L) {target.pair(code)}
                stopCurrent();native=paired;pendingNative=null;ready=device;blocked=null
                publish(CastLinkRP291.CONNECTED,device,tr("Elige una película o serie.","Choose a movie or show."))
            } catch(e:CancellationException) {throw e} catch(_:Exception) {message(tr("Código incorrecto o vencido.","Incorrect or expired code."))}
        }
    }
    private fun matchesNative(req:PlayerRequest,status:org.json.JSONObject):Boolean = status.optBoolean("active") && status.optString("cloud")==req.item.cloudId && (req.item.type!="series" || status.optInt("season")==req.season && status.optInt("episode")==req.episode)
    private fun direct(req:PlayerRequest):Boolean = castDirectRP303(req.stream.url,req.stream.requestHeaders.isNotEmpty())
    private fun client():RemoteMediaClient?=session?.takeIf {it.isConnected}?.remoteMediaClient
    private fun mime(req:PlayerRequest):String {
        val path=req.stream.url.substringBefore('?').lowercase()
        return when {
            path.endsWith(".m3u8") || req.liveMime.contains("mpegurl",true)->"application/x-mpegURL"
            path.endsWith(".mpd")->"application/dash+xml"
            path.endsWith(".mkv")->"video/x-matroska"
            path.endsWith(".webm")->"video/webm"
            else->"video/mp4"
        }
    }
    suspend fun startPlayback(req:PlayerRequest) {
        val device=ready ?: return
        if(!allowed() || blocked==req.playbackId || loadedId==req.playbackId || inFlight!=null) return
        val at=if(req.live) 0L else if(localOfferId==req.playbackId) runCatching {localPosition?.invoke()}.getOrNull() ?: req.resumeMs else req.resumeMs
        if((native==null && !direct(req)) || (native!=null && req.live)) {
            blocked=req.playbackId
            message(tr("Esta fuente requiere encabezados privados o un archivo local. Reproduciendo aquí.","This source needs private headers or a local file. Playing here."))
            return
        }
        inFlight=req.playbackId
        try {
            watchJob?.cancel();watchJob=null
            val currentClient=client()
            val dlna=receiver
            withTimeout(30000L) {
                val localNative=native
                if(localNative!=null) {
                    localNative.play(req)
                    while(!matchesNative(req,localNative.status())) delay(700)
                    if(at>0) {
                        while(localNative.status().optBoolean("loading")) delay(700)
                        localNative.command("seek_to",at.toString())
                    }
                } else if(currentClient!=null) {
                    val metadata=MediaMetadata(if(req.season>0) MediaMetadata.MEDIA_TYPE_TV_SHOW else MediaMetadata.MEDIA_TYPE_MOVIE).apply {
                        putString(MediaMetadata.KEY_TITLE,req.item.title)
                    }
                    val texts=req.stream.subtitles.filter {it.url.substringBefore('?').endsWith(".vtt",true) && it.url.startsWith("https://")}.take(20)
                    val tracks=texts.mapIndexed {i,t->MediaTrack.Builder((i+1).toLong(),MediaTrack.TYPE_TEXT).setContentId(t.url).setContentType("text/vtt").setName(t.label).setLanguage(t.lang).setSubtype(MediaTrack.SUBTYPE_SUBTITLES).build()}
                    val info=MediaInfo.Builder(req.stream.url).setContentType(mime(req)).setMetadata(metadata)
                        .setStreamType(if(req.live) MediaInfo.STREAM_TYPE_LIVE else MediaInfo.STREAM_TYPE_BUFFERED)
                        .setMediaTracks(tracks).build()
                    val data=MediaLoadRequestData.Builder().setMediaInfo(info).setAutoplay(true).setCurrentTime(at.coerceAtLeast(0))
                    val result=CompletableDeferred<Boolean>()
                    currentClient.load(data.build()).setResultCallback {result.complete(it.status.isSuccess)}
                    check(result.await())
                    while(currentClient.mediaInfo?.contentId!=req.stream.url ||
                        currentClient.playerState !in setOf(MediaStatus.PLAYER_STATE_PLAYING,MediaStatus.PLAYER_STATE_BUFFERING,MediaStatus.PLAYER_STATE_PAUSED)) delay(200)
                } else if(dlna!=null) {
                    dlna.play(req.stream.url,at,0)
                    while(dlna.status303().state !in setOf("PLAYING","TRANSITIONING","PAUSED_PLAYBACK")) delay(700)
                } else error("Receiver unavailable")
            }
            currentCoroutineContext().ensureActive()
            if(state.playerRequest?.playbackId!=req.playbackId || ready?.id!=device.id || !allowed()) return
            active=req;loadedId=req.playbackId;localOfferId=null;localPosition=null;blocked=null
            val detail=state.details?.takeIf {it.summary.cloudId==req.item.cloudId}
            media.value=CastMediaRP291(req.item.title,req.item.poster,req.item.year,detail?.runtimeMinutes ?: 0,detail?.genres?.firstOrNull().orEmpty(),
                req.season,req.episode,positionMs=at.coerceAtLeast(0),seekable=!req.live,buffering=true,
                hasNext=req.item.type=="series" && state.episodes.any {it.season>req.season || it.season==req.season && it.episode>req.episode})
            state.abortPlaybackLoading()
            state.miniPlayer=false
            state.screen=req.returnScreen ?: if(req.live) Screen.LIVE_TV else Screen.DETAILS
            publish(CastLinkRP291.CONNECTED,device,"")
            watch(req)
        } catch(e:CancellationException) {
            throw e
        } catch(_:Exception) {
            blocked=req.playbackId
            message(tr("La TV no aceptó esta fuente. Reproduciendo en este dispositivo.","The TV did not accept this source. Playing on this device."))
            val current=client()
            if(current?.mediaInfo?.contentId==req.stream.url) runCatching {current.stop()}
            if(receiver!=null) runCatching {receiver?.stop303()}
            native?.let {n->runCatching {if(matchesNative(req,n.status())) n.command("home")}}
            if(state.playerRequest?.playbackId==req.playbackId) {
                localOfferId=null;localPosition=null
            }
        } finally {inFlight=null}
    }
    private fun watch(req:PlayerRequest) {
        watchJob?.cancel()
        watchJob=scope.launch {
            var failed=0;var lastSave=0L
            while(isActive && allowed() && active?.playbackId==req.playbackId) {
                val before=media.value ?: break
                try {
                    val remote=client()
                    val dlna=receiver
                    val localNative=native
                    val fresh=if(localNative!=null) {
                        val status=localNative.status();check(matchesNative(req,status))
                        fun nativeTracks(key:String):List<CastTrackRP291> {
                            val arr=status.optJSONArray(key) ?: return emptyList()
                            return (0 until minOf(arr.length(),64)).mapNotNull {i->arr.optJSONObject(i)?.let {t->CastTrackRP291(t.optString("id"),t.optString("label"),t.optString("detail"),t.optBoolean("selected"))}}
                        }
                        before.copy(positionMs=status.optLong("position").coerceAtLeast(0),durationMs=status.optLong("duration").coerceAtLeast(0),paused=!status.optBoolean("playing"),buffering=status.optBoolean("loading"),seekable=status.optBoolean("seekable"),audio=nativeTracks("audio"),subtitles=nativeTracks("subtitles"))
                    } else if(remote!=null) {
                        val status=remote.mediaStatus
                        val ids=status?.activeTrackIds?.toSet().orEmpty()
                        val tracks=remote.mediaInfo?.mediaTracks.orEmpty()
                        fun list(type:Int)=tracks.filter {it.type==type}.map {t->CastTrackRP291(t.id.toString(),t.name ?: t.language.orEmpty(),t.language.orEmpty(),t.id in ids)}
                        val player=remote.playerState
                        check(remote.mediaInfo?.contentId==req.stream.url)
                        before.copy(positionMs=remote.approximateStreamPosition.coerceAtLeast(0),durationMs=remote.streamDuration.coerceAtLeast(0),
                            paused=player==MediaStatus.PLAYER_STATE_PAUSED || player==MediaStatus.PLAYER_STATE_IDLE,
                            buffering=player==MediaStatus.PLAYER_STATE_BUFFERING,seekable=!req.live && remote.streamDuration>0,
                            audio=list(MediaTrack.TYPE_AUDIO),subtitles=list(MediaTrack.TYPE_TEXT))
                    } else if(dlna!=null) {
                        val now=dlna.status303()
                        if(!now.uri.isNullOrBlank() && now.uri!=req.stream.url) error("Receiver changed media")
                        before.copy(positionMs=now.position ?: before.positionMs,durationMs=now.duration ?: before.durationMs,
                            buffering=now.state=="TRANSITIONING",paused=now.state in setOf("PAUSED_PLAYBACK","STOPPED"),seekable=!req.live && (now.duration ?: 0)>0)
                    } else error("Disconnected")
                    failed=0;media.value=fresh
                    val now=android.os.SystemClock.elapsedRealtime()
                    if(now-lastSave>=15000L && fresh.durationMs>0) {state.updateProgress(req,fresh.positionMs,fresh.durationMs);lastSave=now}
                } catch(e:CancellationException) {throw e} catch(_:Exception) {
                    if(++failed>=3) {val lost=ready;ready=null;publish(CastLinkRP291.DISCONNECTED,lost,tr("Se perdió la conexión.","Connection lost."));break}
                }
                delay(if(receiver!=null) 2500 else 1000)
            }
        }
    }
    private fun saveProgress() {val req=active ?: return;val value=media.value ?: return;if(value.durationMs>0) state.updateProgress(req,value.positionMs,value.durationMs)}
    private suspend fun stopCurrent() {
        watchJob?.cancel();watchJob=null;saveProgress()
        val oldSession=session;val oldReceiver=receiver;val oldNative=native;val oldReq=active
        ready=null;loadedId=null;session=null;receiver=null;native=null;active=null;media.value=null
        if(oldNative!=null && oldReq!=null) try {withTimeoutOrNull(5000L) {if(matchesNative(oldReq,oldNative.status())) oldNative.command("home")}} catch(e:CancellationException) {throw e} catch(_:Exception) {}
        if(oldSession!=null) runCatching {
            oldSession.remoteMediaClient?.stop()
            cast?.sessionManager?.endCurrentSession(true)
        }
        if(oldReceiver!=null) try {withTimeoutOrNull(5000L) {oldReceiver.stop303()}} catch(e:CancellationException) {throw e} catch(_:Exception) {}
    }
    override fun disconnect() {
        connectJob?.cancel();connectJob=null;pendingNative=null
        scope.launch {
            blocked=state.playerRequest?.playbackId
            stopCurrent();localOfferId=null;localPosition=null
            publish(CastLinkRP291.IDLE,null,"")
        }
    }
    private fun action(block:suspend (RemoteMediaClient?,Receiver267?)->Unit) {
        if(!allowed() || ready==null || active==null) return
        scope.launch {try {block(client(),receiver)} catch(e:CancellationException) {throw e}
            catch(_:Exception) {message(tr("El receptor no admitió esta acción.","The receiver did not support this action."))}}
    }
    override fun playPause()=action {remote,dlna->
        val paused=media.value?.paused==true
        if(native!=null) native?.command(if(paused) "cast_play" else "cast_pause")
        else if(remote!=null) {if(paused) remote.play() else remote.pause()}
        else if(dlna!=null) {if(paused) dlna.resume303() else dlna.pause303()}
    }
    override fun seek(positionMs:Long)=action {remote,dlna->
        val at=positionMs.coerceIn(0,media.value?.durationMs?.coerceAtLeast(0) ?: 0)
        if(native!=null) native?.command("seek_to",at.toString()) else if(remote!=null) remote.seek(MediaSeekOptions.Builder().setPosition(at).build()) else dlna?.seek303(at)
    }
    override fun volume(value:Float) {if(allowed()) runCatching {session?.volume=value.toDouble().coerceIn(0.0,1.0)}}
    private fun selectTrack(type:Int,id:String?)=action {remote,_->
        if(native!=null) native?.command(if(type==MediaTrack.TYPE_AUDIO) "cast_audio" else "cast_subtitle",id ?: "off")
        else if(remote!=null) {
            val all=remote.mediaInfo?.mediaTracks.orEmpty()
            val selected=remote.mediaStatus?.activeTrackIds?.toSet().orEmpty()
            val other=all.filter {it.type!=type && it.id in selected}.map {it.id}
            val chosen=all.firstOrNull {it.type==type && it.id.toString()==id}?.id
            remote.setActiveMediaTracks((other+listOfNotNull(chosen)).toLongArray())
        }
    }
    override fun audio(id:String)=selectTrack(MediaTrack.TYPE_AUDIO,id)
    override fun subtitles(id:String?)=selectTrack(MediaTrack.TYPE_TEXT,id)
    override fun next() {
        val req=active ?: return
        if(!allowed() || ready==null) return
        scope.launch {state.nextEpisode(req)?.let {state.playNext(req,it)}}
    }
    override fun transfer() {
        val req=active ?: return;val at=media.value?.positionMs ?: req.resumeMs
        scope.launch {
            stopCurrent();blocked=null;localOfferId=null;localPosition=null
            state.playerRequest=req.copy(resumeMs=at,playbackId=UUID.randomUUID().toString())
            state.selected=req.item;state.miniPlayer=false;state.screen=Screen.PLAYER
            publish(CastLinkRP291.IDLE,null,"")
        }
    }
    fun close() {
        closed=true;stopScan();connectJob?.cancel();watchJob?.cancel()
        runCatching {if(session!=null) cast?.sessionManager?.endCurrentSession(true)}
        val old=receiver
        if(old!=null) scope.launch {runCatching {old.stop303()}}
        ready=null;loadedId=null;localPosition=null;active=null;media.value=null
    }
}

internal fun castDirectRP303(url:String,hasHeaders:Boolean):Boolean = !hasHeaders && runCatching {val u=java.net.URI(url);u.scheme in setOf("http","https") && !u.host.isNullOrBlank() && u.userInfo==null && url.none {it<' '}}.getOrDefault(false)
