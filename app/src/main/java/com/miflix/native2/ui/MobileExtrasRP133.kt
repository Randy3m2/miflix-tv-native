package com.miflix.native2.ui

import android.app.DownloadManager
import android.content.Context
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import com.miflix.native2.model.*

/** Only complete files. Saving an HLS manifest is not an offline video download. */
internal object MobileDownloadRP133 {
    fun direct(url:String):Boolean = runCatching {
        val u=java.net.URI(url)
        u.scheme in listOf("https","http") && !u.host.isNullOrBlank() && u.userInfo==null &&
            u.path.lowercase(java.util.Locale.ROOT).let {p->listOf(".mp4",".mkv",".webm",".ts",".mov").any(p::endsWith)}
    }.getOrDefault(false)
    fun direct(stream:StreamChoice):Boolean = direct(stream.url) || runCatching {
        val uri=java.net.URI(stream.url)
        uri.scheme in listOf("https","http") && !uri.host.isNullOrBlank() && uri.userInfo==null &&
            !uri.path.lowercase().let {it.endsWith(".m3u8") || it.endsWith(".mpd")} &&
            stream.filename.substringAfterLast('.').lowercase() in listOf("mp4","mkv","webm","ts","mov")
    }.getOrDefault(false)
    const val MAX_DOWNLOAD_BYTES=8_000_000_000L
    fun eligible(stream:StreamChoice):Boolean = com.miflix.native2.data.StreamOrdering.bytes(stream) in 1..MAX_DOWNLOAD_BYTES &&
        !Regex("(?i)(?<![a-z0-9])remux(?![a-z0-9])").containsMatchIn(stream.name+" "+stream.title+" "+stream.filename)
    fun enqueue(context:Context,title:String,stream:StreamChoice):Long {
        require(eligible(stream)) {"Download requires a known file size of 8 GB or less, excluding remux"}
        require(direct(stream)) {"This source is not a downloadable video file"}
        val ext=stream.filename.substringAfterLast('.').lowercase().takeIf {it in listOf("mp4","mkv","webm","ts","mov")} ?: java.net.URI(stream.url).path.substringAfterLast('.').lowercase(java.util.Locale.ROOT)
        val name=title.replace(Regex("[^\\p{L}\\p{N} ._-]"),"_").take(90).ifBlank {"BruniO"}+"-"+System.currentTimeMillis()+"."+ext
        val request=DownloadManager.Request(Uri.parse(stream.url)).setTitle(title.take(100))
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        stream.requestHeaders.forEach {(key,value)->if(!key.contains('\n') && !value.contains('\n') && !value.contains('\r')) request.addRequestHeader(key,value)}
        request.setDestinationInExternalFilesDir(context,Environment.DIRECTORY_DOWNLOADS,name)
        return (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
    }
}

@Composable
internal fun MobilePlayerEnvironmentRP133(enabled:Boolean) {
    val activity=androidx.compose.ui.platform.LocalContext.current.playbackActivity()
    DisposableEffect(activity,enabled) {
        val previous=activity?.requestedOrientation
        val controller=activity?.window?.let {androidx.core.view.WindowCompat.getInsetsController(it,it.decorView)}
        val insets=activity?.window?.decorView?.let {androidx.core.view.ViewCompat.getRootWindowInsets(it)}
        val statusWasVisible=insets?.isVisible(androidx.core.view.WindowInsetsCompat.Type.statusBars()) ?: true
        val navigationWasVisible=insets?.isVisible(androidx.core.view.WindowInsetsCompat.Type.navigationBars()) ?: true
        val previousBehavior=controller?.systemBarsBehavior
        if(enabled) {
            activity?.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            controller?.systemBarsBehavior=androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
        onDispose {if(enabled) {
            activity?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if(previous!=null) activity?.requestedOrientation=previous
            if(statusWasVisible) controller?.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            if(navigationWasVisible) controller?.show(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
            if(previousBehavior!=null) controller?.systemBarsBehavior=previousBehavior
        }}
    }
}

@Composable
internal fun MobileTitleActionsRP133(state:AppState,item:MediaSummary,continuing:Boolean,close:()->Unit) {
    var chooseEpisode by remember(item.cloudId) { mutableStateOf(false) }
    if (chooseEpisode) {
        MobileQueueEpisodesRP291(state, item, close)
        return
    }
    val saved=item.cloudId in state.favorites
    MobileSheetRP274(item.title,close,item.year,lead={MobileSheetPosterRP291(item)}) {
        MobileLineRP277()
        MobileSheetRowRP274(tr("Ver detalles","View details"),"info") {close();state.launch {state.open(item)}}
        MobileSheetRowRP274(tr("Reproducir manualmente","Play manually"),"link") {close();state.launch {state.open(item);if(!state.selectedUpcoming) state.chooseCurrentSources()}}
        MobileSheetRowRP274(tr("Desde el principio","Start from beginning"),"restart") {close();state.launch {state.open(item);if(!state.selectedUpcoming) {if(item.type=="movie") state.playMovie(true) else state.playSeriesFromStart()}}}
        MobileLineRP277(Modifier.padding(horizontal=20.dp))
        MobileSheetRowRP274(tr("Añadir a cola","Add to queue"),"queue") {
            if (item.type == "series") {
                chooseEpisode = true
            } else {
                close()
                state.launch { state.socialAction { state.enqueue(item) } }
            }
        }
        MobileSheetRowRP274(if(saved) tr("Quitar de mi lista","Remove from My list") else tr("Mi lista","My list"),if(saved) "check" else "plus") {state.toggleFavorite(item);close()}
        MobileLineRP277(Modifier.padding(horizontal=20.dp))
        MobileSheetRowRP274(if(continuing) tr("Quitar de Seguir viendo","Remove from Continue Watching") else tr("Marcar como visto","Mark watched"),if(continuing) "minus" else "eye") {if(continuing) state.removeContinue(item) else state.markWatched(item);close()}
    }
}

/** Small poster beside the name of a sheet. */
@Composable
internal fun MobileSheetPosterRP291(item:MediaSummary) {
    val shape=androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
    coil3.compose.AsyncImage(item.poster ?: item.backdrop,null,Modifier.width(58.dp).aspectRatio(2f/3f).clip(shape).background(Color.White.copy(alpha=.07f)).border(1.dp,Color.White.copy(alpha=.1f),shape),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
}

/** A series queues one episode: season on top, then its episodes. */
@Composable
private fun MobileQueueEpisodesRP291(state:AppState,item:MediaSummary,close:()->Unit) {
    var season by remember(item.cloudId) {mutableIntStateOf(1)}
    var count by remember(item.cloudId) {mutableIntStateOf(1)}
    var episodes by remember(item.cloudId) {mutableStateOf<List<EpisodeSummary>?>(null)}
    LaunchedEffect(item.cloudId,season) {episodes=null;state.socialAction {count=state.tmdb.details(item).seasonCount;episodes=state.tmdb.browseSeason(item,season)};if(episodes==null) episodes=emptyList()}
    MobileTallSheetRP278(tr("Añadir a cola","Add to queue"),close) {
        MobileNoteRP276(item.title,Modifier.padding(horizontal=20.dp))
        if(count>1) MobileTabsRP277((1..count).map {it.toString() to tr("Temporada ","Season ")+it},season.toString(),20.dp) {season=it.toInt()}
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(top=4.dp,bottom=16.dp)) {
            val rows=episodes
            if(rows==null || rows.isEmpty()) item {MobileNoteRP276(if(rows==null) tr("Cargando episodios…","Loading episodes…") else tr("No hay episodios disponibles.","No episodes available."),Modifier.padding(horizontal=20.dp))}
            items(rows.orEmpty(),key={it.season.toString()+":"+it.episode}) {ep->
                MobileChoiceRP279("${MobileDetailFormatRP275.number(ep)}. ${ep.title}",if(ep.runtimeMinutesRP150>0) "${ep.runtimeMinutesRP150} min" else "",icon="queue") {state.launch {state.socialAction {state.enqueue(item,ep.season,ep.episode);close()}}}
            }
        }
    }
}

@Composable
internal fun MobileUpdateRP133(state:AppState,beta:Boolean=false,close:()->Unit) {
    val context=androidx.compose.ui.platform.LocalContext.current
    if(com.miflix.native2.BuildConfig.DEBUG) {
        MobileSheetRP274(tr("Versión de prueba","Preview version"),close) {
            MobileNoteRP276(tr("Esta instalación Preview se mantiene separada de la versión firmada. La versión estable se genera con el workflow Build BruniO Mobile APK.","This Preview installation is separate from the signed app. Build the stable version with the Build BruniO Mobile APK workflow."),Modifier.padding(horizontal=20.dp))
        }
        return
    }
    LaunchedEffect(beta) {state.checkForUpdates(beta)}
    val info=state.updateInfo.takeIf {state.updateIsBeta==beta}
    MobileSheetRP274(if(beta) tr("Actualizar versión beta","Update Beta Version") else tr("Actualizaciones","Updates"),close) {Column(Modifier.padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text("BruniO Mobile · "+com.miflix.native2.BuildConfig.VERSION_NAME,color=MobileLookRP274.soft,fontSize=14.sp)
        if(beta) Text(tr("Canal de pruebas · puede contener errores","Beta channel · may contain bugs"),color=MobileLookRP274.soft,fontSize=14.sp)
        Text(when {
            state.updateChecking->tr("Buscando actualizaciones…","Checking for updates…")
            state.updateDownloading->tr("Descargando…","Downloading…")
            info?.isNewer==true && state.downloadedUpdate!=null->tr("Lista para instalar","Ready to install")
            state.updateCheckFailed->tr("No se pudo comprobar. Reintenta en unos minutos.","Couldn't check. Retry in a few minutes.")
            info?.isNewer==true->tr("Disponible: ","Available: ")+info.version
            state.error!=null->tr("No se pudo comprobar. Puedes reintentar.","Couldn't check. You can retry.")
            else->tr("BruniO está al día","BruniO is up to date")
        },color=Color.White,fontSize=17.sp,lineHeight=23.sp)
        if(state.updateDownloading) Text(if(state.updateTotal>0) "${state.updateBytes*100/state.updateTotal}%" else "${state.updateBytes/1024/1024} MB",color=Color.White)
        MobilePillRP274(tr("Comprobar","Check"),Modifier.fillMaxWidth(),"refresh",primary=false,enabled=!state.updateChecking && !state.updateDownloading) {state.launch {state.checkForUpdates(beta)}}
        if(info?.isNewer==true && state.downloadedUpdate==null && !state.updateChecking) MobilePillRP274(tr("Descargar","Download"),Modifier.fillMaxWidth(),"download",enabled=!state.updateDownloading) {state.launch {state.downloadUpdate()}}
        if(state.downloadedUpdate!=null && info?.isNewer==true && !state.updateChecking) MobilePillRP274(tr("Instalar","Install"),Modifier.fillMaxWidth(),"check") {state.installUpdate(context)}
    }}
}

@Composable
internal fun MobileYoutubeRP133(state:AppState,request:PlayerRequest,close:()->Unit) {
    val video=com.miflix.native2.data.LidomRepository.youtubeId(request.stream.url)
    androidx.activity.compose.BackHandler {close()}
    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Row(Modifier.fillMaxWidth().padding(start=8.dp,end=12.dp,top=4.dp,bottom=4.dp),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
            MobileGlyphButtonRP274("back",tr("Volver","Back"),click=close)
            Text(request.item.title,color=Color.White,fontSize=17.sp,lineHeight=21.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold,maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis,modifier=Modifier.weight(1f).padding(horizontal=6.dp))
            MobileGlyphButtonRP274("split","SplitScreen") {state.launch {state.leaveWatchParty();state.beginMultiView(request)}}
        }
        if(video!=null) Box(Modifier.weight(1f).fillMaxWidth()) {
            NativeYoutubeRP200(video, caption=request.item.title, close=close, preview=false, embedded=true,
                onWorking={state.socialPlaybackStarted(request,0,0)})
        }
        else Text(tr("Selecciona un video de YouTube válido.","Select a valid YouTube video."),color=Color.White)
    }
}
