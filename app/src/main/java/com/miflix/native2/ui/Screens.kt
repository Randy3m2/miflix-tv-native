@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.miflix.native2.ui

import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.async

import android.content.Intent
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionParameters
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.BuildConfig
import com.miflix.native2.data.MandanguitaTracks
import com.miflix.native2.data.StreamLanguagePriority
import com.miflix.native2.data.LiveChannel
import com.miflix.native2.data.PartyFramesRP265
import com.miflix.native2.data.PartyGuestClockRP265
import com.miflix.native2.data.PartyHostClockRP265
import com.miflix.native2.data.TvHomeCatalogRP262
import com.miflix.native2.data.ThemeStudioRP173
import com.miflix.native2.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlinx.coroutines.ensureActive

internal val StreamingTiles = listOf(
    CollectionTile(
        "netflix", "Netflix",
        "https://cdn.jsdelivr.net/gh/luckynumb3rs/stremio-perfect-setup/collections/streaming/cover/netflix.png",
        "https://cdn.jsdelivr.net/gh/luckynumb3rs/stremio-perfect-setup/collections/streaming/focused/netflix.gif"
    ),
    CollectionTile(
        "disney", "Disney+",
        "https://cdn.jsdelivr.net/gh/luckynumb3rs/stremio-perfect-setup/collections/streaming/cover/disney-plus.png",
        "https://cdn.jsdelivr.net/gh/luckynumb3rs/stremio-perfect-setup/collections/streaming/focused/disney-plus.gif"
    ),
    CollectionTile(
        "apple", "Apple TV+",
        "https://cdn.jsdelivr.net/gh/luckynumb3rs/stremio-perfect-setup/collections/streaming/cover/apple-tv.png",
        "https://cdn.jsdelivr.net/gh/luckynumb3rs/stremio-perfect-setup/collections/streaming/focused/apple-tv.gif"
    ),
    CollectionTile(
        "prime", "Prime Video",
        "https://cdn.jsdelivr.net/gh/luckynumb3rs/stremio-perfect-setup/collections/streaming/cover/prime-video.png",
        "https://cdn.jsdelivr.net/gh/luckynumb3rs/stremio-perfect-setup/collections/streaming/focused/prime-video.gif"
    ),
    CollectionTile(
        "hbo", "HBO Max",
        "https://cdn.jsdelivr.net/gh/luckynumb3rs/stremio-perfect-setup/collections/streaming/cover/hbo-max.png",
        "https://cdn.jsdelivr.net/gh/luckynumb3rs/stremio-perfect-setup/collections/streaming/focused/hbo-max.gif"
    ),
    CollectionTile("natgeo", "National Geographic", ""),
    CollectionTile("paramount", "Paramount+",
        "file:///android_asset/streaming_rp48/paramount-plus.png",
        "file:///android_asset/streaming_rp48/paramount-plus.gif"),
    CollectionTile("amcplus", "AMC+", ""),
    CollectionTile("hulu", "Hulu",
        "file:///android_asset/streaming_rp48/hulu.png",
        "file:///android_asset/streaming_rp48/hulu.gif"),
    CollectionTile("crunchyroll", "Crunchyroll",
        "https://cdn.jsdelivr.net/gh/luckynumb3rs/stremio-perfect-setup/collections/streaming/cover/crunchyroll.png",
        "https://cdn.jsdelivr.net/gh/luckynumb3rs/stremio-perfect-setup/collections/streaming/focused/crunchyroll.gif")
)

@Composable
internal fun AppShell(state: AppState, screen: Screen, onNavigate: (Screen) -> Unit, claimHeaderFocus: Boolean=true, stage: (@Composable () -> Unit)?=null, content: @Composable BoxScope.() -> Unit) {
    val contentFocus=remember { FocusRequester() }
    val art=stage?.takeIf {TvSkinRP287.on && !state.easyModeRP79}
    CompositionLocalProvider(LocalTvCinemaRP286 provides TvSkinRP287.on) {
    Box(Modifier.fillMaxSize()) {
    art?.invoke()
    Column(Modifier.fillMaxSize().then(if(art==null) Modifier.themePageRP186() else Modifier)) {
        if(state.easyModeRP79) EasyNavigationRP79(state,onMoveDown={contentFocus.requestFocus()})
        else Sidebar(screen, state.activeProfile.name, onNavigate, state.unreadNoticeCount, state.activeProfile,
            claimInitialFocus=claimHeaderFocus,onMoveDown={ contentFocus.requestFocus(); Unit },onEditPicture={ state.profilePhotoEditor=state.activeProfile },kids=state.kidsMode,onPassport={state.openPairing(passport=true)})
        Box(Modifier.weight(1f).fillMaxWidth().padding(bottom=if(TvSkinRP287.on) 0.dp else 24.dp).focusRequester(contentFocus).focusGroup(), content = content)
    }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class,androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun HomeScreen(state: AppState,onNavigate: (Screen) -> Unit) {
    val simple=state.simpleHome
    val positionOwnerRP165="${state.session?.userId}:${state.activeProfile.id}:${state.interfaceLanguage}"
    val positionRP165=remember(positionOwnerRP165) {state.homePositionsRP165.getOrPut(positionOwnerRP165) {HomePositionRP165()}}
    var homeFocusKey by androidx.compose.runtime.saveable.rememberSaveable {mutableStateOf(positionRP165.focusKey)}
    val returningFromDetailsRP164=remember {positionRP165.focusKey!=null || homeFocusKey!=null}
    val homeReturn=remember(positionRP165) {HomeReturnFocus(positionRP165.focusKey ?: homeFocusKey) {homeFocusKey=it;positionRP165.focusKey=it}}
    // If a refreshed catalog removed the old target, release the restoration guard.

    LaunchedEffect(state.activeProfile.id,state.session?.userId,state.interfaceLanguage) {state.loadFamiliarHome()}
    LaunchedEffect(state.activeProfile.id,state.session?.userId,state.interfaceLanguage) {state.loadHolidayHome()}
    LaunchedEffect(state.activeProfile.id,state.session?.userId,state.interfaceLanguage,state.discoveryHistoryKey) {
        state.loadBecauseWatched()
    }
    val tasteOwner=state.localExtrasScope()
    var showTasteSetup by remember(tasteOwner) {mutableStateOf(state.shouldOfferTasteSetup())}
    if(showTasteSetup && !state.kidsMode) TasteOnboardingRC102(state) {showTasteSetup=false}
    LaunchedEffect(tasteOwner,state.tasteProfile.version(tasteOwner)) {state.refreshForYou()}
    LaunchedEffect(state.interfaceLanguage,state.activeProfile.id) {if("comfort_comedies" !in state.hiddenHomeRows) state.loadComfortComedyHome()}
    LaunchedEffect(state.interfaceLanguage) {if("novelas" !in state.hiddenHomeRows) state.loadNovelasHome()}
    val discoveryOwner="${state.session?.userId}:${state.activeProfile.id}:${state.interfaceLanguage}"
    var discoveryMood by androidx.compose.runtime.saveable.rememberSaveable(discoveryOwner) {mutableStateOf(positionRP165.discoveryMood)}
    var discoveryRows by remember(discoveryOwner) {mutableStateOf(positionRP165.discoveryRows)}
    var discoveryLoading by remember(discoveryOwner) {mutableStateOf(false)}
    var discoveryError by remember(discoveryOwner) {mutableStateOf(false)}
    var discoveryRetry by remember {mutableIntStateOf(0)}
    var showCinemaHub by remember(discoveryOwner) {mutableStateOf(false)}
    if(showCinemaHub) CinemaHub(state) {showCinemaHub=false}
    var showLocalLists by remember(discoveryOwner) {mutableStateOf(false)}
    var initialLocalList by remember(discoveryOwner) {mutableStateOf<String?>(null)}
    if(showLocalLists && state.localExtras.enabled("lists")) LocalListsRC100(state,null,initialListId=initialLocalList) {showLocalLists=false}
    var showTrailers by remember(discoveryOwner) {mutableStateOf(false)}
    var showAmbientRP199 by remember(discoveryOwner) {mutableStateOf(false)}
    val clock=remember(state.appForeground) {java.util.Calendar.getInstance()}
    val contextualMood=remember(clock) {com.miflix.native2.data.DiscoveryMood.context(clock.get(java.util.Calendar.HOUR_OF_DAY),clock.get(java.util.Calendar.MONTH)+1,clock.get(java.util.Calendar.DAY_OF_MONTH),clock.get(java.util.Calendar.DAY_OF_WEEK) in setOf(java.util.Calendar.SATURDAY,java.util.Calendar.SUNDAY))}
    val effectiveMood=discoveryMood.ifEmpty {contextualMood}
    val holiday=if(effectiveMood=="christmas") state.christmasPicks.toList() else if(effectiveMood=="halloween") state.horrorPicks.toList() else emptyList()
    LaunchedEffect(discoveryOwner,effectiveMood,discoveryRetry,state.appForeground) {
        if(!state.appForeground) return@LaunchedEffect
        if(returningFromDetailsRP164 && discoveryRetry==0 && discoveryMood==positionRP165.discoveryMood && discoveryRows.isNotEmpty()) return@LaunchedEffect
        discoveryLoading=true;discoveryError=false
        try {val contextual=state.discoveryRun(effectiveMood);discoveryRows=state.freshDiscoveryRows("mood:$effectiveMood",(if(discoveryMood.isEmpty()) state.forYou+contextual else contextual).distinctBy {it.cloudId})} catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {discoveryError=true} finally {positionRP165.discoveryRows=discoveryRows;positionRP165.discoveryMood=discoveryMood;discoveryLoading=false}
    }
    val featuredFocus=remember { FocusRequester() }
    val homeHeader=remember {FocusRequester()}
    val homeHeaderFallback=remember {FocusRequester()}

    val homePreviewAllowed=state.appForeground && !state.miniPlayer &&
        !state.discoveryPreviewActive && !showTrailers && !showAmbientRP199 && !showCinemaHub
    if(showTrailers) DiscoveryTrailers(state,(state.forYou+state.trending+state.movies+state.series).distinctBy {it.cloudId},mood=discoveryMood) {showTrailers=false}
    if(showAmbientRP199) AmbientCinemaRP199(
        titles=(state.forYou+state.trending+state.movies+state.series),
        onClose={showAmbientRP199=false},
        onDetails={item->showAmbientRP199=false;state.launch {state.open(item)}}
    )
    var startupInteractedRP129 by remember(discoveryOwner) {mutableStateOf(false)}
    val genreScroll=positionRP165.rail("genres")
    var genreLimit by androidx.compose.runtime.saveable.rememberSaveable(discoveryOwner) {mutableIntStateOf(10)}
    val firstGenre=remember {FocusRequester()}
    // RP198: stable focus anchors for vertical rows; never reset Home on D-pad navigation.
    val rowFocusRP198=remember(positionRP165) {mutableMapOf<String,FocusRequester>()}
    val scroll=positionRP165.vertical
    LaunchedEffect(state.activeProfile.id,state.interfaceLanguage) {if(state.trending.isEmpty()) state.loadHome()}
    val contentFocus=remember { FocusRequester() }
    val scope=rememberCoroutineScope()
    LaunchedEffect(positionRP165) {
        if(returningFromDetailsRP164) {
            androidx.compose.runtime.snapshotFlow {scroll.layoutInfo.totalItemsCount}.first {it>0}
            val target=positionRP165.sectionKeys.indexOf(positionRP165.rowKey)
            if(target>=0 && scroll.layoutInfo.visibleItemsInfo.none {it.key==positionRP165.rowKey}) {
                scroll.scrollToItem(target)
            }
        }
    }

    val shelfMotion=remember(scroll) {HomeShelfMotion(scope)}
    val headerWork=remember {mutableListOf<kotlinx.coroutines.Job>()}
    fun cancelHeaderWork() {headerWork.forEach {it.cancel()};headerWork.clear()}

    // RP199: never silently teleport to the first shelf when Continue Watching arrives.
    // A content refresh must not override the user's current D-pad row or scroll position.
    LaunchedEffect(discoveryOwner,state.continueWatching.isNotEmpty()) {
        if(state.continueWatching.isNotEmpty() && !returningFromDetailsRP164 &&
           homeReturn.pending==null && !startupInteractedRP129 &&
           scroll.firstVisibleItemIndex==0 && scroll.firstVisibleItemScrollOffset==0) {
            // Already at top; intentionally no scroll or focus mutation.
        }
    }
    LaunchedEffect(discoveryOwner) { delay(550); state.loadHomeExtras() }
    LaunchedEffect(Unit) { state.loadDiscoveryArt() }
    // Refresh the calendar policy on foreground entry; no periodic catalog polling.
    LaunchedEffect(state.appForeground,state.interfaceLanguage) {
        if(state.appForeground) state.loadSeasonalProgramming()
    }
    val hidden=state.hiddenHomeRows
    val savedOrder=state.homeRowOrder.filterNot {it=="discovery-controls"}
    val defaults=HomeRows.map {it.first}.filterNot {it in TvHomeCatalogRP262.byKey}
    val order=com.miflix.native2.data.DailyRotationPolicyRP188.homeOrder(
        TvHomeCatalogRP262.order(listOf("continue","streaming","explore-shortcuts","mood-selector")+savedOrder+defaults)
    )
    val feed=tvHomeFeedRP262(state,positionRP165,discoveryRows,order,simple,hidden,effectiveMood)
    fun picks(key:String)=feed.rows[key].orEmpty()
    val openItem: (MediaSummary) -> Unit={ item -> state.launch { state.open(item) } }
    val openCollection: (CollectionTile) -> Unit={ tile -> state.launch { state.openCollection(tile.id,tile.title) } }
    // Color of the page follows the title under the remote, once it settles.
    val pendingArtRP297=remember(positionRP165) {mutableStateOf<String?>(null)}
    val outerFocusRP286=LocalPosterFocusRP200.current
    TvTypeRP286 {
    CompositionLocalProvider(
        LocalTvCinemaRP286 provides true,
        LocalPosterFocusRP200 provides {item,on->if(on) pendingArtRP297.value=item.backdrop ?: item.poster;outerFocusRP286?.invoke(item,on)},
        LocalTvPagingRP264 provides feed,
        LocalContentTrailerAllowed provides homePreviewAllowed,
        LocalHomePositionRP165 provides positionRP165,LocalSimpleHome provides simple,LocalHomeReturnFocus provides homeReturn,LocalHomeShelfMotion provides shelfMotion,
        LocalHomeShelfMore provides {key,title,rows ->
            when(key) {
                "streaming","franchises_home" -> onNavigate(Screen.COLLECTIONS)
                "oscar_picks" -> onNavigate(Screen.OSCARS)
                "discovery-picks" -> state.launch {state.openHomeShelf(key,title,rows,mood=effectiveMood)}
                else -> state.launch {state.openHomeShelf(key,title,rows)}
            }
            Unit
        }) {
    BoxWithConstraints(Modifier.fillMaxSize().themePageRP186().onPreviewKeyEvent {if(it.type==KeyEventType.KeyDown) {startupInteractedRP129=true;homeReturn.pending=null};false}) {
        val screenRP286=maxHeight
        val railRP286=(maxWidth-TvLookRP286.margin*2).value
        // Continue watching stays whole below the banner: its heading, its cards and a safe edge.
        val firstRowRP286=if(state.compactCardsRP264) railRP286/compactColumnsRP264(railRP286)*1.45f+118f else TvLookRP286.cell(railRP286)*.5625f+68f
        val featuredHeight=TvLookRP286.hero(maxHeight.value,firstRowRP286).dp
        val rankedHome=picks(TvHomeCatalogRP262.FEATURED)
        fun moveUp(from:String?=positionRP165.rowKey) {
            cancelHeaderWork()
            homeReturn.pending=null
            val targets=homeTargetsAboveRP264(positionRP165.sectionKeys,from,rankedHome.isNotEmpty(),picks("continue").isNotEmpty())
            headerWork.add(scope.launch {
                // Try the previous *focusable* row. Empty history, late metadata or a detached
                // lazy node must never consume Up without a way back to the fixed menu.
                for(key in targets) {
                    val index=positionRP165.sectionKeys.indexOf(key)
                    if(index !in 0 until scroll.layoutInfo.totalItemsCount) continue
                    val target=if(key=="brunio-featured") featuredFocus else rowFocusRP198[key] ?: continue
                    val attached=scroll.layoutInfo.visibleItemsInfo.any {it.key==key}
                    if(!attached) scroll.scrollToItem(index)
                    repeat(if(attached) 2 else 6) {
                        if(!attached || it>0) withFrameNanos { }
                        if(runCatching {target.requestFocus()}.getOrDefault(false)) return@launch
                    }
                }
                repeat(6) {
                    if(runCatching {homeHeader.requestFocus()}.getOrDefault(false) ||
                        runCatching {homeHeaderFallback.requestFocus()}.getOrDefault(false)) return@launch
                    withFrameNanos { }
                }
            })
        }
        val hasResume=picks("continue").isNotEmpty()
        var hadResume by remember(positionRP165) {mutableStateOf(hasResume)}
        var menuActive by remember(positionRP165) {mutableStateOf(false)}
        var editingResume by remember(positionRP165) {mutableStateOf(false)}
        val homeWindow=androidx.compose.ui.platform.LocalWindowInfo.current
        LaunchedEffect(positionRP165,hasResume,state.contextTitle==null) {
            if(state.contextTitle!=null) {
                if(hasResume) editingResume=state.contextContinue
                return@LaunchedEffect
            }
            val dismissedHere=editingResume
            editingResume=false
            val removedLast=hadResume && !hasResume
            hadResume=hasResume
            if(removedLast && (dismissedHere || (!menuActive && positionRP165.rowKey=="continue"))) {
                // Android may transfer focus to the profile avatar as soon as the dialog
                // disappears. Wait for the Home window and restore from the dismissed row.
                positionRP165.focusKey=null
                homeFocusKey=null
                if(dismissedHere) snapshotFlow {homeWindow.isWindowFocused}.first {it}
                withFrameNanos { }
                if(dismissedHere || (!menuActive && positionRP165.rowKey=="continue")) moveUp("continue")
            }
        }
        val heroVisible by remember(scroll) { derivedStateOf { scroll.firstVisibleItemIndex==0 } }
        TvAmbientHostRP297(pendingArtRP297)
        Box(Modifier.fillMaxSize()) {
        val pageRP286=screenRP286-TvLookRP286.top
        val tailPadding=(pageRP286-120.dp).coerceAtLeast(42.dp)
        val shortcutHeight=((pageRP286-14.dp)/3-49.dp).coerceIn(64.dp,BrowseTileHeight)
        CompositionLocalProvider(LocalShortcutHeightRP270 provides shortcutHeight,LocalTvPageRP297 provides pageRP286,
            LocalBringIntoViewSpec provides homeVerticalFocusSpec(keepVisible=true)) {
            LazyColumn(Modifier.fillMaxSize().smoothVerticalDpad { !scroll.isScrollInProgress }
                .onPreviewKeyEvent {event ->
                    val up=event.nativeKeyEvent.keyCode==android.view.KeyEvent.KEYCODE_DPAD_UP
                    if(event.type==KeyEventType.KeyDown) {
                        if(!up) cancelHeaderWork()
                        else if(event.nativeKeyEvent.repeatCount==0 || headerWork.none {it.isActive}) moveUp()
                    }
                    up
                }.onFocusChanged {if(it.hasFocus) menuActive=false}.focusRequester(contentFocus).focusGroup(),state=scroll,
                contentPadding=PaddingValues(top=TvLookRP286.top,bottom=tailPadding)) {
                item(key="brunio-featured") {
                    BruniOFeaturedHero(state,rankedHome,featuredHeight,screenRP286,heroVisible && homePreviewAllowed,featuredFocus,
                        Modifier.tvDissolveRP286(scroll,"brunio-featured",140.dp)) { focused ->

                        if(focused) {
                            positionRP165.rowKey="brunio-featured"
                            scope.launch { scroll.scrollToItem(0) }
                        }
                    }
                }
                var shelfIndex=0
                val homeSections=mutableListOf<HomeSection>()
                fun shelf(key:String,content:@Composable ()->Unit) {homeSections.add(HomeSection(key,content))}
                if(state.localExtras.enabled("lists")) shelf(key="local_lists") {
                    LocalListsHomeRC104(state) {id ->initialLocalList=id;showLocalLists=true}
                }
                shelf(key="explore-shortcuts") {
                    ExploreShortcutsRP194(
                        loading=discoveryLoading || state.randomChoosing,
                        onTrailers={showTrailers=true},
                        onSurprise={if(!discoveryLoading && !state.randomChoosing) {if(state.localRecommendations(discoveryRows).isEmpty()) state.error=tr("La selección aún no está disponible. Elige otro ánimo o reintenta.","Picks are not available yet. Choose another mood or retry.") else state.launch {state.surpriseDiscovery(state.localRecommendations(discoveryRows))}}},
                        onCinema={showCinemaHub=true},
                        onCollections={onNavigate(Screen.COLLECTIONS)},
                        onOscars={onNavigate(Screen.OSCARS)},
                        onAmbient={showAmbientRP199=true},
                        onDailyRotation={onNavigate(Screen.DAILY_ROTATION)}
                    )
                }
                shelf(key="mood-selector") {
                    MoodSelectorRowRP193(
                        discoveryMood,
                        onMood={state.openMoodRP269(it)},
                        art=state.moodArtworkRC102()
                    )
                }
                if(picks("discovery-picks").isNotEmpty()) shelf(key="discovery-picks") {
                    SpotlightRail(moodTitle(effectiveMood),picks("discovery-picks"),eyebrow=if(discoveryMood.isEmpty()) tr("PARA ESTE MOMENTO","FOR THIS MOMENT") else tr("TU ÁNIMO · TU SELECCIÓN","YOUR MOOD · YOUR PICKS"),onClick=openItem)
                }
                if(discoveryError) shelf(key="discovery-retry") {
                    FeatureActionCard(tr("No se pudo cargar la selección","Could not load picks"),tr("Presiona para reintentar","Press to retry"),modifier=Modifier.padding(TvLookRP286.margin)) {discoveryRetry++}
                }
                if(simple) shelf(key="simple-actions") {
                    Column(Modifier.padding(horizontal=TvLookRP286.margin,vertical=10.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        Text(tr("Elige una portada y presiona OK para ver sus opciones.","Choose a cover and press OK to see its options."),color=Color.White,fontSize=20.sp,fontWeight=tvHeadRP287)
                        Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                            FocusButton(tr("Buscar","Search")) {onNavigate(Screen.SEARCH)}
                            FocusButton(tr("Mi lista","My List")) {onNavigate(Screen.MY_LIST)}
                            FocusButton(tr("Vista completa","Full view")) {state.saveSimpleHome(false)}
                        }
                    }
                }
                shelf(key="continue") {
                    if(picks("continue").isEmpty()) Column(Modifier.fillMaxWidth().padding(horizontal=TvLookRP286.margin,vertical=18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                        Text(tr("Seguir viendo","Continue Watching"),color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold)
                        val loading = !state.continueHomeReadyRP129 && state.tmdb.token.isNotBlank()
                        Text(if(loading) tr("Cargando tu progreso…","Loading your progress…") else tr("Lo que empieces a ver aparecerá aquí.","Titles you start watching will appear here."),color=Muted,fontSize=14.sp)
                    } else {
                    SpotlightRail(title=tr("Seguir viendo","Continue Watching"),rows=picks("continue"),showTitle=true,
                        progressFor={ state.progress[it.cloudId]?.percent },onLongClick={state.titleActions(it,true)},
                        onClick=openItem)
                    }
                }
                shelf(key="live_favorites") {LiveFavoritesHomeRP205(state)}
                shelf(key="streaming") { CollectionRail(tr("Plataformas","Streaming"),StreamingTiles,openCollection) }
                shelf(key="genres_home") { Column {
                    Row(Modifier.fillMaxWidth().padding(start=TvLookRP286.margin,end=TvLookRP286.margin,bottom=4.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        Text(tr("Explora por género","Browse by genre"),color=Color.White,fontSize=22.sp,lineHeight=27.sp,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
                    }
                    HomeHorizontalRail {
                    LazyRow(modifier=Modifier.fillMaxWidth().smoothHorizontalDpad().firstCardOnDown(genreScroll,firstGenre),state=genreScroll,contentPadding=PaddingValues(horizontal=TvLookRP286.margin,vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(18.dp)) {
                        items(state.genres.take(genreLimit),key={it.id}) { genre -> GenreCard(genre.copy(coverUrl=state.genreCovers[genre.id] ?: genre.coverUrl),fixedBounds=true,modifier=(if(genre.id==state.genres.firstOrNull()?.id) Modifier.focusRequester(firstGenre) else Modifier).then(homeReturnFocus("genre:${genre.id}"))) { state.launch { state.openGenre(genre) } } }
                        if(genreLimit<state.genres.size) item(key="more-genres") {
                            LoadMoreTile(Modifier.width(BrowseTileWidth).height(LocalShortcutHeightRP270.current)) {genreLimit+=20}
                        } else item(key="genres_more") {FocusButton(tr("Ver todos","View all"),modifier=Modifier.width(BrowseTileWidth).height(LocalShortcutHeightRP270.current).then(homeReturnFocus("genres:more"))) {onNavigate(Screen.COLLECTIONS)}}
                    }
                    }
                } }
                if(picks("comfort_comedies").isNotEmpty() || !state.comfortComedyMatch || state.comfortComedyPicks.isEmpty()) shelf(key="comfort_comedies") {
                    if(picks("comfort_comedies").isNotEmpty()) {
                        SpotlightRail(tr("Comedias para desconectar","Comfort comedies"),picks("comfort_comedies"),
                            eyebrow=tr("TUS FAVORITAS · RISAS · BUENA COMPAÑÍA","FAMILIAR FAVORITES · LAUGHS · GOOD COMPANY"),onClick=openItem)
                    } else Column(Modifier.padding(horizontal=TvLookRP286.margin,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        Text(tr("Comedias para desconectar","Comfort comedies"),color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold)
                        Text(if(state.comfortComedyLoading) tr("Preparando historias para ti…","Preparing stories for you…") else state.comfortComedyMessage.ifBlank {tr("Descubre tu próxima comedia favorita.","Find your next favorite comedies.")},color=Muted)
                        if(!state.comfortComedyLoading) FocusButton(tr("Ver comedias","Explore comedies")) {state.launch {state.loadComfortComedyHome()}}
                    }
                }
                if(picks("novelas").isNotEmpty() || !state.novelasMatch || state.novelasPicks.isEmpty()) shelf(key="novelas") {
                    if(state.novelasMatch && picks("novelas").isNotEmpty()) {
                        SpotlightRail(tr("Novelas que atrapan","Telenovelas to fall for"),picks("novelas"),
                            eyebrow=tr("GRANDES AMORES · SECRETOS · HISTORIAS INOLVIDABLES","BIG LOVE · SECRETS · UNFORGETTABLE STORIES"),onClick=openItem)
                    } else Column(Modifier.padding(horizontal=TvLookRP286.margin,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        Text(tr("Novelas que atrapan","Telenovelas to fall for"),color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold)
                        Text(if(state.novelasLoading) tr("Preparando historias para ti…","Preparing stories for you…") else state.novelasMessage.ifBlank {tr("Descubre tus próximas novelas favoritas.","Find your next favorite telenovelas.")},color=Muted)
                        if(!state.novelasLoading) FocusButton(tr("Ver novelas","Explore telenovelas")) {state.launch {state.loadNovelasHome()}}
                    }
                }
                if(picks("for_you").isNotEmpty()) shelf(key="for_you") { SpotlightRail(title=tr("Para ti · según lo que ves","For you · Based on what you watch"),rows=picks("for_you"),onClick=openItem) }
                if(state.becauseWatchedMatches && picks("because_you_watched").isNotEmpty()) shelf(key="because_you_watched") {
                    SpotlightRail(tr("Porque viste ","Because you watched ")+state.becauseWatchedTitle,picks("because_you_watched"),
                        eyebrow=tr("MÁS HISTORIAS PARA TI","MORE STORIES FOR YOU"),onClick=openItem)
                }
                if(picks("ranked_movies").isNotEmpty()) shelf(key="ranked_movies") {
                    SpotlightRail(if(picks("ranked_movies").size<=10) tr("Top 10 · Películas","Top 10 · Movies") else tr("Películas en tendencia","Trending movies"),picks("ranked_movies"),
                        ranked=true,eyebrow=tr("TENDENCIAS EN BRUNIO","TRENDING ON BRUNIO"),onClick=openItem)
                }
                if(state.familiarHomeMatches && picks("oscar_picks").isNotEmpty()) shelf(key="oscar_picks") {
                    SpotlightRail(tr("Oscar · Ganadoras y nominadas","Oscar · Winners & nominees"),picks("oscar_picks"),
                        awardLabels=true,eyebrow=tr("SELECCIÓN · PREMIOS ÓSCAR","CURATED · OSCARS"),onClick=openItem)
                }
                if(state.familiarHomeMatches && picks("emmy_picks").isNotEmpty()) shelf(key="emmy_picks") {
                    SpotlightRail(tr("Emmy · Series premiadas","Emmy · Award-winning series"),picks("emmy_picks"),
                        awardLabels=true,eyebrow=tr("SELECCIÓN · PREMIOS EMMY","CURATED · EMMYS"),onClick=openItem)
                }
                if(picks("rewatch_favorites").isNotEmpty()) shelf(key="rewatch_favorites") {
                    SpotlightRail(tr("Ojalá olvidarlas para verlas otra vez","Make me forget so I can rewatch"),picks("rewatch_favorites"),
                        eyebrow=tr("PELÍCULAS Y SERIES · HISTORIAS INOLVIDABLES","MOVIES & SERIES · UNFORGETTABLE STORIES"),onClick=openItem)
                }
                if(state.familiarHomeMatches && picks("romance_picks").isNotEmpty()) shelf(key="romance_picks") {
                    SpotlightRail(tr("Historias de amor","Romance & love stories"),picks("romance_picks"),onClick=openItem)
                }
                if(state.familiarHomeMatches && picks("korean_picks").isNotEmpty()) shelf(key="korean_picks") {
                    SpotlightRail(tr("Dramas coreanos","K-dramas"),picks("korean_picks"),onClick=openItem)
                }
                if(state.familiarHomeMatches && picks("classic_picks").isNotEmpty()) shelf(key="classic_picks") {
                    SpotlightRail(tr("Clásicos de siempre","Timeless classics"),picks("classic_picks"),onClick=openItem)
                }
                if(!simple) shelf(key="franchises_home") {
                    CollectionRail(tr("Franquicias","Franchises"),franchiseTilesRP262()) {tile ->
                        state.launch {state.openFranchiseTileRP262(tile)}
                    }
                }
                if(picks("seasonal").isNotEmpty()) shelf(key="seasonal") {
                    SpotlightRail(seasonalTitle(state.seasonalTheme),picks("seasonal"),onClick=openItem,
                        eyebrow=tr("SELECCIÓN DE TEMPORADA","SEASONAL SPOTLIGHT"))
                }
                if(picks("movies").isNotEmpty()) shelf(key="movies") { SpotlightRail(title=tr("Películas populares","Popular · Movies"),rows=picks("movies"),onClick=openItem) }
                if(picks("series").isNotEmpty()) shelf(key="series") { SpotlightRail(title=tr("Series populares","Popular · Series"),rows=picks("series"),onClick=openItem) }
                if(picks("top").isNotEmpty()) shelf(key="top") { SpotlightRail(title=tr("Mejor valorados","Top Rated"),rows=picks("top"),onClick=openItem) }
                if(picks("now_playing").isNotEmpty()) shelf(key="now_playing") { SpotlightRail(tr("Estrenos en cartelera","Now playing"),picks("now_playing"),onClick=openItem) }
                if(picks("best_series").isNotEmpty()) shelf(key="best_series") { SpotlightRail(tr("Series mejor valoradas","Top rated series"),picks("best_series"),onClick=openItem) }
                if(picks("action").isNotEmpty()) shelf(key="action") { SpotlightRail(tr("Acción para esta noche","Action tonight"),picks("action"),onClick=openItem) }
                if(picks("scifi").isNotEmpty()) shelf(key="scifi") { SpotlightRail(tr("Ciencia ficción","Science fiction"),picks("scifi"),onClick=openItem) }
                if(picks("comedy").isNotEmpty()) shelf(key="comedy") { SpotlightRail(tr("Algo para reír","Time for a comedy"),picks("comedy"),onClick=openItem) }
                if(picks("thrillers").isNotEmpty()) shelf(key="thrillers") { SpotlightRail(tr("Suspenso y misterio","Thrillers & mystery"),picks("thrillers"),onClick=openItem) }
                if(state.holidayHomeMatches && picks("horror_movies").isNotEmpty()) shelf(key="horror_movies") {
                    SpotlightRail(tr("Terror","Horror"),picks("horror_movies"),onClick=openItem)
                }
                if(picks("christmas_movies").isNotEmpty() || !state.holidayHomeMatches || state.christmasPicks.isEmpty()) shelf(key="christmas_movies") {
                    if(state.holidayHomeMatches && picks("christmas_movies").isNotEmpty()) {
                        SpotlightRail(tr("Películas navideñas","Christmas Movies"),picks("christmas_movies"),
                            eyebrow=tr("UN POCO DE MAGIA NAVIDEÑA","A LITTLE CHRISTMAS MAGIC"),onClick=openItem)
                    } else Column(Modifier.padding(horizontal=TvLookRP286.margin,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text(tr("Películas navideñas","Christmas Movies"),color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
                        Text(if(state.holidayHomeLoading) tr("Cargando…","Loading…") else state.holidayHomeMessage.ifBlank {tr("Carga la selección de Navidad.","Load the Christmas selection.")},color=Muted,fontSize=14.sp)
                        if(!state.holidayHomeLoading) FocusButton(tr("Reintentar","Retry")) {state.launch {state.loadHolidayHome()}}
                    }
                }
                for(theme in TvHomeCatalogRP262.themes) {
                    val titles=picks(theme.key)
                    if(titles.isNotEmpty()) shelf(theme.key) {
                        val title=tr(theme.es,theme.en)
                        SpotlightRail(title,titles,onClick=openItem)
                    }
                }
                val sortedSections=homeSections.filter {it.key !in hidden &&
                    (it.key!="discovery-retry" || "discovery-picks" !in hidden)}
                    .sortedBy {section -> order.indexOf(section.key).let {if(it<0) Int.MAX_VALUE else it}}
                val byKey=sortedSections.associateBy {it.key}
                val orderedSectionsRP165=shortcutOrderRP270(sortedSections.map {it.key}).map {byKey.getValue(it)}
                positionRP165.sectionKeys=listOf("brunio-featured")+orderedSectionsRP165.map {it.key}
                orderedSectionsRP165.forEach {section ->
                    val index=shelfIndex++
                    val focusTargetRP198=rowFocusRP198.getOrPut(section.key) {FocusRequester()}
                    item(key=section.key) {
                        CompositionLocalProvider(LocalHomeShelfKey provides section.key) {
                            HomeShelfFrame(index,scroll,
                                Modifier.fillMaxWidth()
                                    .focusRequester(focusTargetRP198),
                                section.content)
                        }
                    }
                }
            }
        }
        Sidebar(Screen.HOME,state.activeProfile.name,onNavigate,state.unreadNoticeCount,state.activeProfile,
            homeHeader=homeHeader,homeHeaderFallback=homeHeaderFallback,
            onHeaderFocused={menuActive=true},onEditPicture={ state.profilePhotoEditor=state.activeProfile },kids=state.kidsMode,
            onPassport={state.openPairing(passport=true)},
            onMoveDown=({
                // RP198: exit header toward the visible shelf; preserve scroll and row memory.
                cancelHeaderWork()
                headerWork.add(scope.launch {
                    withFrameNanos { }
                    val selectedRow=positionRP165.rowKey
                    val visible=scroll.layoutInfo.visibleItemsInfo.any {it.key==selectedRow}
                    val target=when {
                        visible && selectedRow=="brunio-featured" -> featuredFocus
                        visible -> rowFocusRP198[selectedRow]
                        heroVisible && rankedHome.isNotEmpty() -> featuredFocus
                        else -> null
                    }
                    val resolved=target?.let {runCatching {it.requestFocus()}.getOrDefault(false)} ?: false
                    if(!resolved) runCatching {contentFocus.requestFocus()}
                })
                Unit
            }))
        }
    }
    }
    }
}

@Composable
private fun DirectorRail(state: AppState) = DirectorRailRP58(state)

@Composable
private fun TopTenHero(rows: List<MediaSummary>, onOpen: (MediaSummary) -> Unit, onFocused: (Boolean) -> Unit = {}, onBackdrop: (String?) -> Unit = {},buttonModifier: Modifier = Modifier,randomChoosing: Boolean=false,onRandom: (() -> Unit)?=null) {
    if (rows.isEmpty()) {
        Box(Modifier.fillMaxWidth().height(160.dp).padding(horizontal=40.dp),contentAlignment=Alignment.CenterStart) {
            onRandom?.let { play -> FocusButton(tr("Reproducir aleatorio","Play random"),modifier=buttonModifier) { play() } }
        }
        return
    }
    var index by remember(rows.map { it.cloudId }) { mutableIntStateOf(0) }
    var heroFocused by remember { mutableStateOf(false) }
    val safeIndex = index.coerceIn(0, rows.lastIndex)
    val hero = rows[safeIndex]
    LaunchedEffect(hero.backdrop) { onBackdrop(hero.backdrop) }

    LaunchedEffect(rows.map { it.cloudId }) {
        while (true) {
            delay(6500)
            if(!heroFocused) index = (index + 1) % rows.size
        }
    }

    Box(Modifier.fillMaxWidth().height(290.dp)) {
        Crossfade(hero, animationSpec = tween(260, easing = LinearOutSlowInEasing), label = "topHero") { item ->
            AsyncImage(item.backdrop, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x08000000), Color(0x2C000000), Bg), startY = 120f)))
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0xF8050505), Color(0xB0050505), Color.Transparent), endX = 1000f)))
        Column(Modifier.align(Alignment.CenterStart).padding(start=34.dp,end=24.dp).fillMaxWidth(.64f)) {
            Text(tr("TOP 10 · TENDENCIAS DE LA SEMANA","TOP 10  ·  TRENDING THIS WEEK"), color = Accent, fontSize = 12.sp, lineHeight=15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(hero.title, color = Color.White, fontSize = 30.sp, lineHeight=35.sp, fontWeight = FontWeight.Black, maxLines = 2)
            Spacer(Modifier.height(10.dp))
            Text("${hero.year}  ·  ★ ${"%.1f".format(hero.rating)}", color = Color(0xFFE0E0E0), fontSize = 14.sp, lineHeight=17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Text(hero.overview, color = Color(0xFFE7E7EA), fontSize = 15.sp, lineHeight=18.sp, maxLines = 2, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(20.dp))
            FlowRow(horizontalArrangement=Arrangement.spacedBy(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                FocusButton(tr("Ver detalles","View Details"),primary=true,onFocused={ heroFocused=it; onFocused(it) },modifier=buttonModifier) { onOpen(hero) }
                onRandom?.let { play -> FocusButton(if(randomChoosing) tr("Eligiendo…","Choosing…") else tr("Reproducir aleatorio","Play random"),onFocused={ heroFocused=it; onFocused(it) }) { play() } }
            }
        }
        Text("#${safeIndex+1}",color=Accent.copy(alpha=.8f),fontSize=104.sp,fontWeight=FontWeight.Black,modifier=Modifier.align(Alignment.CenterEnd).padding(end=42.dp))
        Row(
            Modifier.align(Alignment.BottomEnd).padding(end = 34.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            rows.forEachIndexed { i, _ ->
                Box(
                    Modifier.width(if (i == safeIndex) 32.dp else 8.dp).height(8.dp)
                        .background(if (i == safeIndex) Color.White else Color(0xFFBDBDBD), RoundedCornerShape(8.dp))
                )
            }
        }
    }
}

@Composable
private fun MediaRail(
    title: String,
    rows: List<MediaSummary>,
    landscape: Boolean = false,
    compact: Boolean = false,
    progressFor: (MediaSummary) -> Double? = { null },
    onLongClick: ((MediaSummary) -> Unit)? = null,
    onClick: (MediaSummary) -> Unit
) {
    SpotlightRail(title,rows,landscape,progressFor,onLongClick=onLongClick,onClick=onClick)
}

private fun franchiseTilesRP262():List<CollectionTile> =
    listOf(CollectionTile(TvHomeCatalogRP262.UPCOMING,tr("Próximamente","Coming soon"),"")) +
        com.miflix.native2.data.FranchiseCatalogRP29.brands.map {(brand,label)->CollectionTile("franchise:$brand",label,"")}

private suspend fun AppState.openFranchiseTileRP262(tile:CollectionTile) {
    if(tile.id==TvHomeCatalogRP262.UPCOMING) openHomeShelf(tile.id,tile.title,emptyList())
    else openFranchise(tile.id.substringAfter(":"))
}

@Composable
private fun CollectionRail(title: String, rows: List<CollectionTile>, onClick: (CollectionTile) -> Unit) {
    val more=LocalHomeShelfMore.current
    val shelfKey=LocalHomeShelfKey.current
    val railScroll=homeRailStateRP165("collection:$shelfKey:$title")
    var limit by androidx.compose.runtime.saveable.rememberSaveable(shelfKey,title) {
        mutableIntStateOf(if(shelfKey=="streaming") 5 else 10)
    }
    val visible=if(more!=null) rows.take(limit) else rows
    val firstCard=remember {FocusRequester()}
    var selectedTileRP61 by androidx.compose.runtime.saveable.rememberSaveable(title) {mutableStateOf(rows.firstOrNull()?.id)}
    val tileFocusRP61=remember {mutableMapOf<String,FocusRequester>()}
    Column(Modifier.fillMaxWidth().height(208.dp)) {
        Text(title, color = Color.White, fontSize = 22.sp, lineHeight=26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal=TvLookRP286.margin).padding(bottom = 8.dp))
        HomeHorizontalRail {
        LazyRow(
            modifier=Modifier.fillMaxWidth().smoothHorizontalDpad().firstCardOnDown(railScroll,firstCard,restoreIndex={rows.indexOfFirst {it.id==selectedTileRP61}.coerceAtLeast(0)},restoreFocus={index ->rows.getOrNull(index)?.let {tileFocusRP61[it.id]}}),
            state=railScroll,
            // Each tile sits 7 dp inside its slot.
            contentPadding = PaddingValues(horizontal=TvLookRP286.margin-7.dp,vertical=8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(visible, key = { it.id }) { tile ->
                val tileFocus=remember(tile.id) {FocusRequester()}
                DisposableEffect(tile.id,tileFocus) {
                    tileFocusRP61[tile.id]=tileFocus
                    onDispose {if(tileFocusRP61[tile.id]===tileFocus) tileFocusRP61.remove(tile.id)}
                }
                Box(Modifier.focusRequester(tileFocus).onFocusChanged {if(it.hasFocus) selectedTileRP61=tile.id}.then(homeReturnFocus("collection:$title:${tile.id}"))) {
                    CollectionCard(tile) { onClick(tile) }
                }
            }
            if(more!=null && limit<rows.size) item(key="append-collections") {
                LoadMoreTile(Modifier.width(180.dp).height(136.dp)) {limit+=20}
            } else if(more!=null) item(key="collection_more") {
                FocusButton(tr("Ver todos","View all"),modifier=Modifier.width(180.dp).height(136.dp).then(homeReturnFocus("more:$shelfKey"))) {more(shelfKey,title,emptyList())}
            }
        }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CatalogScreen(state: AppState, title: String, catalog: List<MediaSummary>, onBack: () -> Unit, footer: (@Composable () -> Unit)? = null, header: (@Composable () -> Unit)? = null) {
    BackHandler(onBack = onBack)
    val localCatalogKey=state.localCatalogKeyRC100(title)
    var showLocalFilters by remember(localCatalogKey) {mutableStateOf(false)}
    if(showLocalFilters) LocalCatalogFiltersRC100(state,localCatalogKey,catalog) {showLocalFilters=false}
    val visibleCatalog=localCatalogRC100(state,localCatalogKey,catalog)
    val catalogScroll=androidx.compose.runtime.saveable.rememberSaveable(title,saver=androidx.compose.foundation.lazy.grid.LazyGridState.Saver) { androidx.compose.foundation.lazy.grid.LazyGridState() }
    var previousCount by remember(title) {mutableIntStateOf(catalog.size)}
    var newBatchStart by remember(title) {mutableIntStateOf(-1)}
    val newBatchFocus=remember {FocusRequester()}
    LaunchedEffect(catalog.size,title) {
        val before=previousCount
        previousCount=catalog.size
        if(state.screen==Screen.GENRE_DETAIL && before>0 && catalog.size>before && visibleCatalog.size==catalog.size) {
            newBatchStart=before
            catalogScroll.scrollToItem(before/25)
            withFrameNanos { }
            runCatching {newBatchFocus.requestFocus()}
        }
    }
    BrowseReturnScope("catalog:$title") {
    AppShell(state, state.screen, { state.screen = it }) {
        Column(Modifier.fillMaxSize().padding(start=tvMarginRP286(34.dp),top=8.dp,end=if(TvSkinRP287.on) 0.dp else 34.dp)) {
            Row(Modifier.fillMaxWidth().padding(end=if(TvSkinRP287.on) 48.dp else 0.dp),verticalAlignment=Alignment.CenterVertically) {
                Text(title,color=Color.White,fontSize=24.sp,lineHeight=29.sp,fontWeight=FontWeight.Black,modifier=Modifier.weight(1f))
                Text("${visibleCatalog.size}/${catalog.size} "+tr("cargados","loaded"),color=Muted,fontSize=12.sp)
                if(state.localExtras.enabled("filters")) CatalogFilterRP270(tr("Filtros locales","Local filters")) {showLocalFilters=true}
            }
            header?.invoke()
            CompositionLocalProvider(LocalBringIntoViewSpec provides homeVerticalFocusSpec()) {
                LazyVerticalGrid(columns=GridCells.Fixed(1),state=catalogScroll,modifier=Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement=Arrangement.spacedBy(16.dp),contentPadding=PaddingValues(top=8.dp,bottom=42.dp)) {
                    gridItems(visibleCatalog.chunked(25),key={it.first().cloudId}) { items ->
                        val newBatch=items.any { it.cloudId==catalog.getOrNull(newBatchStart)?.cloudId }
                        ContentCarouselRow(state,"catalog:$title:${items.first().cloudId}","",items,
                            progressFor={state.progress[it.cloudId]?.percent},entryFocus=newBatchFocus.takeIf {newBatch},
                            onClick={ item -> state.launch {state.open(item,upcoming=state.screen==Screen.GENRE_DETAIL && state.genreUpcoming)} })
                    }
                    if(footer!=null) item { footer() }
                }
            }
        }
    }
    }
}

@Composable
fun SearchScreen(state: AppState, onBack: () -> Unit) = key(state.searchVisitRP270) { CinematicSearchScreen(state,onBack) }

@Composable
fun CollectionsScreen(state: AppState, onBack: () -> Unit) {
    LaunchedEffect(state.activeProfile.id,state.interfaceLanguage) {state.loadChristmasCollection()}
    val genreScroll=rememberLazyListState()
    val firstGenre=remember {FocusRequester()}
    BackHandler(onBack = onBack)
    LaunchedEffect(Unit) { state.loadDiscoveryArt(); state.loadHomeExtras(); runCatching { state.loadComingSoon() }.onFailure { state.error=it.message } }
    val years = (java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) downTo 1990).map { year -> CollectionTile("year:$year", year.toString(), "") }
    BrowseReturnScope("collections") {
    AppShell(state, Screen.COLLECTIONS, { state.screen = it }) {
        CatalogListRP270(state,"collections") {
            item {
                Column(Modifier.padding(horizontal=tvMarginRP286(34.dp))) {
                    Text(tr("Colecciones","Collections"), color = Color.White, fontSize = 32.sp, lineHeight=38.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.height(5.dp))
                    Text(tr("Plataformas, géneros y películas por año.","Streaming services, genres and movies by year."), color = Muted, fontSize = 14.sp, lineHeight=17.sp)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        CatalogFilterRP270(tr("Filtro personalizado","Custom filter"),modifier=homeReturnFocus("collections:filter")) {state.screen=Screen.CUSTOM_FILTER}
                        CatalogFilterRP270(tr("Óscar por año","Oscars by year"),modifier=homeReturnFocus("collections:oscars")) {state.screen=Screen.OSCARS}
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
            item(key="christmas_collection") {
                Column {
                    if(state.christmasCollectionPicks.isNotEmpty()) {
                        SpotlightRail(tr("Películas navideñas · Mejor valoradas","Christmas Movies · Best rated"),state.christmasCollectionPicks,
                            onClick={state.launch {state.open(it)}})
                    }
                }
            }
            if(state.christmasCollectionPicks.isNotEmpty()) item("christmas-all") {
                        FeatureActionCard(tr("Explorar Navidad","Explore Christmas Movies"),tr("Las mejores · Carga 25 más","Best rated · Load 25 more"),
                            modifier=Modifier.padding(start=tvMarginRP286(34.dp),bottom=20.dp).width(370.dp).then(homeReturnFocus("collections:christmas"))) {
                            state.launch {state.openChristmasCollection()}
                        }
            } else item("christmas-empty") {
                    Column(Modifier.padding(horizontal=tvMarginRP286(34.dp),vertical=18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                        Text(tr("Películas navideñas","Christmas Movies"),color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold)
                        Text(if(state.christmasCollectionLoading) tr("Cargando…","Loading…") else state.christmasCollectionMessage,color=Muted)
                        if(!state.christmasCollectionLoading) FocusButton(tr("Reintentar","Retry")) {state.launch {state.loadChristmasCollection()}}
                    }
            }
            item("franchises") {
                Text(tr("Franquicias","Franchises"),color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(start=tvMarginRP286(34.dp),bottom=12.dp))
                LazyRow(Modifier.fillMaxWidth(),contentPadding=PaddingValues(horizontal=tvMarginRP286(28.dp),vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                    items(franchiseTilesRP262(),key={it.id}) { tile ->
                        Box(homeReturnFocus(tile.id)) {CollectionCard(tile) {state.launch {state.openFranchiseTileRP262(tile)}}}
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            item("genres") { Column {
                Text(tr("Géneros","Genres"),color=Color.White,fontSize=24.sp,lineHeight=29.sp,fontWeight=FontWeight.Bold,
                    modifier=Modifier.padding(start=tvMarginRP286(34.dp),bottom=16.dp))
                LazyRow(modifier=Modifier.fillMaxWidth().padding(horizontal=if(TvSkinRP287.on) 0.dp else 26.dp).firstCardOnDown(genreScroll,firstGenre),state=genreScroll,contentPadding=PaddingValues(horizontal=if(TvSkinRP287.on) 48.dp else 8.dp,vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(18.dp)) {
                    items(state.genres,key={it.id}) { genre -> GenreCard(genre.copy(coverUrl=state.genreCovers[genre.id] ?: genre.coverUrl),modifier=(if(genre.id==state.genres.firstOrNull()?.id) Modifier.focusRequester(firstGenre) else Modifier).then(homeReturnFocus("genre:${genre.id}"))) { state.launch { state.openGenre(genre) } } }
                }
                Spacer(Modifier.height(24.dp))
            } }
            if(state.comingMovies.isNotEmpty()) item("upcoming-movies") { SpotlightRail(tr("Próximamente · Películas","Coming Soon · Movies"),state.comingMovies,onClick={ state.launch { state.open(it,upcoming=true) } }) }
            if(state.comingSeries.isNotEmpty()) item("upcoming-series") { SpotlightRail(tr("Próximamente · Series","Coming Soon · Series"),state.comingSeries,onClick={ state.launch { state.open(it,upcoming=true) } }) }
            item("directors") { DirectorRail(state) }
            item("providers") { CollectionRail(tr("Plataformas","Streaming"), StreamingTiles) { tile -> state.launch { state.openCollection(tile.id, tile.title) } } }
            listOf("series" to tr("Series por año","Series by Year"),"documentary" to tr("Documentales por año","Documentaries by Year")).forEach { (category,label) ->
                item("years:$category") {
                    Text(label,color=Color.White,fontSize=22.sp,fontWeight=tvHeadRP287,modifier=Modifier.padding(start=tvMarginRP286(34.dp),top=8.dp,bottom=10.dp))
                    LazyRow(Modifier.fillMaxWidth().padding(horizontal=if(TvSkinRP287.on) 0.dp else 26.dp),contentPadding=PaddingValues(horizontal=if(TvSkinRP287.on) 48.dp else 8.dp,vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        items(years,key={it.id}) { tile -> CatalogFilterRP270(tile.title,modifier=Modifier.width(106.dp).then(homeReturnFocus("year:$category:${tile.id}"))) { state.launch { state.openYear(tile.title.toInt(),category) } } }
                    }
                    Spacer(Modifier.height(28.dp))
                }
            }
            item("years:movie") {
                Text(tr("Películas por año","Movies by Year"), color = Color.White, fontSize = 22.sp, lineHeight=26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start=tvMarginRP286(34.dp), top = 8.dp, bottom = 10.dp))
                LazyRow(modifier=Modifier.fillMaxWidth().padding(horizontal=if(TvSkinRP287.on) 0.dp else 26.dp),contentPadding = PaddingValues(horizontal=if(TvSkinRP287.on) 48.dp else 8.dp,vertical=8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(years, key = { it.id }) { tile ->
                        CatalogFilterRP270(tile.title, modifier = Modifier.width(106.dp).then(homeReturnFocus("year:movies:${tile.id}"))) { state.launch { state.openCollection(tile.id, tile.title) } }
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
    }
}

@Composable
fun GenresScreen(state: AppState, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    AppShell(state, Screen.GENRES, { state.screen = it }) {
        Column(Modifier.fillMaxSize().padding(34.dp)) {
            Text(tr("Géneros","Genres"), color = Color.White, fontSize = 32.sp, lineHeight=38.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(6.dp))
            Text(tr("40–50 resultados por género, entre películas y series.","40–50 results per genre, mixing movies and series."), color = Muted, fontSize = 14.sp, lineHeight=17.sp)
            Spacer(Modifier.height(24.dp))
            LazyColumn(contentPadding = PaddingValues(bottom = 50.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val chunks = state.genres.chunked(4)
                items(chunks.size, key = { it }) { idx ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        chunks[idx].forEach { g -> GenreCard(g) { state.launch { state.openGenre(g) } } }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreCard(g: GenreDefinition,modifier: Modifier=Modifier,fixedBounds: Boolean=false,onClick: () -> Unit) {
    var focused by remember(g.id) { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused && !fixedBounds) 1.012f else 1f, tween(80), label = "genreScale")
    Column(Modifier.width(if(fixedBounds) BrowseTileWidth else BrowseTileSlotWidth)) {
        Box(Modifier.width(if(fixedBounds) BrowseTileWidth else BrowseTileSlotWidth).height(if(fixedBounds) LocalShortcutHeightRP270.current else BrowseTileSlotHeight),contentAlignment=Alignment.Center) {
            Box(modifier.width(BrowseTileWidth).height(if(fixedBounds) LocalShortcutHeightRP270.current else BrowseTileHeight).graphicsLayer { scaleX=scale;scaleY=scale }
                .onFocusChanged { focused=it.isFocused }.tvClick(onClick).clickable(onClick=onClick)
                .clip(RoundedCornerShape(14.dp)).background(Panel)
                .border(if(focused) 2.dp else 1.dp,if(focused) tvFocusInkRP286() else PanelBorder,RoundedCornerShape(14.dp))) {
                if(g.coverUrl.isNotBlank()) AsyncImage(g.coverUrl,g.title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(0xEA08080D)))))
                Text(g.title,color=Color.White,fontSize=18.sp,lineHeight=22.sp,fontWeight=FontWeight.Bold,
                    maxLines=2,overflow=TextOverflow.Ellipsis,
                    modifier=Modifier.align(Alignment.BottomStart).padding(12.dp))
            }
        }

    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlatformScreen(state: AppState, onBack: () -> Unit) {
    if(state.platformId.startsWith("mood:")) {
        MoodPageRP269(state,onBack)
        return
    }
    if (state.platformId == "natgeo") {
        NatGeoCarouselScreen(state, onBack)
        return
    }
    BackHandler(onBack = onBack)
    BrowseReturnScope("platform:${state.platformTitle}:${state.platformEntry}") {
        AppShell(state, Screen.PLATFORM_DETAIL, { state.screen = it }) {
            val scroll=rememberLazyListState()
            var mood by remember(state.platformEntry) { mutableStateOf("") }
            val allSections = state.visiblePlatformSections
            val charts = allSections.filter { it.id == "top-movies" || it.id == "top-series" }
            val remaining = allSections.filterNot { it in charts }
            val sections = if(mood.isBlank()) remaining else remaining.filter { it.id == mood }
            val firstId = (charts.firstOrNull() ?: allSections.firstOrNull())?.id
            val firstCard = remember(state.platformEntry) { FocusRequester() }
            val initialFocus = firstCard.takeIf { state.platformEntryFocusPending && firstId != null }
            val orderedMoods = platformMoodOptions(state.platformId,allSections)
            val rail: @Composable (CatalogSection) -> Unit = { section ->
                CompositionLocalProvider(LocalHomeShelfKey provides section.id,LocalHomeShelfPaging provides true) {
                    SpotlightRail(
                        section.title,section.items,landscape=section.landscape,
                        rankFor={ section.ranks[it.cloudId] },
                        entryFocus=firstCard.takeIf { section.id == firstId },
                        resetEntryFocus=initialFocus != null && section.id == firstId,
                        onEntryFocused={ state.platformEntryFocusPending = false },
                        onClick={state.launch {state.open(it)}}
                    )
                }
            }
            LaunchedEffect(state.platformEntry, firstId) {
                if(initialFocus == null) return@LaunchedEffect
                scroll.scrollToItem(0)
                repeat(8) {
                    withFrameNanos { }
                    if(!state.platformEntryFocusPending || runCatching { firstCard.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
                }
            }
            CompositionLocalProvider(LocalBringIntoViewSpec provides homeVerticalFocusSpec()) {
                LazyColumn(Modifier.fillMaxSize().smoothVerticalDpad {!scroll.isScrollInProgress},state=scroll,
                    contentPadding=PaddingValues(top=32.dp,bottom=64.dp)) {
                    item {
                        Column(Modifier.padding(horizontal=tvMarginRP286(34.dp))) {
                            Text(state.platformTitle,color=Color.White,fontSize=34.sp,lineHeight=41.sp,fontWeight=FontWeight.Black)
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                    if(mood.isBlank()) items(charts,key={it.id}) { rail(it) }
                    if(orderedMoods.size > 1) item(key="platform-mood") {
                        Column(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                            Text(tr("¿Qué te apetece hoy?","What are you in the mood for?"),color=Color.White,
                                fontSize=22.sp,fontWeight=FontWeight.Bold,modifier=Modifier.padding(horizontal=tvMarginRP286(40.dp)))
                            LazyRow(
                                Modifier.fillMaxWidth().smoothHorizontalDpad(),
                                contentPadding=PaddingValues(horizontal=tvMarginRP286(40.dp),vertical=4.dp),
                                horizontalArrangement=Arrangement.spacedBy(12.dp)
                            ) {
                                items(orderedMoods,key={it.first}) { (id,label,cover) ->
                                    PlatformMoodCard(label,cover,selected=mood==id) { mood = id }
                                }
                            }
                        }
                    }
                    items(sections,key={it.id}) { rail(it) }
                }
            }
        }
    }
}

internal fun platformMoodOptions(provider: String, sections: List<CatalogSection>): List<Triple<String,String,String?>> {
    val themes = if(provider=="natgeo") listOf(
        "nature-latest" to tr("Al aire libre","Into the wild"),
        "space-latest" to tr("Fuera de este mundo","Out of this world"),
        "history-latest" to tr("Un viaje al pasado","Travel back in time")
    ) else listOf(
        "action-latest" to tr("A toda velocidad","Full throttle"),
        "comedy-latest" to tr("Para reír un rato","Up for a laugh"),
        "thriller-latest" to tr("Al borde del asiento","On the edge"),
        "romance-latest" to tr("Algo romántico","In the mood for love"),
        "adventure-latest" to tr("De aventura","Up for an adventure"),
        "scifi-latest" to tr("Otros mundos","Other worlds"),
        "horror-latest" to tr("Para asustarme","Give me a scare"),
        "family-latest" to tr("En familia","Family time"),
        "animation-latest" to tr("Algo animado","Something animated"),
        "drama-latest" to tr("Que me emocione","Something moving"),
        "mystery-latest" to tr("Para resolver un misterio","Solve a mystery"),
        "crime-latest" to tr("Crimen e investigación","Crime and investigation")
    )
    val filters = (themes + listOf(
        "quick-watch" to tr("Tengo poco tiempo","Short on time"),
        "hidden-gems" to tr("Quiero descubrir algo","Surprise me"),
        "documentaries" to tr("Quiero aprender algo","Learn something new"),
        "recent" to tr("Algo nuevo","Something new"),
        "seasonal" to tr("De temporada","Seasonal"),
        "for-you" to tr("Para mí","For me")
    )).mapNotNull { (id,label) ->
        val section = sections.firstOrNull { it.id == id } ?: return@mapNotNull null
        Triple(id,label,section.items.firstNotNullOfOrNull { it.backdrop ?: it.poster })
    }
    val cover = sections.firstOrNull()?.items?.firstNotNullOfOrNull { it.backdrop ?: it.poster }
    return listOf(Triple("",tr("Todo","All"),cover)) + filters
}

@Composable
internal fun PlatformMoodCard(label: String, cover: String?, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    var focused by remember { mutableStateOf(false) }
    val outline = when {
        focused -> Color.White
        selected -> if(TvSkinRP287.on) Color.White.copy(alpha=.6f) else Accent
        else -> Color.White.copy(alpha=if(TvSkinRP287.on) .09f else .18f)
    }
    Box(
        Modifier.width(218.dp).height(114.dp)
            .onFocusChanged { focused=it.isFocused }.tvClick(onClick).clickable(onClick=onClick)
            .clip(shape).background(Brush.linearGradient(if(TvSkinRP287.on) listOf(Color(0xFF2A2A2E),Color(0xFF141417)) else listOf(Color(0xFF302044),Color(0xFF101423))))
            .border(if(focused) 3.dp else if(selected) 2.dp else 1.dp,outline,shape)
    ) {
        if(cover!=null) LoadingArtworkRP58(cover,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x1A080610),Color(0xE6090710)))))
        Text(label,color=Color.White,fontSize=18.sp,lineHeight=21.sp,fontWeight=FontWeight.Bold,
            maxLines=2,overflow=TextOverflow.Ellipsis,
            modifier=Modifier.align(Alignment.BottomStart).padding(horizontal=14.dp,vertical=12.dp))
        if(selected) Text("✓",color=Color.White,fontSize=15.sp,fontWeight=FontWeight.Bold,
            modifier=Modifier.align(Alignment.TopEnd).padding(9.dp).background(Color(0xB3141021),RoundedCornerShape(8.dp)).padding(horizontal=7.dp,vertical=2.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DetailsScreen(state: AppState, onBack: () -> Unit) {
    val item = state.selected ?: return
    val details = state.details
    val saved = state.progress[item.cloudId]
    val progressRP292=state.progress[item.cloudId]
    LaunchedEffect(item.cloudId,progressRP292?.season,progressRP292?.episode,(progressRP292?.percent ?: 0.0)>=96.0,state.details?.imdbId) {state.refreshPrimaryEpisodeRP292(item)}
    val warmupRP90=state.detailsWarmupKeyRP90(item)
    LaunchedEffect(warmupRP90) {if(warmupRP90!=null) state.prefetchDetailsRP90(item,warmupRP90)}
    DisposableEffect(warmupRP90) {onDispose {state.endVideoWarmupRP91(warmupRP90)}}
    DisposableEffect(item.cloudId) {onDispose {state.leaveDetailsWarmupRP90(item.cloudId)}}
    var showLocalListAdd by remember(item.cloudId) {mutableStateOf(false)}
    var showNotToday by remember(item.cloudId) {mutableStateOf(false)}
    if(showLocalListAdd) LocalListsRC100(state,item) {showLocalListAdd=false}
    if(showNotToday) LocalNotTodayRC100(state,item) {showNotToday=false}
    var showMore by remember(item.cloudId) { mutableStateOf(false) }
    var showRecommend by remember(item.cloudId) { mutableStateOf(false) }
    var showTaste by remember(item.cloudId) {mutableStateOf(false)}
    if(showTaste) TasteTuning(state,item) {showTaste=false}
    var showRating by remember(item.cloudId) { mutableStateOf(false) }
    var showTitleTrailerRP31 by remember(item.cloudId) {mutableStateOf(false)}
    if(showTitleTrailerRP31) TitleTrailerRP31(state,item) {showTitleTrailerRP31=false}
    var episodeChoice by remember(item.cloudId) { mutableStateOf<EpisodeSummary?>(null) }
    var showQueueAdd by remember(item.cloudId) { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    val detailScroll=rememberLazyListState()
    val playFocus = remember(item.cloudId) { FocusRequester() }
    val episodeFocus=remember(item.cloudId) { FocusRequester() }
    val creditsFocus=remember(item.cloudId) { FocusRequester() }
    val cast=details?.directorCast.orEmpty()+details?.cast.orEmpty()
    val similarFocus=remember(item.cloudId) { FocusRequester() }
    var playFocused by remember(item.cloudId) { mutableStateOf(false) }
    var interaction by remember(item.cloudId) { mutableIntStateOf(0) }
    var autoUsed by androidx.compose.runtime.saveable.rememberSaveable(item.cloudId) { mutableStateOf(false) }
    var showSimilar by remember(item.cloudId) { mutableStateOf(false) }
    var similarLoading by remember(item.cloudId) { mutableStateOf(false) }
    var similar by remember(item.cloudId) { mutableStateOf<List<MediaSummary>>(emptyList()) }
    val menuScope=rememberCoroutineScope()
    val tv=TvSkinRP287.on
    var tab by androidx.compose.runtime.saveable.rememberSaveable(item.cloudId) {mutableStateOf(if(item.type=="series") "episodes" else if(state.kidsMode) "similar" else "cast")}
    var similarAsked by remember(item.cloudId) {mutableStateOf(!tv)}
    var similarLoaded by remember(item.cloudId) {mutableStateOf(false)}
    LaunchedEffect(tv,tab) {if(tv && tab=="similar") showSimilar=true}
    fun jumpTo(index:Int,focus:FocusRequester) {
        menuScope.launch {
            if(tv) {tab=when(focus) {similarFocus->"similar";creditsFocus->"cast";else->"episodes"};delay(60)}
            withFrameNanos { }
            if(!tv) detailScroll.animateScrollToItem(index)
            withFrameNanos { }
            runCatching { focus.requestFocus() }
        }
    }
    val canResume = (saved?.season ?: 0)>0 && (saved?.episode ?: 0)>0 && (saved?.percent ?: 0.0)<96.0
    fun playTitle() {
        autoUsed=true
        state.launch {
            state.socialAction {
                if(state.screen==Screen.DETAILS && state.selected?.cloudId==item.cloudId && !state.selectedUpcoming) {
                    if(item.type=="movie") state.playMovie()
                    else state.playPrimarySeriesRP292(item)
                }
            }
        }
    }
    val autoPlayReady=playFocused && !autoUsed && state.appForeground && !state.selectedUpcoming &&
        !state.miniPlayer && state.watchParty==null &&
        details?.summary?.cloudId==item.cloudId && details?.imdbId!=null &&
        !showMore && !showRecommend && !showTaste && !showRating && !showTitleTrailerRP31 && !showQueue &&
        !showQueueAdd && !showLocalListAdd && !showNotToday && episodeChoice==null &&
        state.assistantEpisodeRP157==null && state.sourceSelection==null && state.playbackLoading==null
    LaunchedEffect(interaction,autoPlayReady) {
        if(autoPlayReady) {
            delay(15_000)
            playTitle()
        }
    }
    LaunchedEffect(showSimilar,item.cloudId) {
        if(!showSimilar) return@LaunchedEffect
        similarLoading=true
        try { similar=state.tmdb.recommendations(item).filterNot {it.cloudId==item.cloudId} }
        catch(e:kotlinx.coroutines.CancellationException) { throw e }
        catch(_:Exception) { similar=emptyList() }
        finally { similarLoading=false;similarLoaded=true }
        if(similar.isNotEmpty() && similarAsked) jumpTo(if(item.type=="series") 2 else 1,similarFocus)
    }
    val entrance=remember(item.cloudId) { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(item.cloudId) {
        if(!tv) detailScroll.scrollToItem(0)
        for(attempt in 0 until 6) {
            withFrameNanos { }
            if(runCatching { playFocus.requestFocus() }.getOrDefault(false)) break
        }
        entrance.animateTo(1f,tween(120,easing=LinearOutSlowInEasing))
    }
    BackHandler(onBack = onBack)
    if(showRecommend) RecommendTitleDialog(state,item) { showRecommend=false }
    if(showRating) RatingDialog(state,item) { showRating=false }
    state.assistantEpisodeRP157?.takeIf {it.show.cloudId==item.cloudId}?.let {hit ->
        EpisodeActionsDialog(state,item,hit.episode,assistantNoticeRP157=if(hit.suggested) tr("Sugerencia de Gemini; la escena descrita no está confirmada.","Gemini suggestion; the described scene is unconfirmed.") else tr("Encontrado por título o sinopsis.","Found by title or synopsis.")) {state.assistantEpisodeRP157=null}
    }
    episodeChoice?.let { ep -> EpisodeActionsDialog(state,item,ep) {episodeChoice=null} }
    if(showQueueAdd) QueueAddDialog(state,item) { showQueueAdd=false }
    if(showQueue) QueueDialog(state) { showQueue=false }

    if(showMore) {
        val playbackActions=buildList {
            if(!state.selectedUpcoming) {
                add(DetailOptionRP68(tr("Desde el principio","Play from beginning"),"play") {showMore=false;state.launch {if(item.type=="movie") state.playMovie(true) else state.playSeriesFromStart()}})
                add(DetailOptionRP68(tr("Elegir enlace","Play manually"),"link") {showMore=false;state.launch {state.chooseCurrentSources()}})
            }
            add(DetailOptionRP68(tr("Añadir a cola","Add to queue"),"queue") {showMore=false;if(item.type=="series") showQueueAdd=true else state.enqueue(item)})
            add(DetailOptionRP68(tr("Ver cola","View queue")+" · ${state.queueEntries.size}","list") {showMore=false;showQueue=true})
        }
        val collectionActions=buildList {
            add(DetailOptionRP68(tr("Títulos similares","Similar titles"),"browse") {
                showMore=false
                if(showSimilar) jumpTo(if(item.type=="series") 2 else 1,similarFocus)
                else {similarAsked=true;tab="similar";showSimilar=true}
            })
            add(DetailOptionRP68(tr("Tráiler","Trailer"),"play") {showMore=false;showTitleTrailerRP31=true})
            if(!state.kidsMode) {
                add(DetailOptionRP68(state.ratings[item.cloudId]?.let {"$it/10"} ?: tr("Puntuar","Rate"),"star") {showMore=false;showRating=true})
                add(DetailOptionRP68(tr("Sala compartida","Watch Party"),"share") {showMore=false;state.screen=Screen.WATCH_PARTY})
                add(DetailOptionRP68(tr("Afinar mis gustos","Tune my taste"),"star") {showMore=false;showTaste=true})
                if(cast.isNotEmpty()) add(DetailOptionRP68(tr("Reparto y créditos","Cast & credits"),"list") {
                    showMore=false
                    jumpTo(if(item.type=="series") 3 else 2,creditsFocus)
                })
            }
            if(item.type=="series" && !state.selectedUpcoming) {
                add(DetailOptionRP68(tr("Episodio aleatorio","Random episode"),"play") {showMore=false;state.launch {state.playRandomEpisode(item)}})
            }
            if(state.localExtras.enabled("lists")) add(DetailOptionRP68(tr("Añadir a lista local","Add to local list"),"list") {showMore=false;showLocalListAdd=true})
            if(!state.selectedUpcoming) add(DetailOptionRP68(tr("Marcar como visto","Mark as watched"),"check") {showMore=false;state.markWatched(item)})
            add(DetailOptionRP68(tr("Recomendar a amigos","Recommend to friends"),"share") {showMore=false;showRecommend=true})
            if(state.localExtras.enabled("hide")) add(DetailOptionRP68(tr("Hoy no quiero ver esto","Not today"),"hide") {showMore=false;showNotToday=true})
        }
        DetailOptionsPanelRP68(item.title,item.backdrop ?: item.poster,playbackActions,collectionActions) {showMore=false}
    }

    AppShell(state,state.detailsReturnScreen,{ state.screen=it },claimHeaderFocus=false,stage={TvStageRP287(item.backdrop ?: item.poster)}) {
    if(tv) {
        TvDetailLayoutRP287(state,item,details,playFocus,
            Modifier.onPreviewKeyEvent { event -> if(event.type==KeyEventType.KeyDown) interaction++;false }.graphicsLayer {alpha=.4f+.6f*entrance.value;translationY=(1f-entrance.value)*10.dp.toPx()},
            onBack=onBack,onPlayFocus={playFocused=it},onPlay={if(state.selectedUpcoming) state.remindMe(item) else playTitle()},onTrailer={showTitleTrailerRP31=true},onMore={showMore=true}) {area->
            TvDetailPanelRP287(state,item,details,cast,tab,area,similar,similarLoading,similarLoaded,creditsFocus,similarFocus,{tab=it},{episodeChoice=it})
        }
        return@AppShell
    }
    val detailCanvasRP189=Color(0xFF050505)
    BoxWithConstraints(Modifier.fillMaxSize().background(detailCanvasRP189).clipToBounds()
        .onPreviewKeyEvent { event -> if(event.type==KeyEventType.KeyDown) interaction++;false }
        .graphicsLayer {
        alpha=.65f+.35f*entrance.value
        translationY=(1f-entrance.value)*6.dp.toPx()
    }) {
        // Fill the same canvas as the scrims so there is no visible edge behind the synopsis.
        LoadingArtworkRP58(item.backdrop ?: item.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        val canvas=Color(0xFF101218)
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(
            0f to canvas.copy(alpha=.96f),
            .26f to canvas.copy(alpha=.90f),
            .48f to canvas.copy(alpha=.72f),
            .72f to canvas.copy(alpha=.26f),
            1f to canvas.copy(alpha=.06f)
        )))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to canvas.copy(alpha=.25f),
            .15f to Color.Transparent,
            .56f to Color.Transparent,
            1f to canvas.copy(alpha=.88f)
        )))
        val actionWidth=Modifier.width((maxWidth*.27f).coerceIn(166.dp,256.dp))

        CompositionLocalProvider(LocalBringIntoViewSpec provides object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float,size: Float,containerSize: Float): Float = when {
                offset<0 -> offset
                offset+size>containerSize -> offset+size-containerSize
                else -> 0f
            }
        }) {
        LazyColumn(
            Modifier.fillMaxSize(), state=detailScroll,
            contentPadding = PaddingValues(start = 34.dp, end = 34.dp, top = 16.dp, bottom = 70.dp)
        ) {
            item(key="hero") {
                Column(Modifier.fillMaxWidth(.51f).widthIn(min=280.dp),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
                        BackIconButton(whiteFocus=true,onClick=onBack)
                        WatchedFriendsBadgeRP93(state,item)
                    }
                    state.assistantDescriptionRP157?.let {Text(it,color=Color(0xFFDDCEFF),fontSize=13.sp)}
                    Text(item.title,color=Color.White,fontSize=30.sp,lineHeight=34.sp,fontWeight=FontWeight.Black,
                        maxLines=2,overflow=TextOverflow.Ellipsis)
                    observeCardFreshness(item)?.let {CardFreshnessTag(it,Modifier)}
                    val kind=if(item.type=="series") tr("Serie","Series") else tr("Película","Movie")
                    val seasons=details?.seasonCount?.takeIf {item.type=="series" && it>0}?.let {
                        if(it==1) tr("1 temporada","1 season") else "$it "+tr("temporadas","seasons")
                    }
                    val metadata=listOfNotNull(kind,item.year,details?.genres?.firstOrNull(),seasons ?: details?.runtimeText)
                        .filter { it.isNotBlank() }
                    Text(metadata.joinToString(" · "),color=Color(0xFFDDD7EA),fontSize=14.sp,lineHeight=18.sp,maxLines=2)
                    if(state.selectedUpcoming && !details?.releaseDate.isNullOrBlank()) {
                        Text(tr("Próximamente","Coming soon")+" · ${details?.releaseDate}",color=Accent,fontSize=14.sp)
                    }
                    if(item.overview.isNotBlank()) {
                        Text(item.overview,color=Color(0xFFE8E5F1),fontSize=14.sp,lineHeight=18.sp,maxLines=3,overflow=TextOverflow.Ellipsis)
                    }
                    val playLabel=when {
                        state.selectedUpcoming -> if(item.cloudId in state.favorites) tr("✓ Te avisaremos","✓ Reminder set") else tr("Avisarme","Notify me")
                        item.type=="movie" && (saved?.percent ?: 0.0) in 1.0..95.0 -> tr("Reanudar","Resume")+" · "+formatPosition(saved?.position ?: 0)
                        item.type=="series" && canResume -> {
                            val display=saved?.let {state.tmdb.displayEpisode(item.id,it.season,it.episode)}
                            tr("Continuar","Continue")+" · S${display?.first} E${display?.second}"
                        }
                        else -> tr("Reproducir","Play")
                    }
                    Column(verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        BruniODetailAction(playLabel,"play",actionWidth.focusRequester(playFocus),
                            onFocus={playFocused=it},onHold={showMore=true}) {
                            if(state.selectedUpcoming) state.remindMe(item) else playTitle()
                        }
                        if(item.type=="series") {
                            BruniODetailAction(tr("Episodios","Episodes"),"list",actionWidth) {jumpTo(1,episodeFocus)}
                        }
                        val added=item.cloudId in state.favorites
                        BruniODetailAction(if(added) tr("En Mi lista","In My List") else tr("Mi lista","My List"),
                            if(added) "check" else "plus",modifier=actionWidth) {state.toggleFavorite(item)}
                        BruniODetailAction(tr("Más opciones","More options"),"more",actionWidth) {showMore=true}
                    }
                }
                Spacer(Modifier.height(26.dp))
            }

            if (item.type == "series") {
                item(key = "episodes") {
                    Row(Modifier.focusRequester(episodeFocus).focusGroup(),verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("Episodios","Episodes"), color = Color.White, fontSize = 25.sp, lineHeight=30.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(16.dp))
                        if ((details?.seasonCount ?: 0) > 0) {
                            SeasonSelector(state, details?.seasonCount ?: 0,Modifier.weight(1f,fill=false))

                        }
                        Spacer(Modifier.width(16.dp))
                        BruniODetailAction(if(state.showUnwatchedDetailsRP20) tr("Ocultar spoilers","Hide spoilers") else tr("Mostrar detalles","Show details"),"hide") {
                            state.saveShowUnwatchedDetailsRP20(!state.showUnwatchedDetailsRP20)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LazyRow(modifier = Modifier.fillMaxWidth().height(236.dp), contentPadding = PaddingValues(end = 54.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.episodes, key = { "${it.season}:${it.episode}" }) { ep ->
                            EpisodeCard(ep, hidden=state.hideEpisodeSpoilersRP20(item,ep), onLongClick = { episodeChoice=ep }) { state.launch {state.socialAction {state.playEpisode(ep)}} }
                        }
                    }
                    Spacer(Modifier.height(28.dp))
                }
            }

            item(key="similar-titles") {
                if(showSimilar) {
                    if(similar.isNotEmpty()) {
                        ContentCarouselRow(state,"detail-similar:${item.cloudId}",tr("Títulos similares","Similar titles"),similar,
                            allowTrailer=false,entryFocus=similarFocus,
                            onClick={ title -> state.launch {state.open(title)} })
                    } else Text(if(similarLoading) tr("Buscando títulos similares…","Finding similar titles…")
                        else tr("No hay sugerencias disponibles.","No similar titles are available."),color=Muted)
                    Spacer(Modifier.height(24.dp))
                }
            }

            if(!state.kidsMode) item(key="cast") {
                Text(tr("Reparto y dirección","Cast & director"),color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold)
                Spacer(Modifier.height(14.dp))
                LazyRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(16.dp),contentPadding=PaddingValues(end=24.dp)) {
                    items(cast,key={"${it.creditRole}:${it.id}:${it.name}"}) { person ->
                        val target=if(person==cast.firstOrNull()) Modifier.focusRequester(creditsFocus) else Modifier
                        CastCard(person,state,modifier=target)
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
            if(!state.kidsMode) item(key="reviews") { TraktCommentsSection(state,item);Spacer(Modifier.height(28.dp)) }

            item(key = "info") {
                Text(if (item.type == "movie") tr("Detalles de la película","Movie Details") else tr("Detalles de la serie","Series Details"), color = Color.White, fontSize = 27.sp, lineHeight=32.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(14.dp))
                InfoLine(tr("Estreno","Release Info"), details?.releaseInfo.orEmpty())
                InfoLine(tr("Duración","Runtime"), details?.runtimeText.orEmpty())
                InfoLine(tr("País de origen","Origin Country"), details?.originCountry.orEmpty())
                InfoLine(tr("Idioma original","Original Language"), details?.originalLanguage.orEmpty())
            }
        }
    }
}
}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingsScreen(state: AppState, onBack: () -> Unit) {
    var category by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("account") }
    LaunchedEffect(state.assistantSettingsCategoryRP155) {state.assistantSettingsCategoryRP155?.let {requested ->if(SettingsCategories.any {it.id==requested}) category=requested;state.assistantSettingsCategoryRP155=null}}
    var helpTitle by remember(category,state.interfaceLanguage) {
        val tab=SettingsCategories.first {it.id==category}
        mutableStateOf(tr(tab.spanish,tab.english))
    }
    var helpDescription by remember(category,state.interfaceLanguage) { mutableStateOf(tr("Elige un ajuste para ver los detalles. Los cambios se guardan en este dispositivo.","Select a setting to see its details. Changes are saved on this device.")) }
    var helpIndex by remember(category,state.interfaceLanguage) { mutableStateOf(-1) }
    var visualHelp by remember(category,state.interfaceLanguage) {mutableStateOf<SettingsHelpRC103?>(null)}
    val settingsScroll=rememberScrollState()
    var showThemeStudioRP182 by remember {mutableStateOf(false)}
    var showAccentRP182 by remember {mutableStateOf(false)}
    if(showThemeStudioRP182) ThemeStudioTvRP182(state) {showThemeStudioRP182=false}
    if(showAccentRP182) AccentColorTvRP182(state) {showAccentRP182=false}
    var settingsViewportRP129 by remember {mutableStateOf<androidx.compose.ui.geometry.Rect?>(null)}
    LaunchedEffect(category) { settingsScroll.scrollTo(0) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showAddonManagerRP126 by remember {mutableStateOf(false)}
    if(showAddonManagerRP126) AddonManagerRP126(state) {showAddonManagerRP126=false}
    var showTasteEditor by remember {mutableStateOf(false)}
    if(showTasteEditor && !state.kidsMode) TasteOnboardingRC102(state) {showTasteEditor=false}
    var showLocalExtras by remember {mutableStateOf(false)}
    if(showLocalExtras) LocalExtrasSettingsRC100(state) {showLocalExtras=false}
    var showHomeOrder by remember {mutableStateOf(false)}
    var showCinemaHub by remember {mutableStateOf(false)}
    var showHomeVisibility by remember {mutableStateOf(false)}
    if(showHomeVisibility) HomeRowVisibilityRC99(state) {showHomeVisibility=false}
    if(showHomeOrder) HomeOrderDialog(state) {showHomeOrder=false}
    if(showCinemaHub) CinemaHub(state) {showCinemaHub=false}
    var showUpdates by remember { mutableStateOf<Boolean?>(null) }
    showUpdates?.let {beta->AppUpdateDialog(state,beta) { showUpdates=null }}
    val context = LocalContext.current
    var showUsage by remember { mutableStateOf(false) }
    var usageMs by remember { mutableStateOf(com.miflix.native2.data.AppUsageTracker.totalMs(context)) }
    LaunchedEffect(context) {
        while(true) {
            usageMs = com.miflix.native2.data.AppUsageTracker.totalMs(context)
            delay(5000)
        }
    }
    val usageHours = usageMs / 3_600_000L
    val usageMinutes = (usageMs / 60_000L) % 60L
    val usageLabel = "$usageHours h $usageMinutes min"
    if(showUsage) {
        val closeFocus = remember { FocusRequester() }
        LaunchedEffect(Unit) { withFrameNanos { }; runCatching { closeFocus.requestFocus() } }
        Dialog(onDismissRequest={ showUsage=false }) {
            Column(Modifier.widthIn(max=560.dp).background(Panel,RoundedCornerShape(20.dp)).padding(26.dp),
                verticalArrangement=Arrangement.spacedBy(16.dp)) {
                Text(tr("Tiempo de uso de BruniO", "BruniO usage time"),color=Color.White,fontSize=24.sp,fontWeight=tvHeadRP287)
                Text(usageLabel,color=Color.White,fontSize=34.sp,fontWeight=FontWeight.Bold)
                Text(tr("Total en este dispositivo, sumando todos los perfiles. Incluye navegación y reproducción mientras la app está visible.",
                    "Total on this device, across all profiles. Includes browsing and playback while the app is visible."),color=Muted,fontSize=16.sp)
                Text(tr("Se cuenta desde esta actualización. Se conserva al cerrar y actualizar la app.",
                    "Tracking starts with this update. Saved when closing and updating the app."),color=Muted,fontSize=14.sp)
                FocusButton(tr("Cerrar", "Close"),modifier=Modifier.focusRequester(closeFocus)) { showUsage=false }
            }
        }
    }
    BackHandler(onBack = onBack)

    val helpValue = visualHelp?.value ?: when(helpIndex) {
        0 -> "BruniO ${BuildConfig.VERSION_NAME}"
        1 -> AppLanguagesRP148.label(state.interfaceLanguage)
        2 -> state.session?.email ?: tr("Sin sesión","Not signed in")
        3 -> playbackLanguageRP264(state.audioLanguage)
        4 -> if(state.streamSizeLimitGb==0.0) tr("Sin límite","Unlimited") else "${state.streamSizeLimitGb} GB"
        5 -> playbackLanguageRP264(state.subtitleLanguage)
        6 -> "${(state.subtitleScale*100).toInt()}%"
        7 -> if(state.autoplayNext) tr("Activado","ON") else tr("Desactivado","OFF")
        8 -> "${state.addonManifests.size} "+tr("configurados","configured")
        9 -> tr("Configuración de cuenta","Account configuration")
        10 -> usageLabel
        11 -> BuildConfig.VERSION_NAME
        else -> ""
    }
    AppShell(state, Screen.SETTINGS, { state.screen = it }) {
        SocialBackdrop()
        CompositionLocalProvider(LocalSettingsViewportRP129 provides (if(category=="appearance") null else settingsViewportRP129),LocalSettingsHelpRC103 provides {visualHelp=it},LocalBringIntoViewSpec provides SettingsBringRP138) {
        val tv=TvSkinRP287.on
        Column(Modifier.fillMaxSize().padding(horizontal=tvMarginRP286(34.dp))) {
            if(!tv) {
            Text(tr("Ajustes","Settings"),color=Color.White,fontSize=34.sp,lineHeight=41.sp,fontWeight=FontWeight.Black,
                modifier=Modifier.padding(top=24.dp))
            Text(tr("Tu experiencia, a tu manera.","Make BruniO yours."),color=Muted,fontSize=15.sp,modifier=Modifier.padding(top=4.dp,bottom=18.dp))
            LazyRow(horizontalArrangement=Arrangement.spacedBy(10.dp),contentPadding=PaddingValues(vertical=4.dp)) {
                items(SettingsCategories,key={it.id}) { tab ->
                    FocusButton(if(tab.id=="sources") tr("Complementos","Add-ons") else tr(tab.spanish,tab.english),primary=category==tab.id) { category=tab.id }
                }
            }
            Spacer(Modifier.height(18.dp))
            }
            Row(Modifier.weight(1f).fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(if(tv) 36.dp else 22.dp)) {
                if(tv) TvSettingsMenuRP287(state,category,Modifier.width(226.dp).fillMaxHeight().padding(bottom=20.dp)) {category=it}
                Column(Modifier.weight(.7f).fillMaxHeight()) {
                if(tv) {
                    val open=SettingsCategories.first {it.id==category}
                    TvTitleRP287(if(open.id=="sources") tr("Complementos","Add-ons") else tr(open.spanish,open.english),Modifier.padding(start=16.dp,top=4.dp))
                    // What the focused setting does and its current value.
                    Text(((visualHelp?.description ?: helpDescription)+(if(helpValue.isBlank()) "" else "  "+tr("Ahora: ","Now: ")+helpValue)),color=TvSkinRP287.muted,fontSize=14.sp,lineHeight=19.sp,maxLines=2,
                        overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis,modifier=Modifier.padding(start=16.dp,end=16.dp,top=4.dp,bottom=8.dp).height(38.dp))
                }
                SettingsScrollColumnRP138(Modifier.weight(1f).fillMaxWidth().onGloballyPositioned {settingsViewportRP129=it.boundsInWindow()},settingsScroll) {
                    if(category=="ai" && !state.kidsMode) item(key="assistant-settings-rp152") {
                        SettingsSectionCard(onFocused={helpTitle=tr("IA de BruniO","BruniO AI");helpDescription=tr("Configura Gemini y descubre cómo funciona tu asistente.","Configure Gemini and learn how your assistant works.");visualHelp=null}) {AssistantSettingsRP152(state)}
                    }
                    if(category=="system" && !state.kidsMode) item(key="final-m3u-rp97") {
                        SettingsSectionCard(onFocused={helpTitle=tr("Canales de TV en vivo","Live TV channels");helpDescription=tr("Actualiza la lista M3U por URL Raw, sin otra build. El QR funciona en la red local y conserva la última copia válida si falla la descarga.","Update the M3U using a Raw URL without another build. QR works on the local network; failed downloads retain the last valid copy.");visualHelp=null}) {FinalM3USettingsRP97(state)}
                    }
                    if(category=="system" && state.session!=null) item(key="settings-backup-rp83") {
                        SettingsSectionCard {
                            Text(tr("Respaldo de ajustes","Settings backup"),color=Color.White,fontSize=24.sp,fontWeight=tvHeadRP287)
                            Text(state.settingsBackupStatusRP83.ifBlank {tr("Se guarda por cuenta y perfil al cambiar ajustes.","Saved per account and profile when settings change.")},color=Muted,fontSize=17.sp)
                            FocusButton(tr("Guardar ajustes ahora","Save settings now")) {state.launch {state.saveSettingsNowRP83()}}
                            FocusButton(tr("Restaurar ajustes de la cuenta","Restore account settings")) {state.launch {state.restoreSettingsRP83(discardLocal=true)}}
                            Text(tr("Restaura la copia guardada en tu cuenta sobre los ajustes locales. La clave TorBox, los enlaces temporales y el historial de búsqueda permanecen locales.","Restore replaces local settings with the saved account copy. TorBox keys, temporary stream links and search history stay local."),color=Muted,fontSize=15.sp)
                        }
                    }
                    if(category=="system") item(key="setting-0") {
                        SettingsSectionCard(onFocused={ visualHelp=null;helpTitle=tr("Acerca de BruniO","About BruniO");helpDescription=tr("Consulta el tiempo de uso, la versión instalada y las actualizaciones.","Usage on this device, installed version and updates.");helpIndex=0 }) {
                Text(tr("Acerca de BruniO","About BruniO"),color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)

                Text("BruniO ${BuildConfig.VERSION_NAME} · ${tr("Compilación","Build")} ${BuildConfig.VERSION_NAME.substringAfterLast("-rp")}", color = Muted, fontSize = 14.sp, lineHeight=17.sp)

                FocusButton(tr("Novedades y detalles","Changelog / Details")) {state.changelogOpen=true}

                FocusButton("${tr("Tiempo de uso", "Usage time")} · $usageLabel") {
                    usageMs=com.miflix.native2.data.AppUsageTracker.totalMs(context)
                    showUsage=true
                }

                        }
                    }
                    if(category=="language") item(key="setting-1") {
                        SettingsSectionCard(onFocused={ visualHelp=null;helpTitle=tr("Idioma de la aplicación","App language");helpDescription=tr("Elige el idioma de los menús y la información del catálogo.","Choose English or Spanish for menus and catalog information.");helpIndex=1 }) {
                Text(tr("Idioma de la app","App language"),color=Color.White,fontSize=22.sp,fontWeight=tvHeadRP287, lineHeight=26.sp)

                FlowRow(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    FocusButton("Español (Latinoamérica)",primary=state.interfaceLanguage=="es") { state.launch { state.setInterfaceLanguage("es") } }
                    FocusButton(tr("Inglés","English"),primary=state.interfaceLanguage=="en") { state.launch { state.setInterfaceLanguage("en") } }
                    FocusButton(tr("Francés","Français"),primary=state.interfaceLanguage=="fr") { state.launch { state.setInterfaceLanguage("fr") } }
                    FocusButton(tr("Coreano","한국어"),primary=state.interfaceLanguage=="ko") { state.launch { state.setInterfaceLanguage("ko") } }
                }

                        }
                    }
                    if(category=="account") item(key="setting-2") {
                        SettingsSectionCard(onFocused={ visualHelp=null;helpTitle=tr("Cuenta y sincronización","Account & Sync");helpDescription=tr("Administra tu cuenta, los dispositivos vinculados y los favoritos compartidos.","Manage your account, device pairing and shared favorites.");helpIndex=2 }) {
                if (state.session == null) {
                    Text(tr("Cuenta y sincronización","Account & Sync"), color = Color.White, fontSize = 22.sp, lineHeight=26.sp, fontWeight = FontWeight.Bold)

                    Text(tr("Usa tu correo y contraseña o escanea el QR seguro con tu celular.","Use email/password or scan the secure pairing QR with your phone."), color = Muted, fontSize = 14.sp, lineHeight=17.sp, modifier = Modifier.fillMaxWidth())

                    NativeTextField(email, { email = it }, tr("Correo","Email"), modifier = Modifier.fillMaxWidth())

                    NativeTextField(password, { password = it }, tr("Contraseña","Password"), true, Modifier.fillMaxWidth())

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                        FocusButton(tr("Iniciar sesión","Sign In"), primary = true) { state.launch { state.login(email.trim(), password) } }
                        FocusButton(tr("Pasaporte BruniO · QR","BruniO Passport · QR")) { state.openPairing(passport=true) }
                    }
                } else {
                    Text(tr("Cuenta y sincronización","Account & Sync"), color = Color.White, fontSize = 22.sp, lineHeight=26.sp, fontWeight = FontWeight.Bold)

                    Text("${tr("Sesión de","Signed in as")} ${state.session?.email}", color = Color(0xFFE4E4E6), fontSize = 16.sp, lineHeight=19.sp)

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                        FocusButton(tr("Sincronizar","Sync Now"), primary = true) { state.launch { state.syncFromCloud(); state.pushCloud(); if (state.tmdb.token.isNotBlank()) state.loadHome() } }
                        FocusButton(tr("Pasaporte BruniO · QR","BruniO Passport · QR")) { state.openPairing(passport=true) }
                        FocusButton(tr("Vincular / Complementos","Pair / Add Add-on")) { state.openPairing(passport=false) }
                        FocusButton(tr("Cerrar sesión","Sign Out")) { state.signOut() }
                    }
                }

                FlowRow(horizontalArrangement=Arrangement.spacedBy(18.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                    FocusButton(tr("Amigos / Apodo / Frases","Friends / Nickname / Phrases")) { state.screen=Screen.FRIENDS }
                    FocusButton("Trakt") { state.screen=Screen.TRAKT }
                }

                        }
                    }
                    if(category=="language") item(key="setting-3") {
                        SettingsSectionCard(onFocused={ visualHelp=null;helpTitle=tr("Idioma del audio","Audio language");helpDescription=tr("Idioma principal y secundario de reproducción. El secundario se guarda por perfil y se intenta si no está el principal.","Primary and secondary playback language. The secondary language is saved per profile and tried when the primary is unavailable.");helpIndex=3 }) {
                Text(tr("Preferencias de reproducción","Playback preferences"),color=Color.White,fontSize=22.sp,fontWeight=tvHeadRP287, lineHeight=26.sp)
                Text(tr("Auriculares: ajuste estéreo automático al conectarlos a la TV. La sincronización depende también de la TV y los auriculares.","Headphones: automatic stereo adjustment when connected to the TV. Sync also depends on your TV and headphones."),color=Muted,fontSize=14.sp)
                Text("Audio: ${playbackLanguageRP264(state.audioLanguage)}",color=Muted)
                if(com.miflix.native2.data.StreamLanguagePriority.prefersSpanish(state.audioLanguage)) {
                    Text(tr("Enlaces: español latino y de España primero; después el idioma secundario seleccionado.",
                        "Links: Latin American and Spain Spanish first, then the selected secondary language."),color=Muted,fontSize=14.sp)
                    Text(tr("Con BruniO + TorBox activado, también buscamos por el título original y en español, priorizando latino.","With BruniO + TorBox on, we also search original and Spanish titles, prioritizing Latino releases."),color=Muted,fontSize=14.sp)
                }
                FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    listOf("" to tr("Automático","Auto"), "es" to "Español", "en" to tr("Inglés","English"), "pt" to tr("Portugués","Português"), "fr" to tr("Francés","Français"), "ko" to tr("Coreano","Korean · 한국어")).forEach { (code,label) ->
                        FocusButton(label,primary=state.audioLanguage==code) { state.savePlaybackPreferences(code,state.subtitleLanguage,state.autoplayNext) }
                    }
                }
                        }
                    }
                    if(category=="language") item(key="secondary-audio-rp138") {
                        SettingsSectionCard {
                Text(tr("Idioma secundario · este perfil","Secondary language · this profile"),color=Color.White,fontSize=18.sp)
                Text(tr("Si el principal no está disponible, intenta este idioma automáticamente. No cambia el idioma de la interfaz.","If the primary language is unavailable, automatically try this language. Does not change the interface language."),color=Muted,fontSize=14.sp)
                FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    listOf("" to tr("Desactivado","Off"),"es" to "Español", "en" to tr("Inglés","English"), "pt" to tr("Portugués","Português"), "fr" to tr("Francés","Français"), "ko" to tr("Coreano","Korean · 한국어")).filter {it.first.isBlank() || it.first!=state.audioLanguage}.forEach {(code,label) ->
                        FocusButton(label,primary=state.secondaryAudioLanguageRP62==code) {state.saveSecondaryAudioRP62(code)}
                    }
                }

                        }
                    }
                    if(category in listOf("account","appearance") && !state.kidsMode) item(key="taste-personalization") {SettingsSectionCard {
                        Text(tr("Tu universo, tus gustos","Your world. Your taste."),color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold)
                        Text(tr("Elige películas, series, novelas y actores. Tu selección es independiente para este perfil.","Choose movies, series, telenovelas and actors. Your selection belongs to this profile."),color=Muted)
                        SettingsTileRC103(tr("Elegir o editar mis gustos","Choose or edit my tastes"),tr("Elige carátulas, actores y géneros para orientar tus recomendaciones.","Choose posters, actors and genres to shape your recommendations."),"taste") {showTasteEditor=true}
                        SettingsTileRC103(tr("Personalización y aprendizaje local","Personalization and local learning"),tr("Usa tus gustos y lo que ves para personalizar las recomendaciones de este perfil.","Use your tastes and viewing to personalize this profile's recommendations."),"taste",checked=state.tasteProfile.enabled(state.localExtrasScope())) {val owner=state.localExtrasScope();state.tasteProfile.enable(owner,!state.tasteProfile.enabled(owner))}
                        SettingsTileRC103(tr("Selección inicial de gustos","Initial taste setup"),tr("Ofrece la selección opcional de gustos al entrar a un perfil sin configurar.","Offer optional taste selection when entering a profile without taste setup."),"taste",checked=state.tasteSetupPromptEnabled) {state.saveTasteSetupPrompt(!state.tasteSetupPromptEnabled)}
                        SettingsTileRC103(tr("Reiniciar aprendizaje local","Reset local learning"),tr("Borra lo aprendido de tu reproducción y conserva los gustos que seleccionaste.","Clear learning from your viewing and keep the tastes you selected."),"taste") {state.tasteProfile.clearLearning(state.localExtrasScope())}
                    }}
                    if(category in listOf("playback","appearance","system")) item(key="local-extras-rc100") {
                        SettingsTileRC103(tr("Haz BruniO tuyo","Make BruniO yours"),tr("Temporizador, listas, filtros, memoria de audio y respaldo local.","Sleep timer, lists, filters, track memory and local backup."),"taste") {showLocalExtras=true}
                    }
                    if(category=="appearance" && !state.kidsMode && !state.easyModeRP79) item(key="watched-friends-rp93") {
                        WatchedFriendsSettingRP93(state)
                    }
                    if(category=="appearance") item(key="unwatched-details-rp20") {
                        SettingsSectionCard(onFocused={visualHelp=null;helpTitle=tr("Episodios no vistos","Unwatched episodes");helpDescription=tr("Muestra miniaturas, títulos y sinopsis de todos los episodios no vistos en este perfil. No los marca como vistos. Apagado: conserva la protección contra spoilers.","Show thumbnails, titles and synopses for all unwatched episodes in this profile. Does not mark them watched. Off keeps spoiler protection.");helpIndex=-1}) {
                            SettingsTileRC103(tr("Mostrar detalles de episodios no vistos","Show unwatched episode details"),
                                tr("Miniaturas y sinopsis para todos, sin revelarlos uno por uno.","Thumbnails and synopses for all episodes, without revealing them one by one."),"lists",checked=state.showUnwatchedDetailsRP20) {
                                state.saveShowUnwatchedDetailsRP20(!state.showUnwatchedDetailsRP20)
                            }
                        }
                    }
                    if(category=="playback") item(key="content-guide-diagnostics-rp33") {ContentGuideDiagnosticsRP33()}
                    if(category=="playback") item(key="content-warnings-rp31") {
                        SettingsSectionCard(onFocused={visualHelp=null;helpTitle=tr("Avisos de contenido","Content warnings");helpDescription=tr("Muestra una guía breve al empezar cuando haya datos. No retrasa el video y se guarda por perfil.","Show a short guide at playback start when data is available. Playback is not delayed; saved per profile.")}) {
                            SettingsTileRC103(tr("Avisos al iniciar","Warnings at playback start"),tr("Lenguaje, violencia y otras categorías. Se ocultan automáticamente.","Language, violence and other categories. Automatically dismissed."),"lists",checked=state.contentWarningsRP31) {state.saveContentWarningsRP31(!state.contentWarningsRP31)}
                        }
                    }
                    if(category=="appearance" && !BuildConfig.APPLICATION_ID.startsWith("com.brunio.mobile")) item(key="card-layout-rp264") {
                        SettingsSectionCard {
                            SettingsHeadingRC103(tr("Vista del catálogo","Catalog layout"),
                                tr("Elige el tamaño de las tarjetas para este perfil en esta TV.","Choose the card size for this profile on this TV."))
                            SettingsTileRC103(tr("Paneles grandes","Large panels"),
                                tr("Una tarjeta destacada con sinopsis y portadas a la derecha.","One featured panel with a synopsis and posters on the right."),
                                "home",checked=!state.compactCardsRP264) {state.setCompactCardsRP264(false)}
                            SettingsTileRC103(tr("Cuadrícula compacta","Compact grid"),
                                tr("Más portadas por fila. El tráiler se reproduce dentro de la tarjeta seleccionada.","More posters per row. Trailers play inside the selected card."),
                                "lists",checked=state.compactCardsRP264) {state.setCompactCardsRP264(true)}
                        }
                    }
                    if(category=="appearance" && !BuildConfig.APPLICATION_ID.startsWith("com.brunio.mobile")) item(key="launcher-rp167") {TvHomeSettingsRP167(state)}
                    if(category=="appearance") item(key="home-order") {SettingsSectionCard {
                        SettingsHeadingRC103(tr("Diseña tu inicio","Shape your Home"),tr("Tus filas favoritas, en el lugar que prefieras.","Your favorite rows, right where you want them."))
                        SettingsTileRC103(tr("Orden de filas de Inicio","Home row order"),tr("Decide qué aparece primero.","Decide what comes first."),"lists") {showHomeOrder=true}
                        SettingsTileRC103(tr("Mostrar u ocultar filas","Show or hide rows"),tr("Elige qué secciones ver en este perfil.","Choose which sections to see in this profile."),"home") {showHomeVisibility=true}
                    }}

                    if(category=="playback") item(key="previous-live-channel") {
                        SettingsTileRC103(tr("TV en vivo · Canal anterior","Live TV · Previous channel"),tr("Alterna entre los dos últimos canales reproducidos. Historial por perfil durante esta sesión.","Switch between the last two played channels. Per-profile history for this session."),"previous",checked=state.previousLiveChannelEnabled) {state.savePreviousLiveChannelEnabled(!state.previousLiveChannelEnabled)}
                    }
                    if(category=="playback" && !state.nativePriorityRP295) item(key="autoplay-next-link") {
                        SettingsTileRC103(tr("Siguiente enlace automático","Autoplay next link"),tr("Si una fuente falla o se queda cargando, intenta la siguiente. Desactivado: eliges otro enlace manualmente.","If a source fails or stalls, try the next one. When off, choose another link manually."),"links",checked=state.autoplayNextLink) {state.saveAutoplayNextLink(!state.autoplayNextLink)}
                    }
                    if(category=="playback") item(key="video-compatibility-rp302") {
                        SettingsSectionCard {
                            SettingsHeadingRC103(tr("Compatibilidad de video","Video compatibility"),tr("Se guarda solo en este dispositivo.","Saved on this device only."))
                            com.miflix.native2.data.VideoCompatibilityRP302.entries.forEach {mode->
                                SettingsTileRC103(videoCompatibilityLabelRP302(mode),videoCompatibilityNoteRP302(mode),"filters",checked=state.videoCompatibilityRP302==mode) {state.saveVideoCompatibilityRP302(mode)}
                            }
                        }
                    }
                    if(category=="playback") item(key="adaptive-source") {
                        SettingsTileRC103(tr("Seleccionar la mejor fuente","Select the best source"),tr("Idioma primero. Ajusta calidad y tamaño a la velocidad estimada, sin test adicional.","Language comes first. Adjust quality and size to estimated throughput, without an extra speed test."),"filters",checked=state.adaptiveSource) {state.saveAdaptiveSource(!state.adaptiveSource)}
                    }
                    if(category=="system") item(key="cinema-stats") {
                        SettingsTileRC103(tr("Mi universo de cine","My cinema hub"),tr("Explora tus estadísticas de reproducción en esta TV.","Explore your viewing statistics on this TV."),"stats") {showCinemaHub=true}
                    }
                    if(category=="playback") item(key="setting-4") {
                        SettingsSectionCard(onFocused={ visualHelp=null;helpTitle=tr("Límite de tamaño de los enlaces","Playback link size limit");helpDescription=tr("Elige el tamaño máximo del archivo. Se ocultan los tamaños desconocidos, excepto en Addon Latam, Nuve+, Deepflix y Mandanguita TV.","Choose a maximum file size. Unknown sizes are hidden except Addon Latam, Nuve+, Deepflix and Mandanguita TV.");helpIndex=4 }) {
                var customLimit by remember(state.streamSizeLimitGb) { mutableStateOf(if(state.streamSizeLimitGb>0) state.streamSizeLimitGb.toString() else "") }
                Text(tr("Límite de tamaño de enlaces","Playback link size limit"),color=Color.White,fontSize=22.sp,fontWeight=tvHeadRP287,lineHeight=26.sp)
                Text(if(state.streamSizeLimitGb==0.0) tr("Sin límite","Unlimited") else "${tr("Máximo","Maximum")}: ${state.streamSizeLimitGb} GB",color=Muted)

                FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    listOf(0.0,5.0,10.0,20.0,40.0,80.0).forEach { limit ->
                        FocusButton(if(limit==0.0) tr("Sin límite","Unlimited") else "${limit.toInt()} GB",primary=state.streamSizeLimitGb==limit) { state.saveStreamSizeLimit(limit) }
                    }
                }

                FlowRow(horizontalArrangement=Arrangement.spacedBy(16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    NativeTextField(customLimit,{ customLimit=it },tr("Límite personalizado en GB","Custom limit in GB"),modifier=Modifier.width(300.dp))
                    FocusButton(tr("Aplicar límite","Apply limit")) {
                        val number=customLimit.trim().replace(',','.').toDoubleOrNull()
                        if(number==null || !number.isFinite() || number !in 0.0..500.0) state.error=tr("Escribe un número entre 0 y 500 GB.","Enter a number from 0 to 500 GB.")
                        else state.saveStreamSizeLimit(number)
                    }
                }

                Text(tr("Con un límite activo se ocultan enlaces sin tamaño conocido, excepto Addon Latam y Nuve+. Si informan tamaño, se respeta el límite.","An active cap hides unknown-size links except Addon Latam and Nuve+. Known sizes always respect the cap."),color=Muted,fontSize=14.sp,lineHeight=18.sp)

                        }
                    }
                    if(category=="language") item(key="setting-5") {
                        SettingsSectionCard(onFocused={ visualHelp=null;helpTitle=tr("Subtítulos","Subtitles");helpDescription=tr("Elige el idioma de los subtítulos que se usará durante la reproducción.","Choose the subtitle language used for playback.");helpIndex=5 }) {
                Text("${tr("Subtítulos","Subtitles")}: ${playbackLanguageRP264(state.subtitleLanguage)}",color=Muted)
                FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    listOf("off" to tr("Desactivado","Off"), "es" to "Español", "en" to tr("Inglés","English"), "pt" to tr("Portugués","Português"), "fr" to tr("Francés","Français"), "ko" to tr("Coreano","Korean · 한국어")).forEach { (code,label) ->
                        FocusButton(label,primary=state.subtitleLanguage==code) { state.savePlaybackPreferences(state.audioLanguage,code,state.autoplayNext) }
                    }
                }

                        }
                    }
                    if(category=="appearance") item(key="simple-home") {
                        SettingsSectionCard {
                            Text(tr("Inicio sencillo","Simple Home"),color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold)
                            Text(tr("Letras más grandes, títulos visibles y menos filas. Se guarda para este perfil.","Larger text, visible titles and fewer rows. Saved for this profile."),color=Muted)
                            FocusButton(tr("Modo sencillo","Simple mode")+": "+if(state.simpleHome) tr("Activado","ON") else tr("Desactivado","OFF")) {state.saveSimpleHome(!state.simpleHome)}
                        }
                    }
                    if(category=="appearance") item(key="focus-theme") {
                        SettingsSectionCard(onFocused={
                            visualHelp=null;helpTitle=tr("Estudio de temas","Theme Studio");helpDescription=tr("Temas con símbolos propios y decoración discreta.","Themes with their own symbols and restrained decoration.");helpIndex=-1
                        }) {
                            Text(tr("Estudio de temas","Theme Studio"),color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
                            Text(ThemeStudioRP173.presets.firstOrNull {it.id==ThemeRuntimeRP177.id}?.title ?: "BruniO",color=Accent)
                            FocusButton(tr("Explorar temas","Browse themes")) {showThemeStudioRP182=true}
                            FocusButton(tr("Personalizar color del selector","Customize focus color")) {showAccentRP182=true}
                        }
                    }
                    if(category=="account") item(key="remember-profile") {
                        SettingsSectionCard {
                            FocusButton(tr("Recordar último perfil","Remember last profile")+": "+if(state.rememberLastProfile) tr("Activado","ON") else tr("Desactivado","OFF")) {state.setRememberProfile(!state.rememberLastProfile)}
                        }
                    }
                    if(category=="appearance") item(key="setting-6") {
                        SettingsSectionCard(onFocused={ visualHelp=null;helpTitle=tr("Estilo de los subtítulos","Subtitle style");helpDescription=tr("Ajusta el color y tamaño de los subtítulos y comprueba cómo se verán.","Set subtitle color and size. Preview the result before you play.");helpIndex=6 }) {
                Text(tr("Estilo de subtítulos","Subtitle style"),color=Color.White,fontSize=22.sp,lineHeight=26.sp,fontWeight=FontWeight.Bold)

                Text(tr("Sin fondo negro. El contorno mantiene el texto legible.","No black background. An outline keeps text readable."),color=Muted)

                Text(tr("Color","Color"),color=Muted)
                FlowRow(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    listOf(android.graphics.Color.WHITE to tr("Blanco","White"),android.graphics.Color.YELLOW to tr("Amarillo","Yellow"),android.graphics.Color.CYAN to tr("Cian","Cyan"),0xFFFFDAB9.toInt() to tr("Crema","Cream"),0xFF90EE90.toInt() to tr("Verde","Green")).forEach { (color,name) ->
                        FocusButton(name,primary=state.subtitleColor==color) { state.saveSubtitleStyle(color,state.subtitleScale) }
                    }
                }

                Text(tr("Tamaño","Size"),color=Muted)
                FlowRow(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    listOf(0.8f to tr("Pequeño","Small"),1f to tr("Normal","Normal"),1.2f to tr("Grande","Large"),1.4f to tr("Muy grande","Extra large")).forEach { (scale,name) ->
                        FocusButton(name,primary=state.subtitleScale==scale) { state.saveSubtitleStyle(state.subtitleColor,scale) }
                    }
                }

                Text(tr("Así se verán tus subtítulos","Your subtitles will look like this"),color=Color(state.subtitleColor),fontSize=(24*state.subtitleScale).sp,lineHeight=(30*state.subtitleScale).sp)

                FocusButton(tr("Restaurar estilo","Reset style")) { state.saveSubtitleStyle(android.graphics.Color.WHITE,1f) }

                        }
                    }
                    if(category=="playback") item(key="setting-7") {
                        SettingsSectionCard(onFocused={ visualHelp=null;helpTitle=tr("Reproducción automática del siguiente episodio","Autoplay next episode");helpDescription=tr("Reproduce automáticamente el siguiente episodio al terminar el actual.","Continue automatically when the current episode finishes.");helpIndex=7 }) {
                FocusButton("${tr("Siguiente episodio automático","Autoplay next episode")}: ${if(state.autoplayNext) tr("Activado","ON") else tr("Desactivado","OFF")}") { state.savePlaybackPreferences(state.audioLanguage,state.subtitleLanguage,!state.autoplayNext) }

                        }
                    }
                    if(category=="torbox") item(key="torbox-rp298") {Column {TvTorBoxRP298(state)}}
                    if(category=="sources") item(key="setting-8") {
                        SettingsSectionCard(onFocused={visualHelp=null;helpTitle=tr("Complementos","Add-ons");helpDescription=tr("Instala y administra tus fuentes de reproducción, logos, límites y prioridades.","Install and manage playback providers, artwork, limits and priorities.");helpIndex=8}) {
                            Text(tr("Complementos","Add-ons"),color=Color.White,fontSize=24.sp,fontWeight=FontWeight.Bold)
                            Text(tr("Tus fuentes, en un solo lugar.","Your providers, all in one place."),color=Muted,fontSize=15.sp)
                            SettingsTileRC103(tr("Administrar complementos","Manage add-ons"),tr("Tarjetas con logos, agregar manifest.json, límites de enlaces, orden y eliminación.","Artwork cards, manifest.json installation, link limits, priority and removal."),"links") {showAddonManagerRP126=true}
                            SettingsTileRC103(tr("Fijar marcador en vivo","PIN Live score"),tr("NBA, MLB y LIDOM en una píldora movible.","NBA, MLB and LIDOM in a movable pill."),"lists") {state.showLiveScoresRP11=true}
                        }
                    }
                    if(category=="sources") item(key="setting-9") {
                        SettingsSectionCard(onFocused={ visualHelp=null;helpTitle="LIDOM";helpDescription=tr("Elige de dónde salen los juegos de LIDOM.","Choose where LIDOM games come from.");helpIndex=9 }) {
                FocusButton("LIDOM · "+tr("Configurar fuentes","Source settings")) {state.lidomConfigure=true;state.screen=Screen.LIDOM}

                        }
                    }
                    if(category=="system") item(key="setting-10") {
                        SettingsSectionCard(onFocused={ visualHelp=null;helpTitle=tr("Almacenamiento","Storage");helpDescription=tr("Elimina las imágenes temporales sin modificar tu cuenta ni tus favoritos.","Clear temporary artwork without changing your account or favorites.");helpIndex=10 }) {
                Text(tr("Almacenamiento","Storage"),color=Color.White,fontSize=22.sp,fontWeight=tvHeadRP287,lineHeight=26.sp)

                Text(tr("Limpia las imágenes temporales. Conserva tu cuenta, perfiles, favoritos y ajustes.",
                    "Clear temporary images. Keep your account, profiles, favorites and settings."),color=Muted,fontSize=14.sp,lineHeight=18.sp)

                FocusButton(if(state.clearingCache) tr("Limpiando…","Clearing…") else tr("Eliminar caché","Clear cache")) {
                    if(!state.clearingCache) state.launch { state.socialAction { state.clearCache() } }
                }
                if(state.cacheCleared) {

                    Text(tr("Caché eliminada. Las imágenes se descargarán cuando las necesites.",
                        "Cache cleared. Images will download again when needed."),color=Color(0xFFB6DDC0),fontSize=14.sp,lineHeight=18.sp)
                }

                        }
                    }
                    if(category=="system") item(key="setting-11") {
                        SettingsSectionCard(onFocused={ visualHelp=null;helpTitle=tr("Actualizaciones","Updates");helpDescription=tr("Busca una versión nueva de BruniO.","Check for a newer BruniO version.");helpIndex=11 }) {
                Text(tr("Actualizaciones","Updates"),color=Color.White,fontSize=22.sp,fontWeight=tvHeadRP287)

                Text("BruniO ${BuildConfig.VERSION_NAME}",color=Muted)

                FocusButton(tr("Buscar actualizaciones","Check for Updates")) { showUpdates=false }
                FocusButton(tr("Actualizar versión beta","Update Beta Version")) { showUpdates=true }

                        }
                    }
                }
                }
                if(!tv) Column(Modifier.weight(.3f).fillMaxHeight().background(Panel,RoundedCornerShape(16.dp)).border(1.dp,PanelBorder,RoundedCornerShape(16.dp)).padding(16.dp),
                    verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    Text(visualHelp?.title ?: helpTitle,color=Color.White,fontSize=20.sp,lineHeight=24.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(visualHelp?.description ?: helpDescription,color=Muted,fontSize=14.sp,lineHeight=20.sp,maxLines=8,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Spacer(Modifier.weight(1f))
                    Text(tr("Valor actual","Current setting"),color=Muted,fontSize=12.sp)
                    Text(helpValue,color=Accent,fontSize=16.sp,lineHeight=20.sp,maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
        }
    }
}
}

@Composable
fun PairDeviceScreen(state: AppState, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    LaunchedEffect(Unit) { if (state.pairingRequest == null) state.startPairing() }
    LaunchedEffect(state.pairingRequest?.code) {
        while (state.pairingRequest != null) {
            delay(1800)
            if (state.pollPairing()) break
        }
    }
    Box(Modifier.fillMaxSize().background(Bg), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(max = 900.dp)) {
            Text(if(state.pairingPassport) tr("Pasaporte BruniO","BruniO Passport") else tr("Vincular BruniO","Pair BruniO"), color = Color.White, fontSize = 36.sp, lineHeight=43.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(10.dp))
            Text(if(state.pairingPassport) tr("Escanea el QR e inicia sesión en tu celular para recuperar tu perfil, tus complementos guardados y Seguir viendo. En una TV prestada, cierra sesión antes de irte.","Scan the QR and sign in on your phone to restore your profile, saved add-ons and Continue Watching. Sign out before leaving a borrowed TV.")
                else tr("Escanea el QR con tu celular para iniciar sesión o enviar un manifiesto de Torrentio o Comet.","Scan this QR on your phone to sign in and/or send a Torrentio or Comet manifest without typing it on the TV."), color = Muted, fontSize = 15.sp, lineHeight=18.sp)
            Spacer(Modifier.height(24.dp))
            state.pairingRequest?.let { req ->
                QrCode(req.url, 260.dp)
                Spacer(Modifier.height(16.dp))
                Text(noticeRP264(state.pairingStatus), color = Color.White, fontSize = 15.sp, lineHeight=18.sp)
                Text(tr("Caduca en unos 10 minutos","Expires in about 10 minutes"), color = Muted, fontSize = 12.sp, lineHeight=15.sp)
            } ?: Text(state.pairingStatus.ifBlank { tr("Preparando…","Preparing…") }, color = Color.White, fontSize = 16.sp, lineHeight=19.sp)
            Spacer(Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FocusButton(tr("Volver","Back"), primary = true) { onBack() }
                if(state.passportNeedsSync) FocusButton(tr("Reintentar sincronización","Retry sync")) { state.launch { state.restorePassport() } }
                else FocusButton(tr("Nuevo QR","New QR")) { state.launch { state.startPairing() } }
            }
        }
    }
}

@Composable
fun ProfilesScreen(state: AppState, onBack: () -> Unit) = ModernProfilesScreenRP63(state,onBack)

@Composable
fun WatchPartyScreen(state: AppState,onBack: () -> Unit) = PartyLobby(state,onBack)

/** Snapshot UI/preferences before construction; background construction never reads Compose state. */
internal data class PlaybackSetupRP92(
    val builder:ExoPlayer.Builder,val media:MediaItem,val tracks:TrackSelectionParameters,
    val position:Long,val initialVolume:Float,val play:Boolean,val exactSeek:Boolean
)

internal data class PlaybackPreferencesRP92(
    val easy:Boolean,val strictSpanish:Boolean,val audio:String,val secondary:String,val subtitle:String,
    val rawTracks:String,val play:Boolean,val subtitleLabel:String,val instant:Boolean=false
)

internal fun playbackPreferencesRP92(state:AppState,request:PlayerRequest):PlaybackPreferencesRP92 {
    check(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())
    val easy=state.easyModeRP79
    val raw=state.trackSettingsRawRP92(request.item,easy)
    val subtitle=state.subtitleLanguage
    return PlaybackPreferencesRP92(easy,easy && state.easySpanishOnlyRP83 && !request.live,
        state.audioLanguage,state.secondaryAudioLanguageRP62,subtitle,raw,
        !state.isPlaybackParked(request) && (request.sourceFallbackPlaying ?: if(state.partyRole==PartyRole.GUEST) state.watchParty?.playing ?: true else true),
        tr("Subtítulo","Subtitle"),com.miflix.native2.data.InstantPlayRP287.enabled(easy,com.miflix.native2.data.LiteEdition.enabled,state.watchParty!=null,state.kidsMode))
}

private class UnsupportedBluRayLayout(message:String): IllegalArgumentException(message)

internal fun playbackSetupRP92(context:android.content.Context,prefs:PlaybackPreferencesRP92,request:PlayerRequest,
    timing:com.miflix.native2.player.SubtitleTiming):PlaybackSetupRP92 {
    val tvVod=!request.live && !com.miflix.native2.data.InstantPlayRP287.mobile(context.packageName)
    if(tvVod) {
        val discLayout=listOf(request.stream.filename,Uri.parse(request.stream.url).path.orEmpty()).any {
            val path=it.lowercase(java.util.Locale.ROOT)
            path.endsWith(".iso") || path.endsWith(".bdmv") || path.endsWith(".mpls")
        }
        if(discLayout) throw UnsupportedBluRayLayout(tr(
            "Esta fuente es una imagen o lista de reproducción de disco Blu-ray. Elige un archivo de video como MKV o MP4.",
            "This source is a Blu-ray disc image or playlist. Choose a video file such as MKV or MP4."))
    }
    val lowMemory=com.miflix.native2.data.LiteEdition.enabled || (tvVod && context.getSystemService(android.app.ActivityManager::class.java)
        ?.let {it.isLowRamDevice || it.memoryClass<=128}!=false)
    val strictSpanish=prefs.strictSpanish
    val mandanguita=MandanguitaTracks.trusted(request.stream) && !request.live
    val saved=prefs.rawTracks.takeIf {it.isNotBlank()}?.let {raw ->runCatching {org.json.JSONObject(raw).optJSONObject("tracks:${request.item.cloudId}")}.getOrNull()}
    timing.delayMs=0L
    val text=com.miflix.native2.data.EasySubtitleRP87.seriesLanguage(prefs.easy,prefs.subtitle,saved?.optString("text"),saved?.optBoolean("textOff") ?: (prefs.subtitle=="off"))
    val renderers=if(request.live) androidx.media3.exoplayer.DefaultRenderersFactory(context).setEnableDecoderFallback(true)
        else com.miflix.native2.player.TimedTextRenderers(context,timing).setEnableDecoderFallback(true)
    val http=DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true).setDefaultRequestProperties(request.stream.requestHeaders)
    val builder=ExoPlayer.Builder(context,renderers)
        // Construction may run on a worker, but PlayerView and all player API calls stay on Main.
        .setLooper(android.os.Looper.getMainLooper())
        .setHandleAudioBecomingNoisy(true)
        .setMediaSourceFactory(DefaultMediaSourceFactory(DefaultDataSource.Factory(context,http)))
        .setLoadControl(if(tvVod) tvVodLoadControl(lowMemory) else androidx.media3.exoplayer.DefaultLoadControl.Builder()
            .setBufferDurationsMs(15000,50000,if(prefs.instant && !request.live) com.miflix.native2.data.InstantPlayRP287.START_BUFFER_MS else 1000,if(prefs.instant && !request.live) com.miflix.native2.data.InstantPlayRP287.REBUFFER_MS else 1500).setTargetBufferBytes(if(com.miflix.native2.data.LiteEdition.enabled) com.miflix.native2.data.LitePlaybackPolicy.BUFFER_BYTES else 48*1024*1024)
            .setPrioritizeTimeOverSizeThresholds(false).build())
    if(!request.live) builder.setAudioAttributes(androidx.media3.common.AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),true)
    val media=MediaItem.Builder().setUri(request.stream.url)
    if(request.liveMime.isNotBlank()) media.setMimeType(request.liveMime)
    val initialSubtitles=if(prefs.instant && !request.live) com.miflix.native2.data.InstantPlayRP287.initialSubtitles(request.stream.subtitles,text) else request.stream.subtitles
    if(initialSubtitles.isNotEmpty()) media.setSubtitleConfigurations(initialSubtitles
        .filter { !com.miflix.native2.data.LiteEdition.enabled || MandanguitaTracks.rank(request.stream,it.lang,it.label)>=0 }
        .sortedBy {if(normalizeMediaLanguage(it.lang)==text) 0 else 1}.take(if(com.miflix.native2.data.LiteEdition.enabled) 2 else 60).map {sub ->
            MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url)).apply {
                if(sub.lang.isNotBlank()) setLanguage(normalizeMediaLanguage(MandanguitaTracks.language(request.stream,sub.lang)))
                setLabel(sub.label.ifBlank {sub.lang.ifBlank {prefs.subtitleLabel}})
                setMimeType(subtitleMime(sub.url))
            }.build()
        })
    fun audioCodes(code:String):List<String> = if(com.miflix.native2.data.StreamLanguagePriority.prefersSpanish(code))
        listOf("es-419","es-MX","es-AR","es-CO","es-DO","es-CL","es-PE","es-VE","es-EC") + (if(mandanguita) listOf("la","lat","es-LA","es-LATAM","latam","latino","esp") else emptyList()) + listOf("es-ES","es","spa")
        else if(com.miflix.native2.data.StreamLanguagePriority.prefersKorean(code)) listOf("ko-KR","ko")
        else if(com.miflix.native2.data.StreamLanguagePriority.languageMatches(code,"fr")) listOf("fr-FR","fr-CA","fr")
        else listOf(code).filter {it.isNotBlank()}
    val audio=if(strictSpanish) audioCodes("es") else (audioCodes(prefs.audio)+audioCodes(prefs.secondary)+
        if(prefs.secondary.isBlank() && com.miflix.native2.data.StreamLanguagePriority.prefersSpanish(prefs.audio)) listOf("en") else emptyList()).distinct()
    val tracks=TrackSelectionParameters.Builder(context).setPreferredAudioLanguages(*audio.toTypedArray())
    if(tvVod && com.miflix.native2.player.hasHeadphoneOutput(context)) tracks.setMaxAudioChannelCount(2)
    if(text!=null) tracks.setPreferredTextLanguage(normalizeMediaLanguage(text))
    if(!strictSpanish) saved?.optString("audio")?.takeIf {it.isNotBlank()}?.let {tracks.setPreferredAudioLanguage(it)}
    if(strictSpanish) tracks.setTrackTypeDisabled(C.TRACK_TYPE_AUDIO,true)
    tracks.setTrackTypeDisabled(C.TRACK_TYPE_TEXT,text==null)
    val play=prefs.play
    return PlaybackSetupRP92(builder,media.build(),tracks.build(),request.resumeMs,
        if(strictSpanish) 0f else 1f,play,request.momentEndMs>0)
}

internal fun configurePlaybackRP92(player:ExoPlayer,setup:PlaybackSetupRP92,prepare:Boolean=true):ExoPlayer {
    check(android.os.Looper.myLooper()==android.os.Looper.getMainLooper())
    player.setSeekBackIncrementMs(10_000);player.setSeekForwardIncrementMs(10_000)
    if(setup.exactSeek) player.setSeekParameters(androidx.media3.exoplayer.SeekParameters.EXACT)
    player.volume=setup.initialVolume;player.playWhenReady=false
    player.trackSelectionParameters=setup.tracks
    player.setMediaItem(setup.media,setup.position)
    player.videoScalingMode=C.VIDEO_SCALING_MODE_SCALE_TO_FIT
    if(prepare) {player.prepare();player.playWhenReady=setup.play}
    return player
}

internal fun createPlaybackPlayerRP91(context:android.content.Context,state:AppState,request:PlayerRequest,
    timing:com.miflix.native2.player.SubtitleTiming):ExoPlayer {
    val setup=playbackSetupRP92(context,playbackPreferencesRP92(state,request),request,timing)
    val player=setup.builder.build()
    return try {configurePlaybackRP92(player,setup)} catch(e:Exception) {player.release();throw e}
}

@Composable
fun PlayerScreen(state: AppState, request: PlayerRequest, onClose: () -> Unit) {
    val context = LocalContext.current
    val mobileRP133=LocalMobileBrunioRP133.current
    if(mobileRP133 && request.liveType=="youtube") {MobileYoutubeRP133(state,request,onClose);return}
    val f1MobileRP133=mobileRP133 && request.live && !request.sportsRecordingRP72 && com.miflix.native2.data.F1StatsRP131.channel(request.liveProvider,request.item.title+" "+request.item.overview)
    val f1RepoMobileRP133=remember {com.miflix.native2.data.F1StatsRP131()}
    val mobilePortraitRP133=mobileRP133 && androidx.compose.ui.platform.LocalConfiguration.current.orientation==android.content.res.Configuration.ORIENTATION_PORTRAIT
    val mobileVideoHeightRP133=(androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp*9f/16f).dp
    val mini=state.miniPlayer && state.screen!=Screen.PLAYER
    val statsAllowedRP95=f1MobileRP133 || com.miflix.native2.data.SportsStatsRP95.available(request.live,request.sportsRecordingRP72,request.liveProvider,request.item.title+" "+request.item.overview)
    var statsOpenRP95 by remember(request.playbackId) {mutableStateOf(false)}
    var statsGameRP95 by remember(request.liveChannelId,request.item.cloudId) {mutableStateOf<com.miflix.native2.data.LiveScoreRP11?>(null)}
    val statsRepoRP95=remember {com.miflix.native2.data.SportsStatsRP95()}
    val statsVideoFocusRP95=remember {FocusRequester()}
    LaunchedEffect(mini,state.easyModeRP79,statsAllowedRP95) {if(mini || state.easyModeRP79 || !statsAllowedRP95) statsOpenRP95=false}
    val strictSpanishRP83=state.easyModeRP79 && state.easySpanishOnlyRP83 && !request.live
    val trustedMandanguita=MandanguitaTracks.trusted(request.stream) && !request.live
    val silentFamilyPlayback=com.miflix.native2.data.LiteEdition.enabled || (state.easyModeRP79 && trustedMandanguita)
    val playerTrackScopeRP89=state.localExtrasScope()+if(state.easyModeRP79) ":easy" else ""
    val savedSeriesTracks=remember(request.playbackId,playerTrackScopeRP89) {state.localExtras.trackChoice(playerTrackScopeRP89,request.item)}
    val initialSubtitleDelayRP89=0L
    val timing=remember(request.playbackId) { state.preparedTimingRP91(request) ?: com.miflix.native2.player.SubtitleTiming().also {it.delayMs=initialSubtitleDelayRP89} }
    var timingMs by remember(request.playbackId) { mutableStateOf(initialSubtitleDelayRP89) }
    var timingTrackKeyRP304 by remember(request.playbackId) {mutableStateOf("")}
    var autoSyncBusyRP206 by remember(request.playbackId) {mutableStateOf(false)}
    var autoSyncStatusRP206 by remember(request.playbackId) {mutableStateOf("")}

    var confirmMulti by remember { mutableStateOf(false) }
    val playbackView = LocalView.current
    var quickReactions by remember(request.playbackId) { mutableStateOf(false) }
    var firstFrame by remember(request.playbackId) {mutableStateOf(false)}
    var spanishVerifiedRP83 by remember(request.playbackId) {mutableStateOf(false)}
    var liteAudioOverrideRP299 by remember(request.playbackId) {mutableStateOf<androidx.media3.common.TrackSelectionOverride?>(null)}
    var hadPlaybackError by remember(request.playbackId) {mutableStateOf(false)}
    var controlsVisible by remember(request.playbackId) { mutableStateOf((!request.live || request.sportsRecordingRP72) && !LiveChannelNavigationRP40.startHidden(request)) }
    var controlInteraction by remember { mutableStateOf(0) }
    val channelMenuScopeRP34=rememberCoroutineScope()
    var channelStepJobRP40 by remember {mutableStateOf<kotlinx.coroutines.Job?>(null)}
    var surfaceFocusedRP34 by remember {mutableStateOf(false)}
    val surfaceFocus = remember { FocusRequester() }
    val playFocus = remember { FocusRequester() }
    val controlMemoryRP163=LocalTvFocusMemoryRP163.current
    val tvPlayerRP298=TvSkinRP287.on && !state.easyModeRP79
    // Controls that come back after hiding start on Play, so OK always answers to what is on screen.
    var startOnPlayRP298 by remember(request.playbackId) {mutableStateOf(false)}
    var remoteInsideRP298 by remember {mutableStateOf(false)}
    var localToolsRP298 by remember(request.playbackId) {mutableIntStateOf(0)}
    fun restoreControlRP163():Boolean {
        if(startOnPlayRP298) {
            if(runCatching {playFocus.requestFocus()}.getOrDefault(false)) {startOnPlayRP298=false;return true}
            return false
        }
        val target=controlMemoryRP163?.policy?.last?.let {controlMemoryRP163.targets[it]}
        return target?.let {runCatching(it).getOrDefault(false)}==true || playFocus.requestFocus()
    }
    var sportsTargetRP44 by remember(request.playbackId) {mutableStateOf<BrowserChannelRP34?>(null)}
    var playerMenu by remember(request.playbackId) { mutableStateOf<String?>(if(state.livePanelPlaybackRP83==request.playbackId) "channels" else null) }
    var resizeMode by remember { mutableStateOf(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var maximized by remember { mutableStateOf(true) }
    var speed by remember(request.playbackId) { mutableStateOf(1f) }
    var playbackError by remember(request.playbackId) { mutableStateOf<String?>(null) }
    var liveRetryAttemptRP144 by remember(request.playbackId) {mutableStateOf<Int?>(null)}
    var mobileMenuOpenRP139 by remember(request.playbackId) {mutableStateOf(false)}
    var sportsRecoveringRP137 by remember(request.playbackId) {mutableStateOf(false)}
    var sportsRetryPendingRP137 by remember(request.playbackId) {mutableStateOf(false)}
    var liteLiveRetried by remember(request.playbackId) {mutableStateOf(false)}
    var sportsExhaustedRP137 by remember(request.playbackId) {mutableStateOf(false)}
    val sportsRetryRP108=remember(request.playbackId) {com.miflix.native2.data.SportsRetryRP108()}
    var advancingSource by remember(request.playbackId) {mutableStateOf(false)}
    var externalSubtitles by remember(request.playbackId) { mutableStateOf<List<SubtitleChoice>>(emptyList()) }
    var subtitleLoading by remember(request.playbackId) { mutableStateOf(false) }
    var pendingSubtitleLabel by remember(request.playbackId) { mutableStateOf<String?>(null) }
    var surfaceGeneration by remember(request.playbackId) { mutableStateOf(0) }
    var tracks by remember(request.playbackId) { mutableStateOf(androidx.media3.common.Tracks.EMPTY) }
    var showMomentComposer by remember(request.playbackId) {mutableStateOf(false)}
    var momentStart by remember(request.playbackId) {mutableStateOf<Long?>(null)}
    var momentEnd by remember(request.playbackId) {mutableStateOf<Long?>(null)}
    var momentNotice by remember(request.playbackId) {mutableStateOf(false)}
    var momentUnavailable by remember(request.playbackId) {mutableStateOf(false)}
    var showPartyActions by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var creatingParty by remember { mutableStateOf(false) }
    var introDismissed by remember(request.playbackId) { mutableStateOf(false) }
    var showAccessRequests by remember { mutableStateOf(false) }
    var showEpisodes by remember(request.playbackId) { mutableStateOf(false) }
    var episodesResumeAfterClose by remember(request.playbackId) { mutableStateOf(false) }
    var paused by remember(request.playbackId) { mutableStateOf(false) }
    var pauseSynopsis by remember(request.playbackId) { mutableStateOf(false) }
    var pauseInfoDismissed by remember(request.playbackId) { mutableStateOf(false) }
    var dismissKey by remember { mutableStateOf<Int?>(null) }
    var clockNow by remember { mutableStateOf(System.currentTimeMillis()) }
    var applyingRemote by remember { mutableStateOf(false) }
    var guestPlaybackIntent by remember(request.playbackId) { mutableStateOf<Boolean?>(null) }
    var guestIntentUntil by remember(request.playbackId) { mutableStateOf(0L) }
    var guestIntentSequence by remember(request.playbackId) { mutableStateOf(0L) }
    var positionMs by remember(request.playbackId) { mutableStateOf(request.resumeMs) }
    var durationMs by remember(request.playbackId) { mutableStateOf(0L) }
    var segments by remember(request.playbackId) { mutableStateOf(PlaybackSegments()) }
    var episodeInfo by remember(request.playbackId) { mutableStateOf<EpisodeSummary?>(null) }
    var previewDismissedRP167 by remember(request.playbackId) {mutableStateOf(false)}
    var upcoming by remember(request.playbackId) { mutableStateOf<EpisodeSummary?>(null) }
    var nextEpisodeLoadingRP89 by remember(request.playbackId) {mutableStateOf(request.item.type=="series")}
    var nextEpisodeErrorRP89 by remember(request.playbackId) {mutableStateOf(false)}
    var recommendations by remember(request.playbackId) { mutableStateOf<List<MediaSummary>>(emptyList()) }
    var rateAtEnd by remember(request.playbackId) { mutableStateOf(false) }
    var ended by remember(request.playbackId) { mutableStateOf(false) }
    var countdown by remember(request.playbackId) { mutableStateOf(10) }
    var cancelAutoplay by remember(request.playbackId) { mutableStateOf(false) }

    val startup = remember(request.playbackId) {
        try {
            state.playerReleaseRP87.beforeReplace()
            val prepared=state.takePreparedPlayerRP91(request)
            val active=prepared ?: createPlaybackPlayerRP91(context,state,request,timing)
            if(prepared!=null) {
                try {
                    if(active.playbackState==Player.STATE_IDLE) active.prepare()
                    active.playWhenReady=!state.isPlaybackParked(request) && (request.sourceFallbackPlaying ?: true)
                } catch(e:Exception) {
                    active.release()
                    throw e
                }
            }
            Result.success(active)
        } catch(e:kotlinx.coroutines.CancellationException) {
            throw e
        } catch(e:Exception) {
            com.miflix.native2.data.LocalCrashRP87.record(context,e)
            Result.failure(e)
        }
    }
    val player=startup.getOrNull()
    if(player==null) {
        if(silentFamilyPlayback) {
            BackHandler(onBack=onClose)
            LaunchedEffect(request.playbackId) {
                state.finishPlaybackLoading(request.playbackId)
                val advanced=if(request.live) false else try {state.tryNextPlaybackSource(request,request.resumeMs,true)} catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {false}
                if(!advanced && state.playerRequest?.playbackId==request.playbackId) onClose()
            }
            Box(Modifier.fillMaxSize().background(Color.Black))
            return
        }
        LaunchedEffect(request.playbackId) { state.finishPlaybackLoading(request.playbackId) }
        BackHandler(onBack=onClose)
        Box(Modifier.fillMaxSize().background(Bg),contentAlignment=Alignment.Center) {
            Column(Modifier.padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally,
                verticalArrangement=Arrangement.spacedBy(12.dp)) {
                val message=(startup.exceptionOrNull() as? UnsupportedBluRayLayout)?.message
                    ?: tr("No se pudo abrir este enlace.","This source could not be opened.")
                Text(noticeRP264(message),color=Color.White)
                if(!request.live && !state.easyModeRP79) FocusButton(tr("Elegir otro enlace","Choose another source"),primary=true) {
                    state.launch { state.playerSources(request,request.resumeMs) }
                }
                FocusButton(tr("Volver","Back"),primary=request.live || state.easyModeRP79,onClick=onClose)
            }
        }
        return
    }

    // Delay keys are hashed so signed links and filenames never become stored preference keys.
    LaunchedEffect(tracks,request.playbackId,player) {
        val format=tracks.groups.filter {it.type==C.TRACK_TYPE_TEXT}.firstNotNullOfOrNull {g->
            (0 until g.length).firstOrNull {g.isTrackSelected(it)}?.let {g.getTrackFormat(it)}
        }
        val external=player.currentMediaItem?.localConfiguration?.subtitleConfigurations.orEmpty()
            .firstOrNull {it.label!=null && it.label==format?.label}?.uri?.toString().orEmpty()
        val key=if(format==null) "" else com.miflix.native2.player.SubtitleTimingIdentityRP304.key(
            request.item.cloudId,request.season,request.episode,request.stream.sourceUrl.ifBlank {request.stream.url},
            request.stream.filename,request.stream.videoSize,format.id.orEmpty(),format.label.orEmpty(),format.language.orEmpty(),external)
        if(key!=timingTrackKeyRP304) {
            timingTrackKeyRP304=key
            timingMs=if(key.isBlank() || state.easyModeRP79) 0L else state.localExtras.subtitleTimingRP304(playerTrackScopeRP89,key)
            timing.delayMs=timingMs
        }
    }
    val bluetoothSyncRP300=rememberBluetoothCalibrationRP300(timing,!mobileRP133 && !state.easyModeRP79 && !request.live && !mini && state.appForeground && state.watchParty==null)
    val attachedView=remember(player) { java.util.concurrent.atomic.AtomicReference<PlayerView?>() }
    val tvPartyRoom=state.watchParty?.roomCode?.takeIf {!mobileRP133 && !request.live && state.partyRole!=null}
    val partyFrames=remember(player,tvPartyRoom,state.partyRole) {PartyFramesRP265()}
    val guestClock=remember(player,tvPartyRoom,state.partyRole) {PartyGuestClockRP265()}
    DisposableEffect(player,tvPartyRoom,partyFrames) {
        val listener=object:Player.Listener {
            override fun onPositionDiscontinuity(oldPosition:Player.PositionInfo,newPosition:Player.PositionInfo,reason:Int) {
                if(reason!=Player.DISCONTINUITY_REASON_SEEK && reason!=Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT) return
                val now=android.os.SystemClock.elapsedRealtime()
                partyFrames.discontinuity(now)
                guestClock.seekStarted(now)
            }
        }
        if(tvPartyRoom!=null) player.addListener(listener)
        onDispose {if(tvPartyRoom!=null) player.removeListener(listener)}
    }
    LaunchedEffect(player,tvPartyRoom,partyFrames,state.appForeground,mini) {
        if(tvPartyRoom==null || mini || !state.appForeground) return@LaunchedEffect
        while(true) {
            delay(500)
            if(state.playerRequest?.playbackId!=request.playbackId || state.watchParty?.roomCode!=tvPartyRoom) break
            if(!firstFrame || !state.appForeground || state.miniPlayer || state.screen!=Screen.PLAYER ||
                state.isPlaybackParked(request) || state.sourceSelection!=null || playbackError!=null ||
                player.playerError!=null || player.playbackState==Player.STATE_ENDED) continue
            val action=player.checkPartyVideoRP265(partyFrames,attachedView.get(),android.os.SystemClock.elapsedRealtime())
            if(action==PartyFramesRP265.Action.NONE) continue
            fun explain() {
                android.widget.Toast.makeText(context,tr("La imagen sigue detenida. Vuelve a abrir el enlace.",
                    "Video is still frozen. Reopen the stream."),android.widget.Toast.LENGTH_LONG).show()
            }
            applyingRemote=true
            try { player.repairPartyVideoRP265(action,{surfaceGeneration++},::explain) }
            catch(e:kotlinx.coroutines.CancellationException) {throw e}
            catch(_:Exception) {explain()}
            finally {applyingRemote=false}
        }
    }
    LaunchedEffect(autoSyncBusyRP206,request.playbackId,player) {
        while(autoSyncBusyRP206) {
            timing.autoSyncRP206.playerPositionMs=player.currentPosition.coerceAtLeast(0)
            delay(250)
        }
    }
    fun launchSubtitleAutoSyncRP206() {
        if(autoSyncBusyRP206) return
        if(request.live || player.playbackParameters.speed!=1f || !player.isPlaying) {
            autoSyncStatusRP206=tr("Sincronización automática requiere un video reproduciéndose a velocidad normal.",
                "Autosync requires playback at normal speed.")
            return
        }
        val activeText=player.currentTracks.groups.filter {it.type==C.TRACK_TYPE_TEXT}
            .firstNotNullOfOrNull {group->
                (0 until group.length).firstOrNull {group.isTrackSelected(it)}?.let {group.getTrackFormat(it)}
            }
        val configs=player.currentMediaItem?.localConfiguration?.subtitleConfigurations.orEmpty()
        val selected=configs.firstOrNull {it.label!=null && it.label==activeText?.label}

        val uri=selected?.uri?.toString()
        if(activeText==null || uri.isNullOrBlank()) {
            autoSyncStatusRP206=tr("Sincronización automática necesita un subtítulo externo SRT o VTT seleccionado. El subtítulo integrado conserva el ajuste manual.",
                "Autosync needs a selected external SRT or VTT subtitle. Embedded tracks still support manual timing.")
            return
        }
        channelMenuScopeRP34.launch {
            autoSyncBusyRP206=true
            autoSyncStatusRP206=tr("Preparando subtítulos para comparar con el audio local…",
                "Preparing subtitle timestamps for local audio comparison…")
            try {
                val source=com.miflix.native2.player.fetchSubtitleTextRP206(uri)
                val cues=source?.let(com.miflix.native2.player.SubtitleAutoSyncMathRP206::parse).orEmpty()
                if(cues.size<5) {
                    autoSyncStatusRP206=tr("El subtítulo no permite análisis (solo SRT/VTT de texto accesible). Usa sincronización manual.",
                        "Subtitle cannot be analyzed (accessible text SRT/VTT only). Try manual timing.")
                    return@launch
                }
                val capture=timing.autoSyncRP206
                val startPosition=player.currentPosition.coerceAtLeast(0)
                val syncKey=timingTrackKeyRP304
                val originalDelay=timingMs
                capture.start(startPosition)
                autoSyncStatusRP206=tr("Escuchando la actividad de voz local durante unos segundos…",
                    "Measuring local dialogue activity…")
                // Only runs after the user presses Autosync. No microphone or Supabase.
                delay(24_000)
                val measured=capture.stop()
                val stable=player.isPlaying && player.playbackParameters.speed==1f && timingTrackKeyRP304==syncKey && timingMs==originalDelay && kotlin.math.abs(player.currentPosition-startPosition-24_000L)<2500L
                val estimate=if(stable) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {com.miflix.native2.player.SubtitleAutoSyncMathRP206.estimate(cues,measured,originalDelay)} else null
                if(estimate==null) {
                    autoSyncStatusRP206=tr("No encontré una coincidencia suficientemente fiable. No cambié tus subtítulos; puedes usar ajuste manual.",
                        "No sufficiently reliable match found. Subtitles were unchanged; manual timing is available.")
                } else {
                    timingMs=estimate.delayMs.coerceIn(-120_000L,120_000L)
                    timing.delayMs=timingMs
                    state.localExtras.saveSubtitleTimingRP304(playerTrackScopeRP89,timingTrackKeyRP304,timingMs)
                    if(player.isCurrentMediaItemSeekable) player.seekTo(player.currentPosition)
                    autoSyncStatusRP206=tr("Sincronización automática aplicada: ","Autosync applied: ")+
                        (if(timingMs>=0) "+" else "")+String.format(java.util.Locale.US,"%.2f",timingMs/1000.0)+" s"
                }
            } catch(e:kotlinx.coroutines.CancellationException) {throw e}
            catch(_:Exception) {
                autoSyncStatusRP206=tr("No se pudo analizar esta fuente. No se cambió la sincronización.",
                    "Unable to analyze this source. Subtitle timing was not changed.")
            } finally {
                timing.autoSyncRP206.stop()
                autoSyncBusyRP206=false
            }
        }
    }

    LaunchedEffect(state.remotePlayerActionRP167) {
        val command=state.remotePlayerActionRP167 ?: return@LaunchedEffect
        state.remotePlayerActionRP167=null
        if(state.watchParty!=null || state.kidsMode || state.playerRequest?.playbackId!=request.playbackId) return@LaunchedEffect
        when(command.second) {
            "play_pause" -> if(player.isPlaying) player.pause() else player.play()
            "cast_play" -> player.play()
            "cast_pause" -> player.pause()
            "seek_back" -> player.seekTo((player.currentPosition-10_000).coerceAtLeast(0))
            "seek_forward" -> player.seekTo((player.currentPosition+10_000).coerceAtMost(player.duration.takeIf {it>0} ?: Long.MAX_VALUE))
            "subtitles" -> {controlsVisible=true;playerMenu="subtitles"}
            "subtitles_toggle" -> player.trackSelectionParameters=player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT,!player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)).build()
            "sources" -> if(request.liveProvider=="lidom") state.showLidomSources(request) else if(request.live) {controlsVisible=true;playerMenu=if(request.liveProvider=="sports") "sports_links" else "channels"} else state.playerSources(request,player.currentPosition)
            else -> {
                val action=command.second.substringBefore('|')
                val value=command.second.substringAfter('|',"")
                if(action=="seek_to" && !request.live && player.isCurrentMediaItemSeekable) value.toLongOrNull()?.let {player.seekTo(it.coerceIn(0L,player.duration.coerceAtLeast(0)))}
                if(action=="cast_audio" || action=="cast_subtitle") {
                    val type=if(action=="cast_audio") C.TRACK_TYPE_AUDIO else C.TRACK_TYPE_TEXT
                    if(type==C.TRACK_TYPE_TEXT && value=="off") player.trackSelectionParameters=player.trackSelectionParameters.buildUpon().clearOverridesOfType(type).setTrackTypeDisabled(type,true).build()
                    else {
                        val group=player.currentTracks.groups.getOrNull(value.substringBefore(':').toIntOrNull() ?: -1)
                        val index=value.substringAfter(':',"").toIntOrNull() ?: -1
                        if(group!=null && group.type==type && index in 0 until group.length && group.isTrackSupported(index))
                            player.trackSelectionParameters=player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(type,false).setOverrideForType(androidx.media3.common.TrackSelectionOverride(group.mediaTrackGroup,index)).build()
                    }
                }
            }
        }
    }

    fun parkCurrentPlayback() {
        if(state.playerRequest?.playbackId!=request.playbackId) return
        val position=player.currentPosition.coerceAtLeast(0L)
        applyingRemote=true;player.pause();applyingRemote=false
        if(state.parkPlayback(request,position) && state.partyRole==PartyRole.HOST) {
            val room=state.watchParty?.roomCode
            state.launch {runCatching {
                if(room!=null && state.watchParty?.roomCode==room) state.publishParkedParty(request,position,room)
            }}
        }
    }
    fun userPlayback(playing: Boolean) {
        if(state.playerRequest?.playbackId!=request.playbackId) return
        if(playing) state.unparkPlayback(request)
        if(player.playWhenReady==playing) return
        player.playWhenReady=playing
        if(state.watchParty!=null) state.launch {
            if(state.partyRole==PartyRole.HOST) state.hostPartyUpdate(request,player.currentPosition,playing)
            state.publishPartyPlaybackNotice(playing)
        }
    }
    fun headsetRewindRP300() {
        if(state.playerRequest?.playbackId!=request.playbackId || request.live || !player.isCurrentMediaItemSeekable) return
        player.seekTo(HeadphoneKeysRP300.target(player.currentPosition))
    }
    val headsetControlsRP300=!mobileRP133 && !request.live && !mini && state.appForeground && state.watchParty==null
    HeadphoneMediaButtonsRP300(player,headsetControlsRP300,{userPlayback(it)},{headsetRewindRP300()})
    val assistantOwnerRP158=remember(request.playbackId) {state.localExtrasScope()}
    val assistantOpenRP158=LocalAssistantOpenRP150.current
    val assistantNextRP155 by rememberUpdatedState(upcoming)
    DisposableEffect(player,request.playbackId) {
        val handler:(String)->Boolean = action@{action ->
            if(state.playerRequest?.playbackId!=request.playbackId) return@action false
            when(action) {
                "pause" ->userPlayback(false)
                "resume" ->userPlayback(true)
                "next" -> {val next=assistantNextRP155 ?: return@action false;if(state.partyRole==PartyRole.GUEST) return@action false;state.launch {state.playNext(request,next)}}
                "subtitles_es" -> {state.savePlaybackPreferences(state.audioLanguage,"es",state.autoplayNext);player.trackSelectionParameters=player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT,false).setPreferredTextLanguage("es").build()}
                "subtitles_off" -> {state.savePlaybackPreferences(state.audioLanguage,"off",state.autoplayNext);player.trackSelectionParameters=player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT,true).build()}
                "audio_es" -> {state.savePlaybackPreferences("es",state.subtitleLanguage,state.autoplayNext);player.trackSelectionParameters=player.trackSelectionParameters.buildUpon().setPreferredAudioLanguages("es-419","es-MX","es-ES","es").build()}
                "previous_channel" -> {if(state.previousLiveChannel(request)==null || state.partyRole==PartyRole.GUEST) return@action false;state.returnToPreviousLiveChannel(request)}
                else ->return@action false
            }
            true
        }
        state.assistantPlaybackRP155=handler
        onDispose {if(state.assistantPlaybackRP155===handler) state.assistantPlaybackRP155=null}
    }
    DisposableEffect(player,request.playbackId,state.localExtrasScope()) {
        val snapshot:()->com.miflix.native2.data.AssistantBookmarkRP158? = {
            val duration=player.duration
            if(state.localExtrasScope()!=assistantOwnerRP158 || state.playerRequest?.playbackId!=request.playbackId || request.live || duration<=0 || player.currentPosition>=duration) null
            else com.miflix.native2.data.AssistantBookmarkRP158(request.item.cloudId,request.season,request.episode,player.currentPosition,duration,java.security.MessageDigest.getInstance("SHA-256").digest(request.stream.url.toByteArray()).joinToString("") {"%02x".format(it)},request.item.title+" · S${request.season} E${request.episode}",System.currentTimeMillis())
        }
        val seek:(com.miflix.native2.data.AssistantBookmarkRP158)->Boolean = {mark ->
            val current=snapshot()
            if(current!=null && state.partyRole!=PartyRole.GUEST && com.miflix.native2.data.AssistantLocalRP158.compatible(mark,current)) {player.seekTo(mark.position);true} else false
        }
        state.assistantSnapshotRP158=snapshot;state.assistantSeekRP158=seek
        onDispose {if(state.assistantSnapshotRP158===snapshot) {state.assistantSnapshotRP158=null;state.assistantSeekRP158=null}}
    }
    LaunchedEffect(firstFrame,request.playbackId,state.assistantPendingSceneRP158) {
        val pending=state.assistantPendingSceneRP158
        if(firstFrame && pending!=null) {
            state.assistantPendingSceneRP158=null
            if(pending.first==state.localExtrasScope() && pending.second.cloud==request.item.cloudId && pending.second.season==request.season && pending.second.episode==request.episode) {
                if(state.assistantSeekRP158?.invoke(pending.second)!=true) state.error=tr("El título se abrió, pero el marcador pertenece a otra fuente o duración. No se aplicó el salto.","The title opened, but this bookmark belongs to another source or duration. The seek was not applied.")
            }
        }
    }
    fun openPlayerParty() { showPartyActions=true }
    fun createPlayerParty() {
        if(!creatingParty) {
            creatingParty=true
            state.launch { try { if(state.createWatchParty(true)!=null) state.hostPartyUpdate(request,player.currentPosition,player.playWhenReady) } finally { creatingParty=false } }
        }
    }

    LaunchedEffect(request.playbackId) {
        if(!request.live) {
            if(!state.easyModeRP79) {
                state.launch { segments = state.playbackSegments(request) }
                state.launch { recommendations = runCatching { state.recommendationsFor(request.item) }.getOrDefault(emptyList()) }
            }
            if(request.item.type == "series") {
                state.launch { episodeInfo = runCatching { state.tmdb.episodeInfo(request.item,request.season,request.episode) }.getOrNull() }
                nextEpisodeLoadingRP89=true
                try {upcoming=state.nextEpisode(request);nextEpisodeErrorRP89=false} catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {nextEpisodeErrorRP89=true} finally {nextEpisodeLoadingRP89=false}
            }
        }
    }
    MomentPlaybackBoundary(player,request,onEnd={
        cancelAutoplay=true;momentUnavailable=false;momentNotice=true;controlsVisible=true
    },onUnavailable={cancelAutoplay=true;momentUnavailable=true;momentNotice=true;controlsVisible=true})
    HeadphoneAudioRouting(player) { playbackError=null }
    LaunchedEffect(player) {
        var publishedAt=0L;var lastStatus:Pair<Boolean,Boolean>?=null
        try {
            while(true) {
                positionMs=player.currentPosition; durationMs=player.duration.coerceAtLeast(0)
                if(durationMs-positionMs>5000 && player.bufferedPosition-positionMs<2000)state.stopNextPrebufferRP167(request.playbackId)
                // Snapshot contains catalog metadata only, never stream URLs or headers.
                val now=android.os.SystemClock.elapsedRealtime();val status=player.isPlaying to firstFrame
                if(now-publishedAt>=1000L || status!=lastStatus) {
                publishedAt=now;lastStatus=status
                val snapshot=org.json.JSONObject().put("active",true)
                    .put("cloud",request.item.cloudId).put("title",request.item.title)
                    .put("poster",request.item.poster ?: org.json.JSONObject.NULL)
                    .put("season",request.season).put("episode",request.episode)
                    .put("position",positionMs).put("duration",durationMs)
                    .put("playing",player.isPlaying).put("loading",!firstFrame)
                    .put("updatedAt",System.currentTimeMillis())
                    if(state.localCastReceiverActiveRP303) {
                        val audio=org.json.JSONArray();val text=org.json.JSONArray()
                        player.currentTracks.groups.take(100).forEachIndexed {g,group ->
                            val target=when(group.type) {C.TRACK_TYPE_AUDIO->audio;C.TRACK_TYPE_TEXT->text;else->null}
                            if(target!=null) for(i in 0 until minOf(group.length,100)) if(target.length()<64 && group.isTrackSupported(i)) {
                                val format=group.getTrackFormat(i)
                                target.put(org.json.JSONObject().put("id","$g:$i").put("label",format.label?.take(100) ?: format.language.orEmpty()).put("detail",format.language.orEmpty()).put("selected",group.isTrackSelected(i)))
                            }
                        }
                        snapshot.put("audio",audio).put("subtitles",text).put("seekable",player.isCurrentMediaItemSeekable)
                    }
                    state.localNowPlaying=snapshot.toString()
                }
                delay(250)
            }
        } finally {state.localNowPlaying="{\"active\":false}"}
    }
    LaunchedEffect(paused) {
        if(paused) while(true) { clockNow = System.currentTimeMillis(); delay(1000) }
    }
    LaunchedEffect(paused,request.playbackId) {
        pauseInfoDismissed = false
        pauseSynopsis = false
        if(paused && mobileRP133 && !state.easyModeRP79) { delay(5000); if(!pauseInfoDismissed) pauseSynopsis = true }
    }
    val mobileNextRP293=LocalMobileBrunioRP133.current
    val nextContextRP293=(!state.easyModeRP79 || com.miflix.native2.data.LiteEdition.enabled) && !state.kidsMode &&
        state.appForeground && state.watchParty==null && state.queueEntries.isEmpty() &&
        state.randomEpisodeCloud!=request.item.cloudId && !request.live && request.item.type=="series" &&
        request.momentEndMs<=0 && firstFrame && upcoming!=null && !paused && !ended &&
        (mobileNextRP293 || state.autoplayNext || state.nativePriorityRP295)
    val nextEligibleRP293=nextContextRP293 &&
        com.miflix.native2.data.MobilePerformancePolicy.allowNextWindow(durationMs,positionMs,player.bufferedPosition)
    // Do not discard an already prepared handoff merely because the current episode ended.
    LaunchedEffect(nextContextRP293,request.playbackId) {
        if(!nextContextRP293 && !ended) state.stopNextPrebufferRP167(request.playbackId)
    }
    DisposableEffect(request.playbackId) {onDispose {state.stopNextPrebufferRP167(request.playbackId)}}
    var nextAttemptedRP293 by remember(request.playbackId,upcoming?.season,upcoming?.episode) {mutableStateOf(false)}
    LaunchedEffect(nextEligibleRP293,request.playbackId,upcoming?.season,upcoming?.episode) {
        if(!nextEligibleRP293 || nextAttemptedRP293) return@LaunchedEffect
        nextAttemptedRP293=true
        try {
            kotlinx.coroutines.withTimeoutOrNull(if(mobileNextRP293) 28_000L else 55_000L) {
                upcoming?.let {next->state.prepareNextSourceRP293(request,next,
                    decoderWindow={player.duration-player.currentPosition in 8_000L..35_000L && player.bufferedPosition-player.currentPosition>=5_000L}
                ) {
                    player.playerError==null && player.isPlaying &&
                        player.bufferedPosition-player.currentPosition>=2_000L
                }}
            }
        } catch(e:kotlinx.coroutines.CancellationException) {throw e}
        catch(_:OutOfMemoryError) {state.stopNextPrebufferRP167(request.playbackId)}
        catch(_:Exception) {state.stopNextPrebufferRP167(request.playbackId)}
    }

    val randomMode=!state.easyModeRP79 && state.randomEpisodeCloud==request.item.cloudId && request.item.type=="series"
    val queueNext=if(state.easyModeRP79) null else state.queueEntries.firstOrNull()
    var queueSynopsis by remember(queueNext?.id) { mutableStateOf("") }
    LaunchedEffect(queueNext?.id) {
        queueNext?.let { entry -> queueSynopsis=runCatching {
            val nextItem=state.tmdb.byCloudId(entry.cloud) ?: return@runCatching ""
            if(entry.season>0) state.tmdb.episodeInfo(nextItem,entry.season,entry.episode)?.overview.orEmpty() else nextItem.overview
        }.getOrDefault("") }
    }
    var skippingCredits by remember(request.playbackId) { mutableStateOf(false) }
    LaunchedEffect(skippingCredits,ended,upcoming,queueNext?.id,cancelAutoplay,state.autoplayNext,rateAtEnd,randomMode,state.localExtras.sleepStopped,state.localExtras.stillPrompt) {
        if(!skippingCredits && !state.localExtras.sleepStopped && !state.localExtras.stillPrompt && request.momentEndMs<=0 && ended && !rateAtEnd && !cancelAutoplay && state.partyRole!=PartyRole.GUEST && (queueNext!=null || (randomMode || upcoming!=null) && state.autoplayNext)) {
            countdown=10
            while(countdown>0) { delay(1000);countdown-- }
            cancelAutoplay=true
            state.launch { if(queueNext!=null) state.playQueued(request,queueNext) else if(randomMode) state.playRandomEpisode(request.item) else upcoming?.let { state.playNext(request,it) } }
        }
    }
    LaunchedEffect(state.playbackLoading,player) {
        val pending=state.playbackLoading
        if(pending!=null && pending.playbackId!=request.playbackId) player.pause()
    }
    LaunchedEffect(player) { showEpisodes = false }
    // Easy mode prefers full Spanish captions, even when the audio is already Spanish.
    fun easySpanishTextRP89():Pair<androidx.media3.common.Tracks.Group,Int>? = player.currentTracks.groups
        .filter {it.type==C.TRACK_TYPE_TEXT}.flatMap {group ->
            (0 until group.length).filter {group.isTrackSupported(it)}.mapNotNull {index ->
                val format=group.getTrackFormat(index)
                val forced=(format.selectionFlags and C.SELECTION_FLAG_FORCED)!=0
                val rank=if(trustedMandanguita) MandanguitaTracks.rank(request.stream,format.language,format.label).let {if(it<0) -1 else it+(if(forced) 10 else 0)} else com.miflix.native2.data.EasyPlaybackRP89.subtitleRank(format.language,format.label,forced)
                if(rank<0) null else Triple(group,index,rank)
            }
        }.minByOrNull {it.third}?.let {it.first to it.second}
    LaunchedEffect(player,tracks,state.easyModeRP79,state.subtitleLanguage) {
        if(com.miflix.native2.data.LiteEdition.enabled && state.subtitleLanguage=="off") {
            if(C.TRACK_TYPE_TEXT !in player.trackSelectionParameters.disabledTrackTypes) player.trackSelectionParameters=player.trackSelectionParameters.buildUpon()
                .clearOverridesOfType(C.TRACK_TYPE_TEXT).setTrackTypeDisabled(C.TRACK_TYPE_TEXT,true).build()
            return@LaunchedEffect
        }
        if(state.easyModeRP79 && !request.live && com.miflix.native2.data.StreamLanguagePriority.prefersSpanish(state.subtitleLanguage) && state.playerRequest?.playbackId==request.playbackId) {
            val spanishTextRP89=easySpanishTextRP89()
            if(spanishTextRP89==null && C.TRACK_TYPE_TEXT !in player.trackSelectionParameters.disabledTrackTypes) {
                player.trackSelectionParameters=player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT,true).build()
            }
            spanishTextRP89?.let {(group,index) ->
                if(!group.isTrackSelected(index) || C.TRACK_TYPE_TEXT in player.trackSelectionParameters.disabledTrackTypes) {
                    player.trackSelectionParameters=player.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT,false)
                        .setOverrideForType(androidx.media3.common.TrackSelectionOverride(group.mediaTrackGroup,index)).build()
                }
            }
        }
    }
    LaunchedEffect(player,firstFrame,state.easyModeRP79,state.subtitleLanguage) {
        if(com.miflix.native2.data.LiteEdition.enabled || !firstFrame || !state.easyModeRP79 || request.live || !com.miflix.native2.data.StreamLanguagePriority.prefersSpanish(state.subtitleLanguage) || easySpanishTextRP89()!=null) return@LaunchedEffect
        val owner=state.localExtrasScope()
        val choices=try {kotlinx.coroutines.withTimeoutOrNull(8000L) {state.playbackSubtitles(request)}.orEmpty()} catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {emptyList()}
        if(owner!=state.localExtrasScope() || state.playerRequest?.playbackId!=request.playbackId || player.playbackState==Player.STATE_ENDED || easySpanishTextRP89()!=null) return@LaunchedEffect
        val selected=choices.filter {com.miflix.native2.data.SpanishAudioRP83.rank(it.lang,it.label)>=0}
            .minByOrNull {com.miflix.native2.data.SpanishAudioRP83.rank(it.lang,it.label)} ?: return@LaunchedEffect
        val media=player.currentMediaItem ?: return@LaunchedEffect
        val label="BruniO · ${selected.label.ifBlank {"Español"}}"
        val sidecar=MediaItem.SubtitleConfiguration.Builder(Uri.parse(selected.url)).setLabel(label)
            .setLanguage("es").setMimeType(subtitleMime(selected.url)).setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build()
        val position=player.currentPosition.coerceAtLeast(0L)
        val playing=player.playWhenReady
        pendingSubtitleLabel=label
        player.trackSelectionParameters=player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_TEXT).setPreferredTextLanguage("es").setTrackTypeDisabled(C.TRACK_TYPE_TEXT,false).build()
        player.setMediaItem(media.buildUpon().setSubtitleConfigurations(listOf(sidecar)).build(),position)
        player.prepare()
        player.playWhenReady=playing
    }
    LaunchedEffect(firstFrame,request.playbackId) {
        if(!firstFrame || request.live || state.easyModeRP79 || com.miflix.native2.data.LiteEdition.enabled ||
            state.watchParty!=null || OfflineModeRP291.active(state) || state.subtitleLanguage=="off" || state.subtitleLanguage.isBlank()) return@LaunchedEffect
        val language=state.subtitleLanguage
        fun hasPreferred()=player.currentTracks.groups.any {g->g.type==C.TRACK_TYPE_TEXT &&
            (0 until g.length).any {i->g.isTrackSupported(i) && com.miflix.native2.data.StreamLanguagePriority.languageMatches(g.getTrackFormat(i).language.orEmpty(),language)}}
        if(hasPreferred() || player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)) return@LaunchedEffect
        val choices=try {state.playbackSubtitles(request,includeHash=false)} catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {emptyList()}
        if(state.playerRequest?.playbackId!=request.playbackId || state.subtitleLanguage!=language || hasPreferred() ||
            playerMenu!=null || player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)) return@LaunchedEffect
        val match=choices.firstOrNull {com.miflix.native2.data.StreamLanguagePriority.languageMatches(it.lang,language) &&
            (it.source.endsWith("hash match") || it.source.endsWith("file match"))} ?: return@LaunchedEffect
        val media=player.currentMediaItem ?: return@LaunchedEffect
        val label="BruniO · ${match.label}"
        pendingSubtitleLabel=label
        val sidecar=MediaItem.SubtitleConfiguration.Builder(Uri.parse(match.url)).setLabel(label)
            .setLanguage(normalizeMediaLanguage(match.lang)).setMimeType(subtitleMime(match.url)).setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build()
        val at=player.currentPosition;val playing=player.playWhenReady
        player.setMediaItem(media.buildUpon().setSubtitleConfigurations(listOf(sidecar)).build(),at)
        player.prepare();player.playWhenReady=playing
    }
    LaunchedEffect(playerMenu,request.playbackId) {
        if(playerMenu in listOf("subtitles","audio") && externalSubtitles.isEmpty() && !request.live && !state.easyModeRP79) {
            subtitleLoading=true
            try { externalSubtitles=state.playbackSubtitles(request) } catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {externalSubtitles=emptyList()} finally { subtitleLoading=false }
        }
    }

    fun advanceSourceOrShow(message: String) {
        if(advancingSource || state.playerRequest?.playbackId!=request.playbackId || state.sourceSelection!=null) return
        advancingSource=true
        val position=if(strictSpanishRP83 && !spanishVerifiedRP83) request.resumeMs else if(firstFrame) player.currentPosition.coerceAtLeast(0) else player.currentPosition.coerceAtLeast(request.resumeMs)
        val playing=if(silentFamilyPlayback && strictSpanishRP83 && !spanishVerifiedRP83) request.sourceFallbackPlaying ?: true else player.playWhenReady
        state.launch {
            try {
                val advanced=try {state.tryNextPlaybackSource(request,position,playing)} catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {false}
                if(!advanced && state.playerRequest?.playbackId==request.playbackId) {if(strictSpanishRP83) player.pause();playbackError=message}
            } finally {advancingSource=false}
        }
    }
    fun fixVideoRP302() {
        if(advancingSource || request.live || !request.stream.url.startsWith("http",true) || state.watchParty!=null || state.playerRequest?.playbackId!=request.playbackId) return
        playerMenu=null
        advancingSource=true
        val at=player.currentPosition.coerceAtLeast(request.resumeMs.takeIf {!firstFrame} ?: 0L)
        val playing=player.playWhenReady
        state.launch {
            try {
                val moved=try {state.tryNextPlaybackSource(request,at,playing,forceRP302=true)} catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {false}
                if(!moved && state.playerRequest?.playbackId==request.playbackId) state.playerSources(request,at)
            } finally {advancingSource=false}
        }
    }
    LaunchedEffect(player,strictSpanishRP83) {
        if(strictSpanishRP83) {
            var readyWait=0L
            while(!spanishVerifiedRP83 && playbackError==null) {
                delay(250)
                if(player.playbackState==Player.STATE_READY && state.appForeground) readyWait+=250
                if(readyWait>=2500) {
                    advanceSourceOrShow(tr("Esta fuente no ofrece una pista de español verificable y compatible.","This source offers no verifiable, supported Spanish audio track."))
                    break
                }
            }
        }
    }
    LaunchedEffect(player,request.playbackId) {
        val watchdog=com.miflix.native2.player.SourceStallWatchdog()
        val instantWatchdog=com.miflix.native2.player.InstantStartupWatchdogRP287()
        while(!request.live) {
            delay(500)
            val eligible=state.playerRequest?.playbackId==request.playbackId && state.watchParty==null &&
                state.appForeground && !mini && !state.isPlaybackParked(request) && player.playWhenReady &&
                playbackError==null && !advancingSource && state.sourceSelection==null
            request.instantPlayTrace?.bufferState(android.os.SystemClock.elapsedRealtime(),eligible && player.playbackState==Player.STATE_BUFFERING)
            // Also inspect errors emitted before the listener was attached.
            val failure=player.playerError
            if(eligible && failure!=null && (silentFamilyPlayback || com.miflix.native2.player.SourceFallbackBudget.sourceFailure(failure.errorCode))) {
                advanceSourceOrShow(playerFailureDetails(failure))
            } else if(if(request.instantPlayTrace!=null && !firstFrame && state.tryNextLinkRP298)
                    instantWatchdog.shouldAdvance(android.os.SystemClock.elapsedRealtime(),player.bufferedPosition,firstFrame,eligible)
                else watchdog.shouldAdvance(android.os.SystemClock.elapsedRealtime(),firstFrame,
                    player.playbackState==Player.STATE_BUFFERING,eligible)) {
                advanceSourceOrShow(if(state.tryNextLinkRP298) tr("La fuente se quedó cargando. Probando otro enlace.","The source stalled. Trying another link.") else tr("La fuente se quedó cargando. Elige otro enlace manualmente.","The source stalled. Choose another link manually."))
            }
        }
    }
    fun recoverLiteLive() {
        if(state.playerRequest?.playbackId!=request.playbackId || !state.appForeground) return
        if(liteLiveRetried) {playbackError="live";return}
        liteLiveRetried=true
        try {player.prepare();player.playWhenReady=true}
        catch(_:Exception) {playbackError="live"}
    }
    LaunchedEffect(player,request.playbackId) {
        if(!com.miflix.native2.data.LiteEdition.enabled || !request.live || request.liveProvider=="sports") return@LaunchedEffect
        val watchdog=com.miflix.native2.player.SourceStallWatchdog()
        while(true) {
            delay(500)
            val eligible=state.appForeground && state.playerRequest?.playbackId==request.playbackId && player.playWhenReady && playbackError==null && liveRetryAttemptRP144==null
            if(watchdog.shouldAdvance(android.os.SystemClock.elapsedRealtime(),firstFrame,(player.playbackState==Player.STATE_BUFFERING || player.playbackState==Player.STATE_IDLE),eligible)) recoverLiteLive()
        }
    }
    var liteResumeWhenForeground by remember(player) {mutableStateOf(false)}
    LaunchedEffect(player,state.appForeground) {
        if(com.miflix.native2.data.LiteEdition.enabled) {
            if(!state.appForeground) {liteResumeWhenForeground=player.playWhenReady;player.pause()}
            else if(liteResumeWhenForeground) {liteResumeWhenForeground=false;player.play()}
        }
    }
    fun recoverSportsRP137() {
        if(sportsRecoveringRP137 || sportsExhaustedRP137 || mobileMenuOpenRP139 || request.liveProvider!="sports" || !request.live || request.sportsRecordingRP72 ||
            !state.appForeground || !player.playWhenReady || mini || state.isPlaybackParked(request) || playerMenu!=null || state.sourceSelection!=null || state.playerRequest?.playbackId!=request.playbackId || state.partyRole==PartyRole.GUEST) return
        sportsRecoveringRP137=true;playbackError=null
        channelMenuScopeRP34.launch {
            try {
                val recovered=state.recoverSportsSourceRP137(request) {!mobileMenuOpenRP139 && playerMenu==null && state.sourceSelection==null && player.playWhenReady && !mini && !state.isPlaybackParked(request) && !player.isPlaying}
                if(!recovered && state.playerRequest?.playbackId==request.playbackId && state.appForeground && !mobileMenuOpenRP139 && playerMenu==null && state.sourceSelection==null && player.playWhenReady && !mini && !player.isPlaying) {
                    sportsExhaustedRP137=true
                    player.stop()
                    playbackError=tr("No hay enlaces disponibles para este juego.","No links available for this game.")
                    controlsVisible=true;pauseSynopsis=false;pauseInfoDismissed=true
                }
            } finally {sportsRecoveringRP137=false}
        }
    }
    LaunchedEffect(player,request.playbackId) {
        if(request.liveProvider!="sports" || !request.live || request.sportsRecordingRP72) return@LaunchedEffect
        val watchdog= com.miflix.native2.data.SportsRecoveryRP137()
        while(state.playerRequest?.playbackId==request.playbackId) {
            delay(500)
            val eligible=state.appForeground && !mini && !state.isPlaybackParked(request) && player.playWhenReady &&
                playerMenu==null && !mobileMenuOpenRP139 && state.sourceSelection==null && !sportsRecoveringRP137 && !sportsRetryPendingRP137 &&
                !sportsExhaustedRP137 && state.partyRole!=PartyRole.GUEST
            val now=android.os.SystemClock.elapsedRealtime()
            if(eligible && player.playerError!=null) recoverSportsRP137()
            else if(watchdog.stalled(now,player.currentPosition,player.playbackState==Player.STATE_BUFFERING || player.playbackState==Player.STATE_IDLE || player.playbackState==Player.STATE_ENDED,eligible)) recoverSportsRP137()
            if(watchdog.healthy(now,player.isPlaying,eligible)) state.sportsHealthyRP137(request)
        }
    }
    DisposableEffect(player, playbackView) {
        val previousKeepScreenOn = playbackView.keepScreenOn
        fun updateScreenAwake() {
            playbackView.keepScreenOn = previousKeepScreenOn || (
                player.playWhenReady &&
                    (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)
                )
        }
        val retry404RP144=com.miflix.native2.data.Live404RetrySessionRP144(channelMenuScopeRP34,
            com.miflix.native2.data.Live404RetryBudgetRP144.eligible(request.live,request.sportsRecordingRP72,request.liveProvider,request.liveType),
            owner={state.playerRequest?.playbackId==request.playbackId},
            allowed={state.appForeground && !state.miniPlayer && !state.isPlaybackParked(request) && player.playWhenReady && state.partyRole!=PartyRole.GUEST && playerMenu==null && state.sourceSelection==null && !mobileMenuOpenRP139},
            playing={player.isPlaying},
            reload={playbackError=null;player.setMediaItem(player.currentMediaItem ?: MediaItem.fromUri(request.stream.url));player.prepare()},
            status={attempt->if(state.playerRequest?.playbackId==request.playbackId) {liveRetryAttemptRP144=attempt;if(attempt!=null) playbackError=null}},
            failed={failure->if(state.playerRequest?.playbackId==request.playbackId) playbackError=playerFailureDetails(failure as androidx.media3.common.PlaybackException)})
        var triedLiveHls=false
        var restoredSeriesAudio=false
        var mandanguitaAudioDefaultApplied=false
        val listener = object : Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                if(state.playerRequest?.playbackId!=request.playbackId) return
                request.instantPlayTrace?.recordError()
                if(retry404RP144.offer(error,liveHttpStatusRP144(error))) return
                if(sportsRecoveringRP137 || sportsExhaustedRP137 || sportsRetryPendingRP137) return
                if(sportsRetryRP108.take(request.live,request.sportsRecordingRP72,request.liveProvider)) {
                    sportsRetryPendingRP137=true
                    val wasPlaying=player.playWhenReady
                    channelMenuScopeRP34.launch {
                        try {
                        delay(250)
                        if(state.playerRequest?.playbackId==request.playbackId) {
                            if(state.appForeground) {
                                try {
                                    playbackError=null
                                    player.prepare()
                                    player.playWhenReady=wasPlaying
                                } catch(e:Exception) {playbackError=playerFailureDetails(error)}
                            } else playbackError=playerFailureDetails(error)
                        }
                        } finally {sportsRetryPendingRP137=false}
                    }
                    return
                }
                if(request.liveProvider=="sports" && request.live && !request.sportsRecordingRP72 && state.partyRole!=PartyRole.GUEST) {recoverSportsRP137();return}
                // Some IPTV endpoints have no extension and return generic content types.
                // Retry HLS once only when automatic container detection failed, never on HTTP/auth errors.
                if(request.liveProvider!="sports" && request.live && request.liveMime!="application/dash+xml" && !triedLiveHls && error.errorCode==androidx.media3.common.PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED) {
                    triedLiveHls=true
                    player.setMediaItem(MediaItem.Builder().setUri(request.stream.url).setMimeType(MimeTypes.APPLICATION_M3U8).build())
                    player.prepare()
                    return
                }
                if(com.miflix.native2.data.LiteEdition.enabled && request.live && request.liveProvider!="sports") {recoverLiteLive();return}
                if(!request.live && (silentFamilyPlayback || com.miflix.native2.player.SourceFallbackBudget.sourceFailure(error.errorCode))) {
                    advanceSourceOrShow(playerFailureDetails(error))
                } else playbackError=playerFailureDetails(error)
            }
            override fun onTracksChanged(value: androidx.media3.common.Tracks) {
                if(state.playerRequest?.playbackId!=request.playbackId) return
                tracks = value
                val manual=liteAudioOverrideRP299?.takeIf {com.miflix.native2.data.LiteEdition.enabled}
                val manualAvailable=manual!=null && value.groups.any {group -> group.type==C.TRACK_TYPE_AUDIO && group.mediaTrackGroup==manual.mediaTrackGroup && manual.trackIndices.all {it in 0 until group.length && group.isTrackSupported(it)}}
                if(manual!=null && !manualAvailable && value.groups.any {it.type==C.TRACK_TYPE_AUDIO}) liteAudioOverrideRP299=null
                if(manualAvailable) {spanishVerifiedRP83=true;player.volume=1f;if(firstFrame && silentFamilyPlayback) state.finishPlaybackLoading(request.playbackId)}
                if(strictSpanishRP83 && !manualAvailable) {
                    val audioGroups=value.groups.filter {it.type==C.TRACK_TYPE_AUDIO}
                    if(audioGroups.isNotEmpty()) {
                        val candidates=audioGroups.flatMap {group -> (0 until group.length).filter {group.isTrackSupported(it)}.mapNotNull {index ->
                            val format=group.getTrackFormat(index)
                            val rank=if(trustedMandanguita) com.miflix.native2.data.LitePlaybackPolicy.audioRank(
                                format.language,format.label,(format.selectionFlags and C.SELECTION_FLAG_DEFAULT)!=0)
                                else com.miflix.native2.data.SpanishAudioRP83.rank(format.language,format.label)
                            if(rank<0) null else Triple(group,index,rank)
                        }}
                        // Bilingual files can contain untagged English: don't guess among several unknown tracks.
                        val usable=if(trustedMandanguita && candidates.none {it.third<3} && !com.miflix.native2.data.LitePlaybackPolicy.acceptUnknownTrack(candidates.size)) emptyList() else candidates
                        val selectedSpanish=usable.firstOrNull {it.first.isTrackSelected(it.second)}
                        val best=if(!trustedMandanguita && spanishVerifiedRP83 && selectedSpanish!=null) selectedSpanish else usable.minByOrNull {it.third}
                        if(best==null) {
                            spanishVerifiedRP83=false;player.volume=0f
                            advanceSourceOrShow(tr("No se pudo verificar audio español en esta fuente. Probando otra…","Spanish audio could not be verified for this source. Trying another…"))
                            return
                        }
                        val group=best.first;val index=best.second
                        if(!group.isTrackSelected(index) || C.TRACK_TYPE_AUDIO in player.trackSelectionParameters.disabledTrackTypes) {
                            spanishVerifiedRP83=false;player.volume=0f
                            player.trackSelectionParameters=player.trackSelectionParameters.buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO,false)
                                .setOverrideForType(androidx.media3.common.TrackSelectionOverride(group.mediaTrackGroup,index)).build()
                        } else {if(!spanishVerifiedRP83 && firstFrame) {state.rememberSuccessfulPlaybackRP16(request);if(silentFamilyPlayback) state.finishPlaybackLoading(request.playbackId)};spanishVerifiedRP83=true;player.volume=1f}
                    } else {spanishVerifiedRP83=false;player.volume=0f}
                }
                if(!strictSpanishRP83 && !restoredSeriesAudio && savedSeriesTracks!=null && value.groups.any {it.type==C.TRACK_TYPE_AUDIO}) {
                    restoredSeriesAudio=true
                    val language=savedSeriesTracks.optString("audio")
                    val label=savedSeriesTracks.optString("audioLabel")
                    if(language.isNotBlank() || label.isNotBlank()) {
                        val matches=value.groups.filter {it.type==C.TRACK_TYPE_AUDIO}.flatMap {g -> (0 until g.length).filter {i ->g.isTrackSupported(i) && (language.isBlank() || g.getTrackFormat(i).language==language)}.map {i ->g to i}}
                        val match=matches.firstOrNull {(g,i) ->label.isNotBlank() && g.getTrackFormat(i).label==label} ?: matches.firstOrNull()
                        match?.let {(g,i) ->player.trackSelectionParameters=player.trackSelectionParameters.buildUpon().setOverrideForType(androidx.media3.common.TrackSelectionOverride(g.mediaTrackGroup,i)).build()}
                    }
                }
                if(!strictSpanishRP83 && trustedMandanguita && !mandanguitaAudioDefaultApplied &&
                    StreamLanguagePriority.prefersSpanish(state.audioLanguage) &&
                    savedSeriesTracks?.optString("audio").isNullOrBlank() && savedSeriesTracks?.optString("audioLabel").isNullOrBlank()) {
                    val audioGroups=value.groups.filter {it.type==C.TRACK_TYPE_AUDIO}
                    if(audioGroups.isNotEmpty()) {
                        mandanguitaAudioDefaultApplied=true
                        val best=audioGroups.flatMap {g -> (0 until g.length).filter {g.isTrackSupported(it)}.mapNotNull {i ->
                            val f=g.getTrackFormat(i);val rank=MandanguitaTracks.rank(request.stream,f.language,f.label)
                            if(rank<0) null else Triple(g,i,rank)
                        }}.minByOrNull {it.third}
                        best?.let {(g,i,_) -> if(!g.isTrackSelected(i)) player.trackSelectionParameters=player.trackSelectionParameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO,false).setOverrideForType(androidx.media3.common.TrackSelectionOverride(g.mediaTrackGroup,i)).build()}
                    }
                }
                // Reject a falsely labelled English release only when every supported
                // audio track has an explicit language and none is English.
                if(!strictSpanishRP83 && !request.live && state.watchParty==null &&
                    com.miflix.native2.data.StreamLanguagePriority.prefersEnglish(savedSeriesTracks?.optString("audio")?.takeIf {it.isNotBlank()} ?: state.audioLanguage) &&
                    com.miflix.native2.data.StreamOrdering.hasEnglishAudio(request.stream)) {
                    val languages=value.groups.filter {it.type==C.TRACK_TYPE_AUDIO}.flatMap {group ->
                        (0 until group.length).filter {group.isTrackSupported(it)}.map {group.getTrackFormat(it).language.orEmpty().trim().lowercase(java.util.Locale.ROOT)}
                    }
                    val allKnown=languages.isNotEmpty() && languages.all {it.isNotBlank() && it!="und" && it!="mul" && it!="zxx"}
                    if(allKnown && languages.none {com.miflix.native2.data.StreamLanguagePriority.prefersEnglish(it)} &&
                        languages.none {com.miflix.native2.data.StreamLanguagePriority.languageMatches(it,state.secondaryAudioLanguageRP62)}) {
                        advanceSourceOrShow(tr("Esta fuente no tiene audio inglés. Probando otra…","This source has no English audio. Trying another…"))
                    }
                }
                pendingSubtitleLabel?.let { label ->
                    val group=value.groups.firstOrNull { it.type==C.TRACK_TYPE_TEXT && (0 until it.length).any { index -> it.getTrackFormat(index).label==label && it.isTrackSupported(index) } }
                    if(group!=null) {
                        val index=(0 until group.length).first { group.getTrackFormat(it).label==label && group.isTrackSupported(it) }
                        pendingSubtitleLabel=null
                        player.trackSelectionParameters=player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT,false).setOverrideForType(androidx.media3.common.TrackSelectionOverride(group.mediaTrackGroup,index)).build()
                    }
                }
            }
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if(state.playerRequest?.playbackId!=request.playbackId) return
                paused = !playWhenReady && player.playbackState != Player.STATE_ENDED
                if(paused) { controlsVisible=true; controlInteraction++ }
                if(state.partyRole == PartyRole.GUEST && !applyingRemote && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST) {
                    if(state.watchParty?.hostOnlyControls==true) state.partyFollowHost=playWhenReady
                    guestPlaybackIntent=playWhenReady; guestIntentUntil=System.currentTimeMillis()+10000
                    val sequence=++guestIntentSequence
                    state.launch { runCatching { state.requestPartyPlayback(request,playWhenReady) }.onFailure {
                        if(it is kotlinx.coroutines.CancellationException) throw it
                        if(sequence==guestIntentSequence) { guestPlaybackIntent=null; state.error=it.message }
                    } }
                }
            }
            override fun onEvents(player: Player, events: Player.Events) {
                updateScreenAwake()
            }

            override fun onIsPlayingChanged(value:Boolean) {retry404RP144.onPlaying(value)}
            override fun onRenderedFirstFrame() {if(state.playerRequest?.playbackId!=request.playbackId) return;request.instantPlayTrace?.firstFrame(android.os.SystemClock.elapsedRealtime());if(!com.miflix.native2.data.LiteEdition.enabled && !firstFrame && state.localExtrasScope()==assistantOwnerRP158) com.miflix.native2.data.AssistantLocalRP158.recordWatch(context,assistantOwnerRP158,request.item,request.season,request.episode,request.playbackId);if(!firstFrame && (!strictSpanishRP83 || spanishVerifiedRP83)) state.rememberSuccessfulPlaybackRP16(request);state.recordSuccessfulLiveChannel(request);if(!firstFrame) LiveHubPlaybackRP41.remember(context,state,request);state.socialPlaybackStarted(request,player.currentPosition,player.duration);if(!firstFrame) state.markLidomSourceWorking(request);firstFrame=true;if(!silentFamilyPlayback || !strictSpanishRP83 || spanishVerifiedRP83) state.finishPlaybackLoading(request.playbackId)}
            override fun onPlaybackStateChanged(playbackState: Int) {
                if(state.playerRequest?.playbackId!=request.playbackId) return
                if(playbackState==Player.STATE_READY) {request.instantPlayTrace?.playerReady(android.os.SystemClock.elapsedRealtime());state.socialPlaybackReady(request,player.currentPosition,player.duration)}
                if (playbackState == Player.STATE_ENDED) {
                    state.socialPlaybackEnded(request)
                    if(state.watchParty==null && !request.live && request.momentEndMs<=0) state.localExtras.episodeEnded(request.playbackId,request.item.type=="series")
                    ended = true; paused = false
                    val duration = player.duration.coerceAtLeast(0)
                    if (duration > 0 && (!strictSpanishRP83 || spanishVerifiedRP83)) state.updateProgress(request, duration, duration, ended = true)
                    state.launch { state.traktMarkWatched(request,duration,duration) }
                    state.launch { runCatching { state.pushCloud() } }
                }
            }
        }
        player.addListener(listener)
        if(player.playbackState==Player.STATE_READY) request.instantPlayTrace?.playerReady(android.os.SystemClock.elapsedRealtime())
        paused = !player.playWhenReady
        tracks = player.currentTracks
        if(tracks.groups.isNotEmpty()) listener.onTracksChanged(tracks)
        updateScreenAwake()
        val leaseRP87=state.playerReleaseRP87.bind {replacing ->
            try {
                playbackView.keepScreenOn=previousKeepScreenOn
                player.removeListener(listener)
                if(replacing) player.pause() else parkCurrentPlayback()
                val lastPosition=player.currentPosition
                val lastDuration=player.duration.coerceAtLeast(0)
                if(!strictSpanishRP83 || spanishVerifiedRP83) state.updateProgress(request,lastPosition,lastDuration)
                if(!replacing && !state.isSourceFallbackReplacement(request)) {
                    state.launch {state.traktMarkWatched(request,lastPosition,lastDuration)}
                    state.launch {runCatching {state.pushCloud()}}
                }
            } finally {
                retry404RP144.close()
                try { attachedView.getAndSet(null)?.player=null } finally { player.release() }
            }
        }
        // A prepared player already discovered its tracks before this visible listener was installed.
        if(player.currentTracks.groups.isNotEmpty()) listener.onTracksChanged(player.currentTracks)
        onDispose {retry404RP144.close();state.playerReleaseRP87.dispose(leaseRP87)}
    }

    LaunchedEffect(player,state.partyReturnPulseRP88) {
        if(state.partyReturnPulseRP88>0 && state.partyRole==PartyRole.GUEST && state.playerRequest?.playbackId==request.playbackId) {
            state.watchParty?.let {remote ->
                guestPlaybackIntent=null;guestIntentUntil=0L;guestIntentSequence++
                applyingRemote=true
                try {
                    if(tvPartyRoom!=null) {
                        if(remote.roomCode==tvPartyRoom && remote.cloudId==request.item.cloudId &&
                            remote.season==request.season && remote.episode==request.episode)
                            player.applyPartyGuestRP265(remote,guestClock,partyFrames,android.os.SystemClock.elapsedRealtime())
                        return@let
                    }
                    if(!request.live && player.isCurrentMediaItemSeekable) player.seekTo(partyTargetPosition(remote))
                    player.setPlaybackSpeed(1f)
                    player.playWhenReady=remote.playing
                } finally {applyingRemote=false}
            }
        }
    }

    LaunchedEffect(player,state.appForeground,mini) {
        if(!state.appForeground || mini) parkCurrentPlayback()
    }

    DisposableEffect(player) {onDispose {state.flushCinemaStats()}}
    LaunchedEffect(player, request.stream.url) {
        var lastTick=android.os.SystemClock.elapsedRealtime()
        while (true) {
            // Capture the five-second Continue Watching threshold promptly; local updates only.
            if(state.playerRequest?.playbackId!=request.playbackId) break
            delay(if(player.currentPosition<5000L) 1000L else 4000L)
            if(state.playerRequest?.playbackId!=request.playbackId) break
            val now=android.os.SystemClock.elapsedRealtime()
            if(player.isPlaying && state.appForeground) state.recordViewing(request,(now-lastTick).coerceIn(0,6000))
            lastTick=now
            val d = player.duration
            if (d > 0 && (!strictSpanishRP83 || spanishVerifiedRP83)) state.updateProgress(request, player.currentPosition, d)
            if (d > 0 && player.currentPosition.toDouble()/d>=0.8) state.launch { state.traktMarkWatched(request,player.currentPosition,d) }
        }
    }

    LaunchedEffect(player, state.partyRole, state.watchParty?.roomCode, request.stream.url,state.appForeground) {
        var previousRemotePlaying: Boolean?=null
        val hostClock=PartyHostClockRP265()
        while (state.watchParty != null && state.appForeground) {
            delay(500)
            if(state.sessionNeedsSignIn || state.screen!=Screen.PLAYER) continue
            if(state.partyRole==PartyRole.GUEST && state.isPlaybackParked(request)) continue
            when (state.partyRole) {
                PartyRole.HOST -> {
                    val command=try { state.takePartyPlayback() } catch(e: kotlinx.coroutines.CancellationException) { throw e } catch(e: Exception) { state.error=e.message;null }
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    if(state.playerRequest?.playbackId!=request.playbackId) break
                    command?.let { player.playWhenReady=it }
                    val playing=if(tvPartyRoom!=null) hostClock.publish(android.os.SystemClock.elapsedRealtime(),
                        player.playWhenReady,player.isPlaying,player.playbackState==Player.STATE_BUFFERING) else player.isPlaying
                    if(playing!=null) runCatching {state.hostPartyUpdate(request,player.currentPosition,playing)}
                }
                PartyRole.GUEST -> {
                    val remote = try { state.refreshParty() } catch(e: kotlinx.coroutines.CancellationException) { throw e } catch(_: Exception) { null } ?: continue
                    if (remote.cloudId != request.item.cloudId || remote.season != request.season || remote.episode != request.episode) {
                        try { state.switchToPartyState(remote) } catch(e: kotlinx.coroutines.CancellationException) { throw e } catch(e: Exception) { state.error=e.message }
                        if(state.playerRequest?.playbackId!=request.playbackId) break
                        continue
                    }
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    if(state.playerRequest?.playbackId!=request.playbackId) break
                    if(!state.partyFollowHost && remote.hostOnlyControls) continue
                    if(guestPlaybackIntent==remote.playing || System.currentTimeMillis()>=guestIntentUntil) guestPlaybackIntent=null
                    if(tvPartyRoom!=null) {
                        if(guestPlaybackIntent!=null || remote.roomCode!=tvPartyRoom || state.partyRole!=PartyRole.GUEST ||
                            !state.appForeground || state.screen!=Screen.PLAYER || state.isPlaybackParked(request)) continue
                        applyingRemote=true
                        try {player.applyPartyGuestRP265(remote,guestClock,partyFrames,android.os.SystemClock.elapsedRealtime())}
                        finally {applyingRemote=false}
                        continue
                    }
                    // Preserve the paused decoder frame. Do not seek to stale host snapshots while
                    // a guest pause/resume request is awaiting acknowledgement, or while paused.
                    // Reconcile position on resume / during playback before applying remote play.
                    if(guestPlaybackIntent==null && remote.playing && !request.live && player.isCurrentMediaItemSeekable && abs(partyTargetPosition(remote)-player.currentPosition)>900) {
                        player.seekTo(partyTargetPosition(remote))
                    }
                    if(guestPlaybackIntent==null && !request.live && player.isCurrentMediaItemSeekable) {
                        val drift=partyTargetPosition(remote)-player.currentPosition
                        val speed=if(!remote.playing || abs(drift)<120) 1f else if(drift>0) 1.02f else .98f
                        if(player.playbackParameters.speed!=speed) player.setPlaybackSpeed(speed)
                    }
                    if(guestPlaybackIntent==null && !request.live && !remote.playing && previousRemotePlaying!=false && player.isCurrentMediaItemSeekable && abs(remote.positionMs-player.currentPosition)>120) {
                        player.seekTo(remote.positionMs) // Align the paused frame once, never on every paused poll.
                    }
                    if(guestPlaybackIntent==null) previousRemotePlaying=remote.playing
                    if (guestPlaybackIntent==null && remote.playing != player.playWhenReady) {
                        applyingRemote = true; player.playWhenReady = remote.playing; applyingRemote = false
                    }
                }
                null -> Unit
            }
        }
    }

    LaunchedEffect(state.watchParty?.roomCode,state.partyFollowHost,state.partyRole) {
        if(state.watchParty==null || !state.partyFollowHost || state.partyRole!=PartyRole.GUEST) player.setPlaybackSpeed(1f)
    }

    LaunchedEffect(playbackError,statsOpenRP95) {
        if(playbackError!=null) {
            hadPlaybackError=true;state.finishPlaybackLoading(request.playbackId)
            if(request.live && !request.sportsRecordingRP72) {
                // A failed channel is still navigable, even if it never rendered a frame.
                controlsVisible=false;pauseInfoDismissed=true;pauseSynopsis=false
                if(!statsOpenRP95 && playerMenu==null && !showEpisodes && !showQueue && !showPartyActions && !showAccessRequests && state.sourceSelection==null) {
                    withFrameNanos {};runCatching {surfaceFocus.requestFocus()}
                }
            }
        }
    }

    val mobilePlayer=LocalMobileBrunioRP133.current
    val showNextEpisodePreview=!mini && state.appForeground && !request.live && request.item.type=="series" && request.momentEndMs<=0 && state.watchParty==null && !randomMode && queueNext==null && !previewDismissedRP167 && !paused && playerMenu==null && !showEpisodes && !showQueue && !showPartyActions && !showAccessRequests && !quickReactions && state.sourceSelection==null && playbackError==null && upcoming!=null && com.miflix.native2.data.NextPreviewPolicyRP167.visible(positionMs,durationMs,segments.outro?.startMs ?: -1,ended) && !statsOpenRP95
    val tvNextEpisodePreview=showNextEpisodePreview && !mobilePlayer
    val skipSegmentsVisibleRP257=!state.easyModeRP79 && request.momentEndMs<=0 && !ended && !showEpisodes && !showQueue && !showPartyActions && !showAccessRequests && playerMenu==null && !quickReactions && state.sourceSelection==null && state.partyRole != PartyRole.GUEST && durationMs > 0
    val introSegmentRP257=segments.intro?.takeIf { it.endMs <= durationMs && positionMs >= it.startMs && positionMs < it.endMs }
    val creditsSegmentRP257=segments.outro?.takeIf { it.startMs < durationMs && positionMs >= it.startMs && positionMs < it.endMs }
    val postSceneRP151=segments.postCredits?.takeIf {it.startMs in 1 until durationMs && it.endMs<=durationMs}
    val tvCreditsNextRP257=!mobilePlayer && !mini && state.appForeground && request.item.type=="series" && !request.live &&
        playbackError==null && !statsOpenRP95 && skipSegmentsVisibleRP257 && creditsSegmentRP257!=null &&
        (introSegmentRP257==null || introDismissed) && !(postSceneRP151!=null && positionMs<postSceneRP151.startMs)
    val tvEndActionRP257=tvNextEpisodePreview || tvCreditsNextRP257
    val creditsFocusRP257=remember(request.playbackId) { FocusRequester() }
    var creditsFocusedRP257 by remember(request.playbackId) { mutableStateOf(false) }
    val previewVisibleRP257 by rememberUpdatedState(tvNextEpisodePreview)
    // An appearance owns initial focus once. The preview wins if both actions appear together.
    LaunchedEffect(request.playbackId,tvCreditsNextRP257) {
        if(tvCreditsNextRP257 && !previewVisibleRP257) {
            repeat(4) {
                withFrameNanos { }
                if(previewVisibleRP257 || runCatching { creditsFocusRP257.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
    }
    var nextEpisodePreviewFocused by remember(tvNextEpisodePreview,request.playbackId) {mutableStateOf(false)}
    LaunchedEffect(firstFrame,playerMenu,statsOpenRP95,tvEndActionRP257) {
        if(firstFrame && playerMenu==null && !statsOpenRP95 && !tvEndActionRP257) {
            withFrameNanos { }
            runCatching {if(controlsVisible) restoreControlRP163() else surfaceFocus.requestFocus()}
        }
    }

    // Explicit timer also covers controls holding focus on TV remotes.
    LaunchedEffect(player, controlInteraction, mobileMenuOpenRP139, showEpisodes, showQueue, showPartyActions, showAccessRequests, state.sourceSelection, playerMenu, paused, ended, playbackError, mini, statsOpenRP95, tvEndActionRP257) {
        if (!mobileMenuOpenRP139 && !statsOpenRP95 && !mini && playbackError==null && !paused && !ended && playerMenu == null && !quickReactions && !showEpisodes && !showQueue && !showPartyActions && !showAccessRequests && state.sourceSelection == null) {
            delay(if(tvPlayerRP298) 4_000 else 3_000)
            controlsVisible = false
            startOnPlayRP298=tvPlayerRP298
            if(!tvEndActionRP257) runCatching { surfaceFocus.requestFocus() }
        }
    }

    LaunchedEffect(firstFrame,controlsVisible, showEpisodes, showQueue, showPartyActions, showAccessRequests, playerMenu, state.sourceSelection, pauseSynopsis, pauseInfoDismissed, ended, playbackError, mini, statsOpenRP95, tvEndActionRP257) {
        if(!tvEndActionRP257 && !statsOpenRP95 && firstFrame && !mini && playbackError==null && controlsVisible && (!pauseSynopsis || pauseInfoDismissed) && !ended && !showEpisodes && !showQueue && !showPartyActions && !showAccessRequests && playerMenu == null && !quickReactions && state.sourceSelection == null) {
            for(attempt in 0 until if(tvPlayerRP298) 12 else 1) {withFrameNanos { };if(runCatching { restoreControlRP163() }.getOrDefault(false)) break}
        }
    }
    LaunchedEffect(pauseSynopsis, pauseInfoDismissed, mini, statsOpenRP95) {
        if(!statsOpenRP95 && !mini && pauseSynopsis && !pauseInfoDismissed) { withFrameNanos { }; runCatching { surfaceFocus.requestFocus() } }
    }
    // The remote must always be on something. Whatever closed or disappeared, take it back within a few frames.
    val windowRP298=androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(windowRP298,remoteInsideRP298,controlsVisible,firstFrame,paused,ended,mini,playerMenu,statsOpenRP95,showEpisodes,showQueue,showPartyActions,showAccessRequests,quickReactions,state.sourceSelection) {
        if(mobileRP133 || !windowRP298 || remoteInsideRP298 || !firstFrame || mini || ended || statsOpenRP95 || showEpisodes || showQueue || showPartyActions || showAccessRequests || quickReactions || playerMenu!=null || state.sourceSelection!=null) return@LaunchedEffect
        repeat(20) {
            withFrameNanos {}
            if(!((controlsVisible && runCatching {restoreControlRP163()}.getOrDefault(false)) || runCatching {surfaceFocus.requestFocus()}.getOrDefault(false))) delay(30)
        }
    }
    LaunchedEffect(ended) {if(ended && com.miflix.native2.data.TorBoxFilesRP298.personal(request.item)) onClose()}
    var postNoticeDismissedRP151 by remember(request.playbackId) {mutableStateOf(false)}
    var exitArmedAt by remember(request.playbackId) { mutableStateOf(0L) }
    fun requestExit() {
        if(mobileRP133 || com.miflix.native2.data.LiteEdition.enabled) {parkCurrentPlayback();onClose();return}
        val now=android.os.SystemClock.elapsedRealtime()
        if(exitArmedAt!=0L && now-exitArmedAt<=2200L) { exitArmedAt=0L;parkCurrentPlayback();onClose() }
        else exitArmedAt=now
    }
    LaunchedEffect(exitArmedAt) { if(exitArmedAt!=0L) { delay(2200);exitArmedAt=0L } }
    fun closeStatsRP95() {
        statsOpenRP95=false;controlsVisible=true;controlInteraction++
        channelMenuScopeRP34.launch {withFrameNanos {};runCatching {restoreControlRP163()}}
    }
    BackHandler(enabled=!mini) {
        if(statsOpenRP95) closeStatsRP95()
        else if (quickReactions) { quickReactions=false;controlsVisible=true;controlInteraction++ }
        else if (playerMenu != null) {if(playerMenu in listOf("audio","subtitles","timing")) state.localExtras.rememberTracks(playerTrackScopeRP89,request.item,player,timingMs);playerMenu = null}
        else if (showEpisodes) { showEpisodes=false; if(episodesResumeAfterClose) player.play() }
        else if(request.live) {parkCurrentPlayback();state.miniPlayer=false;state.playerRequest=null;state.screen=Screen.LIVE_TV}
        else if (paused && !pauseInfoDismissed) {
            pauseSynopsis = false; pauseInfoDismissed = true
            controlsVisible = true; controlInteraction++;requestExit()
        } else requestExit()
    }

    Box(Modifier.fillMaxSize().consumeOpeningPress().background(Color.Black).focusRequester(surfaceFocus).onFocusChanged {surfaceFocusedRP34=it.isFocused;remoteInsideRP298=it.hasFocus}.onPreviewKeyEvent { event ->
        if(event.type==KeyEventType.KeyDown) state.localExtras.touch()
        // A menu can receive the release of the key that opened it. A new press never waits for the old one.
        if(event.type==KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount==0) dismissKey=null
        if(mini || quickReactions || statsOpenRP95) return@onPreviewKeyEvent false
        val code = event.nativeKeyEvent.keyCode
        if(code!=android.view.KeyEvent.KEYCODE_BACK && event.type==KeyEventType.KeyDown && code !in listOf(android.view.KeyEvent.KEYCODE_DPAD_CENTER,android.view.KeyEvent.KEYCODE_ENTER)) exitArmedAt=0L
        if(headsetControlsRP300 && HeadphoneKeysRP300.handled(code)) {
            if(event.type==KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount==0) {
                if(HeadphoneKeysRP300.rewind(code)) headsetRewindRP300()
                else userPlayback(when(code) {android.view.KeyEvent.KEYCODE_MEDIA_PLAY->true;android.view.KeyEvent.KEYCODE_MEDIA_PAUSE->false;else->!player.playWhenReady})
            }
            true
        } else if(code==android.view.KeyEvent.KEYCODE_BACK) false
        else if(code in listOf(android.view.KeyEvent.KEYCODE_VOLUME_UP,android.view.KeyEvent.KEYCODE_VOLUME_DOWN,android.view.KeyEvent.KEYCODE_VOLUME_MUTE)) false
        else if (dismissKey == code) {
            if (event.type == KeyEventType.KeyUp) dismissKey = null
            true
        } else if(com.miflix.native2.data.LiveRemotePolicyRP97.revealControls(request.live,request.sportsRecordingRP72,code,controlsVisible,surfaceFocusedRP34,
            playerMenu!=null || showEpisodes || showQueue || showPartyActions || showAccessRequests || state.sourceSelection!=null)) {
            if(event.type==KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount==0) {
                // Reveal on the initial key-down, independently of the release/repeat interval.
                pauseInfoDismissed=true;pauseSynopsis=false;controlsVisible=true;controlInteraction++;dismissKey=code
            }
            true
        } else if(request.live && !request.sportsRecordingRP72 && (!controlsVisible || surfaceFocusedRP34) &&
            code in listOf(android.view.KeyEvent.KEYCODE_DPAD_CENTER,android.view.KeyEvent.KEYCODE_ENTER,android.view.KeyEvent.KEYCODE_NUMPAD_ENTER) &&
            !showEpisodes && !showQueue && !showPartyActions && !showAccessRequests && playerMenu==null && state.sourceSelection==null) {
            if(event.type==KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount==0) {
                dismissKey=code;pauseInfoDismissed=true;pauseSynopsis=false;controlsVisible=false
                playerMenu=if(state.partyRole==PartyRole.GUEST) "channel_permission" else if(request.liveProvider=="sports") "games" else "channels"
            }
            true
        } else if(request.live && !request.sportsRecordingRP72 && code in listOf(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE,android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)) {
            true
        } else if(request.live && !request.sportsRecordingRP72 && (firstFrame || hadPlaybackError) && (!controlsVisible || (hadPlaybackError && surfaceFocusedRP34)) &&
            code in listOf(android.view.KeyEvent.KEYCODE_DPAD_UP,android.view.KeyEvent.KEYCODE_DPAD_DOWN) &&
            !showEpisodes && !showQueue && !showPartyActions && !showAccessRequests && playerMenu==null &&
            state.sourceSelection==null) {
            if(event.type==KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount==0) {
                dismissKey=code
                if(channelStepJobRP40?.isActive!=true) channelStepJobRP40=channelMenuScopeRP34.launch {
                    if(request.liveProvider==CustomChannelsRP45.provider) {
                        if(state.partyRole!=PartyRole.GUEST && !state.kidsMode) CustomChannelsRP45.next(context,state,request,if(code==android.view.KeyEvent.KEYCODE_DPAD_UP) 1 else -1)?.let {state.openLivePlayer(it)}
                    } else LiveChannelNavigationRP40.step(state,request,if(code==android.view.KeyEvent.KEYCODE_DPAD_UP) 1 else -1) {sportsTargetRP44=it}
                }
            }
            true
        } else if (((tvNextEpisodePreview && nextEpisodePreviewFocused) || (tvCreditsNextRP257 && creditsFocusedRP257)) && code in listOf(
            android.view.KeyEvent.KEYCODE_DPAD_CENTER,android.view.KeyEvent.KEYCODE_ENTER,android.view.KeyEvent.KEYCODE_NUMPAD_ENTER,
            android.view.KeyEvent.KEYCODE_DPAD_UP,android.view.KeyEvent.KEYCODE_DPAD_DOWN,
            android.view.KeyEvent.KEYCODE_DPAD_LEFT,android.view.KeyEvent.KEYCODE_DPAD_RIGHT
        )) false
        else if (event.type == KeyEventType.KeyDown && !showEpisodes && !showQueue && !showPartyActions && !showAccessRequests && playerMenu == null && !quickReactions && state.sourceSelection == null) {
            val wasHidden = !controlsVisible
            controlsVisible = true
            controlInteraction++
            if (mobileRP133 && paused && !pauseInfoDismissed) {
                pauseInfoDismissed = true; pauseSynopsis = false; dismissKey = code
                true
            } else if(code == android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || code == android.view.KeyEvent.KEYCODE_MEDIA_PLAY || code == android.view.KeyEvent.KEYCODE_MEDIA_PAUSE) {
                userPlayback(when(code) { android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> true; android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> false; else -> !player.playWhenReady })
                dismissKey = code; true
            } else if(wasHidden) {
                if(code in listOf(android.view.KeyEvent.KEYCODE_DPAD_CENTER,android.view.KeyEvent.KEYCODE_ENTER,android.view.KeyEvent.KEYCODE_NUMPAD_ENTER)) {
                    userPlayback(!player.playWhenReady)
                }
                dismissKey = code; true
            } else if(tvPlayerRP298 && surfaceFocusedRP34) {
                // Controls are up but the remote is still on the picture: act and move onto them.
                if(code in listOf(android.view.KeyEvent.KEYCODE_DPAD_CENTER,android.view.KeyEvent.KEYCODE_ENTER,android.view.KeyEvent.KEYCODE_NUMPAD_ENTER)) userPlayback(!player.playWhenReady)
                runCatching {restoreControlRP163()};dismissKey = code; true
            } else false
        } else false
    }.focusable(enabled=!mini)) {
        val subtitleSpaceRP298=remember(player,surfaceGeneration) {floatArrayOf(-1f)}
        key(player,surfaceGeneration) { AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    // RC5 used a fresh SurfaceView; synchronize it with Compose, without reusing
                    // a previous content's surface. Do not relayout it for every progress tick.
                    setEnableComposeSurfaceSyncWorkaround(true)
                    setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    setKeepContentOnPlayerReset(false)
                    useController = false
                    isFocusable = false
                    setOnTouchListener { _, event ->
                        if(event.action==android.view.MotionEvent.ACTION_UP) {
                            if(statsOpenRP95) closeStatsRP95()
                            else {pauseInfoDismissed=true; pauseSynopsis=false; controlsVisible=true; controlInteraction++}
                        }
                        true
                    }
                    this.player = player
                    attachedView.set(this)
                    layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                }
            },
            onRelease = { view ->
                attachedView.compareAndSet(view,null)
                view.player=null
            },
            update = { view ->
                if (view.player !== player && state.playerRequest?.playbackId==request.playbackId) {
                    view.player=player
                    attachedView.set(view)
                }
                if(view.resizeMode!=resizeMode) view.resizeMode = resizeMode
                view.subtitleView?.apply {
                    val styleKey=state.subtitleColor to state.subtitleScale
                    if(tag!=styleKey) {
                        setApplyEmbeddedStyles(false)
                        setApplyEmbeddedFontSizes(false)
                        setStyle(androidx.media3.ui.CaptionStyleCompat(state.subtitleColor,android.graphics.Color.TRANSPARENT,android.graphics.Color.TRANSPARENT,androidx.media3.ui.CaptionStyleCompat.EDGE_TYPE_OUTLINE,android.graphics.Color.BLACK,null))
                        setFractionalTextSize(0.0533f*state.subtitleScale)
                        tag=styleKey
                    }
                    if(tvPlayerRP298) {
                        val panel=playerMenu=="audio" || playerMenu=="subtitles"
                        val space=TvPlayerActionsRP287.subtitleSpace(controlsVisible && !panel && !mini,request.live && !request.sportsRecordingRP72)
                        val side=if(panel) ((TvTracksRP298.WIDTH+32)*resources.displayMetrics.density).toInt() else 0
                        if(subtitleSpaceRP298[0]!=space) {setBottomPaddingFraction(space);subtitleSpaceRP298[0]=space}
                        if(paddingRight!=side) setPadding(0,0,side,0)
                    }
                }
            },
            modifier = if(mobilePortraitRP133 && !mini) Modifier.fillMaxWidth().height(mobileVideoHeightRP133).align(Alignment.TopCenter)
                else if(statsOpenRP95 && !mini) Modifier.fillMaxHeight().fillMaxWidth(.64f).align(Alignment.CenterStart)
                else if(maximized) Modifier.fillMaxSize() else Modifier.fillMaxSize().padding(horizontal=40.dp,vertical=24.dp)
        ) }
        if(sportsRecoveringRP137 && !com.miflix.native2.data.LiteEdition.enabled) Text(tr("Probando otro enlace…","Trying another link…"),color=Color.White,modifier=(if(mobilePlayer) Modifier.align(Alignment.TopCenter).padding(top=62.dp) else Modifier.align(Alignment.TopStart).padding(24.dp)).background(Color(0xDD171717),RoundedCornerShape(14.dp)).padding(16.dp))
        if(!firstFrame && !hadPlaybackError && playbackError==null && state.playbackLoading==null) PlaybackArtwork(state,request)
        if(liveRetryAttemptRP144!=null && !com.miflix.native2.data.LiteEdition.enabled) Text(tr("Reconectando canal","Reconnecting channel")+" · ${liveRetryAttemptRP144}/4",color=Color.White,modifier=(if(mobilePlayer) Modifier.align(Alignment.TopCenter).padding(top=62.dp) else Modifier.align(Alignment.TopStart).padding(24.dp)).background(Color.Black.copy(alpha=.7f),RoundedCornerShape(12.dp)).padding(14.dp))
        if(!state.easyModeRP79) ContentWarningOverlayRP31(state,request,firstFrame,visible=!mini && state.appForeground && playerMenu==null && !showEpisodes && !showPartyActions,
            modifier=Modifier.align(Alignment.TopStart).padding(start=if(mobilePlayer) 14.dp else 28.dp,top=if(mobilePlayer) 62.dp else 24.dp))
        if(mini) {
            Row(Modifier.align(Alignment.BottomCenter).background(tvSurfaceRP287(Color(0xEE171717))).padding(6.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                if(!request.live) FocusButton(if(paused) "▶" else "Ⅱ",horizontalPadding=12.dp) { userPlayback(!player.playWhenReady) }
                FocusButton(tr("Ampliar","Expand"),horizontalPadding=14.dp) { state.launch {
                    if(!request.live) { state.open(request.item);if(request.season>1) state.loadSeason(request.season) }
                    if(state.playerRequest?.playbackId==request.playbackId) {
                        state.selected=request.item;state.miniPlayer=false;state.screen=Screen.PLAYER;controlsVisible=true;controlInteraction++
                    }
                } }
                FocusButton(tr("Cerrar","Close"),horizontalPadding=14.dp) { parkCurrentPlayback();state.miniPlayer=false;state.playerRequest=null }
            }
        } else if(firstFrame || hadPlaybackError || playbackError!=null) {
        if(silentFamilyPlayback && (playbackError!=null || sportsExhaustedRP137)) {
            LaunchedEffect(request.playbackId,playbackError,sportsExhaustedRP137) {
                state.finishPlaybackLoading(request.playbackId)
                if(state.playerRequest?.playbackId==request.playbackId) onClose()
            }
        } else if((playbackError!=null || sportsExhaustedRP137) && request.live && !request.sportsRecordingRP72) {
            val errorMessage=playbackError
            LaunchedEffect(errorMessage) {
                delay(5000)
                if(!sportsExhaustedRP137 && playbackError==errorMessage) playbackError=null
            }
            // Inline notice: no Dialog/window, no focus target, no key interception.
            Column(Modifier.align(Alignment.TopStart).padding(start=if(mobilePlayer) 14.dp else 24.dp,top=if(mobilePlayer) 62.dp else 24.dp,end=if(mobilePlayer) 14.dp else 24.dp,bottom=24.dp).widthIn(max=470.dp)
                .background(tvSurfaceRP287(Color(0xEE171717)),RoundedCornerShape(14.dp)).padding(18.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Text(if(sportsExhaustedRP137) tr("No hay enlaces disponibles para este juego","No links available for this game") else tr("No se pudo reproducir este canal","This channel could not be played"),color=Color.White,fontSize=18.sp)
                Text(request.item.title,color=Muted,fontSize=14.sp,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                if(LocalMobileBrunioRP133.current) {
                    Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        MobilePillRP274(if(request.liveProvider=="sports") tr("Otro juego","Another game") else tr("Otro canal","Another channel"),Modifier.fillMaxWidth(),"live") {playerMenu=if(request.liveProvider=="sports") "games" else "channels"}
                        if(request.liveProvider=="sports") MobilePillRP274(tr("Cambiar fuente","Change source"),Modifier.fillMaxWidth(),"link",primary=false) {playerMenu="sports_links"}
                    }
                } else Text(if(request.liveProvider=="sports") tr("↑ / ↓ Cambiar juego · OK Ver juegos · ← / → Controles","↑ / ↓ Change game · OK Games · ← / → Controls") else tr("↑ / ↓ Cambiar canal · OK Ver canales","↑ / ↓ Change channel · OK Channel list"),color=Color.White,fontSize=12.sp)
            }
        } else if(playbackError!=null) {
            val errorMessage=playbackError
            LaunchedEffect(errorMessage) {
                if(request.liveProvider=="lidom") return@LaunchedEffect
                delay(5000)
                if(playbackError==errorMessage) { playbackError=null;controlsVisible=true;controlInteraction++ }
            }
            if(mobilePlayer) MobilePlayerAskRP279(tr("No se pudo reproducir este enlace","This link could not be played"),playbackError.orEmpty(),{ playbackError=null;controlsVisible=true }) {
                MobilePillRP274(tr("Reintentar","Retry"),Modifier.fillMaxWidth(),"refresh") { playbackError=null; surfaceGeneration++; player.prepare() }
                if(!state.easyModeRP79) MobilePillRP274(if(request.liveProvider=="lidom") tr("Probar otra fuente","Try another source") else tr("Otro enlace","Another link"),Modifier.fillMaxWidth(),"link",primary=false) { playbackError=null; state.launch { state.playerSources(request,player.currentPosition) } }
                MobilePillRP274(tr("Salir","Exit"),Modifier.fillMaxWidth(),"logout",primary=false) { parkCurrentPlayback();onClose() }
            } else PlayerMenuDialog(onDismissRequest={ playbackError=null;controlsVisible=true },properties=DialogProperties(usePlatformDefaultWidth=false)) {
            val retryFocus=remember { FocusRequester() }
            LaunchedEffect(Unit) { withFrameNanos { };runCatching { retryFocus.requestFocus() } }
            Column(Modifier.width(600.dp).background(tvSurfaceRP287(Color(0xEE171717)),RoundedCornerShape(18.dp)).padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                Text(tr("No se pudo reproducir este enlace","This link could not be played"),color=Color.White,fontSize=22.sp,fontWeight=tvHeadRP287,lineHeight=27.sp)
                Text(playbackError.orEmpty(),color=Muted)
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    FocusButton(tr("Reintentar","Retry"),modifier=Modifier.focusRequester(retryFocus)) { playbackError=null; surfaceGeneration++; player.prepare() }
                    if(!state.easyModeRP79) FocusButton(if(request.liveProvider=="lidom") tr("Probar otra fuente","Try another source") else tr("Otro enlace","Another link")) { playbackError=null; state.launch { state.playerSources(request,player.currentPosition) } }
                    FocusButton(tr("Salir","Exit")) { parkCurrentPlayback();onClose() }
                }
            }
            }
        }

        LaunchedEffect(state.easyModeRP79,playerMenu) {
            if(state.easyModeRP79 && !com.miflix.native2.data.EasyModePolicyRP79.allowsPlayerMenu(playerMenu)) playerMenu=null
        }
        if(com.miflix.native2.data.LiteEdition.enabled && playerMenu=="audio") {
            LiteAudioMenuRP299(player,tracks,liteAudioOverrideRP299,onSelect={selection ->
                liteAudioOverrideRP299=selection
                if(selection!=null) {spanishVerifiedRP83=true;player.volume=1f}
                val params=player.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_AUDIO).setTrackTypeDisabled(C.TRACK_TYPE_AUDIO,false)
                if(selection!=null) params.setPreferredAudioLanguage(null).setOverrideForType(selection)
                else params.setPreferredAudioLanguages("es-419","la","lat","es-LA","es-MX","es-ES","es","spa")
                player.trackSelectionParameters=params.build()
                playerMenu=null;controlInteraction++
            },onClose={playerMenu=null;controlInteraction++})
        } else if(playerMenu in listOf("content","speed","audio","subtitles")) PlayerOptionsDialog(state,timingMs,playerMenu!!, player, tracks, speed,
            onSpeed={ speed=it; player.setPlaybackSpeed(it) },spanishOnlyRP83=strictSpanishRP83,mandanguitaAudio=trustedMandanguita,
            externalSubtitles=if(com.miflix.native2.data.InstantPlayRP287.enabled(state.easyModeRP79,com.miflix.native2.data.LiteEdition.enabled,state.watchParty!=null,state.kidsMode) && !request.live) (request.stream.subtitles+externalSubtitles).distinctBy {it.url}.filter {extra ->
                player.currentMediaItem?.localConfiguration?.subtitleConfigurations.orEmpty().none {it.uri.toString()==extra.url}
            } else externalSubtitles.filter {extra->request.stream.subtitles.none {it.url==extra.url}}, subtitleLoading=subtitleLoading,
            onExternalSubtitle={ selected ->
                player.currentMediaItem?.let { media ->
                    val label="BruniO · ${selected.label}"
                    pendingSubtitleLabel=label
                    timing.delayMs=0L;timingMs=0L;timingTrackKeyRP304=""
                    val subtitle=MediaItem.SubtitleConfiguration.Builder(Uri.parse(selected.url)).setLabel(label)
                        .setLanguage(normalizeMediaLanguage(selected.lang)).setMimeType(subtitleMime(selected.url)).setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build()
                    player.trackSelectionParameters=player.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_TEXT).setTrackTypeDisabled(C.TRACK_TYPE_TEXT,false).build()
                    // Explicit external subtitle selection requires preparing its sidecar source;
                    // it never runs automatically when a slow subtitle lookup finishes.
                    player.setMediaItem(media.buildUpon().setSubtitleConfigurations(listOf(subtitle)).build(),player.currentPosition)
                    player.prepare()
                }
            },
            series=request.item.type=="series", party=state.watchParty!=null,
            onEpisodes={ episodesResumeAfterClose=player.playWhenReady; player.pause(); showEpisodes=true },
            onParty={ openPlayerParty() },
            onTiming={ playerMenu="timing" },
            onAutoSyncRP206={launchSubtitleAutoSyncRP206()},autoSyncBusyRP206=autoSyncBusyRP206,autoSyncStatusRP206=autoSyncStatusRP206,
            onClose={ state.localExtras.rememberTracks(playerTrackScopeRP89,request.item,player,timingMs);playerMenu=null; controlInteraction++ })
        if(playerMenu=="timing") SubtitleTimingDialog(timingMs,apply={ value ->
            timingMs=value;timing.delayMs=value
            state.localExtras.saveSubtitleTimingRP304(playerTrackScopeRP89,timingTrackKeyRP304,value)
            // Explicit user adjustment, not a recovery loop. Re-read subtitle cues at this position.
            if(player.isCurrentMediaItemSeekable) player.seekTo(player.currentPosition)
        },close={ playerMenu=null;controlInteraction++ })
        if(playerMenu=="bluetooth_sync") BluetoothSyncDialogRP300(bluetoothSyncRP300) {playerMenu=null;controlInteraction++}
        if(playerMenu=="info") PlaybackInfoDialog(player,request) { playerMenu=null;controlInteraction++ }
        if(playerMenu=="channel_permission") PlayerMenuDialog(onDismissRequest={ playerMenu=null }) {
            val first=remember { FocusRequester() }
            LaunchedEffect(Unit) { withFrameNanos { };first.requestFocus() }
            Column(Modifier.width(460.dp).background(Panel,RoundedCornerShape(20.dp)).padding(24.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                Text(tr("El anfitrión cambia el canal de la sala. Sal de la sala si quieres ver otro por tu cuenta.","The host changes the party channel. Leave the party to watch a different channel independently."),color=Color.White)
                FocusButton("OK",modifier=Modifier.focusRequester(first)) { playerMenu=null;controlInteraction++ }
            }
        }
        if(playerMenu=="sports_links") LiveSportsLinksRP44(state,LiveChannel(request.liveChannelId,request.liveType,request.item.title,request.item.backdrop,request.item.overview),{playerMenu=null},manifestOverrideRP49=if(request.liveProvider==com.miflix.native2.data.NuvioTestConfigRP49.PROVIDER) state.calendarLiveManifest(request.liveProvider) else null) {stream ->
            playerMenu=null
            val manual=request.copy(stream=stream,resumeMs=if(request.sportsRecordingRP72) player.currentPosition.coerceAtLeast(0L) else 0L,playbackId=java.util.UUID.randomUUID().toString())
            state.openLivePlayer(if(request.liveProvider=="sports" && request.live && !request.sportsRecordingRP72) state.sportsRequestRP71(manual,listOf(stream)+request.sportsLinksRP71) else manual)
        }
        sportsTargetRP44?.let {entry ->LiveSportsLinksRP44(state,entry.value,{sportsTargetRP44=null},manifestOverrideRP49=if(entry.provider==com.miflix.native2.data.NuvioTestConfigRP49.PROVIDER) state.calendarLiveManifest(entry.provider) else null) {stream ->
            val c=entry.value;sportsTargetRP44=null
            state.openLivePlayer(PlayerRequest(MediaSummary(c.id.hashCode(),"live",c.name,c.description,null,c.poster,0.0,"LIVE"),stream,0,0,0L,live=true,liveChannelId=c.id,liveProvider=entry.provider,liveType=c.type))
        }}
        if(playerMenu=="custom_channels") CustomChannelsPanelRP45(state) {playerMenu=null}
        if(playerMenu=="games") SportsGamesRP113(state,request) {playerMenu=null;dismissKey=null;controlInteraction++}
        if(com.miflix.native2.data.LiteEdition.enabled && playerMenu=="channels" && request.liveProvider=="sports") {
            LaunchedEffect(request.playbackId) {playerMenu=null;onClose()}
        } else if(playerMenu=="channels") LiveChannelPicker(state,request.liveProvider,select={ req ->
            if(state.partyRole==PartyRole.GUEST) state.error=tr("El anfitrión cambia el canal de la sala","The host changes the party channel")
            else {playerMenu=null;dismissKey=null;state.openLivePlayer(req)}
        },close={ playerMenu=null;dismissKey=null;controlInteraction++;channelMenuScopeRP34.launch {withFrameNanos {};runCatching {restoreControlRP163()}} })
        if(confirmMulti) PlayerMenuDialog(onDismissRequest={ confirmMulti=false }) {
            val first=remember { FocusRequester() }
            LaunchedEffect(Unit) { withFrameNanos { };first.requestFocus() }
            Column(Modifier.width(520.dp).background(Panel,RoundedCornerShape(20.dp)).padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                Text(if(state.partyRole==PartyRole.HOST) tr("Multivista cerrará tu sala actual. ¿Continuar?","Multiview will close your current party. Continue?") else tr("Multivista saldrá de tu sala actual. ¿Continuar?","Multiview will leave your current party. Continue?"),color=Color.White)
                FocusButton(tr("Cancelar","Cancel"),modifier=Modifier.focusRequester(first)) { confirmMulti=false }
                FocusButton(tr("Continuar","Continue")) { state.launch { state.leaveWatchParty();state.beginMultiView(request) } }
            }
        }
        if(!statsOpenRP95 && (firstFrame || hadPlaybackError) && (!pauseSynopsis || pauseInfoDismissed) && !showEpisodes && !showPartyActions && (!ended || sportsExhaustedRP137)) {
            androidx.compose.animation.AnimatedVisibility(
                visible=controlsVisible,modifier=Modifier.fillMaxSize(),
                enter=androidx.compose.animation.fadeIn(tween(if(request.live) 0 else 150)),
                exit=androidx.compose.animation.fadeOut(tween(if(request.live) 0 else 240))
            ) {
            CompactPlayerControls(request, paused, positionMs, durationMs, speed, maximized, playFocus,
                badgePlayerRP26=player,easyModeRP79=state.easyModeRP79,onMobileOverlayRP139={mobileMenuOpenRP139=it},bluetoothSyncAvailableRP300=bluetoothSyncRP300.route!=null,
                liteSubtitlesEnabled=state.subtitleLanguage!="off",onLiteSubtitles={state.subtitleLanguage=if(state.subtitleLanguage=="off") "es" else "off"},
                previousChannelVisible=request.live && !request.sportsRecordingRP72 && state.previousLiveChannelEnabled,
                previousChannelAvailable=state.previousLiveChannel(request)!=null && state.partyRole!=PartyRole.GUEST,
                previousChannelName=state.previousLiveChannel(request)?.item?.title.orEmpty(),
                onPreviousChannel={controlInteraction++;state.returnToPreviousLiveChannel(request)},
                onInteraction={ controlInteraction++ },
                onPlay={ userPlayback(!player.playWhenReady) },
                onResize={ resizeMode=if(resizeMode == androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT) androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM else androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT },
                onMenu={ if(it=="fix_video") fixVideoRP302() else if(com.miflix.native2.data.LiteEdition.enabled && it=="channels" && request.liveProvider=="sports") onClose() else playerMenu=it }, onLinks={ if(request.live && (request.liveProvider=="sports" || request.liveProvider==com.miflix.native2.data.NuvioTestConfigRP49.PROVIDER)) playerMenu="sports_links" else state.launch { state.playerSources(request,player.currentPosition) } },
                onSeek={ if(player.isCurrentMediaItemSeekable) { if(state.partyRole==PartyRole.GUEST && state.watchParty?.hostOnlyControls==true) state.partyFollowHost=false;positionMs=it; player.seekTo(it) } }, seekable=player.isCurrentMediaItemSeekable && durationMs>0,
                party=state.watchParty!=null,onParty={ openPlayerParty() },
                onChat={ if(state.watchParty==null) openPlayerParty() else playerMenu="party-chat" },
                onReactions={ if(state.watchParty==null) openPlayerParty() else playerMenu="party-reactions" },
                onQuickReactions={ if(state.watchParty==null) openPlayerParty() else { quickReactions=true;controlsVisible=false;controlInteraction++ } },onClose={ requestExit() }, onMaximize={ maximized=!maximized },
                nextAvailable=(randomMode || upcoming!=null) && state.partyRole!=PartyRole.GUEST,
                onNext={cancelAutoplay=true;state.launch {state.socialAction {if(randomMode) state.playRandomEpisode(request.item) else upcoming?.let {state.playNext(request,it)} } }},
                onEpisodes={ if(request.liveProvider=="lidom") state.showLidomSources(request) else if(request.live) playerMenu=if(state.partyRole==PartyRole.GUEST) "channel_permission" else if(request.liveProvider=="sports") "games" else "channels" else { episodesResumeAfterClose=false;showEpisodes=true } },onQueue={ showQueue=true },
                assistantEnabledRP158=state.assistantEnabledRP155,
                onAssistantRP158={assistantOpenRP158?.invoke()},
                onSceneJumpRP158={state.assistantToolRP158=com.miflix.native2.data.AssistantToolRequestRP158(com.miflix.native2.data.AssistantToolRP158.JUMP)},
                onMoment={momentNotice=false;showMomentComposer=true},onInfo={ playerMenu="info" },onPip={ parkCurrentPlayback();playerMenu=null;controlsVisible=false;state.miniPlayer=true;state.screen=Screen.HOME },
                onScores={state.showLiveScoresRP11=true},
                onStatsRP95={if(statsAllowedRP95) {playerMenu=null;controlsVisible=false;statsOpenRP95=true}},
                episodeRP298=episodeInfo,quietRP298=tvPlayerRP298 && playerMenu!=null,
                partyRP298=TvPartyRP298(if(state.watchParty!=null) partyPeopleRP298(state) else emptyList(),state.watchParty?.roomCode.orEmpty(),open={openPlayerParty()},chat={playerMenu="party-chat"},
                    reactions={quickReactions=true;controlsVisible=false;controlInteraction++},phrases={playerMenu="party-reactions"}),
                localToolsRP298=if(state.watchParty==null && (state.localExtras.enabled("sleep") || state.localExtras.enabled("technical"))) ({localToolsRP298++}) else null,
                channelFavoriteRP36={if(request.live) LiveFavoriteRP36(state,request) {controlInteraction++}},
                onMultiView={ if(state.watchParty!=null || state.pendingPartyCode!=null) confirmMulti=true else state.beginMultiView(request) })
            }
        }
        if(showMomentComposer) MomentComposer(state,request,momentStart,momentEnd,
            position={player.currentPosition},onStart={momentStart=it;momentEnd=null},onEnd={momentEnd=it},close={showMomentComposer=false})
        if(momentNotice && mobilePlayer) MobilePlayerAskRP279(if(momentUnavailable) tr("Esta versión no coincide con los tiempos del momento.","This version does not match the moment's timestamps.") else tr("Aquí termina el momento","The moment ends here"),
            if(request.momentSender.isNotBlank()) tr("Compartido por ","Shared by ")+request.momentSender else "",{momentNotice=false}) {
            if(!momentUnavailable) MobilePillRP274(tr("Repetir momento","Replay moment"),Modifier.fillMaxWidth(),"refresh") {
                momentNotice=false;ended=false;player.seekTo(request.momentStartMs);player.play()
            }
            MobilePillRP274(tr("Continuar película / episodio","Continue movie / episode"),Modifier.fillMaxWidth(),"play",primary=false) {
                momentNotice=false;ended=player.playbackState==Player.STATE_ENDED;cancelAutoplay=false
                state.playerRequest=state.playerRequest?.copy(momentStartMs=0L,momentEndMs=0L,momentSender="")
                player.play()
            }
            MobilePillRP274(tr("Elegir otro enlace","Choose another source"),Modifier.fillMaxWidth(),"link",primary=false) {
                momentNotice=false;state.launch {state.playerSources(request,request.momentStartMs)}
            }
        } else if(momentNotice) PlayerMenuDialog(onDismissRequest={momentNotice=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
            Column(Modifier.width(470.dp).background(Panel,RoundedCornerShape(20.dp)).padding(24.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                Text(if(momentUnavailable) tr("Esta versión no coincide con los tiempos del momento.","This version does not match the moment's timestamps.")
                    else tr("Aquí termina el momento","The moment ends here"),color=Color.White,fontSize=24.sp)
                if(request.momentSender.isNotBlank()) Text(tr("Compartido por ","Shared by ")+request.momentSender,color=Muted)
                if(!momentUnavailable) FocusButton(tr("Repetir momento","Replay moment"),primary=true) {
                    momentNotice=false;ended=false;player.seekTo(request.momentStartMs);player.play()
                }
                FocusButton(tr("Continuar película / episodio","Continue movie / episode")) {
                    momentNotice=false;ended=player.playbackState==Player.STATE_ENDED;cancelAutoplay=false
                    state.playerRequest=state.playerRequest?.copy(momentStartMs=0L,momentEndMs=0L,momentSender="")
                    player.play()
                }
                FocusButton(tr("Elegir otro enlace","Choose another source")) {
                    momentNotice=false;state.launch {state.playerSources(request,request.momentStartMs)}
                }
                FocusButton(tr("Cerrar · mantener pausa","Close · stay paused")) {momentNotice=false}
            }
        }
        if(showAccessRequests) {
            PlayerMenuDialog(onDismissRequest={ showAccessRequests=false },properties=DialogProperties(usePlatformDefaultWidth=false)) {
                Column(Modifier.width(650.dp).background(Panel,RoundedCornerShape(20.dp)).padding(24.dp)) {
                    AccessRequests(state)
                    if(state.accessRequests.isEmpty()) Text(tr("No hay solicitudes pendientes","No pending requests"),color=Muted)
                    FocusButton(tr("Cerrar","Close")) { showAccessRequests=false }
                }
            }
        }
        if(firstFrame && ((controlsVisible && !tvPlayerRP298) || state.partyPlaybackNotice!=null) && !mini && state.watchParty!=null && playerMenu==null && !showPartyActions && !showEpisodes) {
            PartyMembersOverlay(state,Modifier.align(Alignment.TopCenter).padding(top=if(mobilePlayer) 56.dp else 20.dp),playing=player.playWhenReady) {openPlayerParty()}
        }
        if(controlsVisible && state.accessRequests.isNotEmpty() && !showEpisodes && !showPartyActions) {
            Box(Modifier.align(Alignment.CenterEnd).padding(26.dp)) {
                FocusButton("${state.accessRequests.size} ${tr("solicitudes · Sala","requests · Party")}") { showAccessRequests=true }
            }
        }
        if(!momentNotice && !showMomentComposer && pauseSynopsis && !pauseInfoDismissed && !showEpisodes && !showPartyActions && playerMenu == null && !quickReactions && state.sourceSelection == null && !ended) {
            if(mobilePlayer) MobilePauseRP279(request.item.title,if(request.item.type=="series") listOf(MobilePlayerFormatRP279.code(request),episodeInfo?.title.orEmpty()).filter {it.isNotBlank()}.joinToString(" · ") else "",
                episodeInfo?.overview?.takeIf { it.isNotBlank() } ?: request.item.overview,
                com.miflix.native2.player.PlaybackClockRP63.format(clockNow)+if(request.live) " · "+tr("En vivo","Live") else if(durationMs<=0) "" else " · "+tr("Termina ","Ends ")+com.miflix.native2.player.PlaybackClockRP63.format(clockNow+((durationMs-positionMs).coerceAtLeast(0)/speed.coerceAtLeast(0.1f)).toLong()))
        }
        if(!request.live && !postNoticeDismissedRP151 && postSceneRP151!=null && positionMs<postSceneRP151.startMs && (positionMs>=durationMs-300_000L || segments.outro?.let {positionMs>=it.startMs}==true) && !mini && playerMenu==null && !showPartyActions && !showEpisodes) {
            Row(Modifier.align(Alignment.TopEnd).padding(start=24.dp,end=if(mobilePlayer) 14.dp else 24.dp,top=if(mobilePlayer) 60.dp else if(controlsVisible) 88.dp else 24.dp,bottom=24.dp).background(if(mobilePlayer) Color(0xF2161619) else Color(0xf0191725),RoundedCornerShape(18.dp)).padding(14.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
                Column {Text(tr("No te vayas todavía","Stay for one more scene"),color=Color.White,fontSize=18.sp);Text(tr("Hay una escena después de los créditos","There is a post-credits scene"),color=Accent,fontSize=13.sp)}
                FocusButton(tr("Entendido","Got it")) {postNoticeDismissedRP151=true}
            }
        }
        if(skipSegmentsVisibleRP257) {
            val intro = introSegmentRP257
            val credits = creditsSegmentRP257
            if(intro != null || credits != null) Box(Modifier.align(Alignment.BottomEnd).padding(end=if(mobilePlayer) 16.dp else 30.dp,bottom=if(mobilePlayer && !controlsVisible) 28.dp else if(tvPlayerRP298 && controlsVisible) 152.dp else if(tvPlayerRP298) 48.dp else 100.dp)) {
                if(intro != null && !introDismissed) SkipIntroDialog(com.miflix.native2.data.SkipFillPolicyRP191.fraction(positionMs,intro.startMs,intro.endMs),{ introDismissed=true;player.seekTo(intro.endMs) }) { introDismissed=true }
                else if(credits != null) SegmentSkipButtonRP191(if(postSceneRP151!=null && positionMs<postSceneRP151.startMs) tr("Ir a escena poscréditos","Go to post-credits scene") else tr("Saltar créditos","Skip Credits"),com.miflix.native2.data.SkipFillPolicyRP191.fraction(positionMs,credits.startMs,credits.endMs.coerceAtMost(durationMs)),
                    modifier=if(tvCreditsNextRP257) Modifier.focusRequester(creditsFocusRP257).onFocusChanged { creditsFocusedRP257=it.isFocused } else Modifier) {
                    val skipTo = credits.endMs.coerceAtMost(durationMs)
                    val post = postSceneRP151?.startMs?.takeIf { it > positionMs }
                    if (post != null) {
                        player.seekTo(post)
                    } else if (!request.live && request.item.type == "series" && state.playerRequest?.playbackId == request.playbackId) {
                        if (!skippingCredits) {
                            skippingCredits = true
                            state.launch {
                                try {
                                    val queued = queueNext
                                    val next = if (queued == null && !randomMode) upcoming ?: state.nextEpisode(request) else null
                                    if (state.playerRequest?.playbackId != request.playbackId) return@launch
                                    if (queued != null || randomMode || next != null) {
                                        val wasCanceled = cancelAutoplay
                                        cancelAutoplay = true
                                        try {
                                            if (queued != null) state.playQueued(request, queued)
                                            else if (randomMode) state.playRandomEpisode(request.item)
                                            else if (next != null) state.playNext(request, next)
                                        } finally {
                                            if (state.playerRequest?.playbackId == request.playbackId && state.playbackLoading == null)
                                                cancelAutoplay = wasCanceled
                                        }
                                    } else player.seekTo(skipTo)
                                } finally { skippingCredits = false }
                            }
                        }
                    } else player.seekTo(skipTo)
                }
            }
        }
        if(showNextEpisodePreview) {
            NextEpisodePreviewRP167(upcoming!!,request.item.backdrop ?: request.item.poster,com.miflix.native2.data.NextPreviewPolicyRP167.secondsRemaining(positionMs,durationMs),state.autoplayNext,
                modifier=Modifier.align(Alignment.BottomEnd).padding(start=if(LocalMobileBrunioRP133.current) 12.dp else 30.dp,end=if(LocalMobileBrunioRP133.current) 12.dp else 30.dp,bottom=if(controlsVisible) 150.dp else 36.dp),
                play={cancelAutoplay=true;previewDismissedRP167=true;state.launch {state.socialAction {state.playNext(request,upcoming!!)}}},
                episodes={episodesResumeAfterClose=player.isPlaying;player.pause();showEpisodes=true},dismiss={previewDismissedRP167=true},
                onFocusChanged={nextEpisodePreviewFocused=it})
        }
        if(!state.easyModeRP79 && rateAtEnd) {val rated={ rateAtEnd=false; state.launch { recommendations=state.recommendationsFor(request.item) };Unit };if(mobilePlayer) MobileRatingRP164(state,request.item,rated) else RatingDialog(state,request.item,rated)}
        if(mobilePlayer && state.easyModeRP79 && ended && state.playbackLoading==null) MobilePlayerAskRP279(tr("Terminaste este episodio","Episode finished").takeIf {request.item.type=="series"} ?: tr("Terminó la reproducción","Playback ended"),
            upcoming?.let {"${tr("Siguiente","Next")}: ${it.displayEpisode}. ${it.title}"} ?: if(nextEpisodeLoadingRP89) tr("Buscando el siguiente episodio…","Finding the next episode…") else "",{cancelAutoplay=true;onClose()}) {
            upcoming?.let {next->MobilePillRP274(tr("Siguiente episodio","Next episode")+if(state.autoplayNext && !cancelAutoplay) " · ${countdown}s" else "",Modifier.fillMaxWidth(),"play") {
                cancelAutoplay=true;state.launch {state.socialAction {state.playNext(request,next)}}
            }}
            if(nextEpisodeErrorRP89) MobilePillRP274(tr("Reintentar siguiente episodio","Retry next episode"),Modifier.fillMaxWidth(),"refresh") {
                if(!nextEpisodeLoadingRP89) state.launch {
                    nextEpisodeLoadingRP89=true
                    try {upcoming=state.nextEpisode(request);nextEpisodeErrorRP89=false} catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {nextEpisodeErrorRP89=true} finally {nextEpisodeLoadingRP89=false}
                }
            }
            MobilePillRP274(tr("Volver","Back"),Modifier.fillMaxWidth(),"back",primary=false) {cancelAutoplay=true;onClose()}
        } else if(state.easyModeRP79 && ended && state.playbackLoading==null) PlayerMenuDialog(onDismissRequest={cancelAutoplay=true;onClose()}) {
            val endFocusRP89=remember {FocusRequester()}
            LaunchedEffect(upcoming,nextEpisodeLoadingRP89,nextEpisodeErrorRP89) {withFrameNanos {};runCatching {endFocusRP89.requestFocus()}}
            Column(Modifier.width(580.dp).background(tvSurfaceRP287(Color(0xFA101010)),RoundedCornerShape(24.dp)).padding(30.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                Text(tr("Terminaste este episodio","Episode finished").takeIf {request.item.type=="series"} ?: tr("Terminó la reproducción","Playback ended"),color=Color.White,fontSize=30.sp,fontWeight=tvHeadRP287)
                upcoming?.let {next ->
                    Text("${tr("Siguiente","Next")}: S${next.displaySeason} · E${next.displayEpisode}",color=Muted,fontSize=22.sp,fontWeight=tvHeadRP287)
                    FocusButton(tr("Siguiente episodio","Next episode")+if(state.autoplayNext && !cancelAutoplay) " · ${countdown}s" else "",
                        modifier=Modifier.fillMaxWidth().heightIn(min=64.dp).focusRequester(endFocusRP89),primary=true) {
                        cancelAutoplay=true;state.launch {state.socialAction {state.playNext(request,next)}}
                    }
                }
                if(nextEpisodeLoadingRP89) Text(tr("Buscando el siguiente episodio…","Finding the next episode…"),color=Muted,fontSize=20.sp,fontWeight=tvHeadRP287)
                if(nextEpisodeErrorRP89) FocusButton(if(com.miflix.native2.data.LiteEdition.enabled) "Siguiente episodio" else tr("Reintentar siguiente episodio","Retry next episode"),modifier=Modifier.fillMaxWidth().focusRequester(endFocusRP89)) {
                    if(!nextEpisodeLoadingRP89) state.launch {
                        nextEpisodeLoadingRP89=true
                        try {upcoming=state.nextEpisode(request);nextEpisodeErrorRP89=false} catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {nextEpisodeErrorRP89=true} finally {nextEpisodeLoadingRP89=false}
                    }
                }
                FocusButton(tr("Volver","Back"),modifier=Modifier.fillMaxWidth().then(if(upcoming==null && !nextEpisodeErrorRP89) Modifier.focusRequester(endFocusRP89) else Modifier)) {cancelAutoplay=true;onClose()}
            }
        }
        if(!state.easyModeRP79 && request.momentEndMs<=0 && ended && state.playbackLoading==null && state.partyRole != PartyRole.GUEST && !rateAtEnd && !showQueue && !showPartyActions) {
            if(mobilePlayer) {
                val queued=queueNext;val following=upcoming
                val count=if(!cancelAutoplay && (queued!=null || state.autoplayNext)) " · ${countdown}s" else ""
                val hidden=following!=null && state.hideEpisodeSpoilersRP20(request.item,following)
                val card=if(queued!=null) MobileEndNextRP279(tr("Siguiente en tu cola","Next in your queue"),queued.title+if(queued.season>0) " · "+tr("T","S")+"${queued.season} E${queued.episode}" else "",queueSynopsis,null)
                    else if(randomMode) MobileEndNextRP279(tr("Siguiente episodio aleatorio","Next random episode"),request.item.title,"",request.item.backdrop)
                    else following?.let {next->MobileEndNextRP279(tr("Siguiente episodio","Next episode")+" · "+tr("T","S")+"${next.displaySeason} E${next.displayEpisode}",if(hidden) tr("No visto","Not watched") else next.title,
                        if(hidden) tr("Sinopsis oculta para evitar spoilers","Synopsis hidden to avoid spoilers") else next.overview,(if(hidden) null else next.still) ?: request.item.backdrop)}
                val start:Pair<String,()->Unit>?=if(queued!=null) (tr("Reproducir cola","Play queue")+count) to { cancelAutoplay=true;state.launch { state.socialAction { state.playQueued(request,queued) } } }
                    else if(randomMode) (tr("Reproducir aleatorio","Play random")+count) to { cancelAutoplay=true;state.launch { state.playRandomEpisode(request.item) } }
                    else following?.let {next->(tr("Reproducir","Play")+count) to { cancelAutoplay=true; state.launch { state.playNext(request,next) } }}
                val others=buildList<Pair<String,()->Unit>> {
                    if(count.isNotBlank() && start!=null) add(tr("Cancelar cuenta","Cancel countdown") to { cancelAutoplay=true })
                    if(queued!=null) add(tr("Editar cola","Edit queue") to { cancelAutoplay=true;showQueue=true })
                    else if(randomMode) add(tr("Detener aleatorio","Stop shuffle") to { cancelAutoplay=true;state.stopRandomEpisodes() })
                }
                MobileEndRP279(request.item,card,start,others,recommendations,{item->cancelAutoplay=true; state.launch { state.open(item) }},{ cancelAutoplay=true; rateAtEnd=true },{ cancelAutoplay=true; onClose() }) { cancelAutoplay=true; onClose() }
            } else PlayerMenuDialog(onDismissRequest={ cancelAutoplay=true; onClose() },properties=DialogProperties(usePlatformDefaultWidth=false)) {
                Column(Modifier.width(850.dp).heightIn(max=600.dp).verticalScroll(rememberScrollState()).background(tvSurfaceRP287(Color(0xF00B0B0B)),RoundedCornerShape(20.dp)).padding(25.dp)) {
                    Text("${tr("Terminaste","You finished")} ${request.item.title}",color=Color.White,fontSize=26.sp,fontWeight=tvHeadRP287, lineHeight=31.sp)
                    queueNext?.let { entry ->
                        Text(tr("Siguiente en tu cola","Next in your queue")+": "+entry.title+if(entry.season>0) " · S${entry.season} E${entry.episode}" else "",color=Color.White,fontSize=20.sp,fontWeight=tvHeadRP287)
                        Text(queueSynopsis,color=Color.White,fontSize=15.sp,lineHeight=20.sp,maxLines=4)
                        FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            FocusButton(if(!cancelAutoplay) "${tr("Reproducir cola","Play queue")} · ${countdown}s" else tr("Reproducir cola","Play queue")) { cancelAutoplay=true;state.launch { state.socialAction { state.playQueued(request,entry) } } }
                            FocusButton(tr("Cancelar","Cancel")) { cancelAutoplay=true }
                            FocusButton(tr("Editar cola","Edit queue")) { cancelAutoplay=true;showQueue=true }
                        }
                    }
                    if(queueNext==null && randomMode) {
                        Text(tr("Siguiente episodio aleatorio","Next random episode"),color=Muted,fontSize=20.sp,fontWeight=tvHeadRP287)
                        FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            FocusButton(tr("Reproducir aleatorio","Play random")+if(!cancelAutoplay && state.autoplayNext) " · ${countdown}s" else "") {cancelAutoplay=true;state.launch {state.playRandomEpisode(request.item)}}
                            FocusButton(tr("Detener aleatorio","Stop shuffle")) {cancelAutoplay=true;state.stopRandomEpisodes()}
                        }
                    }
                    if(queueNext==null && !randomMode) upcoming?.let { next ->
                        val nextFocus=remember { FocusRequester() }
                        if(!mobilePlayer) LaunchedEffect(next.season,next.episode) {
                            repeat(4) {
                                withFrameNanos { }
                                if(nextFocus.requestFocus()) return@LaunchedEffect
                            }
                        }
                        val hidden=state.hideEpisodeSpoilersRP20(request.item,next)
                        Text("${tr("Siguiente","Next")}: S${next.displaySeason} E${next.displayEpisode} · ${if(hidden) tr("No visto","Not watched") else next.title}",color=Muted)
                        Text(if(hidden) tr("Sinopsis oculta para evitar spoilers","Synopsis hidden to avoid spoilers") else next.overview,color=Color.White,fontSize=15.sp,lineHeight=20.sp,maxLines=4)
                        FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            FocusButton(if(state.autoplayNext && !cancelAutoplay) "${tr("Siguiente episodio","Next episode")} · ${countdown}s" else tr("Siguiente episodio","Next episode"),modifier=Modifier.focusRequester(nextFocus),primary=true) { cancelAutoplay=true; state.launch { state.playNext(request,next) } }
                            FocusButton(tr("Cancelar reproducción automática","Cancel autoplay")) { cancelAutoplay=true }
                        }
                    }
                    Text(tr("También te puede gustar","You may also like"),color=Color.White,fontSize=22.sp,fontWeight=tvHeadRP287, lineHeight=26.sp)
                    LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp),modifier=Modifier.height(280.dp)) {
                        items(recommendations,key={it.cloudId}) { item ->
                            MediaCard(item,compact=true,showCaption=true,allowContextMenu=false) { cancelAutoplay=true; state.launch { state.open(item) } }
                        }
                    }
                    FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        FocusButton(tr("★ Puntuar","★ Rate")) { cancelAutoplay=true; rateAtEnd=true }
                        FocusButton(tr("Volver a detalles","Back to details")) { cancelAutoplay=true; onClose() }
                    }
                }
            }
        }
        if(!state.easyModeRP79 && state.watchParty==null) LocalPlayerToolsRC100(state,request,player,
            visible=!tvPlayerRP298 && !mini && controlsVisible && playerMenu==null && !showEpisodes && !showQueue && !showPartyActions && playbackError==null && !ended,openedRP298=localToolsRP298,
            onPause={cancelAutoplay=true;userPlayback(false)})
        if(playerMenu=="party-chat") PlayerPartyChatDialog(state) { playerMenu=null;controlInteraction++ }
        if(playerMenu=="party-reactions") PartyActionsDialog(state) { playerMenu=null;controlInteraction++ }
        if(quickReactions && state.watchParty!=null && !mini) QuickReactionBar(
            onSend={ emoji -> state.launch { state.socialAction { state.sendPartyEvent("emoji",emoji) } } },
            onClose={ quickReactions=false;controlsVisible=true;controlInteraction++ }
        )
        LaunchedEffect(state.watchParty?.roomCode,mini) { if(state.watchParty==null || mini) quickReactions=false }

        if (showPartyActions) PlayerSocialDialog(state,onRestore=if(tvPartyRoom==null) null else ({
            showPartyActions=false
            if(state.playerRequest?.playbackId==request.playbackId && state.watchParty?.roomCode==tvPartyRoom) {
                applyingRemote=true
                try {
                    partyFrames.discontinuity(android.os.SystemClock.elapsedRealtime())
                    player.restorePartyPictureRP266 {surfaceGeneration++}
                } finally {applyingRemote=false}
            }
        }),onCreate={ createPlayerParty() },onRefreshRequests={
            state.launch { state.socialAction { state.refreshPartyRequests() };showPartyActions=false;showAccessRequests=true }
        },onSwitchCurrent={
            state.launch { state.socialAction { state.hostPartyUpdate(request,player.currentPosition,player.playWhenReady) } }
        },onWatchParty={
            state.launch { state.socialAction {
                val remote=state.refreshParty()
                if(remote!=null) {
                    state.unparkPlayback(request)
                    state.partyFollowHost=true
                    if(remote.cloudId==request.item.cloudId && remote.season==request.season && remote.episode==request.episode) {
                        applyingRemote=true
                        if(!request.live && player.isCurrentMediaItemSeekable) player.seekTo(remote.positionMs)
                        player.playWhenReady=remote.playing;applyingRemote=false
                    } else state.switchToPartyState(remote)
                    showPartyActions=false
                }
            } }
        }) { showPartyActions=false }
        if(showQueue) QueueDialog(state) { showQueue=false }
        if (state.watchParty != null && state.floatingEvents.isNotEmpty()) {
            Column(Modifier.align(Alignment.CenterEnd).padding(30.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                state.floatingEvents.toList().forEach { event ->
                    val name=state.partyMembers.firstOrNull { it.id==event.userId }?.nickname ?: tr("Invitado","Guest")
                    Text("@$name  ${event.body}",color=Color.White,maxLines=3,fontSize=if(event.kind=="emoji") 30.sp else 18.sp,
                        modifier=Modifier.widthIn(max=450.dp).background(Color(0xCC181818),RoundedCornerShape(16.dp)).padding(16.dp))
                }
            }
        }
        if (showEpisodes) {
            EpisodePickerOverlay(state, request) {
                showEpisodes = false
                controlsVisible=true; controlInteraction++
                if(episodesResumeAfterClose) player.play()
            }
        }


        } // full-size controls
        if(statsOpenRP95 && statsAllowedRP95 && !mini && !state.easyModeRP79) {
            Box(if(mobilePortraitRP133) Modifier.fillMaxWidth().height(mobileVideoHeightRP133).align(Alignment.TopCenter) else Modifier.fillMaxHeight().fillMaxWidth(.64f).align(Alignment.CenterStart)) {
                FocusButton(tr("Estadísticas · ×","Stats · ×"),modifier=Modifier.align(Alignment.BottomEnd).padding(20.dp).focusRequester(statsVideoFocusRP95)) {closeStatsRP95()}
            }
            if(f1MobileRP133) F1StatsPanelRP131(state,f1RepoMobileRP133,false,{closeStatsRP95()},statsVideoFocusRP95,
                if(mobilePortraitRP133) Modifier.fillMaxSize().padding(top=mobileVideoHeightRP133) else Modifier.align(Alignment.CenterEnd).fillMaxWidth(.36f))
            else SportsStatsPanelRP95(state,request.item.title,statsRepoRP95,statsGameRP95,
                select={statsGameRP95=it},onClose={closeStatsRP95()},videoFocus=statsVideoFocusRP95,
                modifier=if(mobilePortraitRP133) Modifier.fillMaxSize().padding(top=mobileVideoHeightRP133) else Modifier.align(Alignment.CenterEnd).fillMaxWidth(.36f))
        }
        if(!mini && exitArmedAt!=0L) Text(tr("Presiona dos veces para salir","Double tap to exit"),color=Color.White,fontSize=18.sp,
            modifier=Modifier.align(Alignment.TopCenter).padding(top=32.dp).background(tvSurfaceRP287(Color(0xE6222222)),RoundedCornerShape(16.dp)).padding(horizontal=24.dp,vertical=14.dp))
    }
}

@Composable
private fun EpisodePickerOverlay(state: AppState, request: PlayerRequest, onClose: () -> Unit) {
    if(LocalMobileBrunioRP133.current) {MobileEpisodesRP133(state,request,onClose);return}
    val details = state.details
    var episodeActions by remember {mutableStateOf<EpisodeSummary?>(null)}
    val closeFocus=remember { FocusRequester() }
    val episodeFocus=remember { FocusRequester() }
    val listState=rememberLazyListState()
    val focusIndex=state.episodes.indexOfFirst { it.season==request.season && it.episode==request.episode }.coerceAtLeast(0)
    var entered by remember {mutableStateOf(false)}
    LaunchedEffect(state.currentSeason,state.episodes.map { it.season to it.episode }) {
        if(state.episodes.isNotEmpty()) {
            listState.scrollToItem(focusIndex)
            withFrameNanos { }
            if(!entered) {episodeFocus.requestFocus();entered=true}
        } else if(!entered) { withFrameNanos { }; closeFocus.requestFocus() }
    }
    PlayerMenuDialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)) {
    Box(Modifier.fillMaxSize().background(if(TvSkinRP287.on) Color.Black.copy(alpha=.35f) else Color(0xB8000000))) {
        Column(
            Modifier.align(Alignment.CenterEnd).fillMaxHeight().then(if(TvSkinRP287.on) Modifier.padding(14.dp).width(500.dp).tvPanelRP287().padding(20.dp) else Modifier.width(620.dp).background(Color(0xFF0B0B0B)).padding(26.dp))
        ) {
            FlowRow(horizontalArrangement=Arrangement.spacedBy(10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(tr("Episodios","Episodes"), color = Color.White, fontSize = 29.sp, lineHeight=35.sp, fontWeight = FontWeight.Black)
                if(state.partyRole!=PartyRole.GUEST) FocusButton(tr("🎲 Aleatorio","🎲 Random")) {onClose();state.launch {state.playRandomEpisode(request.item)}}
                FocusButton(tr("Cerrar","Close"),modifier=Modifier.focusRequester(closeFocus)) { onClose() }
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                SeasonSelector(state, details?.seasonCount ?: 0)
            }
            Spacer(Modifier.height(16.dp))
            LazyColumn(state=listState,modifier=Modifier.weight(1f),contentPadding = PaddingValues(bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.episodes, key = { "${it.season}:${it.episode}" }) { ep ->
                    val active = ep.season == request.season && ep.episode == request.episode
                    EpisodeListRow(ep, active, hidden=state.hideEpisodeSpoilersRP20(request.item,ep), modifier=if(state.episodes.indexOf(ep)==focusIndex) Modifier.focusRequester(episodeFocus) else Modifier, onLongClick = { episodeActions=ep }) {
                        onClose()
                        state.launch {runCatching {state.stopRandomEpisodes();state.playEpisode(ep)}.onFailure {state.error=it.message}}
                    }
                }
            }
        }
    }
    }
    episodeActions?.let {ep -> EpisodeActionsDialog(state,request.item,ep,beforePlayback=onClose) {episodeActions=null} }
}

@Composable
private fun EpisodeListRow(ep: EpisodeSummary, active: Boolean, hidden: Boolean, modifier: Modifier=Modifier, onLongClick: () -> Unit, onClick: () -> Unit) {
    if(TvSkinRP287.on) {TvEpisodeRowRP287(ep,hidden,modifier,playing=active,onHold=onLongClick,onClick=onClick);return}
    var focused by remember(ep.season, ep.episode) { mutableStateOf(false) }
    Row(
        modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused }.tvPlaybackClick(onClick, onLongClick).clickable(onClick = onClick)
            .background(GlassActionBrushRP108(focused,active), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        EpisodeArtwork(ep,hidden,Modifier.width(150.dp).height(84.dp).clip(RoundedCornerShape(8.dp)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("${if(ep.absoluteEpisodeRP102>0) "E${ep.absoluteEpisodeRP102}" else "S${ep.displaySeason} E${ep.displayEpisode}"} · ${if(hidden) tr("No visto","Not watched") else ep.title}", color = if (focused) Color.White else Color.White, fontSize = 14.sp, lineHeight=17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(if(hidden) tr("Sinopsis oculta para evitar spoilers","Synopsis hidden to avoid spoilers") else ep.overview, color = if (focused) Color.White.copy(alpha=.8f) else Muted, fontSize = 11.sp, lineHeight=13.sp, maxLines = 2)
        }
        if (active) Text(tr("ACTUAL","NOW"), color = if (focused) Color.White else Color.White, fontSize = 10.sp, lineHeight=12.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    if (value.isBlank()) return
    Row(Modifier.widthIn(max = 900.dp).fillMaxWidth().border(0.5.dp, Color(0x332F2F2F)).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color(0xFFCACACD), fontSize = 14.sp, lineHeight=17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(240.dp))
        Text(value, color = Color.White, fontSize = 15.sp, lineHeight=18.sp)
    }
}

@Composable
internal fun CastCard(person: CastMember, state: AppState,modifier: Modifier=Modifier) {
    var show by remember(person.id) { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    if(show) ActorCreditsDialog(person, state) { show=false }
    val click = { if(person.id>0) show=true }
    val interactions=remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val portraitShape=RoundedCornerShape(50)
    val tv=TvSkinRP287.on
    val portrait=if(tv) 76.dp else 106.dp
    Column(modifier.then(if(tv) Modifier.fillMaxWidth() else Modifier.width(138.dp))
        .onFocusChanged {focused=it.isFocused}
        .tvClick(click)
        .clickable(interactionSource=interactions,indication=null,onClick=click),
        horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.size(portrait).outlineRP286(tv && focused,38.dp).clip(portraitShape).background(Color(0xFF252525))
            .then(if(!tv && (focused || hovered)) Modifier.border(2.dp,Color.White,portraitShape) else Modifier),
            contentAlignment=Alignment.Center) {
            if (!person.profile.isNullOrBlank()) AsyncImage(person.profile, person.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Text(person.name.split(" ").take(2).mapNotNull { it.firstOrNull()?.toString() }.joinToString(""), color = Color(0xFFAAAAAF), fontSize = 22.sp, lineHeight=26.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Text(person.name, color = Color.White, fontSize = 13.sp, lineHeight=16.sp, maxLines = 1)
        if (person.character.isNotBlank()) Text(person.character, color = Muted, fontSize = 10.sp, lineHeight=12.sp, maxLines = 1)
    }
}

@Composable
private fun TrailerCard(trailer: TrailerSummary, onClick: () -> Unit) {
    var focused by remember(trailer.key) { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.012f else 1f, tween(80, easing = LinearOutSlowInEasing), label = "trailerScale")
    Column(Modifier.width(330.dp).graphicsLayer { scaleX = scale; scaleY = scale }.onFocusChanged { focused = it.isFocused }.tvClick(onClick).clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)).background(tvSurfaceRP287(Color(0xFF1A1A1A))).border(if (focused) 2.dp else 0.dp, Accent, RoundedCornerShape(12.dp))) {
            AsyncImage(trailer.thumbnail, trailer.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color(0x33000000)), contentAlignment = Alignment.Center) { Text("▶", color = Color.White, fontSize = 31.sp,fontWeight=tvHeadRP287, lineHeight=37.sp) }
        }
        Spacer(Modifier.height(7.dp))
        Text(trailer.name, color = Color.White, fontSize = 13.sp, lineHeight=16.sp, maxLines = 1)
    }
}

@Composable
internal fun EpisodeCard(ep: EpisodeSummary, hidden: Boolean, onLongClick: () -> Unit, watchedRP85:Boolean=false, largeRP85:Boolean=false, onClick: () -> Unit) {
    var focused by remember(ep.season,ep.episode) {mutableStateOf(false)}
    Box(Modifier.width(if(largeRP85) 368.dp else 328.dp).height(if(largeRP85) 265.dp else 225.dp),contentAlignment=Alignment.Center) {
        Box(Modifier.width(if(largeRP85) 356.dp else 316.dp).height(if(largeRP85) 253.dp else 213.dp).clip(RoundedCornerShape(14.dp))
            .background(tvSurfaceRP287(Color(0xFF1B1B1B))).border(if(focused) 2.dp else 0.dp,Color.White,RoundedCornerShape(14.dp))
            .onFocusChanged {focused=it.isFocused}.tvPlaybackClick(onClick,onLongClick).clickable(onClick=onClick)) {
            EpisodeArtwork(ep,hidden,Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x08000000),Color(0x55000000),Color(0xF5000000)))))
            if(watchedRP85) Text(tr("✓ Visto","✓ Watched"),color=Color.White,fontSize=if(largeRP85) 18.sp else 13.sp,
                modifier=Modifier.align(Alignment.TopEnd).padding(10.dp).background(Color(0xD9000000),RoundedCornerShape(20.dp)).padding(horizontal=12.dp,vertical=7.dp))
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                Text(if(ep.absoluteEpisodeRP102>0) "E${ep.absoluteEpisodeRP102}" else "S${ep.displaySeason} · E${ep.displayEpisode}",color=Color(0xFFE1E1E1),fontSize=11.sp)
                Text(if(hidden) tr("No visto","Not watched") else ep.title,color=Color.White,fontSize=if(largeRP85) 22.sp else 17.sp,lineHeight=if(largeRP85) 27.sp else 20.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(if(hidden) tr("Mantén pulsado para ver las opciones","Hold for episode options") else ep.overview.ifBlank {tr("Sin sinopsis disponible","Synopsis unavailable")},
                    color=Color(0xFFE7E7E7),fontSize=if(largeRP85) 16.sp else 12.sp,lineHeight=if(largeRP85) 21.sp else 16.sp,maxLines=3,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                    if(!hidden && ep.rating>0) Text("★ %.1f".format(ep.rating),color=Color(0xFFFFD16B),fontSize=11.sp)
                    if(ep.airDate.isNotBlank()) Text(ep.airDate,color=Color(0xFFD0D0D0),fontSize=10.sp)
                }
            }
        }
    }
}

private fun normalizeMediaLanguage(raw: String): String = when (raw.lowercase()) {
    "spa", "es-es", "spanish" -> "es"
    "eng", "en-us", "english" -> "en"
    "por", "pt-br", "pt-pt", "portuguese" -> "pt"
    "fre", "fra", "fr-fr", "french" -> "fr"
    else -> com.miflix.native2.data.StreamLanguagePriority.normalizeKoreanLanguage(raw)
}

private fun subtitleMime(url: String): String {
    val x = url.substringBefore('?').lowercase()
    return when {
        x.endsWith(".vtt") -> MimeTypes.TEXT_VTT
        else -> MimeTypes.APPLICATION_SUBRIP
    }
}

private fun formatPosition(ms: Long): String {
    val totalMinutes = (ms / 60_000L).coerceAtLeast(0)
    return if (totalMinutes >= 60) "${totalMinutes / 60}h ${totalMinutes % 60}m" else "${totalMinutes}m"
}

@Composable
fun SourcePickerOverlay(state: AppState, selection: SourceSelection) {
    var addonFilter by remember(selection.item.cloudId,selection.season,selection.episode) {mutableStateOf("")}
    val groups=com.miflix.native2.data.SourcePickerGroupingRP259.groups(state.orderedSourceAddonsRP2(),selection.streams).toMutableList()
    val nativeId = com.miflix.native2.data.TvSourceLookup.NATIVE
    if (nativeId in selection.providerReports && groups.none { it.id == nativeId }) {
        groups.add(com.miflix.native2.data.SourcePickerGroupingRP259.Group(nativeId, "BruniO + TorBox"))
    }
    if(state.nativePriorityRP295) groups.sortBy {it.id!=nativeId}
    val filteredStreams=com.miflix.native2.data.SourcePickerGroupingRP259.filtered(selection.streams,addonFilter)
    val pages=remember(selection.workGeneration,selection.workSequence) {mutableStateMapOf<String,Int>()}
    val sizes=state.sourcePageSizesRP12()
    val groupKey=com.miflix.native2.data.SourcePickerGroupingRP259::rowKey
    // Resolve display metadata independently, without blocking the initial list.
    LaunchedEffect(selection.workGeneration,selection.workSequence) {
        state.inspectAddonOrderRP2()
    }
    LaunchedEffect(groups) {if(addonFilter.isNotBlank() && groups.none {it.id==addonFilter}) addonFilter=""}
    val firstLink = remember(selection.workGeneration,selection.workSequence) { FocusRequester() }
    val activeRequest=state.playerRequest?.takeIf {it.item.cloudId==selection.item.cloudId &&
        it.season==selection.season && it.episode==selection.episode}
    val playingUrl=activeRequest?.stream?.let {it.sourceUrl.ifBlank {it.url}}
    val visibleStreams=com.miflix.native2.data.SourcePaginationRP12.visible(filteredStreams,sizes,pages,playingUrl,groupBy=groupKey)
    val nextLink=remember {FocusRequester()}
    var nextKey by remember {mutableStateOf<String?>(null)}
    val currentIndex=visibleStreams.indexOfFirst {it.sourceUrl.ifBlank {it.url}==playingUrl}
    val focusIndex=currentIndex.coerceAtLeast(0)
    val linkScroll=rememberLazyListState(initialFirstVisibleItemIndex=focusIndex)
    LaunchedEffect(nextKey,visibleStreams.size) {
        val target=nextKey ?: return@LaunchedEffect
        val index=visibleStreams.indexOfFirst {com.miflix.native2.data.SourcePaginationRP12.key(it)==target}
        if(index>=0) {linkScroll.scrollToItem(index);withFrameNanos {};runCatching {nextLink.requestFocus()};nextKey=null}
    }
    LaunchedEffect(selection.workSequence,visibleStreams.isNotEmpty()) {
        if(visibleStreams.isNotEmpty()) {
            linkScroll.scrollToItem(focusIndex)
            withFrameNanos { }
            runCatching {firstLink.requestFocus()}
        }
    }
    LaunchedEffect(addonFilter) {linkScroll.scrollToItem(focusIndex)}
    PlayerMenuDialog(
        forceSide = true,
        onDismissRequest = state::closeSourcePicker,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)
    ) {
        Box(Modifier.fillMaxSize().background(Color.Transparent).padding(20.dp)) {
            Column {
                Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Text("${tr("Enlaces de reproducción","Playback links")} · ${visibleStreams.size} / ${filteredStreams.size}", color = Color.White, fontSize = 24.sp, lineHeight=29.sp,
                        fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    FocusButton(tr("Actualizar enlaces","Refresh links")) { state.launch { state.refreshPlaybackLinks(selection) } }
                    Spacer(Modifier.width(12.dp))
                    FocusButton(tr("Cerrar","Close")) { state.closeSourcePicker() }
                    }
                }
                Text(tr("Enlaces guardados hasta 3 horas. Usa Actualizar enlaces si alguno dejó de funcionar.",
                    "Links cached for up to 3 hours. Refresh links if one stops working."),color=Muted,fontSize=14.sp)
                if(state.partyRole==PartyRole.GUEST && state.watchParty?.sourceName?.isNotBlank()==true) {
                    Text(tr("Fuente del anfitrión: ","Host source: ")+state.watchParty?.sourceName.orEmpty(),color=Accent,fontSize=14.sp)
                    if(state.watchParty?.shareStream==true) FocusButton(tr("Usar fuente de la sala","Use party source")) {state.launch {state.socialAction {state.usePartySource()}}}
                }
                if(state.partyRole==PartyRole.GUEST) Text(tr("Este enlace se cambia solo para ti · sigues sincronizado con el anfitrión","This link changes only for you · You stay synced with the host"),color=Muted)
                LazyRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(vertical=10.dp)) {
                    item {FocusButton(tr("Todos","All"),primary=addonFilter.isBlank()) {addonFilter=""}}
                    items(groups,key={it.id}) {group ->FocusButton(com.miflix.native2.data.sourceLabelRP298(group.label),primary=addonFilter==group.id) {addonFilter=group.id}}
                }
                val status = sourceProviderStatus(selection, addonFilter, groups, visibleStreams.size)
                if (status.isNotBlank()) Text(noticeRP264(status), color=Muted, fontSize=14.sp, lineHeight=18.sp,
                    maxLines=3, overflow=TextOverflow.Ellipsis)
                if(nativeHiddenByLanguageRP297(selection)) FocusButton(tr("Mostrar todos los idiomas","Show all languages")) {
                    state.launch { state.showAllNativeLanguagesRP297(selection) }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(Modifier.weight(1f),state=linkScroll,verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 30.dp)) {
                    items(visibleStreams.size,key={index -> com.miflix.native2.data.SourcePaginationRP12.key(visibleStreams[index])}) { index ->
                        val stream=visibleStreams[index]
                        Column {
                        if(state.partyRole==PartyRole.GUEST && com.miflix.native2.data.PartySourcePolicy.key(stream)==state.watchParty?.sourceKey) Text(tr("FUENTE DE LA SALA","PARTY SOURCE"),color=Accent,fontSize=12.sp)
                        SourceLinkCard(stream,Modifier.fillMaxWidth().then(
                            if(com.miflix.native2.data.SourcePaginationRP12.key(stream)==nextKey) Modifier.focusRequester(nextLink)
                            else if(index==focusIndex) Modifier.focusRequester(firstLink) else Modifier),playing=index==currentIndex) {
                            state.launch { state.playSelectedSource(selection,stream) }
                        }
                        }
                    }
                    if(visibleStreams.size<filteredStreams.size) item(key="load-more-sources") {
                        FocusButton(tr("Cargar más enlaces","Load more links"),modifier=Modifier.fillMaxWidth()) {
                            val before=visibleStreams.map {com.miflix.native2.data.SourcePaginationRP12.key(it)}.toSet()
                            filteredStreams.map(groupKey).distinct().forEach {name ->
                                pages[name]=(pages[name] ?: 1)+1
                            }
                            nextKey=com.miflix.native2.data.SourcePaginationRP12.visible(filteredStreams,sizes,pages,playingUrl,groupBy=groupKey)
                                .firstOrNull {com.miflix.native2.data.SourcePaginationRP12.key(it) !in before}
                                ?.let {com.miflix.native2.data.SourcePaginationRP12.key(it)}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceLinkCard(stream: com.miflix.native2.model.StreamChoice,modifier: Modifier,playing: Boolean=false,onClick: () -> Unit) {
    var focused by remember(stream) {mutableStateOf(false)}
    var rawDetails by remember(stream) {mutableStateOf(false)}
    val info=remember(stream) {com.miflix.native2.data.StreamPresentation.parse(stream.addonName,stream.name,stream.title,stream.filename,stream.videoSize)}
    val ink=Color.White
    if(rawDetails) PlayerMenuDialog(fullScreen=true,onDismissRequest={rawDetails=false},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        val first=remember {FocusRequester()}
        LaunchedEffect(Unit) {withFrameNanos {};runCatching {first.requestFocus()} }
        Column(Modifier.consumeOpeningPress().fillMaxSize().background(Brush.horizontalGradient(listOf(Color(0x90000000),Color(0x40000000),Color.Transparent))).padding(40.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)) {
                Text(com.miflix.native2.data.sourceLabelRP298(info.heading),color=Color.White,fontSize=26.sp,fontWeight=tvHeadRP287,modifier=Modifier.weight(1f))
                FocusButton(tr("Cerrar","Close"),modifier=Modifier.focusRequester(first)) {rawDetails=false}
            }
            Text(listOf(stream.title,stream.filename).filter {it.isNotBlank()}.distinct().joinToString("\n\n"),color=Color.White,fontSize=17.sp,lineHeight=24.sp,modifier=Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).contentFocusBorder().focusable().padding(6.dp))
        }
    }

    Column(modifier.onFocusChanged {focused=it.isFocused}.tvPlaybackClick(onClick,{rawDetails=true}).clickable(onClick=onClick)
        .background(GlassActionBrushRP108(focused,playing),RoundedCornerShape(18.dp))
        .border(if(focused || playing) 2.dp else 1.dp,if(focused || playing) TvInkRP287 else PanelBorder,RoundedCornerShape(18.dp)).padding(20.dp),
        verticalArrangement=Arrangement.spacedBy(8.dp)) {
        if(playing) Text("▶ "+tr("REPRODUCIENDO","NOW PLAYING"),color=Accent,fontSize=11.sp,fontWeight=FontWeight.Bold)
        Text(com.miflix.native2.data.sourceLabelRP298(info.heading),color=ink,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Bold,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        if(info.technologies.isNotEmpty()) FlowRow(horizontalArrangement=Arrangement.spacedBy(6.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            info.technologies.forEach {TechnologyBadge(it,ink)}
        }
        val specs=listOf(info.video,info.audio).filter {it.isNotBlank()}.joinToString("  |  ")
        if(specs.isNotBlank()) Text(specs,color=Color(0xFFE0DDE6),fontSize=13.sp,lineHeight=18.sp,maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        val languages=stream.audioLanguages.map {it.uppercase(java.util.Locale.US)}.distinct().take(5).joinToString(" / ")
        val source=listOf(info.source,languages).filter {it.isNotBlank()}.joinToString(" · ")
        if(source.isNotBlank()) Text(source,color=Muted,fontSize=12.sp,lineHeight=17.sp,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        if(info.size.isNotBlank()) Text("${tr("Peso","Size")}  ${info.size}",color=ink,fontSize=11.sp,lineHeight=15.sp,fontWeight=FontWeight.Bold,
            modifier=Modifier.background(Color(0x80000000),RoundedCornerShape(4.dp)).padding(horizontal=7.dp,vertical=3.dp))
        if(specs.isBlank() && info.technologies.isEmpty() && source.isBlank()) {
            val fallback=stream.title.lineSequence().firstOrNull {it.isNotBlank() && !it.equals(stream.name,true) && it!=stream.filename}.orEmpty()
            if(fallback.isNotBlank()) Text(fallback,color=Muted,fontSize=12.sp,maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
internal fun SeasonSelector(state: AppState, count: Int,modifier:Modifier=Modifier) {
    val rail=rememberLazyListState(initialFirstVisibleItemIndex=(state.currentSeason-1).coerceAtLeast(0))
    val scope=rememberCoroutineScope()
    var pending by remember {mutableStateOf<kotlinx.coroutines.Job?>(null)}
    var menuSeason by remember {mutableStateOf<Int?>(null)}
    var marking by remember {mutableStateOf(false)}
    val menuFocus=remember {FocusRequester()}
    val menuPosition=remember {object: androidx.compose.ui.window.PopupPositionProvider {
        override fun calculatePosition(anchorBounds: androidx.compose.ui.unit.IntRect,windowSize: androidx.compose.ui.unit.IntSize,
            layoutDirection: androidx.compose.ui.unit.LayoutDirection,popupContentSize: androidx.compose.ui.unit.IntSize): androidx.compose.ui.unit.IntOffset {
            val x=anchorBounds.left.coerceIn(8,(windowSize.width-popupContentSize.width-8).coerceAtLeast(8))
            val below=anchorBounds.bottom+8
            val y=if(below+popupContentSize.height<=windowSize.height-8) below else (anchorBounds.top-popupContentSize.height-8).coerceAtLeast(8)
            return androidx.compose.ui.unit.IntOffset(x,y)
        }
    }}
    DisposableEffect(Unit) {onDispose {pending?.cancel()} }
    val tv=TvSkinRP287.on
    val openSeason=remember {FocusRequester()}
    // Entering the row always lands on the open season, so moving past it never changes the list.
    LazyRow(modifier.widthIn(max=680.dp).then(if(tv) Modifier.focusProperties {onEnter={if(requestedFocusDirection in setOf(FocusDirection.Up,FocusDirection.Down)) runCatching {openSeason.requestFocus()}}} else Modifier).smoothHorizontalDpad(),state=rail,horizontalArrangement=Arrangement.spacedBy(if(tv) 2.dp else 10.dp),contentPadding=PaddingValues(4.dp)) {
        items((1..count).toList(),key={it}) { season ->
            val anchor=remember {FocusRequester()}
            Box {
                BruniODetailAction(if(state.selected?.let {it.type=="series" && com.miflix.native2.data.AbsoluteEpisodeRP102.enabled(it.id)}==true) tr("Serie completa","Complete series") else "${tr("Temporada","Season")} $season",if(tv) "" else if(state.currentSeason==season) "check" else "list",selected=tv && state.currentSeason==season,
                    modifier=Modifier.focusRequester(anchor).then(if(tv && state.currentSeason==season) Modifier.focusRequester(openSeason) else Modifier),
                    onHold={pending?.cancel();menuSeason=season},
                    onFocus={ focused ->
                        if(focused && menuSeason==null) {pending?.cancel();pending=scope.launch {delay(240);if(state.currentSeason!=season) state.loadSeason(season)}}
                        else pending?.cancel()
                    }) {pending?.cancel();state.launch {state.loadSeason(season)} }
                if(menuSeason==season) {
                    fun closeMenu() {menuSeason=null;scope.launch {withFrameNanos { };runCatching {anchor.requestFocus()}}}
                    androidx.compose.ui.window.Popup(
                        popupPositionProvider=menuPosition,
                        onDismissRequest={closeMenu()},
                        properties=androidx.compose.ui.window.PopupProperties(focusable=true)
                    ) {
                        LaunchedEffect(season) {withFrameNanos { };runCatching {menuFocus.requestFocus()}}
                        Column(Modifier.consumeOpeningPress().width(270.dp).then(if(tv) Modifier.tvPanelRP287(20.dp) else Modifier.background(Panel,RoundedCornerShape(18.dp)).border(1.dp,PanelBorder,RoundedCornerShape(18.dp))).padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                            Text("${tr("Temporada","Season")} $season",color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold)
                            Text(tr("Solo episodios estrenados","Released episodes only"),color=Muted,fontSize=12.sp)
                            FocusButton(if(marking) tr("Guardando…","Saving…") else tr("Marcar como visto","Mark as watched"),modifier=Modifier.fillMaxWidth().focusRequester(menuFocus)) {
                                val item=if(state.screen==Screen.PLAYER) state.playerRequest?.item else state.selected
                                if(!marking && item!=null) {
                                    marking=true
                                    state.launch {try {state.socialAction {state.markSeasonWatched(item,season)}} finally {marking=false;if(menuSeason==season) closeMenu()}}
                                }
                            }
                            FocusButton(tr("Cerrar","Close"),modifier=Modifier.fillMaxWidth()) {closeMenu()}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActorCreditsDialog(person: CastMember, state: AppState, close: () -> Unit) {
    var credits by remember(person.id,person.creditRole,state.interfaceLanguage,state.kidsMode) { mutableStateOf<List<MediaSummary>?>(null) }
    var failure by remember(person.id,person.creditRole,state.interfaceLanguage,state.kidsMode) { mutableStateOf<String?>(null) }
    LaunchedEffect(person.id,person.creditRole,state.interfaceLanguage,state.kidsMode) {
        try {
            val loaded=state.tmdb.personCreditsRP141(person.id,person.creditRole)
            credits=if(state.kidsMode) state.tmdb.kidsFilter(loaded.take(40)) else loaded
        }
        catch(e: kotlinx.coroutines.CancellationException) { throw e }
        catch(e: Exception) { failure=e.message ?: tr("Error al cargar", "Unable to load") }
    }
    Dialog(onDismissRequest=close, properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Column(Modifier.width(850.dp).heightIn(max=580.dp).background(Panel,RoundedCornerShape(20.dp)).padding(24.dp)) {
            Text(person.name, color=Color.White, fontSize=26.sp,fontWeight=tvHeadRP287)
            FocusButton(tr("Cerrar", "Close")) { close() }
            if(credits==null) Text(failure ?: tr("Cargando…", "Loading…"),color=Color.White)
            if(credits?.isEmpty()==true) Text(tr("Sin títulos disponibles", "No titles available"),color=Muted)
            LazyVerticalGrid(columns=GridCells.Adaptive(140.dp),modifier=Modifier.weight(1f,false),
                horizontalArrangement=Arrangement.spacedBy(14.dp),verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(bottom=20.dp)) {
                gridItems(credits.orEmpty(),key={it.cloudId}) { title ->
                    MediaCard(title,modifier=Modifier.fillMaxWidth(),showCaption=true,allowContextMenu=false) {close();state.launch {state.open(title)} }
                }
            }
        }
    }
}

@Composable
internal fun EpisodeArtwork(ep: EpisodeSummary, hidden: Boolean, modifier: Modifier) {
    Box(modifier.background(Color(0xFF171B24)),contentAlignment=Alignment.Center) {
        if(!hidden) {
            AsyncImage(ep.still,ep.title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
        } else {
            // Older Android TVs ignore Modifier.blur: never load the spoiler image there.
            if(android.os.Build.VERSION.SDK_INT>=31) {
                AsyncImage(ep.still,null,Modifier.fillMaxSize().blur(32.dp),contentScale=ContentScale.Crop)
            }
            Box(Modifier.fillMaxSize().background(Color(0xDB10131A)))
            Text(tr("No visto","Not watched"),color=Color(0xFFCED1D8),fontSize=14.sp)
        }
    }
}


@Composable
private fun AddonLimitButtonRP8(state:AppState,manifest:String) {
    var showLimits by remember(manifest,state.activeProfile.id) {mutableStateOf(false)}
    val limit=state.addonLimitRP7(manifest)
    FocusButton(tr("Enlaces: ","Links: ")+(if(limit==0) tr("Todos","All") else limit.toString())) {showLimits=true}
    if(showLimits) {
        var custom by remember {mutableStateOf(if(limit>0) limit.toString() else "")}
        var error by remember {mutableStateOf("")}
        SettingsDialogRC103(tr("Enlaces por tanda","Links per batch"),state.streamRepo.addonLabel(manifest),{showLimits=false}) {
            Text(tr("Cada complemento muestra 7 resultados de forma predeterminada. Pulsa Cargar más para ver otro grupo. Este ajuste se guarda por perfil en esta TV.","7 by default per add-on. Load more reveals another batch; saved per profile on this TV."),color=Muted)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                listOf(0,5,7,10,15).forEach {n ->
                    FocusButton(if(n==0) tr("Todos","All") else n.toString(),primary=limit==n) {state.saveAddonLimitRP7(manifest,n);showLimits=false}
                }
            }
            NativeTextField(custom,{custom=it.filter {c ->c.isDigit()}.take(4)},tr("Personalizado · 1 a 1000","Custom · 1 to 1000"),modifier=Modifier.fillMaxWidth())
            if(error.isNotBlank()) Text(noticeRP264(error),color=Color.White)
            FocusButton(tr("Aplicar","Apply")) {
                val n=custom.toIntOrNull()
                if(n==null || n !in 1..1000) error=tr("Escribe un número entre 1 y 1000.","Enter a number from 1 to 1000.")
                else {state.saveAddonLimitRP7(manifest,n);showLimits=false}
            }
        }
    }
}
