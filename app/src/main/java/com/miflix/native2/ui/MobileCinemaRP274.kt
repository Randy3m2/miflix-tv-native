@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.miflix.native2.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.miflix.native2.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Phone look: neutral black, white actions, brand blue only for progress. TV screens never use it. */
internal object MobileLookRP274 {
    /** Platform artwork is packaged by :mobile only, and the TV APK can also run on a phone: every use has a fallback. */
    const val ASSETS="brunio_mobile"
    val ground=Color(0xFF060608)
    val dark=Color(0xFF0A0A0C)
    val ink=Color.White.copy(alpha=.92f)
    val soft=Color.White.copy(alpha=.68f)
    val line=Color.White.copy(alpha=.1f)
    val glass=Color.White.copy(alpha=.14f)
    val progress:Color get()=if(ThemeRuntimeRP177.id.isBlank()) Color(0xFF5B8DFF) else Accent
    /** Space the floating bar needs above the system navigation area. */
    val dockSpace=78.dp

    private val fonts=listOf("geist_regular.ttf" to FontWeight.Normal,"geist_medium.ttf" to FontWeight.Medium,"geist_semibold.ttf" to FontWeight.SemiBold)
    fun assets(context:android.content.Context):Set<String> =
        runCatching {context.assets.list(ASSETS)?.toSet()}.getOrNull().orEmpty()
    fun font(context:android.content.Context):FontFamily {
        val packaged=assets(context)
        if(!fonts.all {it.first in packaged}) return FontFamily.Default
        return FontFamily(fonts.map {(file,weight)->Font("$ASSETS/$file",context.assets,weight)})
    }
}

@Composable
internal fun rememberMobileFontRP274():FontFamily {
    val context=LocalContext.current.applicationContext
    return remember(context) {MobileLookRP274.font(context)}
}

internal object MobileDockPolicyRP274 {
    private val all=listOf(Screen.HOME,Screen.SEARCH,Screen.LIVE_TV,Screen.MY_LIST,Screen.FRIENDS)
    /** My List and Downloads share the library tab. Kids and Easy mode keep their existing limits. */
    fun screens(kids:Boolean,easy:Boolean)=all.filter {
        !(kids && it in setOf(Screen.LIVE_TV,Screen.FRIENDS)) && !(easy && it==Screen.FRIENDS)
    }
    fun active(destination:Screen,detailsReturn:Screen):Screen?=when(destination) {
        Screen.DETAILS->if(detailsReturn==Screen.DETAILS) null else active(detailsReturn,detailsReturn)
        Screen.WATCH_PARTY->Screen.FRIENDS
        Screen.DOWNLOADS->Screen.MY_LIST
        Screen.LIDOM->Screen.LIVE_TV
        Screen.PLATFORM_DETAIL,Screen.FRANCHISE,Screen.GENRE_DETAIL,Screen.COLLECTION_DETAIL,Screen.MOVIES,Screen.SERIES->Screen.HOME
        else->destination.takeIf {it in all}
    }
}

private val mobileGlyphsRP274=mapOf(
    "home" to "M3.5 10.8L12 4L20.5 10.8V20H14.5V14.5H9.5V20H3.5Z",
    "search" to "M20.5 20.5L16 16M18 10.75A7.25 7.25 0 1 1 3.5 10.75A7.25 7.25 0 0 1 18 10.75Z",
    "live" to "M3.5 6H20.5V17.5H3.5ZM8.5 21H15.5",
    "library" to "M4 9.5H20V20H4ZM6 6.25H18M8 3H16",
    "friends" to "M15.5 20V18.5C15.5 16.3 12.9 15 9.75 15S4 16.3 4 18.5V20M13 8.5A3.25 3.25 0 1 1 6.5 8.5A3.25 3.25 0 0 1 13 8.5ZM20.5 20V18.5C20.5 16.9 19.5 15.8 17.8 15.3M16 5.5A3.25 3.25 0 0 1 16 11.5",
    "bell" to "M6 16.5V11A6 6 0 0 1 18 11V16.5L19.5 18H4.5ZM10 21H14",
    "remote" to "M9 2.5H15A1.5 1.5 0 0 1 16.5 4V20A1.5 1.5 0 0 1 15 21.5H9A1.5 1.5 0 0 1 7.5 20V4A1.5 1.5 0 0 1 9 2.5ZM12 6V10M10 8H14M10.5 14H13.5M10.5 17H13.5",
    "back" to "M15 5L8 12L15 19",
    "plus" to "M12 5V19M5 12H19",
    "check" to "M5 12.5L9.5 17L19 7.5",
    "trailer" to "M4 5.5H20V18.5H4ZM10.5 9.5L14.5 12L10.5 14.5Z",
    "tune" to "M4 7H13M17 7H20M4 17H7M11 17H20M15 9.5A2.5 2.5 0 1 0 15 4.5A2.5 2.5 0 0 0 15 9.5ZM9 19.5A2.5 2.5 0 1 0 9 14.5A2.5 2.5 0 0 0 9 19.5Z",
    "mic" to "M12 3.5A2.75 2.75 0 0 1 14.75 6.25V11.25A2.75 2.75 0 0 1 9.25 11.25V6.25A2.75 2.75 0 0 1 12 3.5ZM6 11V11.5A6 6 0 0 0 18 11.5V11M12 17.5V20.5",
    "heart" to "M12 20C12 20 3.5 15.2 3.5 9.2A4.6 4.6 0 0 1 12 6.7A4.6 4.6 0 0 1 20.5 9.2C20.5 15.2 12 20 12 20Z",
    "clock" to "M20.5 12A8.5 8.5 0 1 1 3.5 12A8.5 8.5 0 0 1 20.5 12ZM12 7V12L15.5 14",
    "refresh" to "M19.5 10A8 8 0 0 0 5.2 7.5L4 9M4 4.5V9H8.5M4.5 14A8 8 0 0 0 18.8 16.5L20 15M20 19.5V15H15.5",
    "calendar" to "M4 6H20V20H4ZM4 10.5H20M8.5 3.5V7.5M15.5 3.5V7.5",
    "trash" to "M4.5 6.5H19.5M9.5 6V4H14.5V6M6.5 6.5L7.5 20H16.5L17.5 6.5M10.5 10.5V16M13.5 10.5V16",
    "download" to "M12 4V15M7 10.5L12 15.5L17 10.5M5 20H19",
    "share" to "M12 15V3.5M8 7.5L12 3.5L16 7.5M7.5 11H5V20.5H19V11H16.5",
    "more" to "M5.5 12H5.51M12 12H12.01M18.5 12H18.51",
    "link" to "M10 14L14 10M11 7L13 5A4.2 4.2 0 0 1 19 11L17 13M13 17L11 19A4.2 4.2 0 0 1 5 13L7 11",
    "star" to "M12 3.5L14.6 9L20.5 9.7L16.1 13.8L17.3 19.7L12 16.8L6.7 19.7L7.9 13.8L3.5 9.7L9.4 9Z",
    "caret" to "M7 10L12 15L17 10",
    "close" to "M6 6L18 18M18 6L6 18",
    "play" to "M7 4.5V19.5L20 12Z",
    "person" to "M12 11.5A3.75 3.75 0 1 0 12 4A3.75 3.75 0 0 0 12 11.5ZM5 20V18.8C5 16.4 8 15 12 15S19 16.4 19 18.8V20",
    "qr" to "M4 4H10V10H4ZM14 4H20V10H14ZM4 14H10V20H4ZM14 14H16.5V16.5M20 14V16.5M14 20H16.5M20 19.5V20",
    "brush" to "M20 4L10.5 13.5M20 4C21 5 20.5 6.5 19.5 7.5L12.5 15.5L9 12L16.5 4.8C17.5 3.8 19 3.2 20 4ZM9 12.5C6.5 12.5 6 14.5 6 16C6 17.8 5 19 3.5 19.5C7 21 11.5 20 12 16",
    "globe" to "M20.5 12A8.5 8.5 0 1 1 3.500 12A8.5 8.5 0 0 1 20.5 12ZM3.500 12H20.5M12 3.500C9.500 6 8.500 9 8.500 12S9.500 18 12 20.5C14.500 18 15.500 15 15.500 12S14.500 6 12 3.500Z",
    "edit" to "M4.500 19.500L5.500 15L15.500 5A2.100 2.100 0 0 1 19 8.500L9 18.500ZM13.500 7L17 10.500",
    "text" to "M3 18.500L7.500 6.500L12 18.500M4.600 14.500H10.400M14 18.500L17.250 10.500L20.500 18.500M15.200 15.800H19.300",
    "leaf" to "M12 20.500A8.500 8.500 0 1 0 12 3.500A8.500 8.500 0 0 0 12 20.500ZM8.500 10H8.510M15.500 10H15.510M8 14C9 15.500 10.400 16.200 12 16.200S15 15.500 16 14",
    "up" to "M12 19V5M6 11L12 5L18 11",
    "down" to "M12 5V19M6 13L12 19L18 13",
    "next" to "M9 5L16 12L9 19",
    "rewind" to "M12 4.5A8 8 0 1 1 4 12.5M14.8 1.700L12 4.5L14.8 7.3",
    "forward" to "M12 4.5A8 8 0 1 0 20 12.5M9.2 1.700L12 4.5L9.2 7.3",
    "pause" to "M7 5H9.800V19H7ZM14.2 5H17V19H14.2Z",
    "skip" to "M5.5 5L15.5 12L5.5 19ZM18.5 5V19",
    "episodes" to "M3.5 5H20.5V15.5H3.5ZM6.5 19H17.5M10.5 8L14 10.250L10.5 12.5Z",
    "cc" to "M3.5 5H20.5V17H13L9 20.5V17H3.5ZM7 9.5H12M14.5 9.5H17M7 13H9.5M12 13H17",
    "audio" to "M4 14V12A8 8 0 0 1 20 12V14M4 13.5H7.5V20H5.5A1.5 1.5 0 0 1 4 18.5ZM20 13.5H16.5V20H18.5A1.5 1.5 0 0 0 20 18.5Z",
    "cast" to "M3.5 8.5V5H20.5V19H14M3.5 12A7 7 0 0 1 10.5 19M3.5 15.5A3.5 3.5 0 0 1 7 19M3.5 19H3.51",
    "full" to "M4 9V4.5H8.5M15.5 4.5H20V9M20 15V19.5H15.5M8.5 19.5H4V15",
    "speed" to "M5.5 18.5A9 9 0 1 1 18.5 18.5M12 13L15.5 8.5M12 13H12.01",
    "chat" to "M4 5H20V16.5H12L7.5 20V16.5H4Z",
    "pip" to "M3.5 5H20.5V19H3.5ZM12.5 12H17.5V16H12.5Z",
    "info" to "M20.5 12A8.5 8.5 0 1 1 3.5 12A8.5 8.5 0 0 1 20.5 12ZM12 11V16M12 8H12.01",
    "stats" to "M5 20V13M12 20V4M19 20V9",
    "split" to "M3.5 5H20.5V19H3.5ZM12 5V19M3.5 12H20.5",
    "tv" to "M4 5H20V16.5H4ZM9 20H15M12 16.5V20",
    "volume" to "M4 9.5H7.5L12 5.5V18.5L7.5 14.5H4ZM15.5 9A4.5 4.5 0 0 1 15.5 15M18 6.5A8 8 0 0 1 18 17.5",
    "restart" to "M4.5 12A7.5 7.5 0 1 0 7 6.4L4.5 8.8M4.5 4.5V8.8H8.8",
    "queue" to "M4 6.5H20M4 12H12M4 17.5H12M17.5 11.5V18.5M14 15H21",
    "minus" to "M20.5 12A8.5 8.5 0 1 1 3.5 12A8.5 8.5 0 0 1 20.5 12ZM8.5 12H15.5",
    "eye" to "M2.8 12C5 7.8 8.2 5.7 12 5.7S19 7.8 21.2 12C19 16.2 15.8 18.3 12 18.3S5 16.2 2.8 12ZM14.8 12A2.8 2.8 0 1 1 9.2 12A2.8 2.8 0 0 1 14.8 12Z",
    "offline" to "M4 4L20 20M8.2 8.3A13 13 0 0 0 3 10.500M12 6.500A13.500 13.500 0 0 1 21 10.500M6.300 14A8.500 8.500 0 0 1 10.600 11.600M15 12.300A8.500 8.500 0 0 1 17.700 14M9.500 17.300A4 4 0 0 1 14.500 17.300M12 20H12.010",
    "phone" to "M8 2.5H16A1.5 1.5 0 0 1 17.5 4V20A1.5 1.5 0 0 1 16 21.5H8A1.5 1.5 0 0 1 6.5 20V4A1.5 1.5 0 0 1 8 2.5ZM11 18.5H13",
    "tablet" to "M5.5 3H18.5A1.5 1.5 0 0 1 20 4.5V19.5A1.5 1.5 0 0 1 18.5 21H5.5A1.5 1.5 0 0 1 4 19.5V4.5A1.5 1.5 0 0 1 5.5 3ZM11 18H13",
    "pin" to "M12 21C12 21 5 14.8 5 9.8A7 7 0 0 1 19 9.8C19 14.8 12 21 12 21ZM14.5 9.8A2.5 2.5 0 1 1 9.5 9.8A2.5 2.5 0 0 1 14.5 9.8Z",
    "alert" to "M20.5 12A8.5 8.5 0 1 1 3.5 12A8.5 8.5 0 0 1 20.5 12ZM12 7.5V13M12 16.2H12.01",
    "spark" to "M10.5 4L12.500 9L17.500 11L12.500 13L10.5 18L8.500 13L3.500 11L8.500 9ZM18.500 14.500V20.500M15.500 17.500H21.500",
    "eraseRP287" to "M8.500 5.500H21V18.500H8.500L3 12ZM11.500 9L17 15M17 9L11.500 15",
    "eyeRP287" to "M2.500 12C5 7.500 8.500 5.500 12 5.500S19 7.500 21.500 12C19 16.500 15.500 18.500 12 18.500S5 16.500 2.500 12ZM15 12A3 3 0 1 1 9 12A3 3 0 0 1 15 12Z",
    "eyeOffRP287" to "M2.500 12C5 7.500 8.500 5.500 12 5.500S19 7.500 21.500 12C19 16.500 15.500 18.500 12 18.500S5 16.500 2.500 12ZM4.500 4L19.500 20",
    "logout" to "M14 4.500H5V19.500H14M10.500 12H20.500M17 8.500L20.500 12L17 15.500",
)

@Composable
internal fun MobileGlyphRP274(name:String,modifier:Modifier=Modifier,tint:Color=Color.White,filled:Boolean=false,size:Dp=22.dp,ink:(()->Color)?=null) {
    val path=remember(name) {PathParser().parsePathString(mobileGlyphsRP274.getValue(name)).toPath()}
    Canvas(modifier.size(size)) {
        scale(this.size.minDimension/24f,pivot=Offset.Zero) {
            // [ink] is read while drawing, for colors that follow an animation.
            val tone=ink?.invoke() ?: tint
            if(filled) drawPath(path,tone)
            drawPath(path,tone,style=Stroke(if(name=="more") 2.8f else 1.6f,cap=StrokeCap.Round,join=StrokeJoin.Round))
        }
    }
}

/** Bare 44 dp icon target; [glass] adds the round surface used beside the main action. */
@Composable
internal fun MobileGlyphButtonRP274(icon:String,label:String,modifier:Modifier=Modifier,glass:Boolean=false,filled:Boolean=false,click:()->Unit) {
    val touch=remember {MutableInteractionSource()}
    Box(modifier.size(if(glass) 50.dp else 44.dp).pressRP285(touch,.88f).clip(CircleShape)
        .then(if(glass) Modifier.background(MobileLookRP274.glass).border(1.dp,Color.White.copy(alpha=.08f),CircleShape) else Modifier)
        .clickable(touch,LocalIndication.current,onClickLabel=label,role=Role.Button,onClick=click).semantics {contentDescription=label},
        contentAlignment=Alignment.Center) {MobileGlyphRP274(icon,Modifier.popRP285(icon to filled),filled=filled)}
}

@Composable
internal fun MobilePillRP274(label:String,modifier:Modifier=Modifier,icon:String?=null,primary:Boolean=true,enabled:Boolean=true,onLongClick:(()->Unit)?=null,click:()->Unit) {
    val tint=if(primary) MobileLookRP274.dark else Color.White
    val touch=remember {MutableInteractionSource()}
    Row(modifier.alpha(if(enabled) 1f else .5f).heightIn(min=50.dp).pressRP285(touch).clip(CircleShape).background(if(primary) Color.White else MobileLookRP274.glass)
        .combinedClickable(touch,LocalIndication.current,enabled=enabled,role=Role.Button,onLongClick=onLongClick,onClick=click).padding(horizontal=22.dp,vertical=12.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp,Alignment.CenterHorizontally)) {
        if(icon!=null) MobileGlyphRP274(icon,Modifier.popRP285(icon),tint=tint,filled=icon=="play",size=if(icon=="play") 14.dp else 18.dp)
        Text(label,color=tint,fontSize=16.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

@Composable
internal fun MobileTextTabRP274(label:String,selected:Boolean,size:TextUnit=16.sp,click:()->Unit) {
    val tint by animateColorAsState(if(selected) Color.White else Color.White.copy(alpha=.62f),tween(220),label="tab")
    Box(Modifier.heightIn(min=44.dp).selectable(selected=selected,role=Role.Tab,onClick=click),contentAlignment=Alignment.Center) {
        Text(label,color=tint,fontSize=size,fontWeight=if(size>16.sp) FontWeight.SemiBold else FontWeight.Medium,letterSpacing=(-.01).em,maxLines=1)
    }
}

/** Fades drawn content itself, so artwork dissolves into whatever is behind it. */
internal fun Modifier.mobileFadeRP274(vararg stops:Pair<Float,Color>)=
    graphicsLayer(compositingStrategy=CompositingStrategy.Offscreen).drawWithContent {
        drawContent()
        drawRect(Brush.verticalGradient(*stops),blendMode=BlendMode.DstIn)
    }

/** Compact bottom sheet: only as tall as its options. */
@Composable
internal fun MobileSheetRP274(title:String,close:()->Unit,detail:String="",lead:(@Composable ()->Unit)?=null,content:@Composable ColumnScope.()->Unit) {
    Dialog(close,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        val rise=rememberRiseRP285()
        BoxWithConstraints(Modifier.fillMaxSize().drawBehind {drawRect(Color.Black.copy(alpha=.6f*rise.value))}.pointerInput(close) {detectTapGestures {close()}},contentAlignment=Alignment.BottomCenter) {
            Column(Modifier.widthIn(max=560.dp).fillMaxWidth().heightIn(max=maxHeight*.8f).graphicsLayer {translationY=(1f-rise.value)*size.height}.clip(RoundedCornerShape(topStart=28.dp,topEnd=28.dp)).background(Color(0xFF161619))
                .pointerInput(Unit) {detectTapGestures {}}.navigationBarsPadding().imePadding()) {
                Row(Modifier.fillMaxWidth().padding(start=20.dp,end=9.dp,top=if(lead==null) 12.dp else 18.dp,bottom=if(lead==null) 4.dp else 12.dp),verticalAlignment=if(lead==null) Alignment.CenterVertically else Alignment.Top) {
                    if(lead!=null) {lead();Spacer(Modifier.width(16.dp))}
                    Column(Modifier.weight(1f).then(if(lead==null) Modifier else Modifier.align(Alignment.CenterVertically))) {
                        Text(title,color=Color.White,fontSize=if(lead==null) 18.sp else 19.sp,lineHeight=if(lead==null) TextUnit.Unspecified else 24.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.semantics {heading()})
                        if(detail.isNotBlank()) Text(detail,color=MobileLookRP274.soft,fontSize=14.sp,lineHeight=19.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=3.dp))
                    }
                    MobileGlyphButtonRP274("close",tr("Cerrar","Close"),click=close)
                }
                Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom=16.dp),content=content)
            }
        }
    }
}

@Composable
internal fun MobileSheetRowRP274(label:String,icon:String?=null,value:String?=null,indent:Boolean=true,click:()->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=54.dp).clickable(role=Role.Button,onClick=click).padding(horizontal=20.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
        if(icon!=null) MobileGlyphRP274(icon,filled=icon=="play") else if(indent) Spacer(Modifier.size(22.dp))
        Text(label,color=Color.White,fontSize=16.sp,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
        if(value!=null) Text(value,color=MobileLookRP274.soft,fontSize=14.sp,maxLines=1)
    }
}

/** Holding the logo for 15 seconds is the only way out of Easy mode. */
@Composable
internal fun MobileLogoRP274(state:AppState) {
    val latestState by rememberUpdatedState(state)
    Box(Modifier.size(44.dp).pointerInput(state.easyModeRP79) {
        detectTapGestures(onPress={
            coroutineScope {
                val timer=launch {delay(15_000);if(latestState.easyModeRP79) latestState.launch {latestState.setEasyModeRP79(false)}}
                try {tryAwaitRelease()} finally {timer.cancel()}
            }
        })
    },contentAlignment=Alignment.Center) {
        Image(painterResource(R.drawable.brunio_icon),if(state.easyModeRP79) tr("Mantén 15 segundos para salir del modo fácil","Hold 15 seconds to exit Easy mode") else "BruniO",
            Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)))
    }
}

@Composable
internal fun MobileTopBarRP274(state:AppState,back:(()->Unit)?=null,title:String?=null,remote:()->Unit) {
    if(mobileTabletRP280()) {MobileTabletBarRP281(state,title,back,remote);return}
    Row(Modifier.fillMaxWidth().padding(start=if(back==null) 14.dp else 6.dp,end=9.dp,top=6.dp,bottom=if(state.screen==Screen.HOME) 0.dp else 8.dp),verticalAlignment=Alignment.CenterVertically) {
        if(back!=null) MobileGlyphButtonRP274("back",tr("Volver","Back"),click=back)
        // In Easy mode the logo stays beside the title: it is the way out.
        if(title==null || state.easyModeRP79) MobileLogoRP274(state)
        if(title!=null) Text(title,color=Color.White,fontSize=30.sp,lineHeight=36.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f).padding(horizontal=6.dp).semantics {heading()})
        else Spacer(Modifier.weight(1f))
        MobileTopActionsRP274(state,remote)
    }
}

@Composable
internal fun MobileTopActionsRP274(state:AppState,remote:()->Unit) {
    Row(verticalAlignment=Alignment.CenterVertically) {
        if(!state.kidsMode && !state.easyModeRP79) {
            // Beside a page title there is only room for it when the screen and the text size allow.
            if(state.screen==Screen.HOME || LocalConfiguration.current.screenWidthDp/LocalDensity.current.fontScale>=360f) MobileGlyphButtonRP274("cast",tr("Transmitir","Cast"),click=remote)
            MobileGlyphButtonRP274("bell",tr("Notificaciones","Notifications")) {state.screen=Screen.NOTIFICATIONS}
        }
        // The profile page holds the settings; Kids mode only offers switching profiles, as before.
        val label=if(state.kidsMode) tr("Cambiar perfil","Switch profile") else tr("Perfil y ajustes","Profile and settings")
        Box(Modifier.size(44.dp).clip(CircleShape).clickable(enabled=!state.easyModeRP79,role=Role.Button) {
            state.screen=if(state.kidsMode) Screen.PROFILES else Screen.SETTINGS
        }.semantics {contentDescription=label},contentAlignment=Alignment.Center) {
            Box(Modifier.size(31.dp).border(1.5.dp,Color.White.copy(alpha=.85f),CircleShape).padding(1.5.dp).clip(CircleShape)) {
                ProfileAvatar(state.activeProfile,Modifier.fillMaxSize(),cornerRadius=16.dp)
            }
        }
    }
}

@Composable
internal fun MobileDockRP274(screens:List<Screen>,active:Screen?,modifier:Modifier=Modifier,select:(Screen)->Unit) {
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal=4.dp),contentAlignment=Alignment.Center) {
        val narrow=maxWidth<352.dp
        val tablet=mobileTabletRP280() && maxWidth>=560.dp
        val shape=CircleShape
        // Five tabs share a narrow phone: very large system text would cut the active name.
        val scale=LocalDensity.current.fontScale
        val labelSize=if(narrow) 12.5.sp*(1f/scale.coerceAtLeast(1f)) else if(tablet) 15.sp else 14.sp
        Row(Modifier.shadow(18.dp,shape).clip(shape).background(Color(0xFA161619)).border(1.dp,MobileLookRP274.line,shape)
            .height(if(tablet) 64.dp else 60.dp).padding(horizontal=if(tablet) 7.dp else 6.dp).selectableGroup(),verticalAlignment=Alignment.CenterVertically) {
            MobileDockTabsRP285(screens,active,Modifier,this@BoxWithConstraints.maxWidth-(if(tablet) 14.dp else 12.dp),tablet,narrow,labelSize,select)
        }
    }
}
