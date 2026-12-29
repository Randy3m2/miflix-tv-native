package com.miflix.native2.ui

import androidx.activity.compose.BackHandler
import kotlinx.coroutines.channels.Channel
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.data.FavoriteSyncRP164
import com.miflix.native2.data.MyListPageRP261
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

@Composable
internal fun MyListSyncRP261(state:AppState) {
    val owner=state.myListKey
    val enabled=state.appForeground && state.session!=null && !state.sessionNeedsSignIn &&
        state.screen!=Screen.SPLASH && state.screen!=Screen.PROFILES
    val visible=state.screen==Screen.MY_LIST
    val entries=remember(owner,enabled) {Channel<Unit>(Channel.CONFLATED)}
    LaunchedEffect(entries,visible) {
        if(enabled && visible) entries.trySend(Unit)
    }
    LaunchedEffect(entries) {
        if(enabled) com.miflix.native2.data.ListSignalsRP267.watch(owner,entrySignals=entries) {
            if(state.appForeground && owner==state.myListKey) state.refreshFavoritesRP164()
        }
    }
}

@Composable
internal fun ModernMyListScreenRP63(state:AppState,onBack:()->Unit) {
    BackHandler(onBack=onBack)
    val owner=state.myListKey
    var order by rememberSaveable(owner) {mutableStateOf("last_added")}
    val filterKey=state.localCatalogKeyRC100(tr("Mi lista","My List"))
    var filters by remember(owner,filterKey) {mutableStateOf(false)}
    val prefs=if(state.localExtras.enabled("filters"))
        state.localExtras.preference(state.localExtrasScope(),"filter:$filterKey") else null
    val filterSignature=prefs?.toString().orEmpty()
    val alphabetical=order=="alphabetical"
    val gridMode=state.kidsMode || state.easyModeRP79
    val needsAll=alphabetical || state.kidsMode || (prefs!=null && (
        prefs.optString("type").isNotBlank() || prefs.optString("year").isNotBlank() ||
        prefs.optString("sort").isNotBlank() || prefs.optBoolean("unwatched",false)))
    var seriesLimit by rememberSaveable(owner,order,filterSignature) {mutableIntStateOf(MyListPageRP261.ROW)}
    var movieLimit by rememberSaveable(owner,order,filterSignature) {mutableIntStateOf(MyListPageRP261.ROW)}
    var gridLimit by rememberSaveable(owner,order,filterSignature) {mutableIntStateOf(FavoriteSyncRP164.PAGE)}
    fun window(ordered:List<String>)=if(gridMode) MyListPageRP261.grid(ordered,gridLimit)
        else MyListPageRP261.rows(ordered,seriesLimit,movieLimit)

    val favorites=state.favorites.filter(FavoriteSyncRP164::valid).distinct()
    val ids=if(order=="oldest") favorites.asReversed() else favorites
    val datePage=window(ids)
    // Only global sorts and filters need metadata beyond the two visible windows.
    val requested=if(needsAll || filters) ids else datePage.ids
    LaunchedEffect(owner,requested) {state.loadMyListPage(owner,requested)}
    val cached=state.myListRows(owner).associateBy {it.cloudId}
    val titles=requested.mapNotNull {cached[it]}
    if(filters) LocalCatalogFiltersRC100(state,filterKey,titles) {filters=false}
    val filtered=localCatalogRC100(state,filterKey,titles)
    val locale=java.util.Locale.forLanguageTag(state.tmdb.language)
    val collator=remember(locale) {java.text.Collator.getInstance(locale).apply {strength=java.text.Collator.PRIMARY}}
    val ordered=if(alphabetical) filtered.sortedWith {a,b->collator.compare(a.title,b.title)} else filtered
    val page=if(needsAll) window(ordered.map {it.cloudId}) else datePage
    val visible=page.ids.mapNotNull {cached[it]}
    val rows=visible.partition {it.type=="series"}
    val nextSeries:()->Unit={seriesLimit+=MyListPageRP261.ROW}
    val nextMovies:()->Unit={movieLimit+=MyListPageRP261.ROW}
    // Keep the focused slot until the requested page has arrived, even for a final partial page.
    val pending=page.ids.filterNot {it in cached}
    val seriesMore=page.moreSeries || pending.any {it.startsWith("tmdb:series:")}
    val movieMore=page.moreMovies || pending.any {it.startsWith("tmdb:movie:")}
    val grid=rememberLazyGridState()
    LaunchedEffect(owner,order,filterSignature) {grid.scrollToItem(0)}
    if(TvSkinRP287.on && !gridMode) {
        BrowseReturnScope("mylist:$owner") {
            TvMyListRP287(state,owner,TvListStateRP287(rows.first,rows.second,visible,ids.size,state.myListLoading,state.myListMessage,state.favoritesSyncMessageRP164,
                if(ids.isEmpty()) tr("Guarda tus próximos favoritos aquí.","Save your next favorites here.") else tr("No hay títulos con estos filtros.","No titles match these filters."),
                nextSeries.takeIf {seriesMore},nextMovies.takeIf {movieMore}),order,
                listOf("last_added" to tr("Recientes","Newest added"),"oldest" to tr("Más antiguos","Oldest added"),"alphabetical" to "A–Z"),{order=it},prefs!=null && filtered.size!=titles.size,
                if(state.localExtras.enabled("filters")) {{filters=true}} else null,
                onTrakt={state.launch {state.traktImport();state.refreshFavoritesRP164()}},onRefresh={state.launch {state.refreshFavoritesRP164()}},onRetry={state.launch {state.loadMyListPage(owner,requested)}})
        }
        return
    }
    BrowseReturnScope("mylist:$owner:$order") {
        AppShell(state,Screen.MY_LIST,{state.screen=it}) {
            Column(Modifier.fillMaxSize().padding(top=6.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal=tvMarginRP286(34.dp)),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Mi lista","My List"),color=Color.White,fontSize=29.sp,fontWeight=FontWeight.Bold)
                        Text(state.activeProfile.name+" · ${visible.size} / ${ids.size} "+tr("títulos","titles"),color=Muted,fontSize=12.sp)
                    }
                    MyListAction("Trakt",onClick={state.launch {state.traktImport();state.refreshFavoritesRP164()}})
                    if(state.localExtras.enabled("filters")) MyListAction(tr("Filtros","Filters"),onClick={filters=true})
                }
                Row(Modifier.fillMaxWidth().padding(horizontal=tvMarginRP286(34.dp)),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "last_added" to tr("Recientes","Newest added"),
                        "oldest" to tr("Más antiguos","Oldest added"),
                        "alphabetical" to "A–Z"
                    ).forEach { (id,label) ->
                        MyListAction(label,order==id) {
                            order=id
                        }
                    }
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.TopCenter) {
                    val cellWidth=((maxWidth-80.dp)/7).coerceAtLeast(1.dp)
                    val carouselHeight=minOf((maxWidth-68.dp)*.28125f,(maxHeight-136.dp).coerceAtLeast(96.dp))
                    val posterHeight=cellWidth*1.5f
                    val initialLoading=state.myListLoading
                    LazyVerticalGrid(GridCells.Fixed(7),state=grid,modifier=Modifier.fillMaxSize().smoothVerticalDpad {!grid.isScrollInProgress},
                        horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(horizontal=if(TvSkinRP287.on) 48.dp else if(gridMode) 4.dp else 34.dp,vertical=6.dp)) {
                        if(!gridMode) {
                            if(rows.first.isNotEmpty()) item(key="mylist-series",span={GridItemSpan(maxLineSpan)}) {
                                ContentCarouselRow(state,"mylist:$owner:$order:series",tr("Series","Series"),rows.first,
                                    artHeight=carouselHeight,progressFor={state.progress[it.cloudId]?.percent},onLongClick={state.titleActions(it)},
                                    loadMore=nextSeries.takeIf { seriesMore },loadingMore=state.myListLoading,keepLoadCardUntilRight=true) {item -> state.launch {state.open(item)}}
                            }
                            if(rows.second.isNotEmpty()) item(key="mylist-movies",span={GridItemSpan(maxLineSpan)}) {
                                ContentCarouselRow(state,"mylist:$owner:$order:movies",tr("Películas","Movies"),rows.second,
                                    artHeight=carouselHeight,progressFor={state.progress[it.cloudId]?.percent},onLongClick={state.titleActions(it)},
                                    loadMore=nextMovies.takeIf { movieMore },loadingMore=state.myListLoading,keepLoadCardUntilRight=true) {item -> state.launch {state.open(item)}}
                            }
                        } else {
                        items(visible,key={it.cloudId}) {item ->
                            MyListCardRP65(item,posterHeight,Modifier.fillMaxWidth().then(homeReturnFocus("mylist:$owner:${item.cloudId}")),
                                state.progress[item.cloudId]?.percent,onLongClick={state.titleActions(item)}) {state.launch {state.open(item)}}
                        }
                        }
                        if(titles.isEmpty() && initialLoading) items(minOf(30,ids.size),key={"loading:$it"}) {
                            Box(Modifier.fillMaxWidth().height(posterHeight).clip(RoundedCornerShape(18.dp)).background(Color(0xFF202127)))
                        }
                        item(span={GridItemSpan(maxLineSpan)}) {
                            Column(Modifier.fillMaxWidth().padding(horizontal=30.dp,vertical=6.dp),
                                verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                when {
                                    state.myListLoading -> Text(tr("Cargando tu lista…","Loading your list…"),color=Muted,fontSize=13.sp)
                                    state.myListMessage.isNotBlank() -> Text(state.myListMessage,color=Muted,fontSize=13.sp)
                                    visible.isEmpty() -> Text(if(ids.isEmpty()) tr("Guarda tus próximos favoritos aquí.","Save your next favorites here.") else tr("No hay títulos con estos filtros.","No titles match these filters."),color=Muted,fontSize=13.sp)
                                }
                                if(state.favoritesSyncMessageRP164.isNotBlank()) Text(state.favoritesSyncMessageRP164,color=Muted,fontSize=12.sp)
                                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                    if(!state.myListLoading && page.moreGrid) {
                                        MyListAction(tr("Cargar más","Load more")) {gridLimit+=FavoriteSyncRP164.PAGE}
                                    }
                                    if(!state.myListLoading && state.myListMessage.isNotBlank()) {
                                        MyListAction(tr("Reintentar","Retry")) {
                                            state.launch {state.loadMyListPage(owner,requested)}
                                        }
                                    }
                                    MyListAction(tr("Actualizar lista","Refresh list")) {
                                        state.launch {state.refreshFavoritesRP164()}
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyListAction(label: String, selected: Boolean=false, onClick: () -> Unit) {
    if(TvSkinRP287.on) {TvTextTabRP287(label,selected,onClick=onClick);return}
    var focused by remember { mutableStateOf(false) }
    val shape=RoundedCornerShape(9.dp)
    val fill=when {
        focused -> Color(0xFFF5F5F5)
        selected -> Color(0xFF353535)
        else -> Color(0xFF202020)
    }
    Box(Modifier.height(34.dp).widthIn(min=54.dp)
        .onFocusChanged { focused=it.isFocused }.tvClick(onClick).clickable(onClick=onClick)
        .clip(shape).background(fill)
        .border(1.dp,Color.White.copy(alpha=if(selected || focused) .55f else .16f),shape)
        .padding(horizontal=12.dp),contentAlignment=Alignment.Center) {
        Text(label,color=if(focused) Color(0xFF141414) else Color.White,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
    }
}

/** Poster-only geometry matches Home; no separate caption panel or letterboxing. */
@Composable
private fun MyListCardRP65(item:MediaSummary,posterHeight:androidx.compose.ui.unit.Dp,
    modifier:Modifier=Modifier,progress:Double?,onLongClick:()->Unit,onClick:()->Unit) {
    if(TvSkinRP287.on) {TvPosterRP287(item,modifier,progress,onHold=onLongClick,onClick=onClick);return}
    var focused by remember(item.cloudId) {mutableStateOf(false)}
    val preview=LocalBrowsePreview.current
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue=if(focused) 1.012f else 1f,animationSpec=androidx.compose.animation.core.tween<Float>(durationMillis=80,easing=androidx.compose.animation.core.LinearOutSlowInEasing),label="myListCardScale")
    Box(modifier.height(posterHeight)
        .graphicsLayer {scaleX=scale;scaleY=scale}
        .contentFocusBorder(18.dp)
        .onFocusChanged {focused=it.isFocused;if(it.isFocused) preview?.invoke(item)}
        .tvPlaybackClick(onClick,onLongClick).clickable(onClick=onClick)
        .clip(RoundedCornerShape(18.dp)).background(tvSurfaceRP287(Color(0xFF1A1A1A)))) {
        LoadingArtworkRP58(item.poster ?: item.backdrop,item.title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(
            0f to Color.Transparent,.52f to Color.Transparent,1f to Color(0xDB000000))))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal=8.dp,vertical=10.dp),
            verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(item.title,color=Color.White,fontSize=12.sp,lineHeight=15.sp,fontWeight=FontWeight.Bold,
                maxLines=2,overflow=TextOverflow.Ellipsis)
        }
        observeCardFreshness(item)?.let {CardFreshnessTag(it,Modifier.align(Alignment.TopEnd).padding(5.dp).widthIn(max=130.dp))}
        progress?.takeIf {it>0.0 && it<100.0}?.let {value ->
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(4.dp).background(Color(0x66000000))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth((value/100.0).toFloat().coerceIn(0f,1f)).background(Color.White))
            }
        }
        if(focused) Box(Modifier.matchParentSize().background(Color(0x0AFFFFFF)))
    }
}
