package com.miflix.native2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.tv.material3.Text
import com.miflix.native2.model.EpisodeSummary
import com.miflix.native2.model.Profile
import com.miflix.native2.player.PlaybackClockRP63
import kotlinx.coroutines.delay

/** [wide] keeps the label in view; every other action shows it only under the remote. */
internal class TvPlayerItemRP298(val key:String,val icon:String,val label:String,val name:String=label,val wide:Boolean=false,val run:()->Unit)

/** Everything about the shared room lives behind one control at the top right. */
internal class TvPartyRP298(val people:List<Profile> =emptyList(),val code:String="",val open:()->Unit={},val chat:()->Unit={},val reactions:()->Unit={},val phrases:()->Unit={}) {
    val on:Boolean get()=code.isNotBlank()
}

internal object TvPlayerActionsRP287 {
    fun titleSize(title:String)=when {title.length>42->25;title.length>26->31;else->38}
    /** Live TV has no pause: the remote starts on the channels, or on the games when watching sports. */
    fun liveMenu(provider:String?)=if(provider=="sports") "games" else "channels"
    /** Share of the screen kept free under the subtitles while the controls are up. */
    fun subtitleSpace(controls:Boolean,live:Boolean)=if(!controls) .08f else if(live) .37f else .47f
    fun left(position:Long,duration:Long)=if(duration>0) "\u2212"+playbackTime((duration-position).coerceAtLeast(0)) else ""
}

/** The picture stays clear: name, progress and actions at the bottom, the room at the top right. */
@Composable
internal fun TvPlayerControlsRP298(request:PlayerRequest,episode:EpisodeSummary?,paused:Boolean,position:Long,duration:Long,buffered:Long,speed:Float,seekable:Boolean,playFocus:FocusRequester,
        onInteraction:()->Unit,onPlay:()->Unit,onSeek:(Long)->Unit,onNext:(()->Unit)?,start:List<TvPlayerItemRP298>,end:List<TvPlayerItemRP298>,more:List<TvPlayerItemRP298>,party:TvPartyRP298?,
        quiet:Boolean=false,favorite:@Composable ()->Unit={},tags:@Composable ()->Unit={}) {
    val vod=!request.live || request.sportsRecordingRP72
    val seekFocus=remember {FocusRequester()}
    var moreOpen by remember(request.playbackId) {mutableStateOf(false)}
    var partyOpen by remember(request.playbackId) {mutableStateOf(false)}
    var scrubbing by remember(request.playbackId) {mutableStateOf(false)}
    if(moreOpen || partyOpen) {
        // Keeps the controls, and the panel with them, from hiding while a choice is being made.
        val alive by rememberUpdatedState(onInteraction)
        LaunchedEffect(Unit) {while(true) {alive();delay(2_000)}}
    }
    if(moreOpen) TvSideRP287(tr("Más","More"),{moreOpen=false},width=360.dp) {first->
        more.forEachIndexed {i,item->TvRowRP287(item.label,(if(i==0) Modifier.focusRequester(first) else Modifier).semantics {contentDescription=item.name},
            lead={ink,_->MobileGlyphRP274(item.icon,tint=ink,size=20.dp)}) {moreOpen=false;onInteraction();item.run()}}
    }
    if(partyOpen && party!=null) TvPartyMenuRP298(party,{partyOpen=false}) {partyOpen=false;onInteraction();it()}
    val now by produceState(System.currentTimeMillis()) {while(true) {delay(5_000);value=System.currentTimeMillis()}}
    val ends=if(vod && duration>0) tr("Finaliza ","Ends ")+PlaybackClockRP63.format(now+((duration-position).coerceAtLeast(0)/speed.coerceAtLeast(.1f)).toLong()) else ""
    Box(Modifier.fillMaxSize().graphicsLayer {alpha=if(quiet) 0f else 1f}) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.6f),.24f to Color.Transparent,.42f to Color.Transparent,.72f to Color.Black.copy(alpha=.6f),1f to Color.Black.copy(alpha=.93f))))
        if(vod) TvPauseRP298(paused && !scrubbing,ends,episode?.overview?.takeIf {it.isNotBlank()} ?: request.item.overview)
        Row(Modifier.align(Alignment.TopEnd).padding(top=30.dp,end=TvLookRP286.margin),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)) {
            Text(PlaybackClockRP63.format(now),color=Color.White,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium,maxLines=1)
            if(party!=null) TvPartyPillRP298(party,onInteraction) {onInteraction();if(party.on) partyOpen=true else party.open()}
        }
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start=TvLookRP286.margin,end=TvLookRP286.margin,bottom=30.dp)) {
            val named by animateFloatAsState(if(scrubbing) 0f else 1f,tween(140),label="tvPlayerName")
            Column(Modifier.graphicsLayer {alpha=named}) {
                if(request.item.type=="series") Text(tr("Temporada ","Season ")+"${episode?.displaySeason ?: request.season}, "+tr("episodio ","Episode ")+"${episode?.displayEpisode ?: request.episode}"+
                    episode?.title?.takeIf {it.isNotBlank()}?.let {"  ·  $it"}.orEmpty(),color=TvLookRP286.ink,fontSize=16.sp,lineHeight=22.sp,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
                else if(request.live) Text(if(request.sportsRecordingRP72) tr("Grabación","Recording") else if(request.liveProvider=="lidom") tr("Transmisión","Stream") else tr("En vivo","Live"),color=TvLookRP286.ink,fontSize=16.sp,lineHeight=22.sp,fontWeight=FontWeight.Medium,maxLines=1)
                Row(Modifier.padding(top=3.dp,bottom=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                    TvTitleRP287(request.item.title,Modifier.weight(1f,false),size=TvPlayerActionsRP287.titleSize(request.item.title))
                    favorite()
                }
                tags()
            }
            if(vod) TvSeekRP298(request,position,duration,buffered,seekable,seekFocus,playFocus,onInteraction,onPlay,onSeek) {scrubbing=it}
            else Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                val above=if(vod) Modifier.focusProperties {up=seekFocus} else Modifier
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    if(vod) {
                        TvTransportRP298("rewind","rewind",tr("Retroceder 10 segundos","Back 10 seconds"),44.dp,above,seekable,onInteraction) {onSeek((position-10_000L).coerceAtLeast(0L))}
                        TvTransportRP298("play",if(paused) "play" else "pause",if(paused) tr("Reproducir","Play") else tr("Pausar","Pause"),56.dp,above.focusRequester(playFocus),true,onInteraction,onPlay)
                        TvTransportRP298("forward","forward",tr("Adelantar 10 segundos","Forward 10 seconds"),44.dp,above,seekable,onInteraction) {onSeek((position+10_000L).coerceAtMost(duration))}
                        if(onNext!=null) TvTransportRP298("next","skip",tr("Siguiente episodio","Next episode"),44.dp,above,true,onInteraction,onNext)
                    }
                    start.forEachIndexed {i,item->TvActionRP298(item,if(!vod && i==0) above.focusRequester(playFocus) else above,onInteraction)}
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    end.forEach {TvActionRP298(it,above,onInteraction)}
                    if(more.isNotEmpty()) TvActionRP298(TvPlayerItemRP298("more","more",tr("Más","More")) {moreOpen=true},above,onInteraction)
                }
            }
        }
    }
}

/** What you were watching, a moment after pausing. It never takes the remote away from the controls. */
@Composable
private fun TvPauseRP298(paused:Boolean,ends:String,text:String) {
    var shown by remember {mutableStateOf(false)}
    LaunchedEffect(paused) {if(paused) delay(900);shown=paused}
    AnimatedVisibility(shown,Modifier.fillMaxSize(),enter=fadeIn(tween(260)),exit=fadeOut(tween(140))) {
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color.Black.copy(alpha=.8f),.36f to Color.Black.copy(alpha=.56f),.68f to Color.Transparent))) {
            Column(Modifier.padding(start=TvLookRP286.margin,top=88.dp).width(400.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(listOf(tr("En pausa","Paused"),ends).filter {it.isNotBlank()}.joinToString("  ·  "),color=TvSkinRP287.muted,fontSize=14.sp,lineHeight=19.sp,fontWeight=FontWeight.SemiBold)
                if(text.isNotBlank()) Text(text,color=TvLookRP286.ink,fontSize=17.sp,lineHeight=24.sp,maxLines=6,overflow=TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun TvPartyPillRP298(party:TvPartyRP298,onInteraction:()->Unit,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val fill by animateColorAsState(if(focused) Color.White else Color(0xB816161A),tween(130),label="tvPartyFill")
    val ink=if(focused) TvSkinRP287.dark else Color.White
    val label=if(party.on) "${party.people.size} "+tr("viendo","watching") else "Watch Party"
    Row(Modifier.height(42.dp).tvFocusAnchorRP163("player:party").onFocusChanged {focused=it.isFocused;if(it.isFocused) onInteraction()}
        .remoteRP286(tr("Sala compartida","Watch Party")+if(party.on) " · $label" else "",onClick).background(fill,CircleShape)
        .border(1.dp,Color.White.copy(alpha=if(focused) 0f else .13f),CircleShape).padding(start=if(party.on) 9.dp else 13.dp,end=16.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        if(party.on) Row(horizontalArrangement=Arrangement.spacedBy((-8).dp)) {
            party.people.take(4).forEach {ProfileAvatar(it,Modifier.size(28.dp).clip(CircleShape).border(2.dp,if(focused) Color.White else Color(0xFF17171A),CircleShape))}
        } else MobileGlyphRP274("friends",tint=ink,size=20.dp)
        Text(label,color=ink,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,maxLines=1)
    }
}

/** Panels of the player leave the picture as bright as it was. */
@Composable
internal fun PlayerWindowClearRP298() {
    val view=LocalView.current
    DisposableEffect(view) {(view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f);onDispose {}}
}

@Composable
private fun TvPartyMenuRP298(party:TvPartyRP298,close:()->Unit,pick:(()->Unit)->Unit) {
    val first=remember {FocusRequester()}
    Dialog(close,DialogProperties(usePlatformDefaultWidth=false)) {
        PlayerWindowClearRP298()
        LaunchedEffect(Unit) {for(attempt in 0 until 8) {withFrameNanos {};if(runCatching {first.requestFocus()}.getOrDefault(false)) break}}
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.align(Alignment.TopEnd).padding(top=82.dp,end=TvLookRP286.margin).consumeOpeningPress().width(290.dp).tvPanelRP287(18.dp).padding(9.dp)) {
                TvRowRP287(tr("Personas","People"),Modifier.focusRequester(first),lead={ink,_->MobileGlyphRP274("friends",tint=ink,size=19.dp)},end={ink,_->TvValueRP298("${party.people.size}",ink)}) {pick(party.open)}
                TvRowRP287(tr("Chat de la sala","Party chat"),lead={ink,_->MobileGlyphRP274("chat",tint=ink,size=19.dp)}) {pick(party.chat)}
                TvRowRP287(tr("Reacciones","Reactions"),lead={ink,_->MobileGlyphRP274("heart",tint=ink,size=19.dp)}) {pick(party.reactions)}
                TvRowRP287(tr("Frases","Phrases"),lead={ink,_->MobileGlyphRP274("text",tint=ink,size=19.dp)}) {pick(party.phrases)}
                TvRowRP287(tr("Código de la sala","Party code"),lead={ink,_->MobileGlyphRP274("link",tint=ink,size=19.dp)},end={ink,_->TvValueRP298(party.code,ink)}) {pick(party.open)}
            }
        }
    }
}

@Composable
internal fun TvValueRP298(text:String,ink:Color) {Text(text,color=ink.copy(alpha=.68f),fontSize=14.sp,lineHeight=18.sp,fontWeight=FontWeight.Medium,maxLines=1)}

/** An icon that opens its name while the remote is on it. */
@Composable
private fun TvActionRP298(item:TvPlayerItemRP298,modifier:Modifier,onInteraction:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val fill by animateColorAsState(if(focused) Color.White else Color.White.copy(alpha=if(item.wide) .14f else 0f),tween(130),label="tvActionFill")
    val ink by animateColorAsState(if(focused) TvSkinRP287.dark else Color.White,tween(130),label="tvActionInk")
    val open=focused || item.wide
    Row(modifier.height(44.dp).tvFocusAnchorRP163("player:${item.key}").onFocusChanged {focused=it.isFocused;if(it.isFocused) onInteraction()}
        .remoteRP286(item.name) {onInteraction();item.run()}.background(fill,CircleShape).animateContentSize(tween(150)).padding(start=if(open) 15.dp else 11.dp,end=if(open) 18.dp else 11.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
        MobileGlyphRP274(item.icon,tint=ink,size=22.dp)
        if(open) Text(item.label,color=ink,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,maxLines=1,softWrap=false)
    }
}

@Composable
private fun TvTransportRP298(key:String,icon:String,label:String,size:Dp,modifier:Modifier,enabled:Boolean,onInteraction:()->Unit,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val fill by animateColorAsState(if(focused) Color.White else Color.White.copy(alpha=.14f),tween(130),label="tvTransportFill")
    val ink by animateColorAsState(if(focused) TvSkinRP287.dark else Color.White,tween(130),label="tvTransportInk")
    Box(modifier.alpha(if(enabled) 1f else .4f).size(size).tvFocusAnchorRP163("player:$key").onFocusChanged {focused=it.isFocused;if(it.isFocused) onInteraction()}
        .remoteRP286(label) {onInteraction();if(enabled) onClick()}.background(fill,CircleShape),contentAlignment=Alignment.Center) {
        MobileGlyphRP274(icon,tint=ink,filled=icon!="rewind" && icon!="forward",size=if(size>50.dp) 23.dp else 20.dp)
    }
}

/** Left and Right choose a point; the video moves there once the remote rests, or at once with OK. Back keeps the current point. */
@Composable
private fun TvSeekRP298(request:PlayerRequest,position:Long,duration:Long,buffered:Long,enabled:Boolean,seekFocus:FocusRequester,playFocus:FocusRequester,
        onInteraction:()->Unit,onPlay:()->Unit,onSeek:(Long)->Unit,onScrub:(Boolean)->Unit) {
    var focused by remember {mutableStateOf(false)}
    var target by remember(request.playbackId) {mutableStateOf<Long?>(null)}
    var sent by remember(request.playbackId) {mutableStateOf(false)}
    val seek by rememberUpdatedState(onSeek)
    val touched by rememberUpdatedState(onInteraction)
    val scrub by rememberUpdatedState(onScrub)
    fun send() {target?.takeIf {!sent}?.let {sent=true;seek(it)}}
    LaunchedEffect(target,sent) {if(target!=null) {if(!sent) {delay(650);send()} else {delay(2_000);target=null}}}
    LaunchedEffect(position,sent) {if(sent && target?.let {kotlin.math.abs(position-it)<1_500L}==true) target=null}
    val choosing=target!=null && !sent
    LaunchedEffect(choosing) {scrub(choosing)}
    DisposableEffect(Unit) {onDispose {scrub(false)}}
    BackHandler(choosing) {target=null}
    val shown=(target ?: position).coerceIn(0L,duration.coerceAtLeast(0L))
    fun part(value:Long)=if(duration>0) (value.toFloat()/duration).coerceIn(0f,1f) else 0f
    val fraction=part(shown);val loaded=part(buffered)
    Row(Modifier.fillMaxWidth().padding(top=10.dp,bottom=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
        Text(playbackTime(shown),color=Color.White,fontSize=14.5.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium,maxLines=1)
        Box(Modifier.weight(1f).height(26.dp).focusRequester(seekFocus).focusProperties {down=playFocus}
            .onFocusChanged {focused=it.isFocused;if(it.isFocused) touched() else send()}
            .semantics {contentDescription=playbackTime(shown)+" / "+playbackTime(duration)}
            .onPreviewKeyEvent {event->
                val down=event.type==KeyEventType.KeyDown
                when(event.key) {
                    Key.DirectionLeft,Key.DirectionRight->{
                        if(down && enabled && duration>0) {
                            touched();val next=com.miflix.native2.data.EasyPlaybackRP89.seekTarget(target ?: position,duration,if(event.key==Key.DirectionLeft) -1 else 1)
                            sent=false;target=next
                        };true
                    }
                    Key.DirectionCenter,Key.Enter,Key.NumPadEnter->{
                        if(down && event.nativeKeyEvent.repeatCount==0) {touched();if(target!=null && !sent) send() else onPlay()};true
                    }
                    else->false
                }
            }.focusable().pointerInput(duration,enabled) {detectTapGestures {if(enabled && size.width>0) {touched();sent=false;target=(it.x/size.width*duration).toLong().coerceIn(0L,duration);send()}}},
            contentAlignment=Alignment.Center) {
            Canvas(Modifier.fillMaxWidth().height(if(focused) 7.dp else 5.dp)) {
                val round=CornerRadius(size.height)
                drawRoundRect(Color.White.copy(alpha=.26f),cornerRadius=round)
                if(loaded>fraction) drawRoundRect(Color.White.copy(alpha=.3f),size=Size(size.width*loaded,size.height),cornerRadius=round)
                if(fraction>0) drawRoundRect(Color.White,size=Size(size.width*fraction,size.height),cornerRadius=round)
                if(enabled) drawCircle(Color.White,(if(focused) 10.dp else 7.dp).toPx(),Offset(size.width*fraction,size.height/2))
            }
            if(choosing) {
                val context=LocalContext.current
                val low=remember {com.miflix.native2.data.MobilePerformancePolicy.snapshot(context)?.lowRam==true}
                // A second reader of the same link only while the video itself has enough ready to play.
                val frame=rememberSceneFrameRP298(request.stream,shown,!low && buffered-position>=10_000L)
                Column(Modifier.align(Alignment.TopStart).layout {item,limits->
                    val box=item.measure(Constraints())
                    layout(0,0) {box.place((limits.maxWidth*fraction-box.width/2f).toInt().coerceIn(0,(limits.maxWidth-box.width).coerceAtLeast(0)),-box.height-4.dp.roundToPx())}
                },horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    if(frame!=null) Image(frame.asImageBitmap(),null,Modifier.size(196.dp,110.dp).clip(RoundedCornerShape(11.dp)).background(Color.Black).border(2.dp,Color.White,RoundedCornerShape(11.dp)),contentScale=ContentScale.Crop)
                    Text(playbackTime(shown),color=Color.White,fontSize=17.sp,lineHeight=22.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.background(Color(0xD9161619),RoundedCornerShape(9.dp)).padding(horizontal=10.dp,vertical=3.dp))
                }
            }
        }
        Text(TvPlayerActionsRP287.left(shown,duration),color=Color.White,fontSize=14.5.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium,maxLines=1)
    }
}
