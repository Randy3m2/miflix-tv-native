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
import com.miflix.native2.data.FavoriteSyncRP164
import com.miflix.native2.data.MyListPageRP261

@Composable
internal fun MobileAppRP133(state:AppState,destination:Screen) {
    var remoteRP167 by remember {mutableStateOf(false)}
    if(remoteRP167) MobileRemoteSheetRP167 {remoteRP167=false}
    val primary=listOf(Screen.HOME,Screen.SEARCH,Screen.LIVE_TV,Screen.FRIENDS,Screen.MY_LIST,Screen.DOWNLOADS)
    BackHandler(destination !in listOf(Screen.HOME,Screen.PLAYER,Screen.MULTIVIEW)) {
        state.screen=when(destination) {
            Screen.DETAILS -> state.detailsReturnScreen
            Screen.PLATFORM_DETAIL -> state.platformReturnScreen
            else -> Screen.HOME
        }
    }
    val textStyleRP274=LocalTextStyle.current.copy(fontFamily=rememberMobileFontRP274())
    val chromeRP274=destination !in listOf(Screen.PLAYER,Screen.MULTIVIEW)
    // The keyboard needs the room: the floating bar returns when it closes.
    val dockRP274=chromeRP274 && !WindowInsets.isImeVisible
    CompositionLocalProvider(LocalTextStyle provides textStyleRP274) {
    Box(Modifier.fillMaxSize().themePageRP186(mobile=true)) {
        if(destination==Screen.HOME) MobileHomeRP133(state) {remoteRP167=true}
        else if(destination==Screen.DETAILS) MobileDetailsRP133(state)
        else Column(Modifier.fillMaxSize().safeDrawingPadding().padding(bottom=if(dockRP274) MobileLookRP274.dockSpace else 0.dp)) {
            if(chromeRP274) {
                MobileTopBarRP274(state,back=if(destination in primary) null else ({state.screen=if(destination==Screen.PLATFORM_DETAIL) state.platformReturnScreen else Screen.HOME})) {remoteRP167=true}
                if(!state.kidsMode && destination in listOf(Screen.MY_LIST,Screen.DOWNLOADS)) MobileLibraryTabsRP274(state,destination)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when(destination) {
                    Screen.CALENDAR->MobileCalendarRP133(state)
                    Screen.HOME,Screen.DETAILS->Unit // Drawn edge to edge above.
                    Screen.SEARCH->MobileSearchRP133(state)
                    Screen.LIVE_TV,Screen.LIDOM->MobileLiveRP133(state,initial=if(destination==Screen.LIDOM) "LIDOM" else "TV")
                    Screen.FRIENDS,Screen.WATCH_PARTY->MobileFriendsRP133(state)
                    Screen.DOWNLOADS->MobileDownloadsScreenRP134(state)
                    Screen.SETTINGS->MobileSettingsRP133(state)
                    Screen.PROFILES->MobileProfilesRP133(state)
                    Screen.NOTIFICATIONS->MobileNotificationsRP133(state)
                    Screen.MY_LIST->MobileMyListRP133(state)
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
                    else->MobileSettingsRP133(state)
                }
            }
        }
        if(dockRP274) {
            if(destination==Screen.HOME || destination==Screen.DETAILS) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(96.dp).background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(alpha=.85f)))))
            MobileDockRP274(MobileDockPolicyRP274.screens(state.kidsMode,state.easyModeRP79),MobileDockPolicyRP274.active(destination,state.detailsReturnScreen),
                Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom+WindowInsetsSides.Horizontal)).padding(bottom=10.dp)) {screen->
                if(screen==Screen.HOME) state.mobileHomeEntryRP162++
                if(screen==Screen.FRIENDS) state.refreshFriendsTab()
                if(screen==Screen.LIVE_TV) state.normalLiveEntryRP85=true
                state.screen=screen
            }
        }
    }
    }
}

@Composable
private fun MobileMyListRP133(state:AppState) {
    val owner=state.myListKey
    val context=androidx.compose.ui.platform.LocalContext.current
    var showCollectionsRP204 by remember {mutableStateOf(false)}
    if(showCollectionsRP204) MobileCollectionsRP204(state) {showCollectionsRP204=false}
    val permission=androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {state.configureReleaseAlertsRP164()}
    var limit by rememberSaveable(owner) {mutableIntStateOf(FavoriteSyncRP164.PAGE)}
    var retry by remember(owner) {mutableIntStateOf(0)}
    val ids=state.favorites.filter(FavoriteSyncRP164::valid).distinct()
    val page=MyListPageRP261.grid(ids,limit)
    LaunchedEffect(owner,page.ids,retry) {state.loadMyListPage(owner,page.ids)}
    val cached=state.myListRows(owner).associateBy {it.cloudId}
    val rows=page.ids.mapNotNull {cached[it]}
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal=16.dp),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            MobileButtonRP133(tr("Actualizar","Refresh"),"refresh",Modifier.weight(1f)) {state.launch {state.refreshFavoritesRP164();retry++}}
            MobileButtonRP133("Trakt","list",Modifier.weight(1f)) {state.launch {state.traktImport();state.refreshFavoritesRP164()}}
            MobileButtonRP133(tr("Colecciones","Collections"),"list",Modifier.weight(1f)) {showCollectionsRP204=true}
            if(!com.miflix.native2.data.ReleaseAlertsRP164.allowed(context)) MobileButtonRP133(tr("Activar avisos","Enable alerts"),"bell",Modifier.weight(1f)) {if(android.os.Build.VERSION.SDK_INT>=33) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)}
        }
        if(state.favoritesSyncMessageRP164.isNotBlank()) Text(state.favoritesSyncMessageRP164,color=Muted,modifier=Modifier.padding(horizontal=16.dp))
        if(state.myListMessage.isNotBlank()) Text(state.myListMessage,color=Muted,modifier=Modifier.padding(horizontal=16.dp))
        Box(Modifier.weight(1f)) {MobileCatalogGridRP133(state,tr("Mi lista","My list"),rows,
            more=if(page.moreGrid && !state.myListLoading) ({limit+=FavoriteSyncRP164.PAGE}) else null)}
    }
}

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
