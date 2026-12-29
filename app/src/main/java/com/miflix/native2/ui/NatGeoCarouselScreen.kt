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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
import com.miflix.native2.data.LiteEdition
import com.miflix.native2.model.MediaSummary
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
                        contentPadding=PaddingValues(horizontal=tvMarginRP286(34.dp),vertical=20.dp),
                        verticalArrangement=Arrangement.spacedBy(20.dp)
                    ) {
                        item(key="natgeo-heading") {
                            Text(tr("NatGeo · Documentales","NatGeo · Documentaries"),color=Color.White,fontSize=26.sp,fontWeight=FontWeight.Bold)
                        }
                        if(options.size>1) item(key="natgeo-genres") {
                            LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                items(options,key={it.first}) { (id,label) ->
                                    val entryModifier=if(id.isEmpty()) Modifier.focusRequester(firstGenre) else Modifier
                                    BruniOCategoryTile(label,filter==id,entryModifier) { filter=id }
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
                            ContentCarouselRow(state,section.id,section.title,section.items,artHeight=artHeight,
                                rankFor={ section.ranks[it.cloudId] },
                                requestInitialFocus=options.size<=1 && section.id==sections.first().id && state.platformEntryFocusPending,
                                onFocused={ state.platformEntryFocusPending=false },
                                onLongClick={ state.titleActions(it) },
                                onClick={ item -> state.launch { state.open(item) } })
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BruniOCategoryTile(label: String,selected: Boolean,modifier: Modifier=Modifier,onSelect: () -> Unit) {
    if(TvSkinRP287.on) {TvTextTabRP287(label,selected,modifier,onClick=onSelect);return}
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

internal val LocalContentCarouselState=staticCompositionLocalOf<AppState?> { null }
internal val LocalContentTrailerAllowed=staticCompositionLocalOf { true }

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
internal fun ContentCarouselRow(
    state: AppState, shelfId: String, title: String, titles: List<MediaSummary>,
    artHeight: Dp = Dp.Unspecified, modifier: Modifier = Modifier,
    progressFor: (MediaSummary) -> Double? = { null },
    rankFor: (MediaSummary) -> Int? = { null },
    awardFor: (MediaSummary) -> String? = { null }, eyebrow: String? = null,
    entryFocus: FocusRequester? = null, requestInitialFocus: Boolean = false, allowTrailer: Boolean = true,
    onFocused: () -> Unit = {},
    onLongClick: ((MediaSummary) -> Unit)? = null,
    loadMore: (() -> Unit)? = null, loadingMore: Boolean = false, keepLoadCardUntilRight: Boolean = false,
    onClick: (MediaSummary) -> Unit
) {
    if(titles.isEmpty()) return
    var savedIndex by rememberSaveable(shelfId) { mutableIntStateOf(0) }
    var loadingSlot by rememberSaveable(shelfId) { mutableIntStateOf(-1) }
    val waiting=loadingSlot in 1..titles.size && savedIndex==loadingSlot
    LaunchedEffect(waiting,loadingMore,loadMore!=null,titles.size) {
        if(waiting && !loadingMore && loadMore==null && titles.size==loadingSlot) {
            savedIndex=titles.lastIndex
            loadingSlot=-1
        }
    }
    val rowTitles=if(waiting) titles.take(loadingSlot) else titles
    val resumeOrder=if(shelfId=="continue") rowTitles.map {it.cloudId} else null
    var resumeAnchor by rememberSaveable(shelfId) {mutableStateOf<String?>(null)}
    val index=if(resumeOrder!=null && resumeAnchor!=null) {
        resumeIndexRP264(resumeOrder,resumeAnchor,savedIndex)
    } else savedIndex.coerceIn(0, if(loadMore!=null || waiting) rowTitles.size else rowTitles.lastIndex)
    var focused by remember(shelfId) { mutableStateOf(false) }
    var preview by remember(shelfId) { mutableStateOf<Pair<String,String>?>(null) }
    val selected = rowTitles.getOrNull(index)
    if(resumeOrder!=null) SideEffect {
        savedIndex=index
        resumeAnchor=selected?.cloudId
    }
    val loadLabel=if(loadingMore) tr("Cargando…","Loading…") else if(waiting && titles.size>rowTitles.size) tr("Más títulos →","More titles →") else tr("Cargar más","Load more")
    val canPreview = !LiteEdition.enabled && selected!=null && allowTrailer && LocalContentTrailerAllowed.current && focused && state.appForeground && !state.miniPlayer && state.contextTitle == null && !state.kidsMode
    val locale=state.tmdb.language
    var facts by remember(selected?.cloudId,locale) {mutableStateOf<com.miflix.native2.data.CarouselFactsRP269?>(null)}
    LaunchedEffect(selected?.cloudId,focused,locale) {
        if(!LiteEdition.enabled && selected!=null && focused && selected.id>0) {
            // Its text only shows once the card opens, so a moving remote starts no requests.
            delay(if(state.compactCardsRP264) 190 else 450)
            try {facts=state.tmdb.carouselFactsRP269(selected)}
            catch(e:CancellationException) {throw e} catch(_:Exception) { /* keep summary */ }
        }
    }
    val tags=selected?.let {item ->
        listOfNotNull(if(item.type=="series") tr("Serie","Series") else tr("Película","Movie"),
            facts?.genre,item.year,facts?.duration,facts?.certificate).filter {it.isNotBlank()}.joinToString("  •  ")
    }
    val badge=selected?.let {item ->
        awardFor(item) ?: (if(LiteEdition.enabled) null else com.miflix.native2.data.AwardSelections.label(item.id,item.type,tr("es","en")=="es"))
            ?: LocalCardFreshness.current(item)
            ?: if(item.rating>0) "★  ${"%.1f".format(item.rating)}" else facts?.genre ?: item.year
    }
    val localFocus = remember(shelfId) { FocusRequester() }
    val tileFocus = entryFocus ?: localFocus
    val compact=state.compactCardsRP264 && !state.kidsMode && !state.easyModeRP79
    val cinema=(LocalTvCinemaRP286.current || TvSkinRP287.on) && !compact
    val resumeStrip=cinema && resumeOrder!=null
    // A keyed LazyRow otherwise follows the previous first visible poster when a card is
    // removed. That poster may now be the featured card itself, even after a same-size refill.
    // The redesigned rail holds every poster and glides under the marker; the previous look keeps the selected one apart.
    val rest=if(cinema) index else index+1
    @OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    val posterScroll = remember(resumeOrder) {LazyListState(androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow(aheadFraction=.3f,behindFraction=.15f),rest,0)}
    val glide=remember(posterScroll) {TvGlideRP297()}

    // A page can replace the trailing spacer without changing the selected index.
    LaunchedEffect(shelfId,rowTitles.size,loadMore!=null,compact,posterScroll) {
        if(compact || resumeStrip) return@LaunchedEffect
        posterScroll.scrollToItem(rest)
    }
    LaunchedEffect(index,compact,posterScroll) {
        if(compact || resumeStrip) return@LaunchedEffect
        if(titles.isNotEmpty() && (posterScroll.firstVisibleItemIndex != rest || posterScroll.firstVisibleItemScrollOffset != 0)) {
            if(LiteEdition.enabled) posterScroll.scrollToItem(rest) else if(cinema) glide.to(posterScroll,rest) else posterScroll.animateScrollToItem(rest)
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

    val defaultHold = onLongClick ?: LocalTitleActions.current
    val publishFocus = LocalPosterFocusRP200.current
    val currentTitle by rememberUpdatedState(selected)
    val page=LocalTvPageRP297.current
    val alone=cinema && !resumeStrip && page!=Dp.Unspecified
    BoxWithConstraints(modifier.fillMaxWidth().then(if(alone) Modifier.heightIn(min=page-16.dp) else Modifier)) {
        val railWidth=maxWidth
        val cardHeight = if(artHeight != Dp.Unspecified) artHeight else (maxWidth * .28125f).coerceAtMost(260.dp)
        val cardWidth = minOf(maxWidth * .50f, cardHeight / .5625f)
        val shape = RoundedCornerShape(15.dp)
        var lastMove by remember(shelfId) { mutableLongStateOf(0) }
        val open: () -> Unit = {
            if(selected!=null) onClick(selected)
            else if(!loadingMore && waiting && titles.size>rowTitles.size) loadingSlot=-1
            else if(!loadingMore) {
                if(keepLoadCardUntilRight) loadingSlot=index
                loadMore?.invoke()
            }
        }
        // Both layouts keep one stable focus target when a page appends or artwork changes.
        val controller=Modifier
                    .focusRequester(tileFocus).then(homeReturnFocus("content-featured:$shelfId"))
                    .onFocusChanged {
                        if(focused!=it.isFocused) {
                            focused=it.isFocused
                            currentTitle?.let { publishFocus?.invoke(it,focused) }
                            if(focused) onFocused()
                        }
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
                                if(waiting && direction>0) {
                                    if(!loadingMore && titles.size>loadingSlot && event.nativeKeyEvent.repeatCount==0) loadingSlot=-1
                                } else {
                                    if(waiting) loadingSlot=-1
                                    savedIndex = (index+direction).coerceIn(0,if(loadMore!=null) titles.size else titles.lastIndex)
                                    if(resumeOrder!=null) resumeAnchor=resumeOrder.getOrNull(savedIndex)
                                }
                                lastMove = time
                            }
                        }
                        true
                    }
                    .then(if(defaultHold==null || selected==null) Modifier.tvClick(open) else Modifier.tvPlaybackClick(open,{defaultHold(selected)}))
                    // The outline marks focus. The default shading would darken only part of an open card.
                    .then(if(cinema) Modifier.clickable(null,null,onClick=open) else Modifier.clickable(onClick=open))
                    .semantics { contentDescription=selected?.title ?: loadLabel }
        Column(Modifier.fillMaxWidth().align(if(alone) Alignment.TopStart else Alignment.CenterStart),verticalArrangement=Arrangement.spacedBy(if(compact) 5.dp else 10.dp)) {
            if(eyebrow!=null && !cinema) Text(eyebrow,color=Accent,fontSize=11.sp,fontWeight=FontWeight.Bold)
            if(title.isNotBlank()) Text(title,color=Color.White,fontSize=if(compact) 18.sp else 22.sp,lineHeight=if(compact) 23.sp else 29.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
            if(cinema) {
                val video=preview?.takeIf {canPreview && it.first==selected?.cloudId}?.second
                if(resumeStrip) TvResumeRailRP286(controller,rowTitles,index,focused,railWidth,loadMore!=null || waiting,loadLabel,resumeOrder,
                    {state.progress[it.cloudId]},video) {preview=null}
                else TvOpenRailRP286(controller,rowTitles,index,focused,railWidth,loadMore!=null || waiting,loadLabel,posterScroll,
                    progressFor,rankFor,tags.orEmpty().replace("  •  ","  ·  "),badge,video) {preview=null}
            } else if(compact) {
                val columns=compactColumnsRP264(railWidth.value)
                val cell=(railWidth-8.dp*(columns-1))/columns
                val slot=compactStartRP264(index,columns,rowTitles.size,loadMore!=null || waiting)
                val grid=remember(resumeOrder) {LazyListState(slot)}
                LaunchedEffect(slot,index,rowTitles.size,grid) {grid.scrollToItem(slot)}
                LazyRow(Modifier.fillMaxWidth().height(cell*1.45f).then(controller),state=grid,
                    userScrollEnabled=false,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    items(rowTitles.size,key={rowTitles[it].cloudId}) {i ->
                        val item=rowTitles[i]
                        val active=focused && index==i
                        Box(Modifier.width(cell).fillMaxHeight().clip(shape).background(Panel)
                            .border(if(active) 3.dp else 1.dp,if(active) Color.White else Color(0x24FFFFFF),shape)
                            .padding(3.dp).clip(RoundedCornerShape(12.dp))) {
                            LoadingArtworkRP58(item.poster ?: item.backdrop,item.title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                            val video=preview?.takeIf {active && canPreview && it.first==item.cloudId}?.second
                            if(video!=null) HomeHeroTrailer(video,Modifier.fillMaxSize()) {preview=null}
                            if(active && video==null && !badge.isNullOrBlank()) {
                                CarouselBadgeRP269(badge,Modifier.align(Alignment.TopEnd).padding(5.dp).widthIn(max=cell-10.dp))
                            }
                            if(video==null && (active || progressFor(item)!=null)) {
                                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xDC090A12)))))
                                Text(item.title,color=Color.White,fontWeight=FontWeight.Bold,fontSize=12.sp,lineHeight=14.sp,
                                    maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.BottomStart).padding(7.dp))
                            }
                            if(video==null && !active) rankFor(item)?.let {rank ->
                                Text(rank.toString(),color=Color.White,fontSize=17.sp,fontWeight=FontWeight.Black,
                                    modifier=Modifier.padding(5.dp).background(Color(0xB0090812),RoundedCornerShape(6.dp)).padding(horizontal=5.dp))
                            }
                            progressFor(item)?.takeIf {it>0.0 && it<100.0}?.let {progress ->
                                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth((progress/100).toFloat()).height(3.dp).background(Accent))
                            }
                        }
                    }
                    if(loadMore!=null || waiting) item(key="load-more") {
                        val active=focused && selected==null
                        Box(Modifier.width(cell).fillMaxHeight().clip(shape).background(Panel)
                            .border(if(active) 3.dp else 1.dp,if(active) Color.White else Color(0x55FFFFFF),shape).padding(8.dp),
                            contentAlignment=Alignment.Center) {
                            Text("+  "+loadLabel,color=Color.White,fontSize=14.sp,fontWeight=FontWeight.Bold)
                        }
                    }
                }
                val details=selected?.let { "${it.title}   ·   $tags" }
                Text(if(focused) details ?: loadLabel else "",modifier=Modifier.height(20.dp),color=Muted,
                    fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                Text(if(focused) selected?.overview.orEmpty() else "",modifier=Modifier.height(34.dp),
                    fontSize=12.sp,lineHeight=16.sp,maxLines=2,color=Color(0xFFE5E3EB),overflow=TextOverflow.Ellipsis)
            } else {
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                // This is the only focus target in the carousel. Its content changes in place.
                Box(Modifier.width(cardWidth).height(cardHeight).then(controller)
                    .clip(shape).background(Panel)
                    .border(2.dp,if(focused) Color.White else Color(0x55FFFFFF),shape)) {
                    if(selected==null) {
                        Text("+  "+loadLabel,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.align(Alignment.Center))
                    } else {
                        key(selected.cloudId) {
                            LoadingArtworkRP58(selected.backdrop ?: selected.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                        }
                        val video = preview?.takeIf { canPreview && it.first == selected.cloudId }?.second
                        if(video!=null) HomeHeroTrailer(video,Modifier.fillMaxSize()) { preview=null }
                        if(video==null) {
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0x6A090A12)))))
                        rankFor(selected)?.let { rank ->
                            Text(rank.toString(),color=Color.White,fontSize=30.sp,fontWeight=FontWeight.Black,
                                modifier=Modifier.align(Alignment.TopStart).padding(10.dp))
                        }
                        progressFor(selected)?.takeIf { it>0.0 && it<100.0 }?.let { progress ->
                            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth((progress/100).toFloat().coerceIn(0f,1f))
                                .height(3.dp).background(Accent))
                        }
                        Text(selected.title,color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold,
                            maxLines=2,overflow=TextOverflow.Ellipsis,
                            modifier=Modifier.align(Alignment.BottomStart).widthIn(max=cardWidth*.64f).padding(14.dp))
                        if(!badge.isNullOrBlank()) CarouselBadgeRP269(badge,Modifier.align(Alignment.BottomEnd)
                            .padding(end=12.dp,bottom=14.dp).widthIn(max=cardWidth*.34f))
                        }
                    }
                }
                BoxWithConstraints(Modifier.weight(1f).height(cardHeight)) {
                    // Trailing space keeps the next poster aligned even near the catalog's end.
                    val posterWidth = cardHeight * .65f
                    val trailingSpace = maxWidth
                    LazyRow(state=posterScroll,userScrollEnabled=false,
                        horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        items(rowTitles,key={it.cloudId},contentType={"documentary-poster"}) { item ->
                            Box(Modifier.width(posterWidth).height(cardHeight).clip(shape).background(Panel)
                                .then(if(resumeOrder!=null) Modifier.testTag("resume-side:${item.cloudId}") else Modifier)) {
                                LoadingArtworkRP58(item.poster ?: item.backdrop,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                                rankFor(item)?.let {rank ->
                                    Text(rank.toString(),color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Black,
                                        modifier=Modifier.align(Alignment.TopStart).padding(6.dp)
                                            .background(Color(0xA3090812),RoundedCornerShape(7.dp)).padding(horizontal=7.dp))
                                }
                            }
                        }
                        if(loadMore!=null || waiting) item(key="load-more") {
                            Box(Modifier.width(posterWidth).height(cardHeight).clip(shape).background(Panel).padding(8.dp),
                                contentAlignment=Alignment.Center) {
                                Text("+  "+loadLabel,color=Color.White,fontSize=13.sp,fontWeight=FontWeight.SemiBold)
                            }
                        }
                        item(key="end-of-natgeo") { Spacer(Modifier.width(trailingSpace)) }
                    }
                }
            }
            if(selected==null) Spacer(Modifier.height(78.dp))
            else Column(Modifier.width(cardWidth).height(78.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(tags.orEmpty(),color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=13.sp,
                    lineHeight=17.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                if(selected.overview.isNotBlank()) Text(selected.overview,color=Color(0xFFE5E3EB),
                    fontSize=14.sp,lineHeight=18.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
            }
            }
        }
        val inputMode=androidx.compose.ui.platform.LocalInputModeManager.current
        val mobile=LocalMobileBrunioRP133.current
        LaunchedEffect(shelfId,requestInitialFocus,compact) {
            if(!requestInitialFocus) return@LaunchedEffect
            if(!mobile) inputMode.requestInputMode(androidx.compose.ui.input.InputMode.Keyboard)
            repeat(6) {
                withFrameNanos { }
                if(runCatching { tileFocus.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
    }
}

/** Keep a surviving selection. If it was dismissed choose its successor, or the previous last card. */
internal fun resumeIndexRP264(ids:List<String>,anchor:String?,slot:Int):Int {
    val found=ids.indexOf(anchor)
    return if(found>=0) found else slot.coerceIn(0,ids.lastIndex.coerceAtLeast(0))
}

internal fun compactColumnsRP264(width:Float)=(width/105f).toInt().coerceIn(5,12)

internal fun compactStartRP264(index:Int,columns:Int,titles:Int,hasMore:Boolean):Int {
    val lastStart=(titles+(if(hasMore) 1 else 0)-columns).coerceAtLeast(0)
    return (index-columns+2).coerceIn(0,lastStart)
}

@Composable
private fun CarouselBadgeRP269(label:String,modifier:Modifier) {
    Text(label,modifier.background(Color(0xDD11141C),RoundedCornerShape(6.dp)).padding(horizontal=7.dp,vertical=4.dp),
        color=Color(0xFFFFE4A1),fontSize=11.sp,lineHeight=14.sp,fontWeight=FontWeight.SemiBold,
        maxLines=2,overflow=TextOverflow.Ellipsis)
}
