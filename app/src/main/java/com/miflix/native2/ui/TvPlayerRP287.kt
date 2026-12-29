package com.miflix.native2.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import kotlinx.coroutines.delay

internal class TvPlayerItemRP287(val key:String,val icon:String,val label:String,val hold:(()->Unit)?=null,val name:String=label,val run:()->Unit)

/** What each kind of playback offers. The row holds the usual actions, "Más" everything else. */
internal object TvPlayerActionsRP287 {
    fun titleSize(title:String)=if(title.length>42) 21 else 25
    /** Live TV has no pause: the remote starts on the channels, or on the games when watching sports. */
    fun liveMenu(provider:String?)=if(provider=="sports") "games" else "channels"
}

/** Player controls for TV: title above, progress and labelled actions below. */
@Composable
internal fun TvPlayerControlsRP287(request:PlayerRequest,paused:Boolean,position:Long,duration:Long,speed:Float,seekable:Boolean,playFocus:FocusRequester,onInteraction:()->Unit,onPlay:()->Unit,onSeek:(Long)->Unit,onTitle:()->Unit,
        status:String,row:List<TvPlayerItemRP287>,more:List<TvPlayerItemRP287>,favorite:@Composable ()->Unit,badges:@Composable ()->Unit) {
    val vod=!request.live || request.sportsRecordingRP72
    val seekFocus=remember {FocusRequester()}
    var open by remember(request.playbackId) {mutableStateOf(false)}
    if(open) {
        // Keeps the controls, and this panel with them, from hiding while a choice is being made.
        val alive by rememberUpdatedState(onInteraction)
        LaunchedEffect(Unit) {while(true) {alive();delay(2_000)}}
        TvSideRP287(tr("Más","More"),{open=false},width=360.dp) {first->
            more.forEachIndexed {i,item->TvRowRP287(item.label,(if(i==0) Modifier.focusRequester(first) else Modifier).semantics {contentDescription=item.name},onHold=item.hold?.let {{open=false;it()}},
                lead={ink,_->MobileGlyphRP274(item.icon,tint=ink,size=20.dp)}) {open=false;onInteraction();item.run()}}
        }
    }
    Box(Modifier.fillMaxSize()) {
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha=.72f),Color.Transparent))).padding(start=TvLookRP286.margin,end=TvLookRP286.margin,top=30.dp,bottom=44.dp),horizontalArrangement=Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                var focused by remember {mutableStateOf(false)}
                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    val size=TvPlayerActionsRP287.titleSize(request.item.title)
                    Text(request.item.title,color=if(focused) TvSkinRP287.dark else Color.White,fontSize=size.sp,lineHeight=(size+6).sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.025).em,maxLines=1,overflow=TextOverflow.Ellipsis,
                        modifier=Modifier.weight(1f,fill=false).offset(x=(-10).dp).tvFocusAnchorRP163("player:title").onFocusChanged {focused=it.isFocused;if(it.isFocused) onInteraction()}
                            .remoteRP286(request.item.title+" · "+tr("Opciones de contenido y Sala","Content and Party options")) {onInteraction();onTitle()}
                            .background(if(focused) Color.White else Color.Transparent,RoundedCornerShape(12.dp)).padding(horizontal=10.dp,vertical=3.dp))
                    favorite()
                }
                Text(if(request.item.type=="series") tr("T","S")+"${request.season} E${request.episode}  ·  ${request.stream.name}" else request.stream.name,color=TvLookRP286.ink,fontSize=15.sp,lineHeight=20.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                badges()
            }
            Text(status,Modifier.padding(top=8.dp),color=Color.White,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium,maxLines=1)
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Brush.verticalGradient(0f to Color.Transparent,.5f to Color.Black.copy(alpha=.62f),1f to Color.Black.copy(alpha=.9f)))
            .padding(top=56.dp,bottom=34.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            if(vod) Row(Modifier.padding(horizontal=TvLookRP286.margin),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                Text(playbackTime(position),color=Color.White,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium,maxLines=1)
                Box(Modifier.weight(1f)) {PlayerSeekBar(position,duration,seekable,seekFocus,playFocus,onInteraction,onSeek)}
                Text(playbackTime(duration),color=Color.White,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium,maxLines=1)
            }
            Row(Modifier.fillMaxWidth().padding(start=if(vod) TvLookRP286.margin else TvLookRP286.margin-11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                if(vod) {
                    TvTransportRP287("rewind","rewind",tr("Retroceder 10 segundos","Back 10 seconds"),42.dp,Modifier,seekable,onInteraction) {onSeek((position-10_000L).coerceAtLeast(0L))}
                    TvTransportRP287("play",if(paused) "play" else "pause",if(paused) tr("Reproducir","Play") else tr("Pausar","Pause"),54.dp,Modifier.focusRequester(playFocus).focusProperties {up=seekFocus},true,onInteraction,onPlay)
                    TvTransportRP287("forward","forward",tr("Adelantar 10 segundos","Forward 10 seconds"),42.dp,Modifier,seekable,onInteraction) {onSeek((position+10_000L).coerceAtMost(duration))}
                }
                Row(Modifier.weight(1f).focusGroup().horizontalScroll(rememberScrollState()).padding(end=TvLookRP286.margin-11.dp),verticalAlignment=Alignment.CenterVertically) {
                    row.forEachIndexed {i,item->PlayerWordRP287(item,if(!vod && i==0) Modifier.focusRequester(playFocus) else Modifier,onInteraction)}
                    if(more.isNotEmpty()) PlayerWordRP287(TvPlayerItemRP287("more","more",tr("Más","More")) {open=true},Modifier,onInteraction)
                }
            }
        }
    }
}

@Composable
private fun PlayerWordRP287(item:TvPlayerItemRP287,modifier:Modifier,onInteraction:()->Unit) {
    TvTextTabRP287(item.label,false,modifier.tvFocusAnchorRP163("player:${item.key}"),icon=item.icon,description=item.name,strong=true,onFocus={if(it) onInteraction()},onHold=item.hold) {onInteraction();item.run()}
}

@Composable
private fun TvTransportRP287(key:String,icon:String,label:String,size:Dp,modifier:Modifier,enabled:Boolean,onInteraction:()->Unit,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val fill by animateColorAsState(if(focused) Color.White else TvLookRP286.glass,tween(130),label="tvTransportFill")
    val ink by animateColorAsState(if(focused) TvSkinRP287.dark else Color.White,tween(130),label="tvTransportInk")
    Box(modifier.alpha(if(enabled) 1f else .4f).size(size).tvFocusAnchorRP163("player:$key").onFocusChanged {focused=it.isFocused;if(it.isFocused) onInteraction()}
        .remoteRP286(label) {onInteraction();if(enabled) onClick()}.background(fill,CircleShape),contentAlignment=Alignment.Center) {
        MobileGlyphRP274(icon,tint=ink,filled=icon=="play" || icon=="pause",size=if(size>50.dp) 23.dp else 19.dp)
    }
}
