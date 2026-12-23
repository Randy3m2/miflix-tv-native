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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import kotlinx.coroutines.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import com.miflix.native2.R
import com.miflix.native2.data.FavoriteSyncRP164
import com.miflix.native2.data.MyListPageRP261

@Composable
internal fun MobileAppRP133(state:AppState,destination:Screen) {
    var remoteRP167 by remember {mutableStateOf(false)}
    if(remoteRP167) MobileRemoteSheetRP167 {remoteRP167=false}
    val primary=listOf(Screen.HOME,Screen.SEARCH,Screen.LIVE_TV,Screen.FRIENDS,Screen.MY_LIST,Screen.DOWNLOADS)
    val active=when(destination) {
        Screen.DETAILS->state.detailsReturnScreen.name
        Screen.WATCH_PARTY->Screen.FRIENDS.name
        Screen.PLATFORM_DETAIL,Screen.FRANCHISE,Screen.GENRE_DETAIL,Screen.COLLECTION_DETAIL,Screen.MOVIES,Screen.SERIES->Screen.HOME.name
        else->destination.name
    }
    BackHandler(destination !in listOf(Screen.HOME,Screen.PLAYER,Screen.MULTIVIEW)) {
        state.screen=when(destination) {
            Screen.DETAILS -> state.detailsReturnScreen
            Screen.PLATFORM_DETAIL -> state.platformReturnScreen
            else -> Screen.HOME
        }
    }
    Column(Modifier.fillMaxSize().themePageRP186(mobile=true).safeDrawingPadding()) {
        if(destination !in listOf(Screen.DETAILS,Screen.PLAYER,Screen.MULTIVIEW)) Row(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
            if(destination !in primary) MobileIconButtonRP133("back",tr("Volver","Back")) {state.screen=if(destination==Screen.PLATFORM_DETAIL) state.platformReturnScreen else Screen.HOME}
            val latestState by rememberUpdatedState(state)
            Image(painterResource(R.drawable.brunio_icon),if(state.easyModeRP79) tr("Mantén 15 segundos para salir del modo fácil","Hold 15 seconds to exit Easy mode") else "BruniO",Modifier.size(46.dp).pointerInput(state.easyModeRP79) {
                detectTapGestures(onPress={
                    coroutineScope {
                        val timer=launch {delay(15_000);if(latestState.easyModeRP79) latestState.launch {latestState.setEasyModeRP79(false)}}
                        try {tryAwaitRelease()} finally {timer.cancel()}
                    }
                })
            })
            Text("BruniO",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
            if(!state.kidsMode && !state.easyModeRP79) MobileIconButtonRP133("remote",tr("Control remoto TV","TV remote")) {remoteRP167=true}
            Box(Modifier.size(34.dp).clickable(enabled=!state.easyModeRP79) {state.screen=Screen.PROFILES}) {ProfileAvatar(state.activeProfile,Modifier.fillMaxSize())}
            if(!state.kidsMode && !state.easyModeRP79) MobileIconButtonRP133("bell",tr("Notificaciones","Notifications")) {state.screen=Screen.NOTIFICATIONS}
            if(!state.kidsMode && !state.easyModeRP79) MobileIconButtonRP133("gear",tr("Ajustes","Settings")) {state.screen=Screen.SETTINGS}
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when(destination) {
                Screen.CALENDAR->MobileCalendarRP133(state)
                Screen.HOME->MobileHomeRP133(state)
                Screen.SEARCH->MobileSearchRP133(state)
                Screen.DETAILS->MobileDetailsRP133(state)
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
        if(destination !in listOf(Screen.PLAYER,Screen.MULTIVIEW)) Row(Modifier.fillMaxWidth().background(if(ThemeRuntimeRP177.id.isBlank()) Color(0xF00C0E14) else MobilePanelRP133.copy(alpha=.95f)).padding(vertical=5.dp),horizontalArrangement=Arrangement.SpaceEvenly) {
            val tabs=listOf(Triple(Screen.HOME,"home",tr("Inicio","Home")),Triple(Screen.SEARCH,"search",tr("Buscar","Search")),Triple(Screen.LIVE_TV,"live",tr("En vivo","Live")),Triple(Screen.FRIENDS,"friends",tr("Amigos","Friends")),Triple(Screen.MY_LIST,"list",tr("Mi lista","My list")),Triple(Screen.DOWNLOADS,"download",tr("Descargas","Downloads")))
            tabs.filter {(!state.kidsMode || it.first !in listOf(Screen.LIVE_TV,Screen.FRIENDS,Screen.DOWNLOADS)) && (!state.easyModeRP79 || it.first!=Screen.FRIENDS)}.forEach {(screen,icon,title)->
                val selected=active==screen.name
                Column(Modifier.weight(1f).heightIn(min=52.dp).clickable {
                    if(screen==Screen.HOME) state.mobileHomeEntryRP162++
                    if(screen==Screen.FRIENDS) state.refreshFriendsTab()
                    if(screen==Screen.LIVE_TV) state.normalLiveEntryRP85=true
                    state.screen=screen
                }.padding(vertical=6.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    MobileIconRP133(icon,tint=if(selected) MobileTintRP133 else Muted)
                    Text(title,color=if(selected) MobileTintRP133 else Muted,fontSize=10.sp,maxLines=1)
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
    MyListSyncRP261(state)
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
