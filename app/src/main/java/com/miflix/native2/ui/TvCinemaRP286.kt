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
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.miflix.native2.data.LiteEdition
import com.miflix.native2.data.MobilePerformancePolicy
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.PlaybackProgress
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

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
    /** As large as the row allows. On a page of its own, its heading and synopsis still fit on the same screen. */
    fun card(width:Float,page:Float=Float.NaN,fontScale:Float=1f):Float {
        val natural=(width*.335f).coerceIn(170f,330f)
        return if(page.isNaN()) natural else natural.coerceAtMost((page-107f*fontScale-54f).coerceAtLeast(150f))
    }
    const val GAP=12f
    /** The remote rests this long on a poster before it opens. */
    const val OPEN_DELAY=1_000L
    /** Its wide picture loads during that wait. */
    const val PREPARE=350L
    fun resumeCaption(progress:PlaybackProgress?,series:Boolean):String {
        val episode=progress?.takeIf {series && it.season>0 && it.episode>0}?.let {tr("T","S")+it.season+" E"+it.episode}
        val left=MobileHomeFormatRP274.minutesLeft(progress)?.let {tr("Quedan $it min","$it min left")}
        return listOfNotNull(episode,left).joinToString(" · ")
    }
}

/** True inside the redesigned Inicio. Shared rows keep their previous look everywhere else. */
internal val LocalTvCinemaRP286=staticCompositionLocalOf {false}
/** Height of one screen below the bar, where a poster row is shown alone. Unspecified on pages with other content. */
internal val LocalTvPageRP297=compositionLocalOf {Dp.Unspecified}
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
    // Kept as one finished picture, so scrolling the page never blends its three full-screen layers again.
    Box(Modifier.fillMaxSize().graphicsLayer {compositingStrategy=CompositingStrategy.Offscreen}.background(Bg)) {
        Crossfade(artwork,animationSpec=tween(500),label="tvAmbient") {art->
            if(art!=null) AsyncImage(remember(art) {ImageRequest.Builder(context).data(art).size(24,16).build()},null,
                Modifier.fillMaxSize().alpha(.34f),contentScale=ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Bg.copy(alpha=.25f),.7f to Bg.copy(alpha=.86f),1f to Bg)))
    }
}

/** Waits for the remote to rest, and is the only part of Inicio that redraws for a new color. */
@Composable
internal fun TvAmbientHostRP297(pending:State<String?>) {
    var shown by remember(pending) {mutableStateOf(pending.value)}
    LaunchedEffect(pending) {snapshotFlow {pending.value}.collectLatest {delay(650);shown=it}}
    TvAmbientRP286(shown)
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
    val glide=remember(grid) {TvGlideRP297()}
    LaunchedEffect(slot,grid) {
        if(LiteEdition.enabled || grid.layoutInfo.totalItemsCount==0) grid.scrollToItem(slot) else glide.to(grid,slot)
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
                    LoadingArtworkRP58(tvArtRP297(item,cell,true),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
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

/** The smallest TMDB picture that still fills the card; the full-size ones cost a TV box more to decode than to show. */
@Composable
internal fun tvArtRP297(item:MediaSummary,width:Dp,landscape:Boolean):String? {
    val pixels=with(LocalDensity.current) {width.roundToPx()}
    return remember(item.poster,item.backdrop,pixels,landscape) {
        val backdrop=if(landscape) item.backdrop!=null else item.poster==null
        MobilePerformancePolicy.cardArtwork(if(backdrop) item.backdrop else item.poster,pixels,backdrop)
    }
}

/** Moves a row of equal cards. A new press continues at the current speed instead of starting again from zero. */
internal class TvGlideRP297 {
    private var speed=0f
    suspend fun to(row:LazyListState,index:Int) {
        val card=row.layoutInfo.visibleItemsInfo.firstOrNull {it.index==row.firstVisibleItemIndex}
        val step=(card?.size ?: 0)+row.layoutInfo.mainAxisItemSpacing
        val distance=((index-row.firstVisibleItemIndex)*step-row.firstVisibleItemScrollOffset).toFloat()
        if(card==null || abs(distance)>step*8f) {speed=0f;row.scrollToItem(index);return}
        var moved=0f
        row.scroll {
            AnimationState(0f,speed).animateTo(distance,spring(dampingRatio=1f,stiffness=380f,visibilityThreshold=.5f)) {
                speed=velocity
                moved+=scrollBy(value-moved)
            }
        }
        speed=0f
        if(row.firstVisibleItemIndex!=index || row.firstVisibleItemScrollOffset!=0) row.scrollToItem(index)
    }
}

private class OpenShapeRP297(private val width:Float,private val radius:Dp):Shape {
    override fun createOutline(size:Size,layoutDirection:LayoutDirection,density:Density):Outline =
        Outline.Rounded(RoundRect(0f,0f,width,size.height,CornerRadius(with(density) {radius.toPx()})))
}

/** Posters glide under a fixed marker. The one it rests on for a second opens into a wide card, and the rest make
 * room. The synopsis stays below it, so it can be read while the trailer plays. Moving and opening only redraw: no card is measured again. */
@Composable
internal fun TvOpenRailRP286(controller:Modifier,titles:List<MediaSummary>,index:Int,focused:Boolean,railWidth:Dp,hasMore:Boolean,loadLabel:String,
        posters:LazyListState,progressFor:(MediaSummary)->Double?,rankFor:(MediaSummary)->Int?,tags:String,badge:String?,video:String?,endVideo:()->Unit) {
    val page=LocalTvPageRP297.current
    val height=TvLookRP286.card(railWidth.value,if(page==Dp.Unspecified) Float.NaN else page.value,LocalDensity.current.fontScale).dp
    val poster=height*(2f/3f)
    // The shape of a trailer, so it fills the card without losing its edges.
    val wide=height*(16f/9f)
    val gap=14.dp
    val shape=RoundedCornerShape(14.dp)
    val selected=titles.getOrNull(index)
    if(LiteEdition.enabled) {
        // Static posters, one artwork per item, and the same stable remote focus target.
        Column {
            Box(Modifier.fillMaxWidth().height(height)) {
                LazyRow(Modifier.fillMaxSize().bleedRP286(TvLookRP286.margin),state=posters,userScrollEnabled=false,
                    contentPadding=PaddingValues(horizontal=TvLookRP286.margin),horizontalArrangement=Arrangement.spacedBy(gap)) {
                    items(titles.size,key={titles[it].cloudId},contentType={"poster"}) {i ->
                        val item=titles[i]
                        Box(Modifier.width(poster).height(height).outlineRP286(focused && i==index,14.dp).clip(shape).background(Panel)) {
                            LoadingArtworkRP58(tvArtRP297(item,poster,false),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                            TvProgressRP286(progressFor(item))
                        }
                    }
                    if(hasMore) item(key="load-more") {
                        Box(Modifier.width(poster).height(height).outlineRP286(focused && index==titles.size,14.dp).clip(shape)) {TvMoreRP286(loadLabel)}
                    }
                    item(key="end-of-row") {Spacer(Modifier.width(railWidth))}
                }
                Box(Modifier.width(poster).height(height).then(controller))
            }
            Column(Modifier.width(wide).padding(top=10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(selected?.title ?: loadLabel,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
                Text(tags,color=TvLookRP286.ink,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                Text(selected?.overview.orEmpty(),color=TvLookRP286.ink,fontSize=15.sp,lineHeight=20.sp,minLines=2,maxLines=2,overflow=TextOverflow.Ellipsis)
            }
        }
        return
    }
    val selectedKey=selected?.cloudId
    var prepared by remember {mutableStateOf<MediaSummary?>(null)}
    var openAt by remember {mutableIntStateOf(index)}
    var settled by remember {mutableStateOf<String?>(null)}
    val latest by rememberUpdatedState(selected)
    val latestIndex by rememberUpdatedState(index)
    LaunchedEffect(focused,selectedKey) {
        settled=null
        if(!focused || selectedKey==null) return@LaunchedEffect
        delay(TvLookRP286.PREPARE)
        prepared=latest;openAt=latestIndex
        delay(TvLookRP286.OPEN_DELAY-TvLookRP286.PREPARE)
        settled=selectedKey
    }
    val ready=focused && selectedKey!=null && settled==selectedKey
    val open=animateFloatAsState(if(ready) 1f else 0f,tween(if(ready) 320 else 150,easing=FastOutSlowInEasing),label="tvCardOpen")
    Column {
    Box(Modifier.fillMaxWidth().height(height)) {
        LazyRow(Modifier.fillMaxSize().bleedRP286(TvLookRP286.margin),state=posters,userScrollEnabled=false,
            contentPadding=PaddingValues(horizontal=TvLookRP286.margin),horizontalArrangement=Arrangement.spacedBy(gap)) {
            items(titles.size,key={titles[it].cloudId},contentType={"poster"}) {i->
                val item=titles[i]
                Box(Modifier.width(poster).height(height).graphicsLayer {
                    translationX=if(i>openAt) (wide-poster).toPx()*open.value else 0f
                    clip=true;this.shape=shape
                }.background(Panel)) {
                    LoadingArtworkRP58(tvArtRP297(item,poster,false),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                    rankFor(item)?.let {TvRankRP286(it)}
                    TvProgressRP286(progressFor(item))
                }
            }
            if(hasMore) item(key="load-more") {
                Box(Modifier.width(poster).height(height).graphicsLayer {
                    translationX=(wide-poster).toPx()*open.value
                    clip=true;this.shape=shape
                }) {TvMoreRP286(loadLabel)}
            }
            // Trailing space lets the last poster reach the marker too.
            item(key="end-of-row") {Spacer(Modifier.width(railWidth))}
        }
        prepared?.let {item->
            // Keeps its own words while it closes and the marker is already on another title.
            val words=remember(item.cloudId) {arrayOf("")}
            if(item.cloudId==selectedKey) words[0]=badge.orEmpty()
            val playing=video.takeIf {ready && item.cloudId==selectedKey}
            Box(Modifier.wrapContentWidth(Alignment.Start,unbounded=true).width(wide).height(height).graphicsLayer {
                val spot=posters.layoutInfo.visibleItemsInfo.firstOrNull {it.index==openAt}
                alpha=if(spot==null) 0f else (open.value*1.7f).coerceAtMost(1f)
                translationX=(spot?.offset ?: 0).toFloat()
                clip=true;this.shape=OpenShapeRP297(lerp(poster.toPx(),wide.toPx(),open.value),14.dp)
            }.background(Panel)) {
                LoadingArtworkRP58(tvArtRP297(item,wide,true),null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                if(playing!=null) HomeHeroTrailer(playing,Modifier.fillMaxSize(),endVideo) else {
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(.5f to Color.Transparent,1f to Color.Black.copy(alpha=.8f))))
                    Text(item.title,color=Color.White,fontSize=28.sp,lineHeight=33.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,maxLines=2,overflow=TextOverflow.Ellipsis,
                        modifier=Modifier.align(Alignment.BottomStart).padding(start=20.dp,end=20.dp,bottom=if((progressFor(item) ?: 0.0)>0) 26.dp else 18.dp))
                    if(words[0].isNotBlank()) TvBadgeRP286(words[0],Modifier.align(Alignment.TopEnd).padding(12.dp).widthIn(max=wide*.7f))
                    rankFor(item)?.let {TvRankRP286(it)}
                }
                TvProgressRP286(progressFor(item))
            }
        }
        // One stable target for the whole row. Its outline follows the card as it opens.
        Box(Modifier.width(poster).height(height).drawBehind {
            if(focused) {
                val edge=4.dp.toPx();val width=lerp(size.width,wide.toPx(),open.value)
                drawRoundRect(TvInkRP287,Offset(-edge,-edge),Size(width+edge*2,size.height+edge*2),CornerRadius(14.dp.toPx()+edge),style=Stroke(2.5.dp.toPx()))
            }
        }.clip(shape).then(controller))
    }
    // Always the same height, so a short synopsis never moves the page.
    Column(Modifier.width(wide).padding(top=10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(tags,color=Color.White,fontSize=14.sp,lineHeight=18.sp,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
        Text(selected?.overview.orEmpty(),color=TvLookRP286.ink,fontSize=15.sp,lineHeight=20.sp,minLines=3,maxLines=3,overflow=TextOverflow.Ellipsis)
    }
    }
}
