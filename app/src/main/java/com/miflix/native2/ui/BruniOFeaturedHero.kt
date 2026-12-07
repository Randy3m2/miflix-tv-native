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
            delay(17_000)
            index=(index+1)%titles.size
        }
    }
    val shape=RoundedCornerShape(24.dp)
    Box(Modifier.fillMaxWidth().padding(start=34.dp,end=34.dp,bottom=18.dp).height(height)
        .clip(shape).background(Color(0xFF141414))) {
        Crossfade(item,animationSpec=tween(250),label="brunio-featured-art") { title ->
            LoadingArtworkRP58(title.backdrop ?: title.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to Color(0xE9101010), .42f to Color(0xA4101010), .72f to Color(0x15101010), 1f to Color.Transparent)))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xAE101010)))))
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth(.57f).padding(horizontal=28.dp,vertical=23.dp),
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
                FocusButton(tr("Detalles","Details"),modifier=homeReturnFocus("featured:details")) { state.launch {state.open(item)} }
            }
        }
    }
}
