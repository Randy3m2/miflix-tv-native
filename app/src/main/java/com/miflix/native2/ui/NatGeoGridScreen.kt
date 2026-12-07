package com.miflix.native2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.miflix.native2.model.MediaSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

@Composable
internal fun NatGeoGridScreen(state: AppState, onBack: () -> Unit) {
    BackHandler(onBack=onBack)
    val titles = state.natGeoGridTitles
    val entry = state.platformEntry
    val grid = rememberLazyGridState()
    val firstCard = remember(entry) { FocusRequester() }
    var selectedId by rememberSaveable(entry) { mutableStateOf(titles.firstOrNull()?.cloudId) }
    var focusedId by remember(entry) { mutableStateOf<String?>(null) }
    var preview by remember(entry) { mutableStateOf<Pair<String,String>?>(null) }
    val selected = titles.firstOrNull { it.cloudId == selectedId } ?: titles.firstOrNull()
    val canPreview = state.appForeground && !state.miniPlayer && state.contextTitle == null && !state.kidsMode

    LaunchedEffect(focusedId,canPreview) {
        preview = null
        val id = focusedId ?: return@LaunchedEffect
        val title = titles.firstOrNull { it.cloudId == id } ?: return@LaunchedEffect
        if(!canPreview) return@LaunchedEffect
        coroutineScope {
            val trailer = async {
                try {
                    // A brief debounce keeps rapid D-pad moves from starting unnecessary requests.
                    delay(400)
                    val candidate = state.tmdb.previewTrailers(title).firstOrNull {
                        it.site.equals("YouTube",ignoreCase=true) && it.key.isNotBlank()
                    } ?: return@async null
                    withTimeoutOrNull(12_000) { NativeTrailerResolverRP200.get(candidate.key) }
                        ?.let { candidate.key }
                } catch(e: CancellationException) { throw e }
                catch(_: Exception) { null }
            }
            delay(7_000)
            val video = trailer.await()
            if(video != null && focusedId == id) preview = id to video
        }
    }

    BrowseReturnScope("natgeo-grid:$entry") {
        AppShell(state,Screen.PLATFORM_DETAIL,{state.screen=it}) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val heroHeight = (maxHeight * .49f).coerceIn(190.dp,330.dp)
                Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    NatGeoGridHero(selected,heroHeight,preview?.takeIf { canPreview && it.first == focusedId }?.second,
                        onFinished={ preview=null })
                    if(titles.isEmpty()) {
                        Text(tr("No se pudieron cargar los documentales.","Documentaries could not be loaded."),
                            color=Muted,modifier=Modifier.padding(horizontal=34.dp))
                        FocusButton(tr("Reintentar","Retry"),modifier=Modifier.padding(horizontal=34.dp)) {
                            state.launch { state.openPlatform("natgeo",state.platformTitle) }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns=GridCells.Adaptive(175.dp),state=grid,
                            modifier=Modifier.weight(1f).fillMaxWidth(),
                            contentPadding=PaddingValues(start=34.dp,end=34.dp,top=4.dp,bottom=32.dp),
                            horizontalArrangement=Arrangement.spacedBy(12.dp),
                            verticalArrangement=Arrangement.spacedBy(12.dp)
                        ) {
                            items(titles,key={it.cloudId},contentType={"documentary"}) { item ->
                                val entryModifier = if(item.cloudId == titles.first().cloudId) Modifier.focusRequester(firstCard) else Modifier
                                NatGeoGridCard(item,entryModifier.then(homeReturnFocus("natgeo:${item.cloudId}")),
                                    onFocused={ focused ->
                                        if(focused) {
                                            selectedId = item.cloudId
                                            focusedId = item.cloudId
                                            state.platformEntryFocusPending = false
                                        } else if(focusedId == item.cloudId) {
                                            focusedId = null
                                        }
                                    },
                                    onHold={ state.titleActions(item) },
                                    onClick={ state.launch { state.open(item) } })
                            }
                        }
                    }
                }
            }
            LaunchedEffect(entry,titles.isNotEmpty()) {
                if(!state.platformEntryFocusPending || titles.isEmpty()) return@LaunchedEffect
                grid.scrollToItem(0)
                repeat(8) {
                    withFrameNanos { }
                    if(!state.platformEntryFocusPending || runCatching { firstCard.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
                }
            }
        }
    }
}

@Composable
private fun NatGeoGridHero(item: MediaSummary?, height: androidx.compose.ui.unit.Dp, video: String?, onFinished: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(Modifier.fillMaxWidth().padding(horizontal=34.dp).height(height).clip(shape)
        .background(Color(0xFF10121E)).border(1.dp,Color.White.copy(alpha=.17f),shape)) {
        val visual = Modifier.align(Alignment.CenterEnd).fillMaxWidth(.69f).fillMaxHeight()
        LoadingArtworkRP58(item?.backdrop ?: item?.poster,null,visual,contentScale=ContentScale.Crop)
        if(video != null) HomeHeroTrailer(video,visual,onFinished)
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to Color(0xFF10121E), .30f to Color(0xF210121E), .58f to Color(0x5610121E), 1f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0x5510121E)))))
        Column(Modifier.align(Alignment.CenterStart).fillMaxWidth(.48f).padding(horizontal=24.dp,vertical=12.dp),
            verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(tr("NatGeo · Documentales","NatGeo · Documentaries"),color=Color(0xFFF9D56A),fontSize=13.sp,fontWeight=FontWeight.Bold)
            if(item != null) {
                Text(item.title,color=Color.White,fontSize=32.sp,lineHeight=36.sp,fontWeight=FontWeight.Black,
                    maxLines=2,overflow=TextOverflow.Ellipsis)
                val kind = if(item.type=="series") tr("Serie","Series") else tr("Película","Movie")
                Text(listOf(item.year,kind).filter { it.isNotBlank() }.joinToString(" · "),color=Color(0xFFDBDAE4),fontSize=14.sp)
                if(item.overview.isNotBlank()) Text(item.overview,color=Color(0xFFE5E3EB),fontSize=14.sp,lineHeight=18.sp,
                    maxLines=3,overflow=TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun NatGeoGridCard(
    item: MediaSummary, modifier: Modifier, onFocused: (Boolean) -> Unit, onHold: () -> Unit,onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    var focused by remember(item.cloudId) { mutableStateOf(false) }
    Box(modifier.fillMaxWidth().aspectRatio(1.78f)
        .onFocusChanged { if(focused != it.isFocused) { focused = it.isFocused; onFocused(focused) } }
        .tvPlaybackClick(onClick,onHold).clickable(onClick=onClick)
        .clip(shape).background(Panel).border(2.dp,if(focused) Color.White else Color.Transparent,shape)) {
        LoadingArtworkRP58(item.backdrop ?: item.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xDB090A12)))))
        Text(item.title,modifier=Modifier.align(Alignment.BottomStart).padding(horizontal=10.dp,vertical=8.dp),
            color=Color.White,fontSize=14.sp,lineHeight=17.sp,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis)
    }
}
