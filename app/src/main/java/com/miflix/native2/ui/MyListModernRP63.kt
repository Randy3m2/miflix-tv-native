package com.miflix.native2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import com.miflix.native2.model.MediaSummary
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
internal fun ModernMyListScreenRP63(state:AppState,onBack:()->Unit) {
    BackHandler(onBack=onBack)
    val owner="${state.session?.userId}:${state.activeProfile.id}"
    LaunchedEffect(owner,state.appForeground) {if(state.appForeground) state.refreshFavoritesRP164()}
    var order by rememberSaveable(owner) {mutableStateOf("last_added")}
    val favorites=state.favorites.filter {it.matches(Regex("^tmdb:(movie|series):[0-9]+$"))}
    val byDate=if(order=="oldest") favorites.asReversed() else favorites
    val idsByType=byDate.partition { it.startsWith("tmdb:series:") }
    val ids=buildList {
        repeat(maxOf(idsByType.first.size,idsByType.second.size)) { index ->
            idsByType.first.getOrNull(index)?.let { add(it) }
            idsByType.second.getOrNull(index)?.let { add(it) }
        }
    }
    val alphabetical=order=="alphabetical"
    LaunchedEffect(owner,ids,state.myListLimit,alphabetical) {state.loadMyListPage(owner,ids,allTitles=alphabetical)}
    val cached=state.myListTitles.associateBy {it.cloudId}
    val titles=(if(alphabetical) ids else ids.take(state.myListLimit)).mapNotNull {cached[it]}
    val filterKey=state.localCatalogKeyRC100(tr("Mi lista","My List"))
    var filters by remember(filterKey) {mutableStateOf(false)}
    if(filters) LocalCatalogFiltersRC100(state,filterKey,titles) {filters=false}
    val filtered=localCatalogRC100(state,filterKey,titles)
    val locale=java.util.Locale.forLanguageTag(state.tmdb.language)
    val collator=remember(locale) { java.text.Collator.getInstance(locale).apply { strength=java.text.Collator.PRIMARY } }
    val dateOrder=byDate.withIndex().associate { it.value to it.index }
    val visible=if(alphabetical) filtered.sortedWith { a,b -> collator.compare(a.title,b.title) }
        else filtered.sortedBy { dateOrder[it.cloudId] }
    val rows=visible.partition { it.type=="series" }
    val grid=rememberLazyGridState()
    LaunchedEffect(owner,order) {grid.scrollToItem(0)}
    BrowseReturnScope("mylist:$owner:$order") {
        AppShell(state,Screen.MY_LIST,{state.screen=it}) {
            BrowsingViewport(state,visible.firstOrNull(),heroHeight=80.dp) {
                Column(Modifier.fillMaxSize().padding(horizontal=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(tr("Mi lista","My List"),color=Color.White,fontSize=29.sp,fontWeight=FontWeight.Bold)
                            Text(state.activeProfile.name+" · ${visible.size} / ${ids.size} "+tr("títulos","titles"),color=Muted,fontSize=12.sp)
                        }
                        ModernButtonRP63("Trakt",action={state.launch {state.traktImport();state.refreshFavoritesRP164()}})
                        if(state.localExtras.enabled("filters")) ModernButtonRP63(tr("Filtros","Filters"),action={filters=true})
                    }
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "last_added" to tr("Últimos añadidos","Newest added"),
                            "oldest" to tr("Más antiguos","Oldest added"),
                            "alphabetical" to tr("Alfabético · A–Z","Alphabetical · A–Z")
                        ).forEach { (id,label) ->
                            BruniOCategoryTile(label,order==id) {
                                if(order!=id) {state.myListLimit=30;order=id}
                            }
                        }
                    }
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(),contentAlignment=Alignment.TopCenter) {
                        val cellWidth=((maxWidth-80.dp)/7).coerceAtLeast(1.dp)
                        val posterHeight=cellWidth*1.5f
                        val initialLoading=state.myListLoading || (ids.isNotEmpty() && titles.isEmpty() && state.myListMessage.isBlank())
                        LazyVerticalGrid(GridCells.Fixed(7),state=grid,modifier=Modifier.fillMaxSize().smoothVerticalDpad {!grid.isScrollInProgress},
                            horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(start=4.dp,end=4.dp,top=6.dp,bottom=14.dp)) {
                            if(!state.kidsMode && !state.easyModeRP79) {
                                if(rows.first.isNotEmpty()) item(key="mylist-series",span={GridItemSpan(maxLineSpan)}) {
                                    ContentCarouselRow(state,"mylist:$owner:$order:series",tr("Series","Series"),rows.first,
                                        progressFor={state.progress[it.cloudId]?.percent}) {item -> state.launch {state.open(item)}}
                                }
                                if(rows.second.isNotEmpty()) item(key="mylist-movies",span={GridItemSpan(maxLineSpan)}) {
                                    ContentCarouselRow(state,"mylist:$owner:$order:movies",tr("Películas","Movies"),rows.second,
                                        progressFor={state.progress[it.cloudId]?.percent}) {item -> state.launch {state.open(item)}}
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
                                Column(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                    if(state.myListLoading) Text(tr("Cargando tu lista…","Loading your list…"),color=Muted)
                                    else {
                                        if(visible.isEmpty()) Text(if(ids.isEmpty()) tr("Guarda tus próximos favoritos aquí.","Save your next favorites here.") else tr("No hay títulos con estos filtros.","No titles match these filters."),color=Muted)
                                        if(!alphabetical && ids.size>state.myListLimit) ModernButtonRP63(tr("Cargar 30 más","Load 30 more"),Modifier.widthIn(max=340.dp).fillMaxWidth(),primary=true,action={state.myListLimit+=30})
                                        if(state.favoritesSyncMessageRP164.isNotBlank()) Text(state.favoritesSyncMessageRP164,color=Muted,fontSize=12.sp)
                                        if(state.myListMessage.isNotBlank()) {
                                            Text(state.myListMessage,color=Muted,fontSize=12.sp)
                                            ModernButtonRP63(tr("Reintentar","Retry"),action={state.launch {state.loadMyListPage(owner,ids,allTitles=alphabetical)}})
                                        }
                                    }
                                    ModernButtonRP63(tr("Actualizar lista","Refresh list"),action={state.launch {runCatching {state.refreshFavoritesRP164()}.onFailure {state.myListMessage=it.message.orEmpty()}}})
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Poster-only geometry matches Home; no separate caption panel or letterboxing. */
@Composable
private fun MyListCardRP65(item:MediaSummary,posterHeight:androidx.compose.ui.unit.Dp,
    modifier:Modifier=Modifier,progress:Double?,onLongClick:()->Unit,onClick:()->Unit) {
    var focused by remember(item.cloudId) {mutableStateOf(false)}
    val preview=LocalBrowsePreview.current
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue=if(focused) 1.012f else 1f,animationSpec=androidx.compose.animation.core.tween<Float>(durationMillis=80,easing=androidx.compose.animation.core.LinearOutSlowInEasing),label="myListCardScale")
    Box(modifier.height(posterHeight)
        .graphicsLayer {scaleX=scale;scaleY=scale}
        .contentFocusBorder(18.dp)
        .onFocusChanged {focused=it.isFocused;if(it.isFocused) preview?.invoke(item)}
        .tvPlaybackClick(onClick,onLongClick).clickable(onClick=onClick)
        .clip(RoundedCornerShape(18.dp)).background(Color(0xFF1A1A1A))) {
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
