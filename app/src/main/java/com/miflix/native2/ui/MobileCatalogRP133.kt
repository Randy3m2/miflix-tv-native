@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.miflix.native2.ui

import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import com.miflix.native2.data.MobileHomeCatalogRP263
import com.miflix.native2.data.MobileShelfRP263
import com.miflix.native2.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collect

@Composable
internal fun MobileRailRP133(state:AppState,title:String,rows:List<MediaSummary>,landscape:Boolean=false,topTen:Boolean=false,loadMore:(()->Unit)?=null,loadingMore:Boolean=false,onSelectRP188:((MediaSummary)->Unit)?=null) {
    if(rows.isEmpty()) return
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text(title,color=Color.White,fontSize=19.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(horizontal=16.dp))
        val rail = androidx.compose.foundation.lazy.rememberLazyListState()
        val context = androidx.compose.ui.platform.LocalContext.current
        val visibleRows = if (topTen) rows.take(10) else rows
        LaunchedEffect(rail, visibleRows) {
            snapshotFlow { rail.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.takeUnless { rail.isScrollInProgress } }
                .collect { index ->
                    if (index != null) com.miflix.native2.data.BrunioImageCacheRP204.prefetch(
                        context, visibleRows.drop(index + 1).take(2).mapNotNull { it.poster ?: it.backdrop }
                    )
                }
        }
        LazyRow(state=rail,contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            itemsIndexed(visibleRows,key={_,it->it.cloudId}) {index,item->
                MobilePosterRP133(state,item,landscape=landscape,rank=if(topTen) index+1 else null,onSelectRP188=onSelectRP188)
            }
            if(loadMore!=null) item(key="load-more") {
                MobileButtonRP133(if(loadingMore) tr("Cargando…","Loading…") else tr("Cargar más","Load more"),
                    "plus",Modifier.width(152.dp)) {if(!loadingMore) loadMore()}
            }
        }
    }
}

@Composable
internal fun MobileHomeRP133(state:AppState,remote:()->Unit) {
    var showHomeStudioRP205 by remember {mutableStateOf(false)}
    if(showHomeStudioRP205) HomeStudioMobileRP205(state) {showHomeStudioRP205=false}
    var filter by rememberSaveable {mutableStateOf("")}
    var more by rememberSaveable {mutableIntStateOf(15)}
    LaunchedEffect(state.localExtrasScope(),state.interfaceLanguage,state.kidsMode,state.easyModeRP79) {
        if(state.kidsMode) {state.loadKidsHome();return@LaunchedEffect}
        if(state.easyModeRP79) {state.loadEasyHomeRP79();state.loadEasyRowsRP80();return@LaunchedEffect}
        supervisorScope {
            launch {runCatching {state.loadHomeExtras()}}
            launch {runCatching {state.loadFamiliarHome()}}
            launch {runCatching {state.loadBecauseWatched()}}
            launch {runCatching {state.loadSeasonalProgramming()}}
            launch {runCatching {state.loadNovelasHome()}}
        }
    }
    val nowPlayingRP162=rememberMobileNowPlayingRP162(state)
    val kids=state.kidsMode
    val easy=state.easyModeRP79
    val owner=state.localExtrasScope()
    val extra=remember(owner,state.interfaceLanguage,kids,easy) {
        mutableStateMapOf<String,List<MediaSummary>>()
    }
    val hidden=state.hiddenHomeRows
    fun filtered(items:List<MediaSummary>)=state.localRecommendations(items)
        .filter {it.id>0 && (filter.isEmpty() || it.type==filter)}
    val continueRows=if ("continue" in hidden) emptyList() else
        filtered(if(kids) state.kidsContinue.toList() else state.continueWatching.toList()).distinctBy {it.cloudId}
    val reserved=continueRows.mapTo(hashSetOf()) {it.cloudId}
    val playing=nowPlayingRP162.cards.filter {card ->
        // Keep live channels on All. A visible resume card takes priority over the same TV title.
        val id=card.media?.cloudId ?: card.presence.cloud
        (filter.isEmpty() || card.media?.type==filter) && (!id.startsWith("tmdb:") || reserved.add(id))
    }
    fun row(key:String,label:String,items:List<MediaSummary>) =
        MobileShelfRP263(key,label,if(key in hidden) emptyList()
            else state.localRecommendations(items+extra[key].orEmpty()))
    val rows=when {
        kids -> listOf(
            row("movies",tr("Películas","Movies"),state.kidsMovies),
            row("series",tr("Series","Series"),state.kidsSeries),
        )
        easy -> listOf(
            row("movies",tr("Películas populares","Popular movies"),state.movies),
            row("series",tr("Series populares","Popular series"),state.series),
        )+EasyHomeRowsRP80.rows.map {row(it.id,tr(it.spanish,it.english),state.easyRowsRP80[it.id].orEmpty())}
        else -> listOf(
            row("movies",tr("Películas populares","Popular movies"),state.movies),
            row("series",tr("Series populares","Popular series"),state.series),
            row("ranked_movies",tr("Top 10 · Películas","Top 10 · Movies"),state.topRated),
            row("best_series",tr("Top 10 · Series","Top 10 · Series"),state.bestSeries),
            row("for_you",tr("Para ti","For you"),state.forYou),
            row("novelas",tr("Novelas que atrapan","Telenovelas"),state.novelasPicks),
            row("classic_picks",tr("Clásicos de siempre","Timeless classics"),state.classicPicks),
            row("action",tr("Acción","Action"),state.action),
            row("scifi",tr("Ciencia ficción","Sci-fi"),state.sciFi),
            row("comedy",tr("Comedia","Comedy"),state.comedy),
            row("thrillers",tr("Suspenso","Thrillers"),state.thrillers),
            row("because_you_watched",tr("Porque viste…","Because you watched…"),state.becauseWatchedPicks),
            row("now_playing",tr("Nuevas películas","New movies"),state.newMovies),
            row("romance_picks",tr("Romance","Romance"),state.romancePicks),
            row("horror_movies",tr("Terror","Horror"),state.horrorPicks),
            row("seasonal",tr("Selección de temporada","Seasonal picks"),state.seasonalItems),
            row("platform_netflix","Netflix",state.netflix),
            row("platform_disney","Disney+",state.disney),
            row("platform_prime","Prime Video",state.prime),
            row("platform_max","Max",state.hbo),
            MobileShelfRP263("live_favorites",tr("Mis canales favoritos","Favorite live channels"),emptyList()),
        )
    }
    val featured=if(kids) state.kidsMovies+state.kidsSeries else state.trending+state.movies
    val feed=MobileHomeCatalogRP263.select(rows,filtered(featured),reserved,state.homeRowOrder,hidden,filter,more)
    val hero=feed.hero
    val pending=feed.refill.filterNot {it in extra}
    LaunchedEffect(owner,state.interfaceLanguage,kids,easy,state.appForeground,state.tmdb.token.isNotBlank(),pending) {
        if(kids || easy || !state.appForeground || state.tmdb.token.isBlank() || pending.isEmpty()) return@LaunchedEffect
        delay(900)
        // A single bounded batch per pass. Changed filters or profiles cancel pending work.
        val pages=pending.take(3).map {key -> async {
            val endpoint=if(key=="ranked_movies") "top" else key
            val items=try {state.tmdb.homeShelfPage(endpoint,2,"","").rows}
                catch(e:CancellationException) {throw e}
                catch(_:Exception) {emptyList()}
            key to items
        }}.awaitAll()
        extra.putAll(pages)
    }
    val featuresRP274=!kids && !easy
    // Both rows keep a fixed place near the top, or close the page when fewer shelves are visible.
    val franchiseSlot=minOf(2,feed.rows.size)
    val platformSlot=minOf(3,feed.rows.size)
    val systemBottom=WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize()) {
        MobileAmbientRP274(hero?.poster ?: hero?.backdrop)
        LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            verticalArrangement=Arrangement.spacedBy(40.dp),contentPadding=PaddingValues(bottom=systemBottom+MobileLookRP274.dockSpace+24.dp)) {
            // Always the first item, even while empty: late metadata cannot anchor the list below it.
            item("hero") {MobileHeroRP274(state,hero,filter,{filter=it},if(featuresRP274) ({showHomeStudioRP205=true}) else null,remote)}
            if(continueRows.isNotEmpty()) item("continue") {
                MobileShelfRP274(state,tr("Seguir viendo","Continue Watching"),continueRows,continuing=true,
                    loadMore=if(state.canLoadMoreContinue) {{state.launch {state.loadMoreContinue()}}} else null,
                    loadingMore=state.continueLoadingMore)
            } else if("continue" !in hidden && !state.continueHomeReadyRP129 && !kids) item("continue") {
                Text(tr("Preparando Seguir viendo…","Loading Continue Watching…"),color=MobileLookRP274.soft,fontSize=14.sp,modifier=Modifier.padding(horizontal=20.dp))
            }
            if(playing.isNotEmpty()) item("now-playing-rp162") {MobileNowPlayingRowRP162(state,playing)}
            fun features(slot:Int) {
                if(featuresRP274 && slot==franchiseSlot) item("franchises") {MobileFranchisesRP274(state)}
                if(featuresRP274 && slot==platformSlot) item("platforms") {MobilePlatformsRP274(state)}
            }
            feed.rows.forEachIndexed {index,(key,title,items)->
                features(index)
                if(key=="live_favorites") item(key) {LiveFavoritesHomeRP205(state,mobile=true)}
                else item(key) {MobileShelfRP274(state,title,items,topTen=key=="ranked_movies" || key=="best_series")}
            }
            features(feed.rows.size)
            if(feed.hasMore) item("more") {MobilePillRP274(tr("Cargar más","Load more"),Modifier.padding(horizontal=20.dp).fillMaxWidth(),"plus",primary=false) {more+=5}}
        }
    }
}

@Composable
internal fun MobileSearchRP133(state:AppState) {
    var query by rememberSaveable {mutableStateOf(state.searchQuery)}
    var items by remember {mutableStateOf<List<MediaSummary>>(emptyList())}
    var busy by remember {mutableStateOf(false)}
    var filter by rememberSaveable {mutableStateOf("")}
    val context=LocalContext.current
    var history by remember(state.searchHistoryOwner()) {mutableStateOf(state.searchHistory())}
    LaunchedEffect(query,state.searchHistoryOwner()) {
        if(query.trim().length>=2) {delay(1200);state.rememberSearch(query.trim());history=state.searchHistory()}
    }
    val voice=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {result->
        result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let {query=it}
    }
    LaunchedEffect(query,state.localExtrasScope(),state.interfaceLanguage) {
        state.searchQuery=query
        if(query.trim().length<2) {items=emptyList();busy=false;return@LaunchedEffect}
        busy=true
        try {delay(350);items=state.searchFlexible(query.trim())}
        catch(e:CancellationException) {throw e} catch(e:Exception) {state.error=e.message}
        finally {busy=false}
    }
    Column(Modifier.fillMaxSize().imePadding(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Row(Modifier.padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            MobileFieldRP133(query,{query=it},tr("Títulos, actores o directores","Titles, actors or directors"),modifier=Modifier.weight(1f))
            MobileIconButtonRP133("mic",tr("Buscar con voz","Voice search")) {
                runCatching {voice.launch(android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE,if(state.interfaceLanguage=="es") "es-US" else "en-US")
                    .putExtra("android.speech.extra.ENABLE_LANGUAGE_DETECTION",true)
                    .putExtra("android.speech.extra.LANGUAGE_DETECTION_ALLOWED_LANGUAGES",arrayListOf("es-US","en-US")))}.onFailure {state.error=tr("No hay reconocimiento de voz disponible.","Voice recognition unavailable.")}
            }
        }
        LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            items(listOf("" to tr("Todo","All"),"movie" to tr("Películas","Movies"),"series" to tr("Series","Series"))) {(id,title)->MobileButtonRP133(title,selected=filter==id) {filter=id}}
        }
        if(query.isBlank() && history.isNotEmpty()) LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            items(history) {term->MobileButtonRP133(term,"search") {query=term}}
        }
        if(busy) Text(tr("Buscando…","Searching…"),color=MobileTintRP133,modifier=Modifier.padding(horizontal=16.dp))
        val visible=items.filter {filter.isBlank() || it.type==filter}
        if(query.length<2) Text(tr("Busca en español o inglés. También por actor o director.","Search in Spanish or English, including actors and directors."),color=Muted,modifier=Modifier.padding(20.dp))
        else if(!busy && visible.isEmpty()) Text(tr("No encontramos resultados.","No results found."),color=Muted,modifier=Modifier.padding(20.dp))
        LazyVerticalGrid(GridCells.Adaptive(110.dp),Modifier.weight(1f),contentPadding=PaddingValues(16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            gridItems(visible,key={it.cloudId}) {MobilePosterRP133(state,it,Modifier.fillMaxWidth())}
        }
    }
}

@Composable
internal fun MobileCatalogGridRP133(state:AppState,title:String,rows:List<MediaSummary>,more:(()->Unit)?=null) {
    LazyVerticalGrid(GridCells.Adaptive(110.dp),contentPadding=PaddingValues(16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        item(span={GridItemSpan(maxLineSpan)}) {Text(title,color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold)}
        gridItems(rows,key={it.cloudId}) {MobilePosterRP133(state,it,Modifier.fillMaxWidth())}
        if(more!=null) item(span={GridItemSpan(maxLineSpan)}) {MobileButtonRP133(tr("Cargar más","Load more"),"plus",Modifier.fillMaxWidth(),click=more)}
    }
}
