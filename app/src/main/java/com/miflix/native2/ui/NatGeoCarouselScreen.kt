package com.miflix.native2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.miflix.native2.model.CatalogSection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NatGeoCarouselScreen(state: AppState,onBack: () -> Unit) {
    BackHandler(onBack=onBack)
    val allSections=state.visiblePlatformSections
    val entry=state.platformEntry
    var filter by rememberSaveable(entry) { mutableStateOf("") }
    val options=listOf(
        "" to tr("Todo","All"),
        "nature-latest" to tr("Naturaleza","Nature"),
        "history-latest" to tr("Historia","History"),
        "space-latest" to tr("Espacio","Space"),
        "recent" to tr("Estrenos","New releases"),
        "documentaries" to tr("Documentales","Documentaries"),
        "hidden-gems" to tr("Joyas ocultas","Hidden gems"),
        "quick-watch" to tr("Menos de 90 min","Under 90 min")
    ).filter { (id,_) -> id.isEmpty() || allSections.any { it.id==id } }
    val sections=if(filter.isEmpty()) allSections else allSections.filter { it.id==filter }
    val firstGenre=remember(entry) { FocusRequester() }
    BrowseReturnScope("natgeo-carousel:$entry") {
        AppShell(state,Screen.PLATFORM_DETAIL,{state.screen=it}) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                // Keep room for the next heading and the top edge of its artwork.
                val artHeight = minOf((maxWidth-68.dp)*.28125f,(maxHeight-188.dp).coerceAtLeast(120.dp))
                CompositionLocalProvider(LocalBringIntoViewSpec provides homeVerticalFocusSpec()) {
                    LazyColumn(
                        modifier=Modifier.fillMaxSize(),
                        contentPadding=PaddingValues(horizontal=34.dp,vertical=20.dp),
                        verticalArrangement=Arrangement.spacedBy(20.dp)
                    ) {
                        item(key="natgeo-heading") {
                            Text(tr("NatGeo · Documentales","NatGeo · Documentaries"),color=Color.White,fontSize=26.sp,fontWeight=FontWeight.Bold)
                        }
                        if(options.size>1) item(key="natgeo-genres") {
                            LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                items(options,key={it.first}) { (id,label) ->
                                    val entryModifier=if(id.isEmpty()) Modifier.focusRequester(firstGenre) else Modifier
                                    NatGeoGenreTile(label,filter==id,entryModifier) { filter=id }
                                }
                            }
                            LaunchedEffect(entry) {
                                if(state.platformEntryFocusPending) {
                                    withFrameNanos { }
                                    if(runCatching { firstGenre.requestFocus() }.getOrDefault(false)) state.platformEntryFocusPending=false
                                }
                            }
                        }
                        if(sections.isEmpty()) item(key="natgeo-empty") {
                            Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                                Text(tr("No hay filas de documentales disponibles por el momento.","No documentary shelves are available right now."),color=Muted)
                                FocusButton(tr("Reintentar","Retry")) { state.launch { state.openPlatform("natgeo",state.platformTitle) } }
                            }
                        }
                        items(sections,key={it.id},contentType={"natgeo-shelf"}) { section ->
                            NatGeoCarouselRow(state,section,isFirst=options.size<=1 && section.id==sections.first().id,artHeight=artHeight)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NatGeoGenreTile(label: String,selected: Boolean,modifier: Modifier=Modifier,onSelect: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape=RoundedCornerShape(14.dp)
    val fill=when {
        focused -> Brush.linearGradient(listOf(Color(0xFF33294B),Color(0xFF191A2B)))
        selected -> Brush.linearGradient(listOf(Color(0xFF29233D),Color(0xFF141525)))
        else -> Brush.linearGradient(listOf(Color(0xFF1A1C2C),Color(0xFF10111A)))
    }
    Box(modifier.width(136.dp).height(66.dp)
        .onFocusChanged { focused=it.isFocused }.tvClick(onSelect).clickable(onClick=onSelect)
        .clip(shape).background(fill)
        .border(if(focused) 2.dp else 1.dp,
            if(focused) Color.White else if(selected) Color(0xFFAD98E6) else Color(0x22FFFFFF),shape),
        contentAlignment=Alignment.Center) {
        Text(label,color=if(focused || selected) Color.White else Color(0xFFCCC8D8),
            fontFamily=FontFamily.SansSerif,fontWeight=FontWeight.SemiBold,
            fontSize=15.sp,letterSpacing=.25.sp,maxLines=1,overflow=TextOverflow.Ellipsis,
            modifier=Modifier.padding(horizontal=8.dp))
    }
}

@Composable
private fun NatGeoCarouselRow(state: AppState,section: CatalogSection,isFirst: Boolean,artHeight: Dp) {
    val titles = section.items
    val entry = state.platformEntry
    var index by rememberSaveable(entry) { mutableIntStateOf(0) }
    var focused by remember(entry) { mutableStateOf(false) }
    var preview by remember(entry) { mutableStateOf<Pair<String,String>?>(null) }
    val selected = titles.getOrNull(index)
    val canPreview = focused && state.appForeground && !state.miniPlayer && state.contextTitle == null && !state.kidsMode
    val tileFocus = remember(entry) { FocusRequester() }
    val posterScroll = rememberLazyListState(initialFirstVisibleItemIndex=(index+1).coerceAtMost(titles.size))

    LaunchedEffect(index) {
        if(titles.isNotEmpty() && (posterScroll.firstVisibleItemIndex != index+1 || posterScroll.firstVisibleItemScrollOffset != 0)) {
            posterScroll.animateScrollToItem(index+1)
        }
    }
    LaunchedEffect(selected?.cloudId,canPreview) {
        preview = null
        val title = selected ?: return@LaunchedEffect
        if(!canPreview) return@LaunchedEffect
        coroutineScope {
            val trailer = async {
                try {
                    delay(400)
                    val candidate = state.tmdb.previewTrailers(title).firstOrNull {
                        it.site.equals("YouTube",ignoreCase=true) && it.key.isNotBlank()
                    } ?: return@async null
                    withTimeoutOrNull(12_000) { NativeTrailerResolverRP200.get(candidate.key) }?.let { candidate.key }
                } catch(e: CancellationException) { throw e }
                catch(_: Exception) { null }
            }
            delay(7_000)
            trailer.await()?.let { preview = title.cloudId to it }
        }
    }

    if(selected == null) return
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cardHeight = artHeight
        val cardWidth = minOf(maxWidth * .50f, cardHeight / .5625f)
        val shape = RoundedCornerShape(15.dp)
        var lastMove by remember(entry) { mutableLongStateOf(0) }
        val open = { state.launch { state.open(selected) }; Unit }
        Column(Modifier.fillMaxWidth().align(Alignment.CenterStart),verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Text(section.title,color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                // This is the only focus target in the carousel. Its content changes in place.
                Box(Modifier.width(cardWidth).height(cardHeight)
                    .focusRequester(tileFocus).then(homeReturnFocus("natgeo-featured:${section.id}"))
                    .onFocusChanged {
                        focused = it.isFocused
                        if(focused) state.platformEntryFocusPending = false
                    }
                    .onPreviewKeyEvent { event ->
                        val direction = when(event.key) {
                            Key.DirectionLeft -> -1
                            Key.DirectionRight -> 1
                            else -> return@onPreviewKeyEvent false
                        }
                        if(event.type == KeyEventType.KeyDown) {
                            val time = event.nativeKeyEvent.eventTime
                            if(event.nativeKeyEvent.repeatCount == 0 || time-lastMove >= 115L) {
                                index = (index+direction).coerceIn(titles.indices)
                                lastMove = time
                            }
                        }
                        true
                    }
                    .tvPlaybackClick(open,{ state.titleActions(selected) }).clickable(onClick=open)
                    .semantics { contentDescription=selected.title }
                    .clip(shape).background(Panel)
                    .border(2.dp,if(focused) Color.White else Color(0x55FFFFFF),shape)) {
                    LoadingArtworkRP58(selected.backdrop ?: selected.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                    val video = preview?.takeIf { canPreview && it.first == selected.cloudId }?.second
                    if(video!=null) HomeHeroTrailer(video,Modifier.fillMaxSize()) { preview=null }
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0x6A090A12)))))
                    Text(selected.title,color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold,
                        maxLines=2,overflow=TextOverflow.Ellipsis,
                        modifier=Modifier.align(Alignment.BottomStart).padding(14.dp))
                }
                BoxWithConstraints(Modifier.weight(1f).height(cardHeight)) {
                    // Trailing space keeps the next poster aligned even near the catalog's end.
                    val posterWidth = cardHeight * .65f
                    val trailingSpace = maxWidth
                    LazyRow(state=posterScroll,userScrollEnabled=false,
                        horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        items(titles,key={it.cloudId},contentType={"documentary-poster"}) { item ->
                            Box(Modifier.width(posterWidth).height(cardHeight).clip(shape).background(Panel)) {
                                LoadingArtworkRP58(item.poster ?: item.backdrop,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                            }
                        }
                        item(key="end-of-natgeo") { Spacer(Modifier.width(trailingSpace)) }
                    }
                }
            }
            Column(Modifier.width(cardWidth).heightIn(min=76.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                val kind = if(selected.type=="series") tr("Serie","Series") else tr("Película","Movie")
                Text(listOf(selected.year,kind).filter { it.isNotBlank() }.joinToString(" · "),color=Muted,fontSize=13.sp)
                if(selected.overview.isNotBlank()) Text(selected.overview,color=Color(0xFFE5E3EB),
                    fontSize=14.sp,lineHeight=18.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
            }
        }
        LaunchedEffect(entry,isFirst) {
            if(!isFirst || !state.platformEntryFocusPending) return@LaunchedEffect
            repeat(6) {
                withFrameNanos { }
                if(!state.platformEntryFocusPending || runCatching { tileFocus.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
    }
}
