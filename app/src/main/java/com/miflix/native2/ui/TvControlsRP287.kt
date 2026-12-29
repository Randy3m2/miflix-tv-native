package com.miflix.native2.ui

import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.miflix.native2.model.MediaSummary

/** On only inside the TV interface. Phones and tablets never turn it on, so shared controls keep their own look there. */
internal object TvSkinRP287 {
    var on=false
    /** A Theme Studio theme or a focus color picked in Ajustes still wins over the standard look. */
    val standard:Boolean get()=on && ThemeRuntimeRP177.id.isBlank() && FocusTheme.argb==DEFAULT_FOCUS
    const val DEFAULT_FOCUS=0xFFB792FF.toInt()
    val dark=Color(0xFF0A0A0C)
    val panel=Color(0xF7161619)
    val muted=Color.White.copy(alpha=.66f)
    val line=Color.White.copy(alpha=.09f)
    val danger=Color(0xFFFF9DA8)
}

/** Outline of whatever the remote is on. */
internal val TvInkRP287:Color get()=if(TvSkinRP287.standard) Color.White else Accent

/** True inside side panels, where actions read as a list instead of separate pills. */
internal val LocalTvListRP287=staticCompositionLocalOf {false}

@Composable
internal fun TvThemeRP287(mobile:Boolean,content:@Composable ()->Unit) {
    TvSkinRP287.on=!mobile && !com.miflix.native2.data.LiteEdition.enabled
    MaterialTheme {if(!TvSkinRP287.on) content() else TvTypeRP286(content)}
}

@Composable
internal fun TvTitleRP287(text:String,modifier:Modifier=Modifier,size:Int=30,lines:Int=1) {
    Text(text,modifier,color=Color.White,fontSize=size.sp,lineHeight=(size*1.16f).sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,maxLines=lines,overflow=TextOverflow.Ellipsis)
}

/** Labels carry a few typed symbols; draw those as icons and leave the words alone. */
private fun symbolRP287(text:String):Pair<String?,String> {
    val t=text.trim()
    when(t) {"‹"->return "back" to "";"›"->return "forwardRP287" to "";"×","✕"->return "close" to "";"▶"->return "play" to "";"Ⅱ"->return "pause" to ""}
    for((mark,icon) in listOf("▶" to "play","✓" to "check","+" to "plus","✦" to "spark","★" to "star"))
        if(t.startsWith("$mark ")) return icon to t.removePrefix(mark).trim()
    if(t.startsWith("🎲")) return null to t.removePrefix("🎲").trim()
    return null to text
}

/** The shared text button, on TV: solid white under the remote, a brighter glass when it is the chosen option. */
@Composable
internal fun TvButtonRP287(text:String,modifier:Modifier,primary:Boolean,onFocused:((Boolean)->Unit)?,onLongClick:(()->Unit)?,horizontalPadding:Dp,destructive:Boolean,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val lit=actionFocusVisibleRP64(focused)
    val list=LocalTvListRP287.current
    val large=LocalSimpleHome.current
    val (icon,label)=remember(text) {symbolRP287(text)}
    val rest=if(destructive) TvSkinRP287.danger.copy(alpha=.12f) else Color.White.copy(alpha=if(primary) .24f else if(list) .06f else .10f)
    val fill by animateColorAsState(if(lit) Color.White else rest,tween(130),label="tvButtonFill")
    val ink by animateColorAsState(if(lit) (if(destructive) Color(0xFF9A1B2D) else TvSkinRP287.dark) else if(destructive) TvSkinRP287.danger else Color.White,tween(130),label="tvButtonInk")
    val shape=if(list) RoundedCornerShape(14.dp) else themeShapeRP181(50.dp)
    Box(modifier.onFocusChanged {focused=it.isFocused;onFocused?.invoke(it.isFocused)}
        .remotePressRP287(if(label.isBlank()) text else null,onClick,onLongClick)
        .background(fill,shape).padding(horizontal=if(label.isBlank()) 11.dp else horizontalPadding.coerceAtMost(20.dp),vertical=if(large) 15.dp else 10.dp),
        contentAlignment=if(list) Alignment.CenterStart else Alignment.Center) {
        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)) {
            if(icon!=null) MobileGlyphRP274(if(icon=="forwardRP287") "back" else icon,if(icon=="forwardRP287") Modifier.graphicsLayer {scaleX=-1f} else Modifier,tint=ink,filled=icon=="play",size=if(icon=="play") 14.dp else 18.dp)
            if(label.isNotBlank()) Text(label,color=ink,fontSize=if(large) 20.sp else 15.sp,lineHeight=if(large) 25.sp else 20.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}

/** Click and optional hold from the remote, without the grey overlay of the default indication. */
@Composable
internal fun Modifier.remotePressRP287(label:String?,onClick:()->Unit,onHold:(()->Unit)?=null,key:String?=null):Modifier =
    if(onHold==null) remoteRP286(label,onClick) else tvPlaybackClick(onClick,onHold,key).remoteTouchRP287(label,onClick)

/** Text tab: white pill under the remote, quiet grey when it is the current one, plain words otherwise. */
@Composable
internal fun TvTextTabRP287(label:String,selected:Boolean,modifier:Modifier=Modifier,icon:String?=null,description:String?=null,strong:Boolean=false,
        onFocus:(Boolean)->Unit={},onHold:(()->Unit)?=null,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val lit=actionFocusVisibleRP64(focused)
    val large=LocalSimpleHome.current
    val fill by animateColorAsState(if(lit) Color.White else Color.White.copy(alpha=if(selected) .15f else 0f),tween(130),label="tvTabFill")
    val ink by animateColorAsState(if(lit) TvSkinRP287.dark else Color.White.copy(alpha=if(selected || strong) 1f else .7f),tween(130),label="tvTabInk")
    Row(modifier.height(if(large) 46.dp else 36.dp).onFocusChanged {if(focused!=it.isFocused) {focused=it.isFocused;onFocus(it.isFocused)}}
        .remotePressRP287(description,onClick,onHold).semantics {this.selected=selected;role=Role.Tab}
        .background(fill,CircleShape).padding(horizontal=if(strong) 11.dp else 14.dp),verticalAlignment=Alignment.CenterVertically,
        horizontalArrangement=Arrangement.spacedBy(7.dp,Alignment.CenterHorizontally)) {
        if(icon!=null) MobileGlyphRP274(icon,tint=ink,filled=icon=="play",size=if(icon=="play") 12.dp else 17.dp)
        Text(label,color=ink,fontSize=if(large) 19.sp else 15.sp,lineHeight=if(large) 24.sp else 20.sp,fontWeight=if(selected || lit || strong) FontWeight.SemiBold else FontWeight.Medium,letterSpacing=(-.01).em,maxLines=1,softWrap=false,overflow=TextOverflow.Ellipsis)
    }
}

/** One line of a list. [end] draws the value, switch or arrow with the ink of the row. */
@Composable
internal fun TvRowRP287(title:String,modifier:Modifier=Modifier,detail:String="",selected:Boolean=false,enabled:Boolean=true,detailLines:Int=2,radius:Dp=14.dp,
        onFocus:(Boolean)->Unit={},onHold:(()->Unit)?=null,lead:(@Composable (Color,Boolean)->Unit)?=null,end:(@Composable (Color,Boolean)->Unit)?=null,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val lit=actionFocusVisibleRP64(focused)
    val fill by animateColorAsState(if(lit) Color.White else Color.White.copy(alpha=if(selected) .15f else 0f),tween(130),label="tvRowFill")
    val ink=if(lit) TvSkinRP287.dark else Color.White
    Row(modifier.alpha(if(enabled) 1f else .45f).fillMaxWidth().heightIn(min=46.dp).onFocusChanged {if(focused!=it.isFocused) {focused=it.isFocused;onFocus(it.isFocused)}}
        .remotePressRP287(null,onClick,onHold).background(fill,RoundedCornerShape(radius)).padding(horizontal=14.dp,vertical=9.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        lead?.invoke(ink,lit)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text(title,color=ink,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,maxLines=2,overflow=TextOverflow.Ellipsis)
            if(detail.isNotBlank()) Text(detail,color=if(lit) TvSkinRP287.dark.copy(alpha=.72f) else TvSkinRP287.muted,fontSize=13.sp,lineHeight=18.sp,maxLines=detailLines,overflow=TextOverflow.Ellipsis)
        }
        end?.invoke(ink,lit)
    }
}

@Composable
internal fun TvSwitchRP287(on:Boolean,lit:Boolean) {
    val place by animateFloatAsState(if(on) 1f else 0f,tween(160),label="tvSwitch")
    val track=if(lit) TvSkinRP287.dark.copy(alpha=if(on) 1f else .28f) else Color.White.copy(alpha=if(on) 1f else .24f)
    val knob=if(lit) Color.White else if(on) TvSkinRP287.dark else Color.White
    Box(Modifier.size(42.dp,24.dp).background(track,CircleShape).padding(3.dp)) {
        Box(Modifier.graphicsLayer {translationX=place*18.dp.toPx()}.size(18.dp).background(knob,CircleShape))
    }
}

/** Surface of dialogs and side panels. */
internal fun Modifier.tvPanelRP287(radius:Dp=24.dp)=clip(RoundedCornerShape(radius)).background(TvSkinRP287.panel).border(1.dp,TvSkinRP287.line,RoundedCornerShape(radius))

/** Lists dissolve at the bottom instead of being cut by the edge of the screen. */
internal fun Modifier.tvFadeRP287(top:Dp=0.dp,bottom:Dp=44.dp)=graphicsLayer(compositingStrategy=CompositingStrategy.Offscreen).drawWithContent {
    drawContent()
    val h=size.height.coerceAtLeast(1f)
    drawRect(Brush.verticalGradient(0f to (if(top>0.dp) Color.Transparent else Color.Black),(top.toPx()/h).coerceIn(0f,.4f) to Color.Black,(1f-bottom.toPx()/h).coerceIn(.5f,1f) to Color.Black,1f to Color.Transparent),blendMode=BlendMode.DstIn)
}

/** A row of words that scrolls sideways dissolves at the edge while there is more to see. */
internal fun Modifier.tvEdgeRP287(list:androidx.compose.foundation.lazy.LazyListState)=graphicsLayer(compositingStrategy=CompositingStrategy.Offscreen).drawWithContent {
    drawContent()
    val edge=48.dp.toPx()
    if(list.canScrollBackward) drawRect(Brush.horizontalGradient(listOf(Color.Transparent,Color.Black),0f,edge),blendMode=BlendMode.DstIn)
    if(list.canScrollForward) drawRect(Brush.horizontalGradient(listOf(Color.Black,Color.Transparent),size.width-edge,size.width),blendMode=BlendMode.DstIn)
}

/** Poster that fills its cell. The outline marks the remote; the artwork never moves. */
@Composable
internal fun TvPosterRP287(item:MediaSummary,modifier:Modifier=Modifier,progress:Double?=null,hold:Boolean=true,onHold:(()->Unit)?=null,onFocused:()->Unit={},onClick:()->Unit) {
    val preview=LocalBrowsePreview.current
    val publish=LocalPosterFocusRP200.current
    val actions=LocalTitleActions.current
    val longPress=onHold ?: actions?.takeIf {hold}?.let {open->{open(item)}}
    var focused by remember(item.cloudId) {mutableStateOf(false)}
    Box(modifier.fillMaxWidth().aspectRatio(2f/3f).outlineRP286(focused,14.dp)
        .onFocusChanged {if(focused!=it.isFocused) {focused=it.isFocused;publish?.invoke(item,focused);if(focused) {preview?.invoke(item);onFocused()}}}
        .remotePressRP287(item.title,onClick,longPress).clip(RoundedCornerShape(14.dp)).background(Panel)) {
        LoadingArtworkRP58(item.poster ?: item.backdrop,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        if(item.poster==null) Text(item.title,color=Color.White,fontSize=15.sp,lineHeight=19.sp,fontWeight=FontWeight.SemiBold,maxLines=4,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.BottomStart).padding(12.dp))
        observeCardFreshness(item)?.let {CardFreshnessTag(it,Modifier.align(Alignment.TopEnd).padding(6.dp))}
        TvProgressRP286(progress)
    }
}

/** Dark surfaces of dialogs share one colour on TV; phones keep theirs. */
internal fun tvSurfaceRP287(other:Color)=if(TvSkinRP287.on) TvSkinRP287.panel else other
internal fun tvFillRP287(other:Color)=if(TvSkinRP287.on) Color.White.copy(alpha=.06f) else other

@Composable
internal fun TvArrowRP287(ink:Color) {MobileGlyphRP274("back",Modifier.graphicsLayer {scaleX=-1f},tint=ink.copy(alpha=.7f),size=17.dp)}

/** Panel on the right with one list of choices. The page stays visible behind it. */
@Composable
internal fun TvSideRP287(title:String,close:()->Unit,subtitle:String="",width:Dp=400.dp,content:@Composable ColumnScope.(FocusRequester)->Unit) {
    val first=remember {FocusRequester()}
    Dialog(close,DialogProperties(usePlatformDefaultWidth=false)) {
        // The panel is its own window: wait until its first choice is on screen.
        LaunchedEffect(Unit) {for(attempt in 0 until 8) {withFrameNanos {};if(runCatching {first.requestFocus()}.getOrDefault(false)) break}}
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(14.dp).consumeOpeningPress().width(width).tvPanelRP287().padding(horizontal=12.dp)) {
                Column(Modifier.padding(start=14.dp,end=14.dp,top=20.dp,bottom=8.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    TvTitleRP287(title,size=22,lines=2)
                    TvNoteRP287(subtitle)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                    CompositionLocalProvider(LocalTvListRP287 provides true) {content(first)}
                }
            }
        }
    }
}

/** Message for an empty or loading area. */
@Composable
internal fun TvNoteRP287(text:String,modifier:Modifier=Modifier) {
    if(text.isNotBlank()) Text(text,modifier,color=TvSkinRP287.muted,fontSize=15.sp,lineHeight=21.sp)
}
