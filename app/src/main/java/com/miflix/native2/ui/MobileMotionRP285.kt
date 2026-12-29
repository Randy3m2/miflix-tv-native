package com.miflix.native2.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.LocalIndication
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.util.lerp
import androidx.tv.material3.Text
import kotlin.math.roundToInt

/** Where a page comes from. Distances in dp. */
internal data class MobileShiftRP285(val x:Float=0f,val y:Float=0f,val scale:Float=1f)

/**
 * Motion of the mobile app. TV never uses it. Every animation goes through Compose, so Android's
 * "remove animations" setting turns all of it off.
 *
 * The page shell is rebuilt for each screen; what has to continue across that is kept here.
 */
internal object MobileMotionRP285 {
    /** Share of the white marker each tab of the floating bar holds right now. */
    var dock:Map<Screen,Float>? =null
    var dockShown=false
    var page:Screen?=null

    val arrive=CubicBezierEasing(.05f,.7f,.1f,1f)
    private val tabs=listOf(Screen.HOME,Screen.SEARCH,Screen.LIVE_TV,Screen.MY_LIST,Screen.FRIENDS)
    /** Video surfaces must not be moved or faded. */
    private val still=setOf(Screen.PLAYER,Screen.MULTIVIEW,Screen.SPLASH)
    private fun tab(screen:Screen)=when(screen) {Screen.DOWNLOADS->Screen.MY_LIST;Screen.WATCH_PARTY->Screen.FRIENDS;else->screen}

    /** Null: the page appears without moving. */
    fun shift(from:Screen?,to:Screen):MobileShiftRP285? {
        if(from==null || to in still || tab(from)==tab(to)) return null
        if(from in still) return MobileShiftRP285()
        val a=tabs.indexOf(tab(from));val b=tabs.indexOf(tab(to))
        return when {
            a>=0 && b>=0->MobileShiftRP285(x=if(b>a) 36f else -36f)
            b>=0->MobileShiftRP285(scale=1.03f)
            else->MobileShiftRP285(y=40f,scale=.97f)
        }
    }

    /** [progress] may pass 1 for a moment: the marker overshoots a little before it rests. */
    fun weights(from:Map<Screen,Float>,screens:List<Screen>,active:Screen?,progress:Float)=
        screens.associateWith {val start=from[it] ?: 0f;start+((if(it==active) 1f else 0f)-start)*progress}
}

/** Fades and moves a new page in; the floating bar stays where it is. */
@Composable
internal fun Modifier.mobilePageRP285(destination:Screen):Modifier {
    val shift=remember(destination) {MobileMotionRP285.shift(MobileMotionRP285.page,destination)}
    val enter=remember(destination) {Animatable(if(shift==null) 1f else 0f)}
    LaunchedEffect(destination) {MobileMotionRP285.page=destination;enter.animateTo(1f,tween(340,easing=MobileMotionRP285.arrive))}
    if(shift==null) return this
    return graphicsLayer {
        val t=enter.value
        alpha=(t*1.25f).coerceAtMost(1f);translationX=shift.x.dp.toPx()*(1f-t);translationY=shift.y.dp.toPx()*(1f-t)
        scaleX=lerp(shift.scale,1f,t);scaleY=scaleX
    }
}

/** The bar rises when it returns after a video or the keyboard. */
@Composable
internal fun Modifier.mobileDockEnterRP285():Modifier {
    val rise=remember {Animatable(if(MobileMotionRP285.dockShown || MobileMotionRP285.page==null) 1f else 0f)}
    DisposableEffect(Unit) {MobileMotionRP285.dockShown=true;onDispose { }}
    LaunchedEffect(Unit) {rise.animateTo(1f,spring(.78f,320f))}
    return graphicsLayer {translationY=(1f-rise.value)*110.dp.toPx();alpha=(rise.value*2f).coerceIn(0f,1f)}
}

/** Content that replaces other content in the same place whenever [key] changes. [overflow] keeps light drawn outside its bounds. */
@Composable
internal fun Modifier.arriveRP285(key:Any?,rise:Dp=0.dp,first:Boolean=false,overflow:Boolean=false,millis:Int=280):Modifier {
    val seen=remember {arrayOf<Any?>(if(first) Unit else key)}
    val enter=remember(key) {Animatable(if(!first && seen[0]==key) 1f else 0f)}
    LaunchedEffect(key) {seen[0]=key;enter.animateTo(1f,tween(millis,easing=MobileMotionRP285.arrive))}
    return graphicsLayer {
        if(overflow) compositingStrategy=CompositingStrategy.ModulateAlpha
        alpha=enter.value;translationY=rise.toPx()*(1f-enter.value)
    }
}

/** Large artwork eases back into place, like the start of a scene. Needs a parent that clips. */
@Composable
internal fun Modifier.settleRP285(key:Any?):Modifier {
    val enter=remember(key) {Animatable(0f)}
    LaunchedEffect(key) {enter.animateTo(1f,tween(1500,easing=MobileMotionRP285.arrive))}
    return graphicsLayer {scaleX=lerp(1.08f,1f,enter.value);scaleY=scaleX}
}

/** Gives under the finger. */
@Composable
internal fun Modifier.pressRP285(source:InteractionSource,to:Float=.96f):Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale=animateFloatAsState(if(pressed) to else 1f,if(pressed) tween(90) else spring(.5f,420f),label="press")
    return graphicsLayer {scaleX=scale.value;scaleY=scale.value}
}

/** A small jump when the icon changes meaning: saved, favorite, done. */
@Composable
internal fun Modifier.popRP285(key:Any?):Modifier {
    val seen=remember {arrayOf(key)}
    val scale=remember {Animatable(1f)}
    LaunchedEffect(key) {if(seen[0]!=key) {seen[0]=key;scale.snapTo(.5f);scale.animateTo(1f,spring(.42f,480f))}}
    return graphicsLayer {scaleX=scale.value;scaleY=scale.value}
}

/** 0 to 1 once, for sheets that slide up. */
@Composable
internal fun rememberRiseRP285():Animatable<Float,AnimationVector1D> {
    val rise=remember {Animatable(0f)}
    LaunchedEffect(Unit) {rise.animateTo(1f,tween(320,easing=MobileMotionRP285.arrive))}
    return rise
}

/** Slow breathing of the "live" dot. It ends at full strength, where it stays when animations are off. */
@Composable
internal fun Modifier.pulseRP285():Modifier {
    val beat=rememberInfiniteTransition(label="live").animateFloat(.35f,1f,infiniteRepeatable(tween(950,easing=FastOutSlowInEasing),RepeatMode.Reverse,StartOffset(950,StartOffsetType.FastForward)),label="beat")
    return graphicsLayer {alpha=beat.value}
}

/** Tabs of the floating bar. One white marker travels between them while each tab opens or closes around its name. */
@Composable
internal fun MobileDockTabsRP285(screens:List<Screen>,active:Screen?,modifier:Modifier,room:Dp,tablet:Boolean,narrow:Boolean,labelSize:TextUnit,select:(Screen)->Unit) {
    val target=remember(screens,active) {MobileMotionRP285.weights(emptyMap(),screens,active,1f)}
    val from=remember(screens,active) {MobileMotionRP285.dock ?: target}
    val progress=remember(screens,active) {Animatable(if(from==target) 1f else 0f)}
    fun weight(screen:Screen):Float {val start=from[screen] ?: 0f;return start+((target[screen] ?: 0f)-start)*progress.value}
    LaunchedEffect(progress) {
        // Saved on every frame: a quick second tap starts from wherever the marker is.
        progress.animateTo(1f,spring(.8f,340f)) {MobileMotionRP285.dock=MobileMotionRP285.weights(from,screens,active,value)}
        MobileMotionRP285.dock=target
    }
    val bounds=remember {mutableStateMapOf<Screen,Rect>()}
    val light=Color(0xFFD8D8DE)
    val gap=if(tablet) 6.dp else 2.dp
    val smallest=if(narrow) 44.dp else if(tablet) 68.dp else 54.dp
    // What the open tab may take once the closed ones have theirs.
    val widest=room-(smallest+gap)*(screens.size-1)
    // The marker is cut out wherever an icon or a name crosses it, so both stay readable halfway: light on the bar, black on white.
    Row(modifier.graphicsLayer(compositingStrategy=CompositingStrategy.Offscreen).drawWithContent {
        drawContent()
        var sum=0f;var x=0f;var width=0f;var top=0f;var height=0f
        screens.forEach {screen->bounds[screen]?.let {box->val share=weight(screen);sum+=share;x+=share*box.left;width+=share*box.width;top=box.top;height=box.height}}
        if(sum>.02f) {
            val at=Offset(x/sum,top);val size=Size((width/sum).coerceAtLeast(0f),height);val round=CornerRadius(height/2);val shown=sum.coerceIn(0f,1f)
            drawRoundRect(Color.White,at,size,round,alpha=shown,blendMode=BlendMode.Xor)
            drawRoundRect(Color.Black,at,size,round,alpha=shown,blendMode=BlendMode.DstOver)
        }
    },verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(gap)) {
        screens.forEach {screen->key(screen) {
            val on=screen==active
            val (icon,title)=when(screen) {
                Screen.SEARCH->"search" to tr("Buscar","Search")
                Screen.LIVE_TV->"live" to tr("En vivo","Live")
                Screen.MY_LIST->"library" to tr("Biblioteca","Library")
                Screen.FRIENDS->"friends" to tr("Amigos","Friends")
                else->"home" to tr("Inicio","Home")
            }
            val touch=remember {MutableInteractionSource()}
            Layout({
                Box(Modifier.pressRP285(touch,.84f)) {
                    val fills=screen==Screen.HOME || screen==Screen.MY_LIST
                    MobileGlyphRP274(icon,Modifier.graphicsLayer {alpha=if(fills) 1f-weight(screen).coerceIn(0f,1f) else 1f},tint=light)
                    if(fills) MobileGlyphRP274(icon,Modifier.graphicsLayer {alpha=weight(screen).coerceIn(0f,1f)},tint=light,filled=true)
                }
                Text(title,color=light,fontSize=labelSize,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis,
                    modifier=Modifier.graphicsLayer {alpha=((weight(screen)-.35f)/.65f).coerceIn(0f,1f)}.clearAndSetSemantics {})
            },Modifier.onPlaced {bounds[screen]=it.boundsInParent()}.height(if(tablet) 50.dp else 48.dp).clip(CircleShape)
                .selectable(selected=on,interactionSource=touch,indication=LocalIndication.current,role=Role.Tab) {select(screen)}.semantics {contentDescription=title}) {parts,limits->
                val side=(if(narrow) 8.dp else if(tablet) 22.dp else 17.dp).roundToPx();val space=(if(narrow) 6.dp else 9.dp).roundToPx()
                val glyph=parts[0].measure(Constraints())
                val label=parts[1].measure(Constraints(maxWidth=(widest.roundToPx()-side*2-space-glyph.width).coerceAtLeast(0)))
                val closed=smallest.roundToPx();val inner=glyph.width+space+label.width
                val opened=maxOf(closed,inner+side*2)
                val share=weight(screen).coerceIn(0f,1f)
                layout(lerp(closed.toFloat(),opened.toFloat(),share).roundToInt(),limits.maxHeight) {
                    val x=lerp((closed-glyph.width)/2f,(opened-inner)/2f,share).roundToInt()
                    glyph.place(x,(limits.maxHeight-glyph.height)/2)
                    label.place(x+glyph.width+space,(limits.maxHeight-label.height)/2)
                }
            }
        }}
    }
}
