package com.miflix.native2.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.miflix.native2.data.CarouselFactsRP269
import com.miflix.native2.model.MediaSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * [height] is the space the banner takes in the list. Its artwork covers the whole [screen]: up behind
 * the floating bar and down behind the first row, which is drawn over it.
 */
@Composable
internal fun BruniOFeaturedHero(state: AppState,titles: List<MediaSummary>,height: Dp,screen: Dp,visible: Boolean,focus: FocusRequester,modifier: Modifier=Modifier,onFocused: (Boolean) -> Unit) {
    if(titles.isEmpty()) return
    var index by rememberSaveable { mutableIntStateOf(0) }
    var interacting by remember { mutableStateOf(false) }
    var trailer by remember { mutableStateOf<MediaSummary?>(null) }
    val item=titles[index.coerceIn(titles.indices)]
    LaunchedEffect(visible,interacting,titles.map { it.cloudId }) {
        if(!visible || interacting || titles.size<2) return@LaunchedEffect
        while(true) {
            delay(9_000)
            index=(index+1)%titles.size
        }
    }
    trailer?.let { title -> TitleTrailerRP31(state,title) { trailer=null } }
    var facts by remember(item.cloudId) { mutableStateOf<CarouselFactsRP269?>(null) }
    LaunchedEffect(item.cloudId,visible,state.tmdb.language) {
        if(!visible || item.id<=0) return@LaunchedEffect
        delay(250)
        try { facts=state.tmdb.carouselFactsRP269(item) }
        catch(e:CancellationException) { throw e } catch(_:Exception) { /* keep summary */ }
    }
    val arrive=remember(item.cloudId) { Animatable(0f) }
    LaunchedEffect(arrive) { arrive.animateTo(1f,tween(450)) }
    val themed=ThemeRuntimeRP177.id.isNotBlank()
    Box(modifier.fillMaxWidth().height(height)) {
        Box(Modifier.layout { art,limits ->
                val placed=art.measure(Constraints.fixed(limits.maxWidth,screen.roundToPx()))
                layout(placed.width,0) { placed.place(0,-TvLookRP286.top.roundToPx()) }
            // A theme draws its own page, so the artwork fades into it instead of into black.
            }.then(if(themed) Modifier.mobileFadeRP274(0f to Color.Black,.55f to Color.Black,.9f to Color.Transparent) else Modifier)) {
            Crossfade(item,animationSpec=tween(700),label="brunio-featured-art") { title ->
                LoadingArtworkRP58(title.backdrop ?: title.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            }
            Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
                0f to Bg.copy(alpha=.88f),.26f to Bg.copy(alpha=.72f),.46f to Bg.copy(alpha=.4f),.7f to Color.Transparent)))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to Color.Black.copy(alpha=.6f),.2f to Color.Black.copy(alpha=.12f),.42f to Color.Transparent,
                .68f to Bg.copy(alpha=if(themed) .35f else .72f),.86f to Bg.copy(alpha=if(themed) .4f else 1f))))
        }
        Column(Modifier.align(Alignment.BottomStart).padding(start=TvLookRP286.margin,end=TvLookRP286.margin,bottom=20.dp)) {
            Column(Modifier.graphicsLayer { alpha=arrive.value;translationY=(1f-arrive.value)*10.dp.toPx() }) {
                val size=if(item.title.length<=22) 50.sp else 38.sp
                Text(item.title,color=Color.White,fontSize=size,lineHeight=size*1.06f,fontWeight=FontWeight.SemiBold,letterSpacing=(-.045).em,
                    maxLines=if(item.title.length<=22) 1 else 2,overflow=TextOverflow.Ellipsis,modifier=Modifier.widthIn(max=640.dp))
                val kind=if(item.type=="series") tr("Serie","Series") else tr("Película","Movie")
                Text(listOf(facts?.genre ?: kind,item.year,facts?.duration.orEmpty(),facts?.certificate.orEmpty(),
                    if(item.rating>0) "★ "+String.format(java.util.Locale.US,"%.1f",item.rating) else "").filter { it.isNotBlank() }.joinToString("  ·  "),
                    color=TvLookRP286.ink,fontSize=16.sp,lineHeight=21.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=8.dp))
                if(item.overview.isNotBlank() && height>=240.dp) Text(item.overview,color=TvLookRP286.ink,fontSize=16.sp,lineHeight=22.sp,
                    maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=8.dp).widthIn(max=460.dp))
            }
            Row(Modifier.padding(top=18.dp).onFocusChanged {
                interacting=it.hasFocus
                onFocused(it.hasFocus)
            }.focusGroup(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                TvPillRP286(tr("Reproducir","Play"),"play",Modifier.focusRequester(focus).then(homeReturnFocus("featured:play"))) {
                    state.launch {
                        state.socialAction {
                            state.open(item)
                            if(state.selected?.cloudId==item.cloudId && state.details?.summary?.cloudId==item.cloudId && !state.selectedUpcoming) {
                                if(item.type=="series") state.resumeSeries() else state.playMovie()
                            }
                        }
                    }
                }
                val saved=item.cloudId in state.favorites
                TvPillRP286(tr("Mi lista","My list"),if(saved) "check" else "plus",homeReturnFocus("featured:list").semantics {
                    contentDescription=if(saved) tr("Quitar de Mi lista","Remove from My list") else tr("Añadir a Mi lista","Add to My list")
                }) { state.toggleFavorite(item) }
                if(!state.kidsMode) TvPillRP286(tr("Tráiler","Trailer"),"trailer",homeReturnFocus("featured:trailer")) { trailer=item }
                TvPillRP286(tr("Detalles","Details"),"info",homeReturnFocus("featured:details"),iconOnly=true) { state.launch { state.open(item) } }
            }
        }
    }
}
