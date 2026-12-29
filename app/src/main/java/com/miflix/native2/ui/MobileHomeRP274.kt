@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.miflix.native2.ui

import androidx.compose.foundation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.miflix.native2.R
import com.miflix.native2.data.BrunioImageCacheRP204
import com.miflix.native2.data.FranchiseCatalogRP29
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.PlaybackProgress

internal object MobileHomeFormatRP274 {
    /** Card artwork is requested at w500; the full-width poster needs more detail. */
    fun largePoster(url:String?)=url?.replace("/t/p/w500/","/t/p/w780/")
    fun minutesLeft(progress:PlaybackProgress?):Long? {
        if(progress==null || progress.duration<=0 || progress.position<=0 || progress.position>=progress.duration) return null
        return ((progress.duration-progress.position+59_999)/60_000).coerceAtLeast(1)
    }
    fun meta(item:MediaSummary,title:Boolean=true)=listOf(if(title) item.title else "",item.year,if(item.rating>0) "★ "+String.format(java.util.Locale.US,"%.1f",item.rating) else "")
        .filter {it.isNotBlank()}.joinToString("  ·  ")
}

/** The same choice as Play on the details page. */
internal suspend fun playFromHomeRP274(state:AppState,item:MediaSummary) {
    state.open(item)
    if(state.details!=null) playSelectedRP275(state,item)
}

/** Movie, or the episode being resumed. A saved episode in another season resumes directly, as on TV. */
internal suspend fun playSelectedRP275(state:AppState,item:MediaSummary) {
    if(state.selected?.cloudId!=item.cloudId || state.screen!=Screen.DETAILS || state.selectedUpcoming) return
    if(item.type!="series") {state.playMovie();return}
    val resume=state.progress[item.cloudId]
    val season=resume?.season?.takeIf {it>0} ?: 1
    val episode=resume?.episode?.takeIf {it>0} ?: 1
    val listed=state.episodes.firstOrNull {it.season==season && it.episode==episode}
    if(listed!=null) state.playEpisode(listed)
    else if((resume?.episode ?: 0)>0) state.resumeSeries()
    else state.playSeriesFromStart()
}

internal suspend fun openTrailerRP274(state:AppState,context:android.content.Context,item:MediaSummary) {
    val trailer=state.details?.takeIf {state.selected?.cloudId==item.cloudId}?.trailers?.firstOrNull() ?: state.tmdb.previewTrailers(item).firstOrNull()
    if(trailer==null) {state.error=tr("No hay un tráiler disponible para este contenido.","No trailer is available for this title.");return}
    runCatching {context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(trailer.watchUrl)))}
        .onFailure {state.error=tr("No se pudo abrir el tráiler.","Unable to open the trailer.")}
}

/** Ambient color: a tiny decode stretched over the page. Works on every supported Android version. */
@Composable
internal fun MobileAmbientRP274(artwork:String?) {
    // A Theme Studio theme draws its own background behind the page.
    if(ThemeRuntimeRP177.id.isNotBlank()) return
    val context=LocalContext.current
    Box(Modifier.fillMaxSize().background(MobileLookRP274.ground)) {
        if(artwork!=null) AsyncImage(remember(artwork) {ImageRequest.Builder(context).data(artwork).size(16,24).build()},null,
            Modifier.fillMaxSize().alpha(.4f),contentScale=ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to MobileLookRP274.ground.copy(alpha=.2f),.75f to MobileLookRP274.ground.copy(alpha=.82f),1f to MobileLookRP274.ground)))
    }
}

@Composable
internal fun MobileHeadingRP274(title:String,margin:Dp=20.dp) {
    // Tablet pages pass their own margin and get the larger size.
    val large=margin!=20.dp
    Text(title,color=Color.White,fontSize=if(large) 22.sp else 20.sp,lineHeight=if(large) 28.sp else 25.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,modifier=Modifier.padding(horizontal=margin))
}

@Composable
internal fun MobileHeroRP274(state:AppState,hero:MediaSummary?,filter:String,choose:(String)->Unit,customize:(()->Unit)?,list:LazyListState,remote:()->Unit) {
    if(mobileTabletRP280()) {MobileTabletHeroRP280(state,hero,filter,choose,customize,list,remote);return}
    val context=LocalContext.current
    val screenHeight=LocalConfiguration.current.screenHeightDp.dp
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide=maxWidth>=600.dp
        val poster=if(wide) null else hero?.poster
        val artHeight=(if(wide) maxWidth*.56f else maxWidth*1.32f).coerceAtMost(minOf(screenHeight*.68f,screenHeight-180.dp)).coerceAtLeast(180.dp)
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth()) {
                if(hero!=null) {
                    Box(Modifier.fillMaxWidth().height(artHeight).combinedClickable(onClickLabel=tr("Ver detalles","View details"),
                        onClick={state.launch {state.open(hero)}},onLongClick={state.titleActions(hero)})) {
                        AsyncImage(MobileHomeFormatRP274.largePoster(poster) ?: hero.backdrop ?: hero.poster,hero.title,
                            Modifier.fillMaxSize().mobileFadeRP274(0f to Color.Black,.8f to Color.Black,.88f to Color.Black.copy(alpha=.72f),.95f to Color.Black.copy(alpha=.28f),1f to Color.Transparent)
                                // Trails the page a little while scrolling; the fade above clips it.
                                .graphicsLayer {translationY=if(list.firstVisibleItemIndex>0) 0f else list.firstVisibleItemScrollOffset*.3f}.settleRP285(hero.cloudId).arriveRP285(hero.cloudId),
                            contentScale=ContentScale.Crop,alignment=BiasAlignment(0f,.35f))
                        // Posters carry their own title. Backdrops do not.
                        if(poster==null) Text(hero.title,color=Color.White,fontSize=32.sp,lineHeight=38.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,
                            maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.BottomCenter).padding(horizontal=20.dp,vertical=12.dp))
                    }
                    Box(Modifier.fillMaxWidth().height(190.dp).background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.78f),.28f to Color.Black.copy(alpha=.58f),.62f to Color.Black.copy(alpha=.26f),1f to Color.Transparent)))
                }
                Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                    MobileTopBarRP274(state,remote=remote)
                    Row(Modifier.fillMaxWidth().padding(start=20.dp,end=9.dp),verticalAlignment=Alignment.CenterVertically) {
                        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()).selectableGroup(),horizontalArrangement=Arrangement.spacedBy(24.dp)) {
                            listOf("" to tr("Todo","All"),"movie" to tr("Películas","Movies"),"series" to tr("Series","Series")).forEach {(key,label)->
                                MobileTextTabRP274(label,filter==key) {choose(key)}
                            }
                        }
                        if(customize!=null) MobileGlyphButtonRP274("tune",tr("Personalizar Home","Customize Home"),click=customize)
                    }
                }
            }
            if(hero!=null) {
                Text(MobileHomeFormatRP274.meta(hero,title=poster!=null),color=MobileLookRP274.ink,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(horizontal=20.dp))
                Row(Modifier.padding(horizontal=20.dp).padding(top=16.dp).widthIn(max=420.dp),horizontalArrangement=Arrangement.spacedBy(14.dp),verticalAlignment=Alignment.CenterVertically) {
                    val saved=hero.cloudId in state.favorites
                    MobileGlyphButtonRP274(if(saved) "check" else "plus",if(saved) tr("Quitar de Mi lista","Remove from My list") else tr("Añadir a Mi lista","Add to My list"),glass=true) {state.toggleFavorite(hero)}
                    MobilePillRP274(tr("Reproducir","Play"),Modifier.weight(1f,fill=false).widthIn(min=196.dp),"play") {state.launch {playFromHomeRP274(state,hero)}}
                    if(!state.kidsMode) MobileGlyphButtonRP274("trailer",tr("Ver tráiler","Watch trailer"),glass=true) {state.launch {openTrailerRP274(state,context,hero)}}
                }
            }
        }
    }
}

@Composable
internal fun MobilePosterRP274(state:AppState,item:MediaSummary,modifier:Modifier,rank:Int?=null,fill:Boolean=false) {
    val shape=RoundedCornerShape(if(rank==null) 10.dp else 12.dp)
    val touch=remember {MutableInteractionSource()}
    Box((if(fill) modifier else modifier.aspectRatio(2f/3f)).pressRP285(touch).clip(shape).background(MobilePanelRP133).semantics(mergeDescendants=true) {if(rank!=null) contentDescription="$rank. ${item.title}"}
        .combinedClickable(touch,LocalIndication.current,onClick={state.launch {state.open(item)}},onLongClick={state.titleActions(item,false)})) {
        LoadingArtworkRP58(item.poster,if(rank==null) item.title else null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        if(item.poster==null) Text(item.title,color=Color.White,fontSize=14.sp,fontWeight=FontWeight.Medium,maxLines=4,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.BottomStart).padding(12.dp))
        if(rank!=null) {
            Box(Modifier.fillMaxWidth().fillMaxHeight(.45f).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha=.78f),Color.Transparent))))
            Text(rank.toString(),color=Color.White,fontSize=46.sp,lineHeight=48.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.05).em,modifier=Modifier.padding(start=14.dp,top=8.dp).semantics {contentDescription=""})
        }
        val percent=state.progress[item.cloudId]?.percent ?: 0.0
        if(percent>0) MobileProgressRP274(percent,Modifier.align(Alignment.BottomStart).padding(8.dp))
        Box(Modifier.matchParentSize().border(1.dp,Color.White.copy(alpha=.09f),shape))
    }
}

@Composable
internal fun MobileProgressRP274(percent:Double,modifier:Modifier=Modifier) {
    Box(modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha=.26f))) {
        Box(Modifier.fillMaxWidth((percent/100).toFloat().coerceIn(0f,1f)).fillMaxHeight().background(MobileLookRP274.progress))
    }
}

@Composable
private fun MobileContinueCardRP274(state:AppState,item:MediaSummary,width:Dp=304.dp) {
    val shape=RoundedCornerShape(14.dp)
    val progress=state.progress[item.cloudId]
    val left=MobileHomeFormatRP274.minutesLeft(progress)
    val caption=listOfNotNull(
        if(item.type=="series" && progress!=null && progress.season>0 && progress.episode>0) tr("T","S")+progress.season+" E"+progress.episode else null,
        left?.let {"$it min"},
    ).joinToString(" · ")
    val touch=remember {MutableInteractionSource()}
    Box(Modifier.width(width).aspectRatio(16f/9f).pressRP285(touch,.97f).clip(shape).background(MobilePanelRP133)
        .combinedClickable(touch,LocalIndication.current,onClick={state.launch {state.open(item)}},onLongClick={state.titleActions(item,true)})) {
        LoadingArtworkRP58(item.backdrop ?: item.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.62f).background(Brush.verticalGradient(0f to Color.Transparent,.38f to Color.Black.copy(alpha=.29f),.72f to Color.Black.copy(alpha=.64f),1f to Color.Black.copy(alpha=.86f))))
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal=16.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Text(item.title,color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.015).em,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
                if(caption.isNotBlank()) Text(caption,color=MobileLookRP274.ink,fontSize=13.sp,maxLines=1,
                    modifier=if(left!=null) Modifier.semantics {contentDescription=caption.replace("$left min",tr("quedan $left minutos","$left minutes left"))} else Modifier)
            }
            if((progress?.percent ?: 0.0)>0) MobileProgressRP274(progress?.percent ?: 0.0)
        }
        Box(Modifier.matchParentSize().border(1.dp,Color.White.copy(alpha=.09f),shape))
    }
}

@Composable
internal fun MobileShelfRP274(state:AppState,title:String,rows:List<MediaSummary>,continuing:Boolean=false,topTen:Boolean=false,loadMore:(()->Unit)?=null,loadingMore:Boolean=false) {
    if(rows.isEmpty()) return
    val visible=if(topTen) rows.take(10) else rows
    val rail=rememberLazyListState()
    val context=LocalContext.current
    val tablet=mobileTabletRP280()
    val margin=mobileMarginRP280()
    // Same two-image look-ahead as the previous rail.
    LaunchedEffect(rail,visible) {
        snapshotFlow {rail.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.takeUnless {rail.isScrollInProgress}}.collect {index->
            if(index!=null) BrunioImageCacheRP204.prefetch(context,visible.drop(index+1).take(2).mapNotNull {it.poster ?: it.backdrop})
        }
    }
    Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {
        MobileHeadingRP274(title,margin)
        LazyRow(state=rail,contentPadding=PaddingValues(horizontal=margin),horizontalArrangement=Arrangement.spacedBy(if(continuing || topTen) 12.dp else 10.dp),verticalAlignment=Alignment.CenterVertically) {
            itemsIndexed(visible,key={_,item->item.cloudId}) {index,item->
                // Larger system text widens the tablet cards, so the names stay whole.
                if(continuing) MobileContinueCardRP274(state,item,if(tablet) 304.dp*LocalConfiguration.current.fontScale.coerceIn(1f,1.4f) else 304.dp)
                else MobilePosterRP274(state,item,Modifier.width(if(topTen) (if(tablet) 176.dp else 164.dp) else if(tablet) 156.dp else 140.dp),if(topTen) index+1 else null)
            }
            if(loadMore!=null) item(key="load-more") {
                MobilePillRP274(if(loadingMore) tr("Cargando…","Loading…") else tr("Cargar más","Load more"),icon="plus",primary=false) {if(!loadingMore) loadMore()}
            }
        }
    }
}

private val mobilePlatformsRP274=listOf(
    Triple("netflix","Netflix","netflix.png"),Triple("disney","Disney+","disney-plus.png"),Triple("prime","Prime Video","prime-video.png"),
    Triple("hbo","Max","hbo-max.png"),Triple("apple","Apple TV+","apple-tv.png"),Triple("hulu","Hulu","hulu.png"),
    Triple("paramount","Paramount+","paramount-plus.png"),Triple("amcplus","AMC+",""),
)

@Composable
internal fun MobilePlatformsRP274(state:AppState) {
    val context=LocalContext.current.applicationContext
    val packaged=remember(context) {MobileLookRP274.assets(context)}
    val white=remember {ColorFilter.tint(Color.White.copy(alpha=.88f))}
    val margin=mobileMarginRP280()
    // On a tablet the eight logos share the full width when they fit.
    val cell=if(mobileTabletRP280()) ((LocalConfiguration.current.screenWidthDp.dp-margin*2-14.dp)/mobilePlatformsRP274.size).coerceAtLeast(98.dp) else 98.dp
    Column(Modifier.semantics {contentDescription=tr("Tus plataformas","Your platforms")}) {
        Box(Modifier.fillMaxWidth().padding(horizontal=margin).height(1.dp).background(MobileLookRP274.line))
        LazyRow(contentPadding=PaddingValues(horizontal=if(margin>20.dp) margin else 14.dp,vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(2.dp)) {
            items(mobilePlatformsRP274,key={it.first}) {(id,title,file)->
                Box(Modifier.width(cell).height(56.dp).clip(RoundedCornerShape(12.dp)).clickable(onClickLabel=title,role=Role.Button) {state.launch {state.openPlatform(id,title)}},contentAlignment=Alignment.Center) {
                    val cover=StreamingTiles.firstOrNull {it.id==id}?.coverUrl.orEmpty()
                    when {
                        id=="amcplus"->Image(painterResource(R.drawable.streaming_amcplus_rp48),title,Modifier.size(58.dp,32.dp),contentScale=ContentScale.Fit,colorFilter=white)
                        file in packaged->AsyncImage("file:///android_asset/${MobileLookRP274.ASSETS}/$file",title,Modifier.size(90.dp,51.dp),contentScale=ContentScale.Fit,colorFilter=white)
                        cover.isNotBlank()->AsyncImage(cover,title,Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(9.dp)),contentScale=ContentScale.Crop)
                        else->Text(title,color=Color.White,fontSize=14.sp,fontWeight=FontWeight.SemiBold,maxLines=1)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().padding(horizontal=margin).height(1.dp).background(MobileLookRP274.line))
    }
}

/** Every franchise stays reachable: one full-width scene per brand. */
@Composable
internal fun MobileFranchisesRP274(state:AppState) {
    val art=mapOf("game_of_thrones" to R.drawable.franchise_game_of_thrones,"walking_dead" to R.drawable.franchise_walking_dead,
        "star_wars" to R.drawable.franchise_star_wars,"xmen" to R.drawable.franchise_xmen)
    val logos=mapOf("marvel" to R.drawable.franchise_marvel,"dc" to R.drawable.franchise_dc)
    val brands=remember {FranchiseCatalogRP29.brands.sortedBy {art.keys.indexOf(it.first).let {index->if(index<0) Int.MAX_VALUE else index}}}
    val pager=rememberPagerState {brands.size}
    val height=400.dp.coerceAtMost(LocalConfiguration.current.screenHeightDp.dp*.8f)
    Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
        HorizontalPager(pager,Modifier.fillMaxWidth().height(height)) {page->
            val (id,title)=brands[page]
            Box(Modifier.fillMaxSize().clickable(role=Role.Button) {state.launch {state.openFranchise(id)}}) {
                val fade=Modifier.fillMaxSize().mobileFadeRP274(0f to Color.Transparent,.08f to Color.Black.copy(alpha=.3f),.26f to Color.Black,.58f to Color.Black,.84f to Color.Black.copy(alpha=.35f),1f to Color.Transparent)
                val scene=art[id];val logo=logos[id]
                if(scene!=null) Image(painterResource(scene),null,fade,contentScale=ContentScale.Crop,alignment=if(id=="game_of_thrones") BiasAlignment(-.56f,0f) else Alignment.Center)
                else if(logo!=null) Box(fade.background(Color(0xFF15161B)),contentAlignment=BiasAlignment(0f,-.25f)) {Image(painterResource(logo),null,Modifier.fillMaxWidth(.5f).heightIn(max=height*.36f),contentScale=ContentScale.Fit)}
                Column(Modifier.align(Alignment.BottomStart).padding(horizontal=mobileMarginRP280(),vertical=8.dp)) {
                    Text(tr("Franquicia","Franchise"),color=MobileLookRP274.ink,fontSize=14.sp)
                    Text(title,color=Color.White,fontSize=32.sp,lineHeight=38.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Text(if(FranchiseCatalogRP29.supportsMovies(id)) tr("Películas, series y orden de la historia","Movies, series and story order") else tr("Todas las series y el orden de la historia","Every series, plus story order"),
                        color=MobileLookRP274.ink,fontSize=15.sp,modifier=Modifier.padding(top=5.dp))
                }
            }
        }
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            repeat(brands.size) {index->
                val on=index==pager.currentPage
                val long by animateDpAsState(if(on) 16.dp else 5.dp,label="dot");val light by animateFloatAsState(if(on) .9f else .3f,label="dot")
                Box(Modifier.size(long,5.dp).clip(CircleShape).background(Color.White.copy(alpha=light)))
            }
        }
    }
}
