package com.miflix.native2.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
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
import kotlinx.coroutines.delay

@Composable
internal fun BruniOFeaturedHero(state: AppState,titles: List<MediaSummary>,height: Dp,visible: Boolean,focus: FocusRequester,onFocused: (Boolean) -> Unit) {
    if(titles.isEmpty()) return
    var index by rememberSaveable { mutableIntStateOf(0) }
    var interacting by remember { mutableStateOf(false) }
    val item=titles[index.coerceIn(titles.indices)]
    LaunchedEffect(visible,interacting,titles.map { it.cloudId }) {
        if(!visible || interacting || titles.size<2) return@LaunchedEffect
        while(true) {
            delay(9_000)
            index=(index+1)%titles.size
        }
    }
    Box(Modifier.fillMaxWidth().padding(bottom=10.dp).height(height).background(Bg)) {
        Crossfade(item,animationSpec=tween(250),label="brunio-featured-art") { title ->
            LoadingArtworkRP58(title.backdrop ?: title.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to Bg, .44f to Color(0x96050509), .74f to Color.Transparent, 1f to Bg.copy(alpha=.36f))))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Bg, .18f to Color.Transparent, .58f to Color.Transparent, 1f to Bg)))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(.57f).padding(horizontal=36.dp,vertical=18.dp),
            verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text(item.title,color=Color.White,fontSize=34.sp,lineHeight=38.sp,fontWeight=FontWeight.Black,maxLines=2,overflow=TextOverflow.Ellipsis)
            val kind=if(item.type=="series") tr("Serie","Series") else tr("Película","Movie")
            Text(listOf(kind,item.year).filter { it.isNotBlank() }.joinToString(" · "),color=Color(0xFFE6E6E6),fontSize=14.sp)
            Row(Modifier.onFocusChanged {
                interacting=it.hasFocus
                onFocused(it.hasFocus)
            }.focusGroup(),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                FocusButton(tr("▶  Reproducir","▶  Play"),modifier=Modifier.focusRequester(focus).then(homeReturnFocus("featured:play")),primary=true) {
                    state.launch {
                        state.socialAction {
                            state.open(item)
                            if(state.selected?.cloudId==item.cloudId && state.details?.summary?.cloudId==item.cloudId && !state.selectedUpcoming) {
                                if(item.type=="series") state.resumeSeries() else state.playMovie()
                            }
                        }
                    }
                }
                val info=tr("Detalles","Details")
                FocusButton("ⓘ",modifier=homeReturnFocus("featured:details").semantics {contentDescription=info},
                    horizontalPadding=14.dp) { state.launch {state.open(item)} }
            }
        }
    }
}
