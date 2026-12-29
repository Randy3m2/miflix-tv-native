package com.miflix.native2.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

@Composable
internal fun KidsHomeScreen(state: AppState) {
    LaunchedEffect(state.activeProfile.id,state.interfaceLanguage) {
        state.loadKidsHome();state.loadKidsContinue()
    }
    // Deduplicate only the already age-approved candidates.
    val pool=linkedMapOf("continue" to state.kidsContinue.toList(),
        "movies" to state.kidsMovies.toList(),"series" to state.kidsSeries.toList())
    val positionKey="kids:${state.localExtrasScope()}:${state.interfaceLanguage}"
    val position=remember(positionKey) {state.homePositionsRP165.getOrPut(positionKey) {HomePositionRP165()}}
    val initial=com.miflix.native2.data.TvHomeCatalogRP262.allocate(pool,pool.keys.toList())
    val pager=rememberTvPagingRP264(state,position,initial,pool)
    val feed=pager.rows
    AppShell(state,Screen.HOME,{state.screen=it}) {
        LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(top=22.dp,bottom=40.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            item {
                Column(Modifier.padding(horizontal=tvMarginRP286(40.dp)),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(tr("BruniO Infantil","BruniO Kids"),color=Accent,fontSize=32.sp,fontWeight=FontWeight.Black)
                    Text(tr("Historias para los más pequeños","Little viewers. Big adventures."),color=Color.White,fontSize=19.sp)
                    if(state.kidsLoading) Text(tr("Preparando Infantil…","Preparing Kids…"),color=Muted,fontSize=14.sp)
                    if(state.kidsMessage.isNotBlank()) {
                        Text(state.kidsMessage,color=Muted,fontSize=14.sp)
                        FocusButton(tr("Reintentar","Retry")) {state.launch {state.loadKidsHome()} }
                    }
                }
            }
            if("continue" in feed) item(key="kids_continue") {
                SpotlightRail(tr("Seguir viendo","Continue Watching"),feed.getValue("continue"),loadMore={pager.more("continue")},loadingMore="continue" in pager.loading,landscape=true,
                    progressFor={state.progress[it.cloudId]?.percent},onLongClick={state.titleActions(it,true)}) {state.launch {state.open(it)} }
            }
            if("movies" in feed) item(key="kids_movies") {
                SpotlightRail(tr("Películas · Infantil","Movies · Kids"),feed.getValue("movies"),loadMore={pager.more("movies")},loadingMore="movies" in pager.loading) {state.launch {state.open(it)} }
            }
            if("series" in feed) item(key="kids_series") {
                SpotlightRail(tr("Series · Infantil","Series · Kids"),feed.getValue("series"),loadMore={pager.more("series")},loadingMore="series" in pager.loading) {state.launch {state.open(it)} }
            }
            item {
                FocusButton(tr("Mi lista","My List"),modifier=Modifier.padding(horizontal=tvMarginRP286(40.dp))) {state.screen=Screen.MY_LIST}
            }
        }
    }
}
