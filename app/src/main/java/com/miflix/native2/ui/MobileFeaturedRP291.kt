@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class,androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.miflix.native2.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.util.lerp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.data.BrunioImageCacheRP204
import com.miflix.native2.model.MediaSummary
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.floor

internal object MobileFeaturedFormatRP291 {
    const val MAX=5
    /** Together with the turn itself, seven seconds from one title to the next. */
    const val LEAD_MS=4_000L
    const val REST_MS=2_050L
    /** The carousel turns in both directions; nobody swipes a hundred laps in one visit. */
    private const val LAPS=200
    fun pick(first:MediaSummary?,rest:List<MediaSummary>,reserved:Set<String>)=
        (listOfNotNull(first)+rest.filter {it.cloudId !in reserved}).distinctBy {it.cloudId}.filter {it.poster!=null || it.backdrop!=null}.take(MAX)
    fun pages(count:Int)=if(count<=1) count else count*LAPS
    fun start(count:Int,index:Int)=if(count<=1) 0 else count*(LAPS/2)+index.coerceIn(0,count-1)
    fun index(page:Int,count:Int)=if(count<=0) 0 else Math.floorMod(page,count)
    /** Shortest way round from the page on screen to a title. */
    fun target(page:Int,count:Int,index:Int):Int {
        if(count<=1) return 0
        val step=Math.floorMod(index-index(page,count),count)
        return page+if(step>count/2) step-count else step
    }
    /** Pictures needed at [position]: one at rest, two while one gives way to the other. */
    fun layers(position:Float,soft:Boolean):List<Int> {
        val low=floor(position+.0005f).toInt();val part=position-low
        return if(part<.001f) listOf(low) else if(soft) listOf(low,low+1) else listOf(if(part<.5f) low else low+1)
    }
    /** The incoming picture covers the other one, which only leaves once it is covered: no dark moment between them. */
    fun weight(page:Int,position:Float):Float {
        val away=page-position
        return if(away>=0f) (1f-away).coerceIn(0f,1f) else 1f-((-away-.6f)/.4f).coerceIn(0f,1f)
    }
    /** 1 for the dot of the title on screen, shared by two dots during a swipe. */
    fun share(index:Int,position:Float,count:Int):Float {
        val place=((position%count)+count)%count
        val away=abs(place-index)
        return (1f-minOf(away,count-away)).coerceIn(0f,1f)
    }
}

private fun PagerState.positionRP291()=currentPage+currentPageOffsetFraction

/** Nothing turns by itself for people who removed animations or who listen to the screen. */
@Composable
private fun rememberAutoTurnRP291(refresh:Any?):Boolean {
    val context=LocalContext.current.applicationContext
    return remember(context,refresh) {
        val scale=runCatching {android.provider.Settings.Global.getFloat(context.contentResolver,android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)}.getOrDefault(1f)
        val spoken=(context.getSystemService(android.content.Context.ACCESSIBILITY_SERVICE) as? android.view.accessibility.AccessibilityManager)?.isTouchExplorationEnabled==true
        scale>0f && !spoken
    }
}

@Composable
internal fun rememberLowRamRP291():Boolean {
    val context=LocalContext.current.applicationContext
    return remember(context) {(context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? android.app.ActivityManager)?.isLowRamDevice==true}
}

/** Light of the featured title behind the whole page. Read through a lambda so a new title does not rebuild Home. */
@Composable
internal fun MobileHomeAmbientRP291(item:()->MediaSummary?) {
    Crossfade(item()?.let {it.poster ?: it.backdrop},animationSpec=tween(900),label="ambient") {MobileAmbientRP274(it)}
}

/** Up to five titles at the top of Home. Each one keeps its own Play, My list and Trailer. */
@Composable
internal fun MobileFeaturedRP291(state:AppState,heroes:List<MediaSummary>,filter:String,choose:(String)->Unit,list:LazyListState,remote:()->Unit,shown:(MediaSummary?)->Unit) {
    val owner=state.localExtrasScope()
    val report by rememberUpdatedState(shown)
    // Lists keep arriving while Home loads: the title on screen stays where it is.
    val last=remember(owner,filter) {arrayOf<String?>(null)}
    if(heroes.isEmpty()) {
        LaunchedEffect(Unit) {report(null)}
        MobileFeaturedBarRP291(state,filter,choose,remote)
        return
    }
    val ids=heroes.map {it.cloudId}
    key(owner,filter,ids) {
        val count=heroes.size
        val pager=rememberPagerState(MobileFeaturedFormatRP291.start(count,ids.indexOf(last[0]))) {MobileFeaturedFormatRP291.pages(count)}
        LaunchedEffect(pager) {
            snapshotFlow {MobileFeaturedFormatRP291.index(pager.currentPage,count)}.collect {last[0]=ids[it];report(heroes[it])}
        }
        MobileFeaturedTurnRP291(state,pager,heroes,list)
        if(mobileTabletRP280()) MobileFeaturedTabletRP291(state,pager,heroes,filter,choose,list,remote)
        else MobileFeaturedPhoneRP291(state,pager,heroes,filter,choose,list,remote)
    }
}

/** Seven seconds per title. Any swipe or tap starts the wait again; leaving Home cancels it. */
@Composable
private fun MobileFeaturedTurnRP291(state:AppState,pager:PagerState,heroes:List<MediaSummary>,list:LazyListState) {
    val context=LocalContext.current
    val touched by pager.interactionSource.collectIsDraggedAsState()
    val tablet=mobileTabletRP280()
    val auto=rememberAutoTurnRP291(state.appForeground)
    val running=auto && heroes.size>1 && !touched && state.appForeground && state.playbackLoading==null && state.busyMessage==null && state.contextTitle==null && state.sourceSelection==null
    LaunchedEffect(pager,running) {
        if(!running) return@LaunchedEffect
        suspend fun movedWithin(time:Long)=withTimeoutOrNull(time) {snapshotFlow {pager.settledPage}.drop(1).first();true}==true
        while(true) {
            if(movedWithin(MobileFeaturedFormatRP291.LEAD_MS)) continue
            // Only the next title, only its card-sized picture. The detailed one loads when it is on screen.
            val next=heroes[MobileFeaturedFormatRP291.index(pager.settledPage+1,heroes.size)]
            launch {BrunioImageCacheRP204.prefetchMobile(context,listOfNotNull(if(tablet) next.backdrop ?: next.poster else next.poster ?: next.backdrop),tablet)}
            if(movedWithin(MobileFeaturedFormatRP291.REST_MS)) continue
            snapshotFlow {list.firstVisibleItemIndex==0 && !list.isScrollInProgress && !pager.isScrollInProgress}.first {it}
            pager.animateScrollToPage(pager.currentPage+1,animationSpec=tween(950,easing=FastOutSlowInEasing))
        }
    }
}

/** Pictures live outside the pager: they dissolve into each other while only the words travel. */
@Composable
private fun MobileFeaturedArtRP291(pager:PagerState,heroes:List<MediaSummary>,draw:@Composable (MediaSummary,()->Float)->Unit) {
    val soft=!rememberLowRamRP291()
    val pages by remember(pager,soft) {derivedStateOf {MobileFeaturedFormatRP291.layers(pager.positionRP291(),soft)}}
    pages.forEach {page->key(page) {
        draw(heroes[MobileFeaturedFormatRP291.index(page,heroes.size)]) {if(soft) MobileFeaturedFormatRP291.weight(page,pager.positionRP291()) else 1f}
    }}
}

private fun Modifier.featuredWordsRP291(pager:PagerState,page:Int)=graphicsLayer {alpha=(1f-abs(page-pager.positionRP291())*1.5f).coerceIn(0f,1f)}

@Composable
private fun MobileFeaturedFiltersRP291(filter:String,choose:(String)->Unit,modifier:Modifier,gap:Dp,size:TextUnit) {
    Row(modifier.horizontalScroll(rememberScrollState()).selectableGroup(),horizontalArrangement=Arrangement.spacedBy(gap)) {
        listOf("" to tr("Todo","All"),"movie" to tr("Películas","Movies"),"series" to tr("Series","Series")).forEach {(key,label)->MobileTextTabRP274(label,filter==key,size) {choose(key)}}
    }
}

@Composable
private fun MobileFeaturedBarRP291(state:AppState,filter:String,choose:(String)->Unit,remote:()->Unit) {
    if(mobileTabletRP280()) {
        val margin=mobileMarginRP280()
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start=margin-6.dp,end=margin-7.dp,top=12.dp),verticalAlignment=Alignment.CenterVertically) {
            MobileLogoRP274(state)
            MobileFeaturedFiltersRP291(filter,choose,Modifier.weight(1f).padding(start=26.dp),28.dp,17.sp)
            MobileTopActionsRP274(state,remote)
        }
    } else Column(Modifier.fillMaxWidth().statusBarsPadding()) {
        MobileTopBarRP274(state,remote=remote)
        MobileFeaturedFiltersRP291(filter,choose,Modifier.fillMaxWidth().padding(horizontal=20.dp),24.dp,16.sp)
    }
}

@Composable
private fun MobileFeaturedPhoneRP291(state:AppState,pager:PagerState,heroes:List<MediaSummary>,filter:String,choose:(String)->Unit,list:LazyListState,remote:()->Unit) {
    val context=LocalContext.current
    val screenHeight=LocalConfiguration.current.screenHeightDp.dp
    Column(horizontalAlignment=Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val wide=maxWidth>=600.dp
            val artHeight=(if(wide) maxWidth*.56f else maxWidth*1.32f).coerceAtMost(minOf(screenHeight*.68f,screenHeight-180.dp)).coerceAtLeast(180.dp)
            MobileFeaturedArtRP291(pager,heroes) {hero,weight->
                val poster=if(wide) null else hero.poster
                Box(Modifier.fillMaxWidth().height(artHeight).graphicsLayer {alpha=weight()}
                    .mobileFadeRP274(0f to Color.Black,.8f to Color.Black,.88f to Color.Black.copy(alpha=.72f),.95f to Color.Black.copy(alpha=.28f),1f to Color.Transparent)) {
                    // Trails the page a little while scrolling; the fade above clips it.
                    val art=Modifier.fillMaxSize().graphicsLayer {translationY=if(list.firstVisibleItemIndex>0) 0f else list.firstVisibleItemScrollOffset*.3f}.settleRP285(hero.cloudId)
                    val base=poster ?: hero.backdrop ?: hero.poster
                    val large=MobileHomeFormatRP274.largePoster(base)
                    // The card picture is usually on the phone already and holds the place of the detailed one.
                    AsyncImage(base,null,art,contentScale=ContentScale.Crop,alignment=BiasAlignment(0f,.35f))
                    if(large!=base) AsyncImage(large,null,art,contentScale=ContentScale.Crop,alignment=BiasAlignment(0f,.35f))
                }
            }
            Box(Modifier.fillMaxWidth().height(190.dp).background(topShadeRP291))
            HorizontalPager(pager,Modifier.fillMaxWidth()) {page->
                val hero=heroes[MobileFeaturedFormatRP291.index(page,heroes.size)]
                val poster=if(wide) null else hero.poster
                Column(Modifier.fillMaxWidth().featuredWordsRP291(pager,page),horizontalAlignment=Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(artHeight).combinedClickable(remember {MutableInteractionSource()},null,onClickLabel=tr("Ver detalles","View details"),
                        onClick={state.launch {state.open(hero)}},onLongClick={state.titleActions(hero)}).semantics {contentDescription=hero.title}) {
                        // Posters carry their own title. Backdrops do not.
                        if(poster==null) Text(hero.title,color=Color.White,fontSize=32.sp,lineHeight=38.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,
                            maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.BottomCenter).padding(horizontal=20.dp,vertical=12.dp))
                    }
                    Text(MobileHomeFormatRP274.meta(hero,title=poster!=null),color=MobileLookRP274.ink,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(horizontal=20.dp))
                    Row(Modifier.padding(horizontal=20.dp).padding(top=16.dp).widthIn(max=420.dp),horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically) {
                        val saved=hero.cloudId in state.favorites
                        MobileGlyphButtonRP274(if(saved) "check" else "plus",if(saved) tr("Quitar de Mi lista","Remove from My list") else tr("Añadir a Mi lista","Add to My list"),glass=true) {state.toggleFavorite(hero)}
                        MobilePillRP274(tr("Reproducir","Play"),Modifier.weight(1f,fill=false).widthIn(min=196.dp),"play") {state.launch {playFromHomeRP274(state,hero)}}
                        if(!state.kidsMode) MobileGlyphButtonRP274("trailer",tr("Ver tráiler","Watch trailer"),glass=true) {state.launch {openTrailerRP274(state,context,hero)}}
                    }
                }
            }
            MobileFeaturedBarRP291(state,filter,choose,remote)
        }
        MobileFeaturedDotsRP291(pager,heroes,Modifier.padding(top=2.dp))
    }
}

private val topShadeRP291=Brush.verticalGradient(0f to Color.Black.copy(alpha=.78f),.28f to Color.Black.copy(alpha=.58f),.62f to Color.Black.copy(alpha=.26f),1f to Color.Transparent)

@Composable
private fun MobileFeaturedTabletRP291(state:AppState,pager:PagerState,heroes:List<MediaSummary>,filter:String,choose:(String)->Unit,list:LazyListState,remote:()->Unit) {
    val context=LocalContext.current
    val screen=LocalConfiguration.current
    val margin=mobileMarginRP280()
    val height=MobileTabletRP280.heroHeight(screen.screenWidthDp,screen.screenHeightDp).dp
    Box(Modifier.fillMaxWidth()) {
        MobileFeaturedArtRP291(pager,heroes) {hero,weight->MobileTabletWideArtRP280(hero,height,list,weight)}
        HorizontalPager(pager,Modifier.fillMaxWidth(),verticalAlignment=Alignment.Bottom) {page->
            val hero=heroes[MobileFeaturedFormatRP291.index(page,heroes.size)]
            Box(Modifier.fillMaxWidth().featuredWordsRP291(pager,page)) {
                Box(Modifier.matchParentSize().combinedClickable(remember {MutableInteractionSource()},null,onClickLabel=tr("Ver detalles","View details"),onClick={state.launch {state.open(hero)}},onLongClick={state.titleActions(hero)}).semantics {contentDescription=hero.title})
                Column(Modifier.heightIn(min=height).padding(start=margin,end=margin,top=100.dp).widthIn(max=600.dp),verticalArrangement=Arrangement.Bottom) {
                    MobileTabletTitleRP280(hero.title,MobileHomeFormatRP274.meta(hero,title=false))
                    if(hero.overview.isNotBlank()) Text(hero.overview,color=MobileLookRP274.ink,fontSize=17.sp,lineHeight=25.sp,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=12.dp))
                    FlowRow(Modifier.padding(top=22.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                        val saved=hero.cloudId in state.favorites
                        val save=if(saved) tr("Quitar de Mi lista","Remove from My list") else tr("Añadir a Mi lista","Add to My list")
                        MobilePillRP274(tr("Reproducir","Play"),Modifier.heightIn(min=54.dp).widthIn(min=172.dp),"play") {state.launch {playFromHomeRP274(state,hero)}}
                        MobilePillRP274(tr("Mi lista","My list"),Modifier.heightIn(min=54.dp).semantics {contentDescription=save},if(saved) "check" else "plus",primary=false) {state.toggleFavorite(hero)}
                        if(!state.kidsMode) MobilePillRP274(tr("Tráiler","Trailer"),Modifier.heightIn(min=54.dp).semantics {contentDescription=tr("Ver tráiler","Watch trailer")},"trailer",primary=false) {state.launch {openTrailerRP274(state,context,hero)}}
                    }
                }
            }
        }
        MobileFeaturedDotsRP291(pager,heroes,Modifier.align(Alignment.BottomEnd).padding(end=margin-6.dp,bottom=5.dp))
        MobileFeaturedBarRP291(state,filter,choose,remote)
    }
}

/** One mark per title. The long one follows the finger, drawn without rebuilding anything. */
@Composable
private fun MobileFeaturedDotsRP291(pager:PagerState,heroes:List<MediaSummary>,modifier:Modifier) {
    if(heroes.size<2) return
    val scope=rememberCoroutineScope()
    val count=heroes.size
    Row(modifier.selectableGroup()) {
        heroes.forEachIndexed {index,hero->key(hero.cloudId) {
            val on by remember(pager,index) {derivedStateOf {MobileFeaturedFormatRP291.index(pager.currentPage,count)==index}}
            Box(Modifier.size(26.dp,44.dp).selectable(on,remember {MutableInteractionSource()},null,role=Role.Tab) {scope.launch {pager.animateScrollToPage(MobileFeaturedFormatRP291.target(pager.currentPage,count,index),animationSpec=tween(600,easing=FastOutSlowInEasing))}}
                .semantics {contentDescription=tr("Destacado ","Featured ")+(index+1)+tr(" de "," of ")+count+": "+hero.title}
                .drawBehind {
                    val share=MobileFeaturedFormatRP291.share(index,pager.positionRP291(),count)
                    val long=lerp(6.dp.toPx(),20.dp.toPx(),share);val tall=6.dp.toPx()
                    drawRoundRect(Color.White.copy(alpha=lerp(.34f,1f,share)),Offset((size.width-long)/2,(size.height-tall)/2),Size(long,tall),CornerRadius(tall/2))
                })
        }}
    }
}
