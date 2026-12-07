package com.miflix.native2.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.miflix.native2.model.MediaSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

@Composable
internal fun BruniOFeaturedHero(state: AppState,titles: List<MediaSummary>,height: Dp,visible: Boolean) {
    if(titles.isEmpty()) return
    var index by rememberSaveable { mutableIntStateOf(0) }
    var playingFocused by remember { mutableStateOf(false) }
    var detailsFocused by remember { mutableStateOf(false) }
    var trailer by remember { mutableStateOf<Pair<String,String>?>(null) }
    val item=titles[index.coerceIn(titles.indices)]
    val interacting=playingFocused || detailsFocused
    LaunchedEffect(visible,interacting,titles.map { it.cloudId }) {
        if(!visible || interacting || titles.size<2) return@LaunchedEffect
        while(true) {
            delay(17_000)
            index=(index+1)%titles.size
        }
    }
    LaunchedEffect(visible,item.cloudId) {
        trailer=null
        if(!visible || state.kidsMode) return@LaunchedEffect
        coroutineScope {
            val video=async {
                try {
                    state.tmdb.previewTrailers(item).firstOrNull { it.site.equals("YouTube",true) && it.key.isNotBlank() }?.key
                } catch(e: CancellationException) { throw e }
                catch(_: Exception) { null }
            }
            delay(7_000)
            video.await()?.let { trailer=item.cloudId to it }
        }
    }
    val shape=RoundedCornerShape(24.dp)
    Box(Modifier.fillMaxWidth().padding(start=34.dp,end=34.dp,bottom=18.dp).height(height)
        .clip(shape).background(Color(0xFF141222)).border(1.dp,Color(0x668D79B8),shape)) {
        Crossfade(item,animationSpec=tween(250),label="brunio-featured-art") { title ->
            LoadingArtworkRP58(title.backdrop ?: title.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        }
        val video=trailer?.takeIf { visible && it.first==item.cloudId }?.second
        if(video!=null) HomeHeroTrailer(video,Modifier.align(Alignment.CenterEnd).fillMaxWidth(.72f).fillMaxHeight()) { trailer=null }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to Color(0xE9141024), .42f to Color(0xA4141024), .72f to Color(0x15141024), 1f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xAE100D19)))))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(.57f).padding(horizontal=28.dp,vertical=23.dp),
            verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(tr("Destacado de BruniO","BruniO Spotlight"),color=Color(0xFFE2CEF9),fontSize=13.sp,fontWeight=FontWeight.Bold)
            Text(item.title,color=Color.White,fontSize=34.sp,lineHeight=38.sp,fontWeight=FontWeight.Black,maxLines=2,overflow=TextOverflow.Ellipsis)
            val kind=if(item.type=="series") tr("Serie","Series") else tr("Película","Movie")
            Text(listOf(kind,item.year).filter { it.isNotBlank() }.joinToString(" · "),color=Color(0xFFE6DFEC),fontSize=14.sp)
            Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                FocusButton(tr("▶  Reproducir","▶  Play"),primary=true,onFocused={playingFocused=it}) {
                    state.launch {
                        state.socialAction {
                            state.open(item)
                            if(state.selected?.cloudId==item.cloudId && state.details?.summary?.cloudId==item.cloudId && !state.selectedUpcoming) {
                                if(item.type=="series") state.resumeSeries() else state.playMovie()
                            }
                        }
                    }
                }
                FocusButton(tr("Detalles","Details"),onFocused={detailsFocused=it}) { state.launch {state.open(item)} }
            }
        }
    }
}
