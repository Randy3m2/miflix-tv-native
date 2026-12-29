package com.miflix.native2.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.util.lerp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.PlaybackProgress
import kotlin.math.roundToInt

/** TV look: the phone design at couch distance. The solid white item is always where the remote is. */
internal object TvLookRP286 {
    /** Five percent of a 960 dp screen, so nothing sits on an edge that a TV may crop. */
    val margin=48.dp
    val bar=74.dp
    /** First line of content under the floating bar on Inicio. */
    val top=78.dp
    val dark=Color(0xFF0A0A0C)
    val ink=Color.White.copy(alpha=.92f)
    val glass=Color.White.copy(alpha=.15f)

    /** Height left for the banner once the Continue watching row is fully visible below it. */
    fun hero(screen:Float,row:Float)=(screen-top.value-row).coerceIn(206f,430f)
    fun columns(width:Float)=if(width>=700f) 4 else 3
    fun cell(width:Float)=(width-GAP*(columns(width)-1))/columns(width)
    fun card(width:Float)=(width*.26f).coerceIn(150f,250f)
    const val GAP=12f
    fun resumeCaption(progress:PlaybackProgress?,series:Boolean):String {
        val episode=progress?.takeIf {series && it.season>0 && it.episode>0}?.let {tr("T","S")+it.season+" E"+it.episode}
        val left=MobileHomeFormatRP274.minutesLeft(progress)?.let {tr("Quedan $it min","$it min left")}
        return listOfNotNull(episode,left).joinToString(" · ")
    }
}

/** True inside the redesigned Inicio. Shared rows keep their previous look everywhere else. */
internal val LocalTvCinemaRP286=staticCompositionLocalOf {false}
@Composable internal fun tvMarginRP286(other:Dp)=if(LocalTvCinemaRP286.current) TvLookRP286.margin else other
@Composable internal fun tvFocusInkRP286():Color=if(LocalTvCinemaRP286.current || TvSkinRP287.on) TvInkRP287 else Accent

@Composable
internal fun TvTypeRP286(content:@Composable ()->Unit) {
    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily=rememberMobileFontRP274()),content=content)
}

/** The remote's own click handling, without the grey overlay of the default indication. */
@Composable
internal fun Modifier.remoteRP286(label:String?,onClick:()->Unit):Modifier=tvClick(onClick).remoteTouchRP287(label,onClick)

@Composable
internal fun Modifier.remoteTouchRP287(label:String?,onClick:()->Unit):Modifier {
    val touch=remember {MutableInteractionSource()}
    return clickable(touch,null,role=Role.Button,onClick=onClick)
        .then(if(label!=null) Modifier.semantics {contentDescription=label} else Modifier)
}

/** How open each tab is, from 0 (icon only) to 1 (icon and label). A jump never opens the tabs in between. */
internal class TvTabBlendRP286(private val count:Int,first:Int) {
    private var from by mutableStateOf(unit(first))
    private var to by mutableStateOf(unit(first))
    private val step=Animatable(1f)
    private fun unit(tab:Int)=FloatArray(count) {if(it==tab) 1f else 0f}
    fun open(tab:Int)=from[tab]+(to[tab]-from[tab])*step.value
    suspend fun moveTo(tab:Int) {
        val next=unit(tab)
        if(next.contentEquals(to)) return
        val now=FloatArray(count) {open(it)}
        step.snapTo(0f)
        from=now;to=next
        step.animateTo(1f,tween(210,easing=FastOutSlowInEasing))
    }
}

internal class TvTabRP286(val screen:Screen,val label:String,val icon:String)

/** One floating pill. White under the remote, quiet grey on the current page while the remote is elsewhere. */
@Composable
internal fun TvTabsRP286(tabs:List<TvTabRP286>,current:Int,focused:Int,tabModifier:(Int)->Modifier,onFocus:(Int,Boolean)->Unit,onClick:(Int)->Unit) {
    val count=tabs.size
    val target=if(focused>=0) focused else current
    val blend=remember(count) {TvTabBlendRP286(count,target)}
    LaunchedEffect(blend,target) {blend.moveTo(target)}
    val lit=animateFloatAsState(if(focused>=0) 1f else 0f,tween(160),label="tvBarLit")
    val left=remember(count) {FloatArray(count)}
    val wide=remember(count) {FloatArray(count)}
    Layout(content={
        tabs.forEachIndexed {i,tab->
            val ink={lerp(Color.White,TvLookRP286.dark,lit.value*blend.open(i))}
            Layout(content={
                MobileGlyphRP274(tab.icon,filled=i==current && tab.icon=="home",size=19.dp,ink=ink)
                BasicText(tab.label,style=LocalTextStyle.current.copy(fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em),
                    maxLines=1,softWrap=false,color={ink()})
            },modifier=tabModifier(i).onFocusChanged {onFocus(i,it.isFocused)}.remoteRP286(null) {onClick(i)}.semantics {selected=i==current;role=Role.Tab}
                .drawBehind {
                    // The page you are on, while the white marker is on another tab.
                    if(i==current) drawCircle(Color.White.copy(alpha=.9f*(1f-blend.open(i))),1.9.dp.toPx(),Offset(size.width/2,size.height-2.4.dp.toPx()))
                }.clipToBounds()) {parts,limits->
                val glyph=parts[0].measure(Constraints())
                val text=parts[1].measure(Constraints())
                val open=blend.open(i)
                val inset=14.dp.roundToPx();val gap=8.dp.roundToPx();val height=34.dp.roundToPx()
                layout((inset*2+glyph.width+open*(gap+text.width+2.dp.toPx())).roundToInt(),height) {
                    glyph.place(inset,(height-glyph.height)/2)
                    text.placeWithLayer(inset+glyph.width+gap,(height-text.height)/2) {alpha=((open-.25f)/.75f).coerceIn(0f,1f)}
                }
            }
        }
    },modifier=Modifier.clip(CircleShape).background(Color(0xC7131316)).border(1.dp,Color.White.copy(alpha=.1f),CircleShape).padding(4.dp).drawBehind {
        var sum=0f;var x=0f;var w=0f
        for(i in 0 until count) {val open=blend.open(i);sum+=open;x+=open*left[i];w+=open*wide[i]}
        if(sum>.01f) drawRoundRect(Color.White.copy(alpha=lerp(.18f,1f,lit.value)*sum.coerceAtMost(1f)),Offset(x/sum,0f),Size(w/sum,size.height),CornerRadius(size.height/2))
    }) {parts,_->
        val gap=2.dp.roundToPx()
        val placed=parts.map {it.measure(Constraints())}
        layout(placed.sumOf {it.width}+gap*(count-1),placed.maxOf {it.height}) {
            var x=0
            placed.forEachIndexed {i,tab->
                left[i]=x.toFloat();wide[i]=tab.width.toFloat()
                tab.place(x,0);x+=tab.width+gap
            }
        }
    }
}

@Composable
internal fun TvBarIconRP286(icon:String,label:String,selected:Boolean,modifier:Modifier=Modifier,count:Int=0,onFocus:(Boolean)->Unit,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val fill by animateColorAsState(if(focused) Color.White else if(selected) TvLookRP286.glass else Color.White.copy(alpha=0f),tween(140),label="tvIconFill")
    val ink by animateColorAsState(if(focused) TvLookRP286.dark else Color.White,tween(140),label="tvIconInk")
    Box(modifier.size(40.dp).onFocusChanged {focused=it.isFocused;onFocus(it.isFocused)}.remoteRP286(label,onClick)
        .background(fill,CircleShape),contentAlignment=Alignment.Center) {
        MobileGlyphRP274(icon,tint=ink,size=21.dp)
        if(count>0) Text(if(count>9) "9+" else count.toString(),color=TvLookRP286.dark,fontSize=10.sp,lineHeight=12.sp,fontWeight=FontWeight.SemiBold,
            modifier=Modifier.align(Alignment.TopEnd).offset(x=1.dp,y=(-1).dp).background(MobileLookRP274.progress,CircleShape).padding(horizontal=4.5.dp,vertical=1.dp))
    }
}

/** Main actions of the banner. */
@Composable
internal fun TvPillRP286(label:String,icon:String,modifier:Modifier=Modifier,iconOnly:Boolean=false,onFocus:(Boolean)->Unit={},onHold:(()->Unit)?=null,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val fill by animateColorAsState(if(focused) Color.White else TvLookRP286.glass,tween(140),label="tvPillFill")
    val ink by animateColorAsState(if(focused) TvLookRP286.dark else Color.White,tween(140),label="tvPillInk")
    val grow by animateFloatAsState(if(focused) 1.04f else 1f,tween(160),label="tvPillGrow")
    Row(modifier.graphicsLayer {scaleX=grow;scaleY=grow}.height(44.dp).then(if(iconOnly) Modifier.width(44.dp) else Modifier)
        .onFocusChanged {if(focused!=it.isFocused) {focused=it.isFocused;onFocus(it.isFocused)}}.remotePressRP287(if(iconOnly) label else null,onClick,onHold)
        .background(fill,CircleShape).padding(horizontal=if(iconOnly) 0.dp else 22.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp,Alignment.CenterHorizontally)) {
        MobileGlyphRP274(icon,tint=ink,filled=icon=="play",size=if(icon=="play") 14.dp else 19.dp)
        if(!iconOnly) Text(label,color=ink,fontSize=16.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

/** Color of the title under the remote, spread over the page. A Theme Studio theme keeps its own background. */
@Composable
internal fun TvAmbientRP286(artwork:String?) {
    if(ThemeRuntimeRP177.id.isNotBlank()) return
    val context=LocalContext.current
    Box(Modifier.fillMaxSize().background(Bg)) {
        Crossfade(artwork,animationSpec=tween(700),label="tvAmbient") {art->
            if(art!=null) AsyncImage(remember(art) {ImageRequest.Builder(context).data(art).size(24,16).build()},null,
                Modifier.fillMaxSize().alpha(.34f),contentScale=ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Bg.copy(alpha=.25f),.7f to Bg.copy(alpha=.86f),1f to Bg)))
    }
}

/** Rows and the banner dissolve as they pass under the floating bar, instead of being cut by it. */
internal fun Modifier.tvDissolveRP286(scroll:LazyListState,key:String,distance:Dp=74.dp)=graphicsLayer {
    val offset=scroll.layoutInfo.visibleItemsInfo.firstOrNull {it.key==key}?.offset ?: 0
    alpha=(1f+offset/distance.toPx()).coerceIn(0f,1f)
}

internal fun Modifier.outlineRP286(on:Boolean,radius:Dp)=drawBehind {
    if(on) {
        val gap=4.dp.toPx()
        drawRoundRect(TvInkRP287,Offset(-gap,-gap),Size(size.width+gap*2,size.height+gap*2),CornerRadius(radius.toPx()+gap),style=Stroke(2.5.dp.toPx()))
    }
}

/** Uses the page margins too, so cards enter and leave at the screen edge. */
internal fun Modifier.bleedRP286(margin:Dp)=layout {item,limits->
    val extra=margin.roundToPx()
    val placed=item.measure(limits.copy(minWidth=limits.maxWidth+extra*2,maxWidth=limits.maxWidth+extra*2))
    layout(limits.maxWidth,placed.height) {placed.place(-extra,0)}
}

@Composable
internal fun BoxScope.TvProgressRP286(percent:Double?,inset:Dp=10.dp) {
    if(percent==null || percent<=0.0 || percent>=100.0) return
    MobileProgressRP274(percent,Modifier.align(Alignment.BottomStart).padding(horizontal=inset,vertical=inset-1.dp))
}

@Composable
private fun TvMoreRP286(label:String,modifier:Modifier=Modifier) {
    Column(modifier.fillMaxSize().background(Color.White.copy(alpha=.08f)).padding(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp,Alignment.CenterVertically),horizontalAlignment=Alignment.CenterHorizontally) {
        MobileGlyphRP274("plus",size=26.dp)
        Text(label,color=Color.White,fontSize=15.sp,lineHeight=19.sp,fontWeight=FontWeight.SemiBold,maxLines=2)
    }
}

/** Continue watching: landscape cards, all with their time left. */
@Composable
internal fun TvResumeRailRP286(controller:Modifier,titles:List<MediaSummary>,index:Int,focused:Boolean,railWidth:Dp,hasMore:Boolean,loadLabel:String,
        order:List<String>?,progressFor:(MediaSummary)->PlaybackProgress?,video:String?,endVideo:()->Unit) {
    val columns=TvLookRP286.columns(railWidth.value)
    val cell=TvLookRP286.cell(railWidth.value).dp
    val slot=compactStartRP264(index,columns,titles.size,hasMore)
    val grid=remember(order) {LazyListState(slot)}
    LaunchedEffect(slot,grid) {
        if(grid.layoutInfo.totalItemsCount==0) grid.scrollToItem(slot) else grid.animateScrollToItem(slot)
    }
    val shape=RoundedCornerShape(12.dp)
    val freshness=LocalCardFreshness.current
    Box(Modifier.fillMaxWidth().height(cell*.5625f)) {
        LazyRow(Modifier.fillMaxSize().bleedRP286(TvLookRP286.margin),state=grid,userScrollEnabled=false,
            contentPadding=PaddingValues(horizontal=TvLookRP286.margin),horizontalArrangement=Arrangement.spacedBy(TvLookRP286.GAP.dp)) {
            items(titles.size,key={titles[it].cloudId}) {i->
                val item=titles[i]
                val active=focused && i==index
                Box(Modifier.width(cell).fillMaxHeight().then(if(i!=index) Modifier.testTag("resume-side:${item.cloudId}") else Modifier).outlineRP286(active,12.dp).clip(shape).background(Panel)) {
                    LoadingArtworkRP58(item.backdrop ?: item.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                    if(active && video!=null) HomeHeroTrailer(video,Modifier.fillMaxSize(),endVideo)
                    else {
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.05f),.35f to Color.Black.copy(alpha=.16f),1f to Color.Black.copy(alpha=.84f))))
                        Column(Modifier.align(Alignment.BottomStart).padding(start=12.dp,end=12.dp,bottom=19.dp),verticalArrangement=Arrangement.spacedBy(1.dp)) {
                            Text(item.title,color=Color.White,fontSize=15.sp,lineHeight=19.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,maxLines=1,overflow=TextOverflow.Ellipsis)
                            val caption=TvLookRP286.resumeCaption(progressFor(item),item.type=="series")
                            if(caption.isNotBlank()) Text(caption,color=TvLookRP286.ink,fontSize=13.sp,lineHeight=16.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                        }
                        freshness(item)?.let {TvBadgeRP286(it,Modifier.align(Alignment.TopEnd).padding(8.dp))}
                    }
                    TvProgressRP286(progressFor(item)?.percent,12.dp)
                }
            }
            if(hasMore) item(key="load-more") {
                Box(Modifier.width(cell).fillMaxHeight().outlineRP286(focused && index==titles.size,12.dp).clip(shape)) {TvMoreRP286(loadLabel)}
            }
        }
        // One stable target over the row, so removing a card never drops the remote.
        Box(Modifier.matchParentSize().then(controller))
    }
}

@Composable
internal fun TvBadgeRP286(label:String,modifier:Modifier) {
    Text(label,modifier.background(Color(0xD9111114),CircleShape).padding(horizontal=9.dp,vertical=3.dp),color=Color.White,fontSize=12.sp,lineHeight=16.sp,
        fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
}

@Composable
private fun TvRankRP286(rank:Int) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.7f),.38f to Color.Transparent)))
    Text(rank.toString(),color=Color.White,fontSize=36.sp,lineHeight=38.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.05).em,modifier=Modifier.padding(start=12.dp,top=6.dp))
}

/** Posters at rest. The one under the remote opens into a wide card with its description; the rest make room. */
@Composable
internal fun TvOpenRailRP286(controller:Modifier,titles:List<MediaSummary>,index:Int,focused:Boolean,railWidth:Dp,hasMore:Boolean,loadLabel:String,
        posters:LazyListState,progressFor:(MediaSummary)->Double?,rankFor:(MediaSummary)->Int?,tags:String,badge:String?,video:String?,endVideo:()->Unit) {
    val height=TvLookRP286.card(railWidth.value).dp
    val poster=height*(2f/3f)
    val wide=height*1.653f
    val gap=14.dp
    val shape=RoundedCornerShape(14.dp)
    val selected=titles.getOrNull(index)
    val open=animateFloatAsState(if(focused) 1f else 0f,tween(260,easing=FastOutSlowInEasing),label="tvCardOpen")
    val opening by remember(focused) {derivedStateOf {focused || open.value>0f}}
    val closing by remember {derivedStateOf {open.value<1f}}
    Box(Modifier.fillMaxWidth().height(height)) {
        LazyRow(state=posters,userScrollEnabled=false,horizontalArrangement=Arrangement.spacedBy(gap),
            modifier=Modifier.layout {row,_->
                // Only its position changes while the card opens.
                val placed=row.measure(Constraints.fixed((railWidth+TvLookRP286.margin-poster-gap).roundToPx(),height.roundToPx()))
                layout(0,placed.height) {placed.place((lerp(poster.toPx(),wide.toPx(),open.value)+gap.toPx()).roundToInt(),0)}
            }) {
            items(titles,key={it.cloudId},contentType={"poster"}) {item->
                Box(Modifier.width(poster).height(height).clip(shape).background(Panel)) {
                    LoadingArtworkRP58(item.poster ?: item.backdrop,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                    rankFor(item)?.let {TvRankRP286(it)}
                    TvProgressRP286(progressFor(item))
                }
            }
            if(hasMore) item(key="load-more") {Box(Modifier.width(poster).height(height).clip(shape)) {TvMoreRP286(loadLabel)}}
            // Trailing space keeps the next poster aligned even near the end.
            item(key="end-of-row") {Spacer(Modifier.width(railWidth))}
        }
        Box(Modifier.layout {card,_->
                val placed=card.measure(Constraints.fixed(lerp(poster.toPx(),wide.toPx(),open.value).roundToInt(),height.roundToPx()))
                layout(placed.width,placed.height) {placed.place(0,0)}
            }.then(controller).outlineRP286(focused,14.dp).clip(shape).background(Panel)) {
            if(selected==null) TvMoreRP286(loadLabel) else {
                if(closing) {
                    LoadingArtworkRP58(selected.poster ?: selected.backdrop,null,Modifier.width(poster).height(height),contentScale=ContentScale.Crop)
                }
                if(opening) Box(Modifier.wrapContentWidth(Alignment.Start,unbounded=true).width(wide).height(height).graphicsLayer {alpha=open.value}) {
                    Crossfade(selected,animationSpec=tween(200),label="tvCardArt") {item->
                        LoadingArtworkRP58(item.backdrop ?: item.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                    }
                    if(video!=null) HomeHeroTrailer(video,Modifier.fillMaxSize(),endVideo) else {
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.1f),.4f to Color.Black.copy(alpha=.14f),1f to Color.Black.copy(alpha=.9f))))
                        Column(Modifier.align(Alignment.BottomStart).padding(start=18.dp,end=18.dp,bottom=if((progressFor(selected) ?: 0.0)>0) 24.dp else 16.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                            Text(selected.title,color=Color.White,fontSize=24.sp,lineHeight=29.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,maxLines=2,overflow=TextOverflow.Ellipsis)
                            if(tags.isNotBlank()) Text(tags,color=Color.White,fontSize=14.sp,lineHeight=18.sp,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
                            if(selected.overview.isNotBlank()) Text(selected.overview,color=TvLookRP286.ink,fontSize=14.sp,lineHeight=19.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                        }
                        if(!badge.isNullOrBlank()) TvBadgeRP286(badge,Modifier.align(Alignment.TopEnd).padding(12.dp).widthIn(max=wide*.7f))
                    }
                }
                if(video==null) rankFor(selected)?.let {TvRankRP286(it)}
                TvProgressRP286(progressFor(selected))
            }
        }
    }
}
