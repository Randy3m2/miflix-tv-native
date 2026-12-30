package com.miflix.native2.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.TrackSelectionOverride
import androidx.tv.material3.Text
import com.miflix.native2.model.SubtitleChoice

internal fun playbackTime(ms: Long): String {
    val seconds=ms.coerceAtLeast(0)/1000
    return if(seconds>=3600) "%d:%02d:%02d".format(seconds/3600,seconds/60%60,seconds%60)
    else "%02d:%02d".format(seconds/60,seconds%60)
}

/** Compact TV controls. Only the focused action has a white background. */
@Composable
internal fun CompactPlayerControls(
    request: PlayerRequest, paused: Boolean, position: Long, duration: Long, speed: Float,
    maximized: Boolean, playFocus: FocusRequester, onInteraction: () -> Unit, onPlay: () -> Unit,
    onResize: () -> Unit, onMenu: (String) -> Unit, onLinks: () -> Unit, onSeek: (Long) -> Unit,
    seekable: Boolean, party: Boolean, onParty: () -> Unit, onChat: () -> Unit, onReactions: () -> Unit, onQuickReactions: () -> Unit, onClose: () -> Unit, onMaximize: () -> Unit,
    nextAvailable: Boolean, onNext: () -> Unit, onEpisodes: () -> Unit, onQueue: () -> Unit, onInfo: () -> Unit, onPip: () -> Unit, onMultiView: () -> Unit, onMoment: () -> Unit,
    assistantEnabledRP158:Boolean=false,onAssistantRP158:()->Unit={},onSceneJumpRP158:()->Unit={},previousChannelVisible:Boolean=false,previousChannelAvailable:Boolean=false,previousChannelName:String="",onPreviousChannel:()->Unit={},onScores:()->Unit={},onStatsRP95:()->Unit={},channelFavoriteRP36: @Composable ()->Unit={},badgePlayerRP26:androidx.media3.exoplayer.ExoPlayer?=null,easyModeRP79:Boolean=false,onMobileOverlayRP139:(Boolean)->Unit={},liteSubtitlesEnabled:Boolean=false,onLiteSubtitles:()->Unit={},
    episodeRP298:com.miflix.native2.model.EpisodeSummary?=null,partyRP298:TvPartyRP298=TvPartyRP298(),quietRP298:Boolean=false,localToolsRP298:(()->Unit)?=null,bluetoothSyncAvailableRP300:Boolean=false
) {
    if(LocalMobileBrunioRP133.current) {
        MobilePlayerControlsRP133(request,paused,position,duration,seekable,nextAvailable,easyModeRP79,badgePlayerRP26,
            onInteraction,onPlay,onClose,onSeek,onMenu,onLinks,
            {if(request.live) onMenu(if(request.liveProvider=="sports") "games" else "channels") else onEpisodes()},onNext,onParty,onChat,onReactions,onMultiView,onStatsRP95,onInfo,onPip,onResize,onMobileOverlayRP139)
        return
    }
    if(easyModeRP79) {
        val easySeekFocusRP89=remember {FocusRequester()}
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xF0000000))))
                .padding(30.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                Text(request.item.title,color=Color.White,fontSize=28.sp,fontWeight=tvHeadRP287,maxLines=2)
                if(!request.live || request.sportsRecordingRP72) {
                    Text(tr("Usa ← y → en la barra para retroceder o adelantar","Use ← and → on the bar to seek"),color=Muted,fontSize=18.sp)
                    PlayerSeekBar(position,duration,seekable,easySeekFocusRP89,playFocus,onInteraction,onSeek,largeRP89=true)
                }
                Row(horizontalArrangement=Arrangement.spacedBy(18.dp),verticalAlignment=Alignment.CenterVertically) {
                    if(!request.live || request.sportsRecordingRP72) FocusButton(if(paused) tr("Reproducir","Play") else tr("Pausar","Pause"),Modifier.focusRequester(playFocus).focusProperties {if(seekable) up=easySeekFocusRP89}) {onInteraction();onPlay()}
                    else FocusButton(tr("Canales","Channels"),Modifier.focusRequester(playFocus)) {onInteraction();onMenu("channels")}
                    if(com.miflix.native2.data.LiteEdition.enabled) {
                        if(!request.live) {
                            FocusButton("Idioma de audio") {onInteraction();onMenu("audio")}
                            FocusButton(if(liteSubtitlesEnabled) "Subtítulos: Sí" else "Subtítulos: No") {onInteraction();onLiteSubtitles()}
                        }
                    } else FocusButton(tr("Idioma de audio","Audio language")) {onInteraction();onMenu("audio")}
                    if(!request.live && duration>0) Text(playbackTime(position)+" / "+playbackTime(duration),color=Color.White,fontSize=20.sp,fontWeight=tvHeadRP287)
                }
            }
        }
        return
    }
    val vod=!request.live || request.sportsRecordingRP72
    val sports=request.liveProvider=="sports"
    val personal=com.miflix.native2.data.TorBoxFilesRP298.personal(request.item)
    val start=buildList {
        if(!vod) {
            if(!sports) add(TvPlayerItemRP298("channels","live",tr("Canales","Channels"),wide=true) {onMenu(TvPlayerActionsRP287.liveMenu(request.liveProvider))})
            add(TvPlayerItemRP298("queue","calendar",tr("Juegos","Games"),tr("Juegos · Todos los deportes","Games · All sports"),wide=true) {onMenu("games")})
            if(previousChannelVisible && previousChannelAvailable) add(TvPlayerItemRP298("previous","refresh",tr("Canal anterior","Previous channel"),tr("Canal anterior","Previous channel")+previousChannelName.takeIf {it.isNotBlank()}?.let {" · $it"}.orEmpty()) {onPreviousChannel()})
        }
    }
    val end=buildList {
        if(request.item.type=="series" && !request.live) add(TvPlayerItemRP298("episodes","episodes",tr("Episodios","Episodes")) {onEpisodes()})
        if(vod) {
            add(TvPlayerItemRP298("cc","cc",tr("Subtítulos","Subtitles")) {onMenu("subtitles")})
            add(TvPlayerItemRP298("audio","audio",tr("Audio","Audio"),tr("Pista de audio","Audio track")) {onMenu("audio")})
        }
        if(!personal && !request.live || sports || request.liveProvider==com.miflix.native2.data.NuvioTestConfigRP49.PROVIDER) add(TvPlayerItemRP298("links","link",tr("Fuentes","Sources"),if(sports) tr("Cambiar fuente","Change source") else tr("Enlaces de reproducción","Playback links")) {onLinks()})
        if(!vod) {
            add(TvPlayerItemRP298("score","stats",tr("Marcador","Score"),tr("Fijar marcador en vivo","PIN Live score")) {onScores()})
            add(TvPlayerItemRP298("grid","split",tr("Dividir","Split"),if(request.liveProvider=="lidom") tr("Pantalla dividida · LIDOM","SplitScreen · LIDOM") else tr("Hasta 4 canales","Up to 4 channels")) {onMultiView()})
        }
    }
    val more=buildList {
        if(!request.live && !party && !personal) add(TvPlayerItemRP298("fix_video","refresh",tr("Reparar video","Fix video")) {onMenu("fix_video")})
        if(bluetoothSyncAvailableRP300 && !request.live && !party) add(TvPlayerItemRP298("bluetooth_sync","audio",tr("Sincronizar audio Bluetooth","Bluetooth audio sync")) {onMenu("bluetooth_sync")})
        if(!request.live) add(TvPlayerItemRP298("queue","library",tr("Cola","Queue")) {onQueue()})
        if(!request.live && seekable && !personal) add(TvPlayerItemRP298("moment","share",tr("Grabar momento","Mark a moment")) {onMoment()})
        if(vod) add(TvPlayerItemRP298("score","stats",tr("Fijar marcador en vivo","PIN Live score")) {onScores()})
        if(com.miflix.native2.data.SportsStatsRP95.available(request.live,request.sportsRecordingRP72,request.liveProvider,request.item.title+" "+request.item.overview)) add(TvPlayerItemRP298("stats","stats",tr("Estadísticas NBA / MLB","NBA / MLB stats")) {onStatsRP95()})
        if(assistantEnabledRP158) {
            add(TvPlayerItemRP298("ai","spark",tr("Asistente de BruniO","BruniO Assistant")) {onAssistantRP158()})
            if(!request.live && seekable) add(TvPlayerItemRP298("scenejump","skip",tr("Saltar a escena indexada","Jump to indexed scene")) {onSceneJumpRP158()})
        }
        if(vod) add(TvPlayerItemRP298("speed","speed",tr("Velocidad","Playback speed")) {onMenu("speed")})
        localToolsRP298?.let {open->add(TvPlayerItemRP298("local","clock",tr("Funciones locales","Local features")) {open()})}
        add(TvPlayerItemRP298("pip","pip",tr("Ventana flotante","Picture in Picture")) {onPip()})
        if(vod && request.live) add(TvPlayerItemRP298("grid","split",tr("Hasta 4 canales","Up to 4 channels")) {onMultiView()})
        if(!request.live) add(TvPlayerItemRP298("info","info",tr("Información técnica","Playback info")) {onInfo()})
    }
    TvPlayerControlsRP298(request,episodeRP298,paused,position,duration,badgePlayerRP26?.bufferedPosition ?: 0L,speed,seekable,playFocus,onInteraction,onPlay,onSeek,
        onNext.takeIf {request.item.type=="series" && !request.live && nextAvailable},start,end,more,partyRP298.takeUnless {personal},quietRP298,channelFavoriteRP36) {PlaybackBadgesRP26(badgePlayerRP26,request)}
}

/** Left/right seeks ten seconds while this bar has focus; up/down uses normal TV navigation. */
@Composable
internal fun PlayerSeekBar(position: Long, duration: Long, enabled: Boolean, seekFocus: FocusRequester, playFocus: FocusRequester, onInteraction: () -> Unit, onSeek: (Long) -> Unit,largeRP89:Boolean=false) {
    var focused by remember {mutableStateOf(false)}
    var dragging by remember {mutableStateOf(false)}
    var preview by remember {mutableStateOf<Long?>(null)}
    val latestSeek by rememberUpdatedState(onSeek)
    val interaction by rememberUpdatedState(onInteraction)
    val shown=(preview ?: position).coerceIn(0L,duration.coerceAtLeast(0L))
    val fraction=if(duration>0) (shown.toFloat()/duration).coerceIn(0f,1f) else 0f
    LaunchedEffect(position,dragging) {if(!dragging && preview?.let {kotlin.math.abs(position-it)<1000L}==true) preview=null}
    LaunchedEffect(preview,dragging) {if(preview!=null && !dragging) {kotlinx.coroutines.delay(1500);preview=null} }
    Box(Modifier.fillMaxWidth().height(if(largeRP89) 52.dp else 30.dp).focusRequester(seekFocus).focusProperties {down=playFocus}
        .onFocusChanged {focused=it.isFocused;if(it.isFocused) interaction() else preview=null}
        .semantics {contentDescription=playbackTime(shown)+" / "+playbackTime(duration)}
        .onPreviewKeyEvent {event ->
            val code=event.nativeKeyEvent.keyCode
            if(code==android.view.KeyEvent.KEYCODE_DPAD_LEFT || code==android.view.KeyEvent.KEYCODE_DPAD_RIGHT) {
                if(event.type==KeyEventType.KeyDown && enabled) {
                    interaction();val target=com.miflix.native2.data.EasyPlaybackRP89.seekTarget(preview ?: position,duration,if(code==android.view.KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1)
                    preview=target;latestSeek(target)
                };true
            } else false
        }.focusable()
        .pointerInput(duration,enabled) {detectTapGestures {if(enabled && size.width>0) {interaction();val target=(it.x/size.width*duration).toLong().coerceIn(0L,duration);preview=target;latestSeek(target)} } }
        .pointerInput(duration,enabled) {
            detectDragGestures(
                onDragStart={dragging=true;interaction()},
                onDragCancel={dragging=false;preview=null},
                onDragEnd={if(enabled) preview?.let {latestSeek(it)};dragging=false},
                onDrag={change,_ -> if(enabled && size.width>0) {change.consume();interaction();preview=(change.position.x/size.width*duration).toLong().coerceIn(0L,duration)}}
            )
        }) {
        Text(playbackTime(shown)+" / "+playbackTime(duration),color=Color.White,fontSize=if(largeRP89) 19.sp else 12.sp,lineHeight=if(largeRP89) 24.sp else 16.sp,
            modifier=Modifier.align(Alignment.TopEnd).background(Color(0xA0000000),RoundedCornerShape(5.dp)).padding(horizontal=7.dp,vertical=2.dp))
        Canvas(Modifier.align(Alignment.BottomCenter).padding(bottom=2.dp).fillMaxWidth().height(if(largeRP89) {if(focused || dragging) 12.dp else 8.dp} else if(focused || dragging) 8.dp else 5.dp)) {
            drawRoundRect(Color(0xFF555555),cornerRadius=androidx.compose.ui.geometry.CornerRadius(size.height))
            if(fraction>0) drawRoundRect(Color.White,size=Size(size.width*fraction,size.height),cornerRadius=androidx.compose.ui.geometry.CornerRadius(size.height))
            if((focused || dragging) && enabled) drawCircle(Color.White,7.dp.toPx(),Offset(size.width*fraction,size.height/2))
        }
    }
}

@Composable
internal fun PlayerOptionsDialog(state:AppState,timingMsRP298:Long,menu: String, player: Player, tracks: Tracks, speed: Float,
    onSpeed: (Float) -> Unit, externalSubtitles: List<SubtitleChoice>, subtitleLoading: Boolean, onExternalSubtitle: (SubtitleChoice) -> Unit, series: Boolean, party: Boolean, onEpisodes: () -> Unit, onParty: () -> Unit, onTiming: () -> Unit, onAutoSyncRP206: () -> Unit, autoSyncBusyRP206:Boolean=false, autoSyncStatusRP206:String="", spanishOnlyRP83:Boolean=false, mandanguitaAudio:Boolean=false, onClose: () -> Unit) {
    if(LocalMobileBrunioRP133.current) {
        MobileTracksRP133(menu,player,tracks,speed,onSpeed,externalSubtitles,subtitleLoading,onExternalSubtitle,spanishOnlyRP83,series,party,onEpisodes,onParty,onTiming,onAutoSyncRP206,autoSyncBusyRP206,autoSyncStatusRP206,mandanguitaAudio,onClose)
        return
    }
    if(menu=="speed") {
        TvSideRP287(tr("Velocidad","Playback speed"),onClose,width=360.dp) {first->
            listOf(.5f,.75f,1f,1.25f,1.5f,1.75f,2f).forEach {value->TvRowRP287(if(value==1f) tr("Normal","Normal") else "${value}×",if(value==speed) Modifier.focusRequester(first) else Modifier,
                end={ink,_->if(value==speed) MobileGlyphRP274("check",tint=ink,size=18.dp)}) {onSpeed(value);onClose()}}
        }
        return
    }
    TvTracksRP298(state,menu,player,tracks,externalSubtitles,subtitleLoading,onExternalSubtitle,onTiming,onAutoSyncRP206,autoSyncBusyRP206,autoSyncStatusRP206,timingMsRP298,spanishOnlyRP83,mandanguitaAudio,onClose)
}
