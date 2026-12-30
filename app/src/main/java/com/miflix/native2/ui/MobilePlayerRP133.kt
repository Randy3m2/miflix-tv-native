package com.miflix.native2.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.media3.common.*
import androidx.lifecycle.lifecycleScope
import androidx.media3.exoplayer.ExoPlayer
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.model.*
import com.miflix.native2.data.SpanishAudioRP83
import com.miflix.native2.data.MobileNativeSourcePresentation as NativeCards
import kotlinx.coroutines.*

@Composable
internal fun MobilePlayerControlsRP133(request:PlayerRequest,paused:Boolean,position:Long,duration:Long,
    seekable:Boolean,nextAvailable:Boolean,easy:Boolean,player:ExoPlayer?,onInteraction:()->Unit,onPlay:()->Unit,
    onClose:()->Unit,onSeek:(Long)->Unit,onMenu:(String)->Unit,onLinks:()->Unit,onEpisodes:()->Unit,
    onNext:()->Unit,onParty:()->Unit,onChat:()->Unit,onReactions:()->Unit,onMultiView:()->Unit,
    onStats:()->Unit,onInfo:()->Unit,onPip:()->Unit,onResize:()->Unit,onOverlayChangedRP139:(Boolean)->Unit={}) {
    val context=LocalContext.current
    var more by remember(request.playbackId) {mutableStateOf(false)}
    var roku by remember(request.playbackId) {mutableStateOf(false)}
    if(roku) NearbyCastRP267(request,player) {roku=false}
    val latestOverlayRP139 by rememberUpdatedState(onOverlayChangedRP139)
    DisposableEffect(request.playbackId,more,roku) {
        val notify=latestOverlayRP139;notify(more || roku)
        onDispose {notify(false)}
    }
    LaunchedEffect(more) {while(more) {onInteraction();delay(1000)}}
    fun action(block:()->Unit) {onInteraction();block()}
    val guide=if(!request.live) tr("Episodios","Episodes") else if(request.liveProvider=="sports") tr("Juegos","Games") else tr("Canales","Channels")
    if(more) MobilePanelRP279(tr("Opciones del reproductor","Player options"),{more=false}) {
        fun choose(block:()->Unit) {more=false;action(block)}
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=14.dp)) {
            item {MobileSheetRowRP274(tr("Audio","Audio"),"audio") {choose {onMenu("audio")}}}
            item {MobileSheetRowRP274(tr("Subtítulos","Subtitles"),"cc") {choose {onMenu("subtitles")}}}
            if(!easy && !request.live) item {MobileSheetRowRP274(tr("Velocidad","Playback speed"),"speed") {choose {onMenu("speed")}}}
            item {MobileSheetRowRP274(guide,"episodes") {choose(onEpisodes)}}
            if(nextAvailable) item {MobileSheetRowRP274(tr("Siguiente episodio","Next episode"),"skip") {choose(onNext)}}
            if(!easy) {
                item {MobileSheetRowRP274(tr("Cambiar fuente","Change source"),"link") {choose(onLinks)}}
                if(request.live) {
                    item {MobileSheetRowRP274("SplitScreen","split") {choose(onMultiView)}}
                    item {MobileSheetRowRP274(tr("Estadísticas","Stats"),"stats") {choose(onStats)}}
                }
                if(!request.live && MobileDownloadRP133.direct(request.stream) && MobileDownloadRP133.eligible(request.stream)) item {MobileSheetRowRP274(tr("Descargar","Download"),"download") {choose {
                    context.playbackActivity()?.lifecycleScope?.launch(Dispatchers.IO) {runCatching {MobileDownloadsRP134.enqueue(context,request.item,request.stream,request.season,request.episode)}}
                }}}
                item {MobileSheetRowRP274("Watch Party","friends") {choose(onParty)}}
                item {MobileSheetRowRP274("Chat","chat") {choose(onChat)}}
                item {MobileSheetRowRP274(tr("Reacciones","Reactions"),"leaf") {choose(onReactions)}}
                item {MobileSheetRowRP274(tr("Mini reproductor","Mini player"),"pip") {choose(onPip)}}
            }
            if(!request.live) item {MobileSheetRowRP274(tr("Compartir contenido","Share content"),"share") {choose {shareMobileRP140(context,request.item)}}}
            if(!easy && !request.live && request.stream.url.startsWith("http",true)) item {MobileSheetRowRP274(tr("Reparar video","Fix video"),"refresh") {choose {onMenu("fix_video")}}}
            if(!easy) item {MobileSheetRowRP274(tr("Información de reproducción","Playback information"),"info") {choose(onInfo)}}
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().arriveRP285(Unit,first=true,millis=180)) {
        val room=maxWidth/LocalDensity.current.fontScale
        val low=maxHeight<330.dp
        val tablet=mobileTabletRP280()
        // Icons keep their own room inside the touch target, so the edge sits a little outside the page margin.
        val edge=mobileMarginRP280()-12.dp
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.72f),.26f to Color.Black.copy(alpha=.3f),.6f to Color.Black.copy(alpha=.3f),1f to Color.Black.copy(alpha=.84f))))
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(start=if(tablet) edge else 8.dp,end=if(tablet) edge else 12.dp,top=if(tablet) 18.dp else 6.dp),verticalAlignment=Alignment.CenterVertically) {
            MobileGlyphButtonRP274("back",tr("Volver","Back")) {action(onClose)}
            Column(Modifier.weight(1f).padding(horizontal=6.dp)) {
                Text(request.item.title,color=Color.White,fontSize=if(tablet) 22.sp else 17.sp,lineHeight=if(tablet) 27.sp else 21.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,maxLines=1,overflow=TextOverflow.Ellipsis)
                val code=MobilePlayerFormatRP279.code(request)
                if(code.isNotBlank()) Text(code,color=MobileLookRP274.soft,fontSize=if(tablet) 15.sp else 13.sp,lineHeight=if(tablet) 20.sp else 17.sp,maxLines=1)
            }
            MobileGlyphButtonRP274("cast",tr("Transmitir","Cast")) {action {
                val engine=CastBridgeRP291.engine
                if(engine==null) roku=true else {engine.offerLocal(request) {player?.currentPosition ?: position};CastBridgeRP291.sheetOpen=true}
            }}
            if(!easy) MobileGlyphButtonRP274("friends","Watch Party") {action(onParty)}
            MobileGlyphButtonRP274("more",tr("Más opciones","More options")) {action {more=true}}
        }
        Row(Modifier.align(Alignment.Center).padding(bottom=if(low) 14.dp else 0.dp),horizontalArrangement=Arrangement.spacedBy(if(tablet) 76.dp else if(maxWidth>=560.dp) 52.dp else 26.dp),verticalAlignment=Alignment.CenterVertically) {
            val jump=if(tablet) 60.dp else 42.dp;val target=if(tablet) 84.dp else 60.dp
            if(seekable) MobileTransportRP279("rewind",tr("Retroceder 10 segundos","Back 10 seconds"),jump,target,"10") {action {onSeek((position-10_000).coerceAtLeast(0))}}
            MobileTransportRP279(if(paused) "play" else "pause",tr("Reproducir / pausar","Play / pause"),if(tablet) 72.dp else 50.dp,if(tablet) 104.dp else 78.dp,filled=true) {action(onPlay)}
            if(seekable) MobileTransportRP279("forward",tr("Adelantar 10 segundos","Forward 10 seconds"),jump,target,"10") {action {onSeek((position+10_000).coerceAtMost(duration))}}
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start=if(tablet) edge else 16.dp,end=if(tablet) edge else 16.dp,bottom=if(tablet) 22.dp else 8.dp),verticalArrangement=Arrangement.spacedBy(if(tablet) 6.dp else 0.dp)) {
            if(seekable) MobileSeekRP279(position,duration,onInteraction,onSeek)
            // Four names need a wide phone; below that every action keeps its icon and full touch target.
            val named=room>=(if(nextAvailable) 730.dp else 600.dp)+(if(tablet) 90.dp else 0.dp)
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(tablet) 12.dp else if(named) 4.dp else 8.dp)) {
                if(!seekable && request.live) {
                    Row(Modifier.padding(start=11.dp,end=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(8.dp).background(Color(0xFFFF5A5F),CircleShape))
                        Text(tr("En vivo","Live"),color=Color.White,fontSize=14.sp,fontWeight=FontWeight.SemiBold,maxLines=1)
                    }
                }
                MobileDeckActionRP279("episodes",guide,named) {action(onEpisodes)}
                MobileDeckActionRP279("cc",tr("Audio y subtítulos","Audio & subtitles"),named) {action {onMenu("audio")}}
                if(!easy) MobileDeckActionRP279("link",tr("Fuentes","Sources"),named,tr("Cambiar fuente","Change source")) {action(onLinks)}
                if(nextAvailable) MobileDeckActionRP279("skip",tr("Siguiente","Next"),named,tr("Siguiente episodio","Next episode")) {action(onNext)}
                Spacer(Modifier.weight(1f))
                MobileDeckActionRP279("full",tr("Ajustar / llenar pantalla","Fit / fill screen"),false) {action(onResize)}
            }
        }
    }
}

@Composable
private fun MobileSeekRP279(position:Long,duration:Long,interact:()->Unit,seek:(Long)->Unit) {
    var width by remember {mutableIntStateOf(1)}
    var drag by remember {mutableStateOf<Long?>(null)}
    val latestSeek by rememberUpdatedState(seek)
    val latestInteract by rememberUpdatedState(interact)
    fun at(x:Float)=((x/width.coerceAtLeast(1)).coerceIn(0f,1f)*duration).toLong()
    val shown=drag ?: position
    val tint=MobileLookRP274.progress
    val clock=if(mobileTabletRP280()) 15.sp else 13.sp
    Row(Modifier.fillMaxWidth().padding(horizontal=11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        Text(MobilePlayerFormatRP279.time(shown),color=Color.White,fontSize=clock,fontWeight=if(drag!=null) FontWeight.SemiBold else FontWeight.Medium,maxLines=1)
        Canvas(Modifier.weight(1f).height(40.dp).onSizeChanged {width=it.width}
            .semantics {
                contentDescription=tr("Posición","Position")
                stateDescription=MobilePlayerFormatRP279.time(shown)+" / "+MobilePlayerFormatRP279.time(duration)
                progressBarRangeInfo=ProgressBarRangeInfo(if(duration>0) (shown.toFloat()/duration).coerceIn(0f,1f) else 0f,0f..1f)
                setProgress {value->latestInteract();latestSeek((value.coerceIn(0f,1f)*duration).toLong());true}
            }
            .pointerInput(duration) {detectTapGestures {latestInteract();latestSeek(at(it.x))}}
            .pointerInput(duration) {detectDragGestures(onDragStart={latestInteract();drag=at(it.x)},onDragCancel={drag=null},
                onDragEnd={drag?.let(latestSeek);drag=null}) {change,_->change.consume();latestInteract();drag=at(change.position.x)}}) {
            val value=if(duration>0) (shown.toFloat()/duration).coerceIn(0f,1f) else 0f
            val y=size.height/2;val stroke=(if(drag!=null) 6.dp else 4.dp).toPx()
            drawLine(Color.White.copy(alpha=.28f),Offset(0f,y),Offset(size.width,y),stroke,StrokeCap.Round)
            if(value>0f) drawLine(tint,Offset(0f,y),Offset(size.width*value,y),stroke,StrokeCap.Round)
            drawCircle(Color.White,(if(drag!=null) 9.dp else 6.5.dp).toPx(),Offset(size.width*value,y))
        }
        Text(MobilePlayerFormatRP279.time(duration),color=MobileLookRP274.soft,fontSize=clock,fontWeight=FontWeight.Medium,maxLines=1)
    }
}

@Composable
internal fun MobileTracksRP133(menu:String,player:Player,tracks:Tracks,speed:Float,onSpeed:(Float)->Unit,
    external:List<SubtitleChoice>,loading:Boolean,onExternal:(SubtitleChoice)->Unit,spanishOnly:Boolean,
    series:Boolean,party:Boolean,onEpisodes:()->Unit,onParty:()->Unit,onTiming:()->Unit,
    onAutoSyncRP206:()->Unit,autoSyncBusyRP206:Boolean,autoSyncStatusRP206:String,mandanguitaAudio:Boolean,close:()->Unit) {
    var tab by remember {mutableStateOf(if(menu=="subtitles") "subtitles" else if(menu=="audio") "audio" else "content")}
    val ui=tr("es","en")
    val tablet=mobileTabletRP280()
    MobilePanelRP279(tr("Audio y subtítulos","Audio & subtitles"),close) {
        MobileTabsRP277(listOf("audio" to tr("Audio","Audio"),"subtitles" to tr("Subtítulos","Subtitles"),"content" to tr("Velocidad y más","Speed & more")),tab,20.dp) {tab=it}
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(bottom=14.dp)) {
            if(tab=="content") {
                item {MobileGroupRP279(tr("Velocidad","Playback speed"))}
                item {MobileSpeedsRP279(speed,onSpeed)}
                item {MobileDividerRP278()}
                if(series) item {MobileSheetRowRP274(tr("Episodios","Episodes"),"episodes") {close();onEpisodes()}}
                item {MobileSheetRowRP274("Watch Party","friends") {close();onParty()}}
                item {MobileSheetRowRP274(tr("Ajustar subtítulos","Subtitle timing"),"clock") {close();onTiming()}}
            } else {
                val type=if(tab=="audio") C.TRACK_TYPE_AUDIO else C.TRACK_TYPE_TEXT
                val groups=tracks.groups.filter {it.type==type}
                if(type==C.TRACK_TYPE_TEXT) item {MobileChoiceRP279(tr("Desactivados","Off"),selected=groups.none {it.isSelected}) {player.trackSelectionParameters=player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(type,true).build();close()}}
                var listed=0
                groups.forEach {group->
                    for(index in 0 until group.length) {
                        val format=group.getTrackFormat(index)
                        if(type==C.TRACK_TYPE_AUDIO && spanishOnly && (if(mandanguitaAudio) com.miflix.native2.data.MandanguitaLanguage.trackRank(format.language,format.label) else SpanishAudioRP83.rank(format.language,format.label))<0) continue
                        val number=listed++
                        item {
                            val supported=group.isTrackSupported(index,true)
                            val (title,detail)=MobilePlayerFormatRP279.track(format.label,format.language,format.channelCount,number,ui)
                            MobileChoiceRP279(title,if(supported) detail else if(tablet) tr("No compatible con esta tableta","Not supported on this tablet") else tr("No compatible con este celular","Not supported on this phone"),group.isTrackSelected(index),supported) {
                                val current=player.currentTracks.groups.firstOrNull {it.mediaTrackGroup==group.mediaTrackGroup}
                                if(current!=null && index<current.length) player.trackSelectionParameters=player.trackSelectionParameters.buildUpon()
                                    .clearOverridesOfType(type).setTrackTypeDisabled(type,false).setOverrideForType(TrackSelectionOverride(current.mediaTrackGroup,index)).build()
                            }
                        }
                    }
                }
                if(type==C.TRACK_TYPE_AUDIO && listed==0) item {MobileNoteRP276(tr("No hay pistas disponibles en este enlace todavía.","No tracks available in this link yet."),Modifier.padding(horizontal=20.dp))}
                if(type==C.TRACK_TYPE_TEXT) {
                    if(loading) item {MobileNoteRP276(tr("Buscando subtítulos…","Loading subtitles…"),Modifier.padding(horizontal=20.dp))}
                    items(external,key={it.url}) {sub->MobileChoiceRP279(sub.label,tr("Subtítulo externo","External subtitle")) {onExternal(sub);close()}}
                    item {MobileDividerRP278()}
                    item {MobileChoiceRP279(tr("Autosync · Detectar retraso","Autosync · Detect delay"),if(autoSyncBusyRP206) tr("Analizando…","Analyzing…") else autoSyncStatusRP206,enabled=!autoSyncBusyRP206,icon="refresh") {onAutoSyncRP206()}}
                    item {MobileChoiceRP279(tr("Sincronización manual","Manual subtitle timing"),icon="clock") {close();onTiming()}}
                }
            }
        }
    }
}

@Composable
private fun MobileSpeedsRP279(speed:Float,choose:(Float)->Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=4.dp),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        listOf(.75f,1f,1.25f,1.5f,2f).forEach {value->
            val on=speed==value
            Box(Modifier.weight(1f).heightIn(min=46.dp).clip(CircleShape).background(if(on) Color.White else MobileLookRP274.glass).clickable(role=Role.Button) {choose(value)}.semantics {selected=on},contentAlignment=Alignment.Center) {
                Text(MobilePlayerFormatRP279.speed(value),color=if(on) MobileLookRP274.dark else Color.White,fontSize=14.sp*(1f/LocalDensity.current.fontScale.coerceAtLeast(1f)),fontWeight=FontWeight.SemiBold,maxLines=1)
            }
        }
    }
}

/** One playable link: tapping it plays, the arrow saves it. */
@Composable
internal fun MobileSourceRP279(stream:StreamChoice,playing:Boolean,download:(()->Unit)?,play:()->Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClickLabel=tr("Reproducir","Play"),role=Role.Button,onClick=play).padding(start=20.dp,end=9.dp,top=11.dp,bottom=11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            if(playing) Text(tr("Reproduciendo ahora","Playing now"),color=MobileLookRP274.progress,fontSize=13.sp,lineHeight=17.sp,fontWeight=FontWeight.Medium)
            Text(stream.name.ifBlank {tr("Fuente","Source")},color=Color.White,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em)
            if(stream.title.isNotBlank()) Text(stream.title,color=MobileLookRP274.soft,fontSize=13.sp,lineHeight=18.sp,maxLines=4,overflow=TextOverflow.Ellipsis)
        }
        if(playing) Box(Modifier.size(44.dp),contentAlignment=Alignment.Center) {MobileGlyphRP274("check")}
        if(download!=null) MobileGlyphButtonRP274("download",tr("Descargar archivo","Download file"),click=download)
    }
}

/** Native cached releases: explicit tap-to-play and expandable original release metadata. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MobileNativeSourceCard(stream:StreamChoice,playing:Boolean,download:(()->Unit)?,play:()->Unit) {
    val info=remember(stream) {NativeCards.info(stream)}
    var expanded by remember(stream.url) {mutableStateOf(false)}
    val shape=RoundedCornerShape(14.dp)
    Column(Modifier.padding(horizontal=20.dp,vertical=5.dp).fillMaxWidth().clip(shape)
        .background(Color.White.copy(alpha=.055f)).border(1.dp,if(playing) MobileLookRP274.progress else MobileLookRP274.line,shape)) {
        Row(Modifier.fillMaxWidth().clickable(onClickLabel=tr("Reproducir","Play"),role=Role.Button,onClick=play)
            .padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                FlowRow(horizontalArrangement=Arrangement.spacedBy(7.dp),verticalArrangement=Arrangement.spacedBy(5.dp),
                    itemVerticalAlignment=Alignment.CenterVertically) {
                    if(info.qualityLabel.isNotBlank()) Box(Modifier.clip(RoundedCornerShape(5.dp)).background(Color.White)
                        .padding(horizontal=8.dp,vertical=3.dp)) {
                        Text(info.qualityLabel,color=Color.Black,fontSize=14.sp,fontWeight=FontWeight.Bold)
                    }
                    if(info.sizeLabel.isNotBlank()) Text(info.sizeLabel,color=Color.White,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
                    if(info.source.isNotBlank()) Text(info.source,color=MobileLookRP274.soft,fontSize=12.sp)
                }
                Text(info.title,color=MobileLookRP274.ink,fontSize=13.sp,lineHeight=18.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
                val tags=info.video+info.audio+info.languages
                if(tags.isNotEmpty()) FlowRow(horizontalArrangement=Arrangement.spacedBy(5.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    tags.forEach { tag->
                        Text(tag,color=MobileLookRP274.ink,fontSize=11.sp,lineHeight=15.sp,modifier=Modifier
                            .clip(RoundedCornerShape(5.dp)).background(Color.White.copy(alpha=.08f))
                            .padding(horizontal=6.dp,vertical=3.dp))
                    }
                }
                if(playing) Text(tr("Reproduciendo ahora","Playing now"),color=MobileLookRP274.progress,fontSize=12.sp)
            }
            if(playing) MobileGlyphRP274("check",tint=MobileLookRP274.progress,size=20.dp)
            else MobileGlyphRP274("play",size=20.dp)
        }
        Row(Modifier.fillMaxWidth().padding(start=12.dp,end=4.dp),verticalAlignment=Alignment.CenterVertically) {
            Box(Modifier.weight(1f).heightIn(min=44.dp).clickable(role=Role.Button) {expanded=!expanded},
                contentAlignment=Alignment.CenterStart) {
                Text(if(expanded) tr("Ocultar nombre original","Hide original release") else tr("Ver nombre original","View original release"),
                    color=MobileLookRP274.soft,fontSize=12.sp)
            }
            if(download!=null) MobileGlyphButtonRP274("download",tr("Descargar archivo","Download file"),click=download)
        }
        if(expanded) {
            Text(info.release,color=MobileLookRP274.soft,fontSize=12.sp,lineHeight=17.sp,modifier=Modifier.padding(start=12.dp,end=12.dp,bottom=12.dp))
        }
    }
}

@Composable
internal fun MobileSourcesRP133(state:AppState,selection:SourceSelection) {
    val context=LocalContext.current
    val owner=state.localExtrasScope()
    val vod=selection.item.type!="tv"
    var addon by remember(selection.item.cloudId,selection.season,selection.episode) {mutableStateOf("")}
    var sort by remember(selection.item.cloudId,selection.season,selection.episode) {mutableStateOf(NativeCards.Sort.QUALITY)}
    val addons=remember(selection) {
        // With BruniO + TorBox on, the other add-ons are paused, so their tabs would always be empty.
        val native=com.miflix.native2.data.TvSourceLookup.NATIVE in selection.providerReports
        val names=((if(native) listOf(NativeCards.ADDON) else emptyList())+(if(vod && !state.nativePriorityRP295) state.orderedSourceAddonsRP2().map {it.name} else emptyList())+selection.streams.map {mobileAddonRP140(it)}).distinct()
        if(vod) NativeCards.addons(names) else names
    }
    val visible=remember(selection,addon,sort) {
        val filtered=selection.streams.filter {addon.isBlank() || mobileAddonRP140(it)==addon}
        if(vod) NativeCards.visible(filtered,sort) else filtered
    }
    val playing=state.playerRequest?.takeIf {it.item.cloudId==selection.item.cloudId && it.season==selection.season && it.episode==selection.episode}?.stream
    MobilePanelRP279(tr("Cambiar fuente","Change source"),{state.closeSourcePicker()}) {
        val code=if(selection.season>0 && selection.episode>0) " · "+tr("T","S")+selection.season+" E"+selection.episode else ""
        Text(selection.item.title+code,color=MobileLookRP274.soft,fontSize=14.sp,lineHeight=19.sp,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(horizontal=20.dp))
        if(addons.size>1) MobileTabsRP277(listOf("" to tr("Todos","All"))+addons.map {it to com.miflix.native2.data.sourceLabelRP298(it)},addon,20.dp,small=true) {addon=it}
        if(vod && visible.any(NativeCards::native)) {
            MobileTabsRP277(listOf(
                NativeCards.Sort.QUALITY.name to tr("Calidad","Quality"),
                NativeCards.Sort.SIZE_DESC.name to tr("Mayor tamaño","Largest"),
                NativeCards.Sort.SIZE_ASC.name to tr("Menor tamaño","Smallest")
            ),sort.name,20.dp,small=true) {sort=NativeCards.Sort.valueOf(it)}
            Text(tr("TorBox · Datos según el nombre del archivo","TorBox · Tags based on release name"),
                color=MobileLookRP274.soft,fontSize=11.sp,modifier=Modifier.padding(horizontal=20.dp))
        }
        nativeStatusRP297(selection)?.let {reason->
            MobileNoteRP276(reason,Modifier.padding(horizontal=20.dp))
            if(nativeHiddenByLanguageRP297(selection)) MobilePillRP274(tr("Mostrar todos los idiomas","Show all languages"),Modifier.padding(horizontal=20.dp).fillMaxWidth(),"globe",primary=false) {
                state.launch {state.showAllNativeLanguagesRP297(selection)}
            }
        }
        if(selection.loading) MobileNoteRP276(tr("Buscando más fuentes… puedes reproducir las disponibles.","Finding more sources… you can play available results."),Modifier.padding(horizontal=20.dp))
        else if(selection.incomplete && selection.item.type in listOf("movie","series")) MobilePillRP274(tr("Actualizar enlaces","Refresh links"),Modifier.padding(horizontal=20.dp).fillMaxWidth(),"refresh",primary=false) {state.launch {state.refreshPlaybackLinks(selection)}}
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(top=4.dp,bottom=14.dp)) {
            if(visible.isEmpty() && !selection.loading && !((addon.isEmpty() || addon==NativeCards.ADDON) && nativeStatusRP297(selection)!=null)) item {MobileNoteRP276(tr("Este add-on no devolvió enlaces para este contenido.","This add-on returned no sources for this title."),Modifier.padding(horizontal=20.dp))}
            itemsIndexed(visible,key={index,it->index.toString()+it.url}) {index,stream->
                val current=playing!=null && (stream.url==playing.url || stream.url==playing.sourceUrl)
                val download:(()->Unit)?=null
                val play:()->Unit={state.launch {if(owner==state.localExtrasScope()) state.playSelectedSource(selection,stream)}}
                if(vod && NativeCards.native(stream)) MobileNativeSourceCard(stream,current,download,play)
                else {
                    if(index>0) MobileLineRP277(Modifier.padding(horizontal=20.dp))
                    MobileSourceRP279(stream,current,download,play)
                }
            }
        }
    }
}

@Composable
internal fun MobileEpisodesRP133(state:AppState,request:PlayerRequest,close:()->Unit) {
    val list=rememberLazyListState()
    // Opens at the episode being watched instead of the first one.
    LaunchedEffect(state.currentSeason,state.episodes.size) {
        val index=state.episodes.indexOfFirst {it.season==request.season && it.episode==request.episode}
        list.scrollToItem(index.coerceAtLeast(0))
    }
    val tablet=mobileTabletRP280()
    MobilePanelRP279(tr("Episodios","Episodes"),close) {
        if(com.miflix.native2.data.AbsoluteEpisodeRP102.enabled(request.item.id)) MobileNoteRP276(tr("Serie completa","Complete series"),Modifier.padding(horizontal=20.dp))
        else MobileTabsRP277((1..(state.details?.seasonCount ?: 1).coerceAtLeast(1)).map {it.toString() to tr("Temporada ","Season ")+it},state.currentSeason.toString(),20.dp) {season->state.launch {state.loadSeason(season.toInt())}}
        LazyColumn(Modifier.weight(1f),state=list,contentPadding=PaddingValues(top=2.dp,bottom=14.dp)) {
            if(state.episodes.isEmpty()) item {MobileNoteRP276(tr("Cargando episodios…","Loading episodes…"),Modifier.padding(horizontal=20.dp))}
            items(state.episodes,key={"${it.season}:${it.episode}"}) {ep->
                val current=ep.season==request.season && ep.episode==request.episode
                val watched=state.episodeWatched(request.item,ep)
                val percent=MobileDetailFormatRP275.episodeProgress(state.progress,request.item.cloudId,ep).takeIf {!watched && MobileDetailFormatRP275.unfinished(it)}?.percent
                Row(Modifier.fillMaxWidth().background(if(current) Color.White.copy(alpha=.07f) else Color.Transparent).clickable(onClickLabel=tr("Reproducir","Play"),role=Role.Button) {close();state.launch {state.switchPlayerEpisode(ep)}}
                    .semantics {selected=current}.padding(horizontal=20.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.width(if(tablet) 148.dp else 112.dp).aspectRatio(16f/9f).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha=.06f))) {
                        AsyncImage(ep.still,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                        if(percent!=null) Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha=.3f))) {
                            Box(Modifier.fillMaxHeight().fillMaxWidth((percent/100).toFloat().coerceIn(0f,1f)).background(MobileLookRP274.progress))
                        }
                    }
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        Text("${MobileDetailFormatRP275.number(ep)}. ${ep.title}",color=Color.White,fontSize=if(tablet) 16.sp else 15.sp,lineHeight=if(tablet) 21.sp else 20.sp,fontWeight=if(current) FontWeight.SemiBold else FontWeight.Medium,maxLines=3,overflow=TextOverflow.Ellipsis)
                        val note=if(current) tr("Reproduciendo ahora","Playing now") else if(watched) tr("Visto","Watched") else if(ep.runtimeMinutesRP150>0) "${ep.runtimeMinutesRP150} min" else ""
                        if(note.isNotBlank()) Text(note,color=if(current) MobileLookRP274.progress else MobileLookRP274.soft,fontSize=13.sp,lineHeight=17.sp)
                    }
                    if(watched && !current) MobileGlyphRP274("check",tint=MobileLookRP274.soft,size=18.dp)
                }
            }
        }
    }
}
