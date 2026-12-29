@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.miflix.native2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text

@Composable
internal fun MobileAppRP133(state:AppState,destination:Screen) {
    val primary=listOf(Screen.HOME,Screen.SEARCH,Screen.LIVE_TV,Screen.FRIENDS,Screen.MY_LIST,Screen.DOWNLOADS)
    BackHandler(destination !in listOf(Screen.HOME,Screen.PLAYER,Screen.MULTIVIEW)) {
        state.screen=when(destination) {
            Screen.DETAILS -> state.detailsReturnScreen
            Screen.PLATFORM_DETAIL -> state.platformReturnScreen
            Screen.GENRE_DETAIL -> genreReturnRP276(state)
            else -> Screen.HOME
        }
    }
    var collectionsRP276 by rememberSaveable {mutableStateOf(false)}
    var castRP291 by remember {mutableStateOf(false)}
    val openCastRP291={castRP291=true}
    val contextRP291=androidx.compose.ui.platform.LocalContext.current.applicationContext
    val ownerRP291=state.localExtrasScope()
    remember(ownerRP291) {OfflineModeRP291.load(contextRP291,ownerRP291);ownerRP291}
    val offlineRP291=OfflineModeRP291.active(state)
    val textStyleRP274=LocalTextStyle.current.copy(fontFamily=rememberMobileFontRP274())
    val chromeRP274=destination !in listOf(Screen.PLAYER,Screen.MULTIVIEW)
    // The keyboard needs the room: the floating bar returns when it closes.
    val dockRP274=chromeRP274 && !WindowInsets.isImeVisible
    // Catalog pages keep the classic column; every other page draws edge to edge with its own header.
    val columnRP278=destination in listOf(Screen.PLATFORM_DETAIL,Screen.FRANCHISE,Screen.GENRE_DETAIL,Screen.COLLECTION_DETAIL,Screen.YEAR_DETAIL,Screen.DIRECTOR_DETAIL,Screen.MOVIES,Screen.SERIES,Screen.MULTIVIEW,Screen.PLAYER,Screen.SPLASH)
    CompositionLocalProvider(LocalTextStyle provides textStyleRP274) {
    Box(Modifier.fillMaxSize().themePageRP186(mobile=true)) {
        // Only the page moves. The bar below keeps its place and carries its marker across.
        Box(Modifier.fillMaxSize().mobilePageRP285(destination)) {
        if(destination==Screen.HOME) {if(offlineRP291) MobileOfflineHomeRP291(state,openCastRP291) else MobileHomeRP133(state,openCastRP291)}
        else if(destination==Screen.DETAILS) MobileDetailsRP133(state)
        else if(destination==Screen.SEARCH) {if(offlineRP291) MobileOfflineSearchRP291(state,openCastRP291) else MobileSearchRP133(state,openCastRP291)}
        else if(destination==Screen.MY_LIST || destination==Screen.DOWNLOADS) MobileLibraryRP276(state,destination,collectionsRP276,{collectionsRP276=it},openCastRP291,offlineRP291)
        else if(destination==Screen.LIVE_TV || destination==Screen.LIDOM) MobileLiveRP133(state,initial=if(destination==Screen.LIDOM) "LIDOM" else "TV",
            back=if(destination==Screen.LIDOM) ({state.screen=Screen.HOME}) else null,remote=openCastRP291)
        else if(destination==Screen.FRIENDS || destination==Screen.WATCH_PARTY) MobileFriendsRP133(state,openCastRP291)
        else if(destination==Screen.CALENDAR) MobileCalendarRP133(state)
        else if(destination==Screen.PROFILES) MobileProfilesRP133(state)
        else if(destination==Screen.NOTIFICATIONS) MobileNotificationsRP133(state)
        else if(!columnRP278) MobileSettingsRP133(state) {}
        else Column(Modifier.fillMaxSize().safeDrawingPadding().padding(bottom=if(dockRP274) MobileLookRP274.dockSpace else 0.dp)) {
            if(chromeRP274) {
                MobileTopBarRP274(state,back=if(destination in primary) null else ({state.screen=when(destination) {Screen.PLATFORM_DETAIL->state.platformReturnScreen;Screen.GENRE_DETAIL->genreReturnRP276(state);else->Screen.HOME}}),remote=openCastRP291)
            }
            // Catalog pages keep 16 dp at their sides; a tablet adds what is missing to reach its margin.
            val gutter=if(chromeRP274 && mobileTabletRP280()) mobileMarginRP280()-16.dp else 0.dp
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal=gutter)) {
                when(destination) {
                    Screen.PLATFORM_DETAIL->MobilePlatformRP133(state)
                    Screen.FRANCHISE->MobileFranchiseRP133(state)
                    Screen.GENRE_DETAIL->MobileCatalogGridRP133(state,state.genreTitle,state.genreItems) {state.launch {state.loadMoreGenre()}}
                    Screen.COLLECTION_DETAIL->MobileCatalogGridRP133(state,state.collectionTitle,state.collectionItems)
                    Screen.YEAR_DETAIL->MobileCatalogGridRP133(state,state.yearTitle,state.yearItems)
                    Screen.DIRECTOR_DETAIL->MobileCatalogGridRP133(state,state.directorTitle,state.directorItems)
                    Screen.MOVIES->MobileCatalogGridRP133(state,tr("Películas","Movies"),state.movies)
                    Screen.SERIES->MobileCatalogGridRP133(state,tr("Series","Series"),state.series)
                    Screen.MULTIVIEW->MobileMultiViewRP133(state)
                    Screen.PLAYER->Unit
                    Screen.SPLASH->BruniOSplashScreen()
                    else->Unit // Drawn edge to edge above.
                }
            }
        }
        }
        if(!dockRP274) SideEffect {MobileMotionRP285.dockShown=false}
        if(dockRP274) {
            if(!columnRP278) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(96.dp).background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(alpha=.85f)))))
            MobileDockRP274(MobileDockPolicyRP274.screens(state.kidsMode,state.easyModeRP79),MobileDockPolicyRP274.active(destination,state.detailsReturnScreen),
                Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom+WindowInsetsSides.Horizontal)).padding(bottom=10.dp).mobileDockEnterRP285()) {screen->
                if(screen==Screen.HOME) state.mobileHomeEntryRP162++
                if(screen==Screen.FRIENDS) state.refreshFriendsTab()
                if(screen==Screen.LIVE_TV) state.normalLiveEntryRP85=true
                state.screen=screen
            }
        }
        MobileCastHostRP291(castRP291,openCastRP291) {castRP291=false}
    }
    }
}

/** Genres open from Buscar on phones; the TV catalog pages do not exist here. */
private fun genreReturnRP276(state:AppState)=state.genreReturnScreen.takeIf {it==Screen.SEARCH} ?: Screen.HOME

@Composable
private fun MobilePlatformRP133(state:AppState) {
    var mood by rememberSaveable(state.platformEntry) { mutableStateOf("") }
    val shelves = state.visiblePlatformSections
    val filters = platformMoodOptions(state.platformId,shelves)
    val charts = shelves.filter { it.id == "top-movies" || it.id == "top-series" }
    val results = if(mood.isBlank()) shelves.filterNot { it in charts } else shelves.filter { it.id==mood }
    androidx.compose.foundation.lazy.LazyColumn(verticalArrangement=Arrangement.spacedBy(20.dp),contentPadding=PaddingValues(bottom=20.dp)) {
        item {Text(state.platformTitle,color=Color.White,fontSize=25.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(16.dp))}
        if(mood.isBlank()) items(charts,key={it.id}) { MobileRailRP133(state,it.title,it.items) }
        if(filters.size>1) item(key="platform-mood") {
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(tr("¿Qué te apetece hoy?","What are you in the mood for?"),color=Color.White,fontSize=20.sp,
                    fontWeight=FontWeight.Bold,modifier=Modifier.padding(horizontal=16.dp))
                LazyRow(contentPadding=PaddingValues(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    items(filters,key={it.first}) { (id,label,cover) ->
                        PlatformMoodCard(label,cover,selected=mood==id) { mood=id }
                    }
                }
            }
        }
        items(results,key={it.id}) { MobileRailRP133(state,it.title,it.items) }
    }
}

@Composable
private fun MobileFranchiseRP133(state:AppState) {
    var timeline by rememberSaveable(state.franchiseBrand) { mutableStateOf(false) }
    if (timeline) { FranchiseTimelineRP150(state) { timeline=false }; return }
    Column {
        Row(Modifier.padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            if(com.miflix.native2.data.FranchiseCatalogRP29.supportsMovies(state.franchiseBrand)) MobileButtonRP133(tr("Películas","Movies"),selected=state.franchiseType=="movie") {state.launch {state.loadFranchise("movie")}}
            MobileButtonRP133(tr("Series","Series"),selected=state.franchiseType=="series") {state.launch {state.loadFranchise("series")}}
            MobileButtonRP133(tr("Historia","Story order"),"timeline") { timeline=true }
        }
        Box(Modifier.weight(1f)) {MobileCatalogGridRP133(state,com.miflix.native2.data.FranchiseCatalogRP29.title(state.franchiseBrand),state.franchiseItems,if(state.franchiseMore) ({state.launch {state.loadFranchise(state.franchiseType,true)}}) else null)}
    }
}
