package com.miflix.native2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.data.LiteEdition
import kotlinx.coroutines.launch

/** Basic navigation only; profile recovery requires the fifteen-second logo gesture. */
@Composable
internal fun EasyNavigationRP79(state:AppState,onMoveDown:()->Unit={}) {
    var exit by remember(state.localExtrasScope()) {mutableStateOf(false)}
    var liteSettings by remember {mutableStateOf(false)}
    var liteUpdate by remember {mutableStateOf<Boolean?>(null)}
    if(LiteEdition.enabled) {
        liteUpdate?.let {beta->AppUpdateDialog(state,beta) {liteUpdate=null}}
        if(liteSettings) androidx.compose.ui.window.Dialog(onDismissRequest={liteSettings=false}) {
            Column(Modifier.width(500.dp).background(Color(0xFF141414),RoundedCornerShape(16.dp)).padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                Text("Actualizaciones",color=Color.White,fontSize=28.sp,fontWeight=FontWeight.Bold)
                FocusButton("Buscar actualizaciones") {liteSettings=false;liteUpdate=false}
                FocusButton("Actualizar versión beta") {liteSettings=false;liteUpdate=true}
                FocusButton("Volver") {liteSettings=false}
            }
        }
    }
    var exitReady by remember(state.localExtrasScope()) {mutableStateOf(false)}
    var remaining by remember(state.localExtrasScope()) {mutableIntStateOf(15)}
    LaunchedEffect(exit,state.appForeground) {
        if(!state.appForeground) {exit=false;exitReady=false;return@LaunchedEffect}
        if(exit && !exitReady) {
            val deadline=android.os.SystemClock.elapsedRealtime()+15_000L
            while(exit && !exitReady) {
                remaining=((deadline-android.os.SystemClock.elapsedRealtime()+999L)/1000L).coerceIn(0L,15L).toInt()
                if(remaining==0) exitReady=true else kotlinx.coroutines.delay(100)
            }
        }
    }
    val home=remember {androidx.compose.ui.focus.FocusRequester()}
    var inside by remember {mutableStateOf(false)}
    HomeBackRP298(state.screen==Screen.HOME && !inside) {runCatching {home.requestFocus()}.getOrDefault(false)}
    val live=state.screen==Screen.LIVE_TV
    TvTypeRP286 {
    Box(Modifier.fillMaxWidth().height(82.dp).background(Color.Black).onFocusChanged {inside=it.hasFocus}
        .onPreviewKeyEvent {event ->
            if(event.key==Key.DirectionDown) {
                if(event.type==KeyEventType.KeyDown) runCatching {onMoveDown()}
                true
            } else false
        }.padding(start=TvLookRP286.margin-8.dp,end=TvLookRP286.margin-8.dp,top=12.dp)) {
        Box(Modifier.align(Alignment.CenterStart)) {
            if(LiteEdition.enabled) Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.miflix.native2.R.drawable.brunio_icon),"BruniO Lite",Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)))
                Text("Lite",color=Color.White,fontSize=20.sp,fontWeight=FontWeight.SemiBold)
            } else EasyExitLogoRP80(state,onCountdown={exitReady=false;remaining=15;exit=true}) {exitReady=true;remaining=0;exit=true}
        }
        Row(Modifier.align(Alignment.Center).clip(androidx.compose.foundation.shape.CircleShape).background(Color(0xFF17171A)).border(1.dp,Color.White.copy(alpha=.12f),androidx.compose.foundation.shape.CircleShape).padding(5.dp).focusGroup(),
            verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
            EasyTabRP298(tr("Inicio","Home"),state.screen==Screen.HOME,Modifier.focusRequester(home),
                onLongClick=if(LiteEdition.enabled) { {liteSettings=true} } else null) {state.screen=Screen.HOME}
            EasyTabRP298(tr("Buscar","Search"),state.screen==Screen.SEARCH) {state.screen=Screen.SEARCH}
            EasyTabRP298(tr("Mi lista","My List"),state.screen==Screen.MY_LIST) {state.screen=Screen.MY_LIST}
            EasyTabRP298(tr("TV en vivo","Live TV"),live && !state.easyMlbRP80 && state.liteSportsLeague.isBlank()) {
                state.liteSportsLeague="";state.easyMlbRP80=false;state.liveAutoEntryRP83=true;state.screen=Screen.LIVE_TV
            }
            EasyTabRP298("MLB",live && state.easyMlbRP80 && state.liteSportsLeague!="NBA") {
                com.miflix.native2.data.CrashReportRP135.stage("live/baseball/easy");state.liteSportsLeague=if(LiteEdition.enabled) "MLB" else "";state.easyMlbRP80=true;state.screen=Screen.LIVE_TV
            }
            if(LiteEdition.enabled) EasyTabRP298("NBA",live && state.liteSportsLeague=="NBA") {
                state.liteSportsLeague="NBA";state.easyMlbRP80=true;state.screen=Screen.LIVE_TV
            }
        }
    }
    }
    if(exit && !LiteEdition.enabled) androidx.compose.ui.window.Dialog(onDismissRequest={exit=false}) {
        val stay=remember {androidx.compose.ui.focus.FocusRequester()}
        LaunchedEffect(Unit) {withFrameNanos {};runCatching {stay.requestFocus()}}
        Column(Modifier.width(500.dp).background(Color(0xFF141414),RoundedCornerShape(22.dp)).padding(28.dp),verticalArrangement=Arrangement.spacedBy(20.dp)) {
            Text(tr("¿Salir del modo fácil?","Exit Easy mode?"),color=Color.White,fontSize=28.sp,fontWeight=tvHeadRP287)
            Text(tr("Volverás a las opciones completas de este perfil.","The full options for this profile will return."),color=Muted,fontSize=19.sp)
            FocusButton(tr("Seguir en modo fácil","Stay in Easy mode"),Modifier.focusRequester(stay)) {exit=false}
            if(exitReady) FocusButton(tr("Desactivar modo fácil","Turn off Easy mode")) {exit=false;state.launch {state.setEasyModeRP79(false)}}
            else Text(tr("Podrás salir en ","You can exit in ")+"$remaining s",color=Color.White,fontSize=23.sp,fontWeight=tvHeadRP287)
        }
    }
}

/** The main app's bar with larger words that are always readable. White is where the remote is, grey is the open page. */
@Composable
private fun EasyTabRP298(label:String,selected:Boolean,modifier:Modifier=Modifier,onLongClick:(()->Unit)?=null,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val targetFill=if(focused) Color.White else Color.White.copy(alpha=if(selected) .18f else 0f)
    val fill=if(LiteEdition.enabled) targetFill else androidx.compose.animation.animateColorAsState(targetFill,androidx.compose.animation.core.tween(130),label="easyTabFill").value
    val action=if(onLongClick!=null) Modifier.tvPlaybackClick(onClick,onLongClick).remoteTouchRP287(null,onClick) else Modifier.remoteRP286(null,onClick)
    Box(modifier.height(46.dp).onFocusChanged {focused=it.isFocused}.then(action).background(fill,androidx.compose.foundation.shape.CircleShape).padding(horizontal=17.dp),contentAlignment=Alignment.Center) {
        Text(label,color=if(focused) TvLookRP286.dark else Color.White,fontSize=19.sp,lineHeight=24.sp,fontWeight=FontWeight.SemiBold,maxLines=1,softWrap=false)
    }
}

/** On the main page, Back first goes up to the bar. From there the app asks once more before closing. */
@Composable
internal fun HomeBackRP298(enabled:Boolean,toBar:()->Boolean) {
    val mobile=LocalMobileBrunioRP133.current
    val scope=rememberCoroutineScope()
    BackHandler(enabled=enabled && !mobile) {
        if(!toBar()) scope.launch {for(attempt in 0 until 8) {withFrameNanos {};if(toBar()) break}}
    }
}

/** Inline on the Live TV screen, dialog in the player. One shared catalog and navigation. */
@Composable
internal fun EasyBrowserFrameRP79(embedded:Boolean,close:()->Unit,content:@Composable ()->Unit) {
    if(embedded) Box(Modifier.fillMaxSize()) {content()}
    else PlayerMenuDialog(onDismissRequest=close,fullScreen=true,content=content)
}

@Composable
internal fun EasyScreenRP79(state:AppState,screen:Screen) {
    val owner="${state.localExtrasScope()}:${state.interfaceLanguage}"
    BackHandler(enabled=screen!=Screen.HOME) {
        state.screen=if(screen==Screen.DETAILS && state.detailsReturnScreen in listOf(Screen.HOME,Screen.SEARCH,Screen.MY_LIST)) state.detailsReturnScreen else Screen.HOME
    }
    if(screen==Screen.SEARCH) {
        CompositionLocalProvider(LocalEasySearchRP80 provides true) {
            SearchScreen(state) {state.screen=Screen.HOME}
        }
        return
    }
    AppShell(state,screen,{state.screen=it}) {
        when(screen) {
            Screen.HOME -> EasyHomeRP79(state,owner)
            Screen.MY_LIST -> EasyListRP79(state,owner)
            Screen.LIVE_TV -> if(LiteEdition.enabled && state.liteSportsLeague=="NBA") EasyNbaLite(state,Modifier.fillMaxSize().padding(horizontal=24.dp,vertical=12.dp))
            else if(state.easyMlbRP80) EasyMlbRP80(state,Modifier.fillMaxSize().padding(horizontal=24.dp,vertical=12.dp))
            else LiveAutoStartRP83(state) { LiveChannelBrowserRP34(state,"nauta",select={request ->
                state.openLivePlayer(request.copy(returnScreen=Screen.LIVE_TV))
            },close={state.screen=Screen.HOME},embeddedRP79=true) }
            Screen.DETAILS -> EasyDetailsRP79(state)
            else -> Unit
        }
    }
}

@Composable
internal fun EasyHomeRP79(state:AppState,owner:String) {
    var loading by remember(owner) {mutableStateOf(true)}
    LaunchedEffect(owner) {try {state.loadEasyHomeRP79()} finally {loading=false}}
    LaunchedEffect(owner) {state.loadEasyRowsRP80()}
    val pool=linkedMapOf("continue" to state.continueWatching.toList(),
        "movies" to state.movies.toList(),"series" to state.series.toList())
    if(state.easyRowsMatchRP80) EasyHomeRowsRP80.rows.forEach {row ->
        pool[row.id]=state.easyRowsRP80[row.id].orEmpty()
    }
    val positionKey="easy:${state.localExtrasScope()}:${state.interfaceLanguage}"
    val position=remember(positionKey) {state.homePositionsRP165.getOrPut(positionKey) {HomePositionRP165()}}
    val initial=com.miflix.native2.data.TvHomeCatalogRP262.allocate(pool,pool.keys.toList())
    val pager=rememberTvPagingRP264(state,position,initial,pool)
    val feed=pager.rows
    // One row per screen: only its pictures are in use, and the next row gets ready while the remote rests.
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val page=maxHeight
    CompositionLocalProvider(LocalTvCinemaRP286 provides true,LocalTvPageRP297 provides page,LocalContentTrailerAllowed provides !LiteEdition.enabled) {
    LazyColumn(Modifier.fillMaxSize(),state=position.vertical,contentPadding=PaddingValues(bottom=32.dp)) {
        if("continue" in feed) item(key="easy-continue") {
            EasyShelfRP79(state,position,tr("Seguir viendo","Continue Watching"),feed.getValue("continue"),pager,"continue") {item ->state.launch {state.open(item)}}
        }
        if("movies" in feed) item(key="easy-movies") {EasyShelfRP79(state,position,tr("Películas populares","Popular movies"),feed.getValue("movies"),pager,"movies") {item ->state.launch {state.open(item)}}}
        if("series" in feed) item(key="easy-series") {EasyShelfRP79(state,position,tr("Series populares","Popular series"),feed.getValue("series"),pager,"series") {item ->state.launch {state.open(item)}}}
        if(state.easyRowsMatchRP80) EasyHomeRowsRP80.rows.forEach {row ->
            val titles=feed[row.id].orEmpty()
            if(titles.isNotEmpty()) item(key="easy-extra:${row.id}") {
                EasyShelfRP79(state,position,tr(row.spanish,row.english),titles,pager,row.id) {item ->state.launch {state.open(item)}}
            }
        }
        if(loading || state.easyRowsLoadingRP80) item(key="easy-loading") {Text(tr("Preparando más opciones para ti…","Preparing more choices for you…"),color=Muted,fontSize=22.sp,fontWeight=tvHeadRP287,modifier=Modifier.padding(horizontal=TvLookRP286.margin,vertical=16.dp))}
        if(state.easyRowsMatchRP80 && !state.easyRowsLoadingRP80 && state.easyRowsMessageRP80.isNotBlank()) item(key="easy-retry-rows") {
            Column(Modifier.padding(horizontal=TvLookRP286.margin,vertical=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                if(!LiteEdition.enabled) Text(state.easyRowsMessageRP80,color=Muted,fontSize=20.sp,fontWeight=tvHeadRP287)
                FocusButton(tr("Cargar las filas pendientes","Load remaining rows")) {state.launch {state.loadEasyRowsRP80(retry=true)}}
            }
        }
        if(!loading && state.movies.isEmpty() && state.series.isEmpty()) item {
            FocusButton(tr("Volver a cargar","Try again"),Modifier.padding(horizontal=TvLookRP286.margin,vertical=16.dp)) {state.launch {
                loading=true
                try {state.loadEasyHomeRP79();state.loadEasyRowsRP80(retry=true)} finally {loading=false}
            }}
        }
    }
    }
    }
}

@Composable
private fun EasyShelfRP79(state:AppState,position:HomePositionRP165,title:String,rows:List<MediaSummary>,pager:TvPagingRP264,key:String,onOpen:(MediaSummary)->Unit) {
    val list=position.vertical
    var active by remember {mutableStateOf(false)}
    LaunchedEffect(active,list) {
        if(!active) return@LaunchedEffect
        withFrameNanos {}
        // "easy-continue" and the other keys end with the row's own id.
        val index=list.layoutInfo.visibleItemsInfo.firstOrNull {(it.key as? String)?.removePrefix("easy-extra:")?.removePrefix("easy-")==key}?.index ?: return@LaunchedEffect
        if(list.firstVisibleItemIndex!=index || list.firstVisibleItemScrollOffset!=0) {
            if(LiteEdition.enabled) list.scrollToItem(index) else list.animateScrollToItem(index)
        }
    }
    ContentCarouselRow(state,"easy:$key",title,rows,
        modifier=Modifier.padding(horizontal=TvLookRP286.margin,vertical=8.dp).onFocusChanged {active=it.hasFocus},
        progressFor={state.progress[it.cloudId]?.percent},loadMore={pager.more(key)},loadingMore=key in pager.loading,onClick=onOpen)
}

@Composable
private fun EasyCardRP79(item:MediaSummary,modifier:Modifier=Modifier,onOpen:()->Unit) {
    var focused by remember(item.cloudId) {mutableStateOf(false)}
    Column(modifier.clip(RoundedCornerShape(16.dp)).background(GlassActionBrushRP108(focused))
        .border(if(focused) 3.dp else 1.dp,if(focused) TvInkRP287 else Color(0xFF333333),RoundedCornerShape(16.dp))
        .onFocusChanged {focused=it.isFocused}.tvClick(onOpen).clickable(onClick=onOpen)) {
        AsyncImage(item.poster,null,Modifier.fillMaxWidth().height(220.dp).background(Color(0xFF222222)),contentScale=ContentScale.Crop)
        Text(item.title,color=if(focused) Color.White else Color.White,fontSize=20.sp,fontWeight=tvHeadRP287,lineHeight=26.sp,maxLines=2,
            overflow=TextOverflow.Ellipsis,modifier=Modifier.fillMaxWidth().heightIn(min=68.dp).padding(10.dp))
    }
}

@Composable
private fun EasyListRP79(state:AppState,owner:String) {
    var limit by rememberSaveable(owner) {mutableIntStateOf(15)}
    val profile=state.myListKey
    val ids=state.favorites.toList()
    val requested=ids.take(limit)
    LaunchedEffect(profile,requested) {state.loadMyListPage(profile,requested)}
    val cached=state.myListRows(profile).associateBy {it.cloudId}
    Column(Modifier.fillMaxSize().padding(30.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
        Text(tr("Mi lista","My List"),color=Color.White,fontSize=30.sp,fontWeight=FontWeight.Bold)
        EasyGridRP79(ids.take(limit).mapNotNull {cached[it]},Modifier.weight(1f)) {item ->state.launch {state.open(item)}}
        if(state.myListLoading) Text(tr("Cargando…","Loading…"),color=Muted,fontSize=22.sp,fontWeight=tvHeadRP287)
        else if(ids.isEmpty()) Text(tr("Aquí aparecerán tus películas y series guardadas.","Your saved movies and series will appear here."),color=Muted,fontSize=22.sp,fontWeight=tvHeadRP287)
        if(ids.size>limit) FocusButton(tr("Ver más","Show more")) {limit+=15}
    }
}

@Composable
private fun EasyGridRP79(rows:List<MediaSummary>,modifier:Modifier=Modifier,onOpen:(MediaSummary)->Unit) {
    LazyColumn(modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(18.dp),contentPadding=PaddingValues(4.dp)) {
        items(rows.chunked(4),key={it.first().cloudId}) {group ->
            Row(horizontalArrangement=Arrangement.spacedBy(18.dp)) {
                group.forEach {item ->EasyCardRP79(item,Modifier.weight(1f)) {onOpen(item)}}
                repeat(4-group.size) {Spacer(Modifier.weight(1f))}
            }
        }
    }
}

@Composable
private fun EasyDetailsRP79(state:AppState) {
    val item=state.selected ?: return
    val details=state.details?.takeIf {it.summary.cloudId==item.cloudId}
    val summary=details?.summary ?: item
    val warmTarget=if(LiteEdition.enabled) state.litePrimaryTargetRP299(item) else null
    LaunchedEffect(item.cloudId,details?.imdbId,warmTarget,state.appForeground) {
        if(warmTarget!=null && state.appForeground) state.prefetchLiteDetailsRP299(item,warmTarget)
    }
    val saved=state.progress[item.cloudId]
    val scroll=rememberLazyListState()
    val scope=rememberCoroutineScope()
    val playFocus=remember(item.cloudId) {androidx.compose.ui.focus.FocusRequester()}
    var synopsisOpen by remember(item.cloudId) {mutableStateOf(false)}
    var synopsisOverflow by remember(item.cloudId) {mutableStateOf(false)}
    var headerFocusedRP85 by remember(item.cloudId) {mutableStateOf(false)}
    val synopsis=summary.overview.ifBlank {item.overview}.ifBlank {tr("Sinopsis no disponible.","Synopsis unavailable.")}
    LaunchedEffect(item.cloudId,details?.summary?.cloudId) {
        scroll.scrollToItem(0)
        if(details!=null) {withFrameNanos {};runCatching {playFocus.requestFocus()}}
    }
    if(synopsisOpen) EasySynopsisRP85(item.title,synopsis) {synopsisOpen=false}
    fun showHeader() {scope.launch {withFrameNanos {};scroll.scrollToItem(0)}}
    LazyColumn(Modifier.fillMaxSize().padding(horizontal=28.dp).onPreviewKeyEvent {event ->
        if(headerFocusedRP85 && event.key==Key.DirectionUp && event.type==KeyEventType.KeyDown) showHeader()
        false
    },state=scroll,
        verticalArrangement=Arrangement.spacedBy(18.dp),contentPadding=PaddingValues(top=12.dp,bottom=32.dp)) {
        // Artwork and primary actions share a bounded header. Returning focus to Play restores its top.
        item(key="easy-artwork:${item.cloudId}") {
            Row(Modifier.fillMaxWidth().onFocusChanged {headerFocusedRP85=it.hasFocus}.focusGroup(),horizontalArrangement=Arrangement.spacedBy(24.dp),verticalAlignment=Alignment.Top) {
                AsyncImage(summary.poster ?: item.poster,tr("Carátula de ","Poster for ")+item.title,
                    Modifier.width(176.dp).height(264.dp).clip(RoundedCornerShape(18.dp)).background(Color(0xFF222222)),contentScale=ContentScale.Fit)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(summary.title,color=Color.White,fontSize=28.sp,lineHeight=34.sp,fontWeight=FontWeight.Bold,maxLines=2,overflow=TextOverflow.Ellipsis)
                    val metadata=listOfNotNull(summary.year.takeIf {it.isNotBlank()},details?.runtimeText?.takeIf {it.isNotBlank()}).joinToString(" · ")
                    if(metadata.isNotBlank()) Text(metadata,color=Muted,fontSize=19.sp,lineHeight=24.sp)
                    Text(synopsis,color=Color(0xFFE4E4E4),fontSize=21.sp,fontWeight=tvHeadRP287,lineHeight=27.sp,maxLines=2,overflow=TextOverflow.Ellipsis,
                        onTextLayout={synopsisOverflow=it.hasVisualOverflow})
                    if(synopsisOverflow) FocusButton(tr("Leer sinopsis completa","Read full synopsis"),onFocused={if(it) showHeader()}) {synopsisOpen=true}
                    if(details==null) {
                        if(LiteEdition.enabled) FocusButton("Cargar",Modifier.focusRequester(playFocus)) {state.launch {state.open(item)}}
                        else Text(tr("Cargando…","Loading…"),color=Muted,fontSize=22.sp,fontWeight=tvHeadRP287)
                    }
                    else Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                        if(!state.selectedUpcoming) FocusButton(tr("Reproducir","Play"),Modifier.focusRequester(playFocus),onFocused={if(it) showHeader()}) {state.launch {state.easyResumeRP79(item)}}
                        FocusButton(if(item.cloudId in state.favorites) tr("Quitar de Mi lista","Remove from My List") else tr("Guardar en Mi lista","Save to My List"),
                            onFocused={if(it) showHeader()}) {state.toggleFavorite(item)}
                    }
                }
            }
        }
        if(details!=null && item.type=="series") {
            if(saved!=null && saved.episode>0) item(key="easy-resume-position") {
                Text(tr("Te quedaste en el episodio ","You left off at episode ")+(state.episodes.firstOrNull {it.season==saved.season && it.episode==saved.episode}?.absoluteEpisodeRP102?.takeIf {it>0} ?: saved.episode)+(if(com.miflix.native2.data.AbsoluteEpisodeRP102.enabled(item.id)) "" else " · "+tr("Temporada ","Season ")+saved.season),
                    color=Color.White,fontSize=26.sp,lineHeight=32.sp,fontWeight=FontWeight.SemiBold)
            }
            item(key="easy-seasons") {
                Row(horizontalArrangement=Arrangement.spacedBy(18.dp),verticalAlignment=Alignment.CenterVertically) {
                    if(state.currentSeason>1) FocusButton("‹") {state.launch {state.loadSeason(state.currentSeason-1)}}
                    Text(if(com.miflix.native2.data.AbsoluteEpisodeRP102.enabled(item.id)) tr("Serie completa","Complete series") else tr("Temporada ","Season ")+state.currentSeason,color=Color.White,fontSize=26.sp,fontWeight=tvHeadRP287)
                    if(state.currentSeason<details.seasonCount) FocusButton("›") {state.launch {state.loadSeason(state.currentSeason+1)}}
                }
            }
            item(key="easy-episodes:${state.currentSeason}") {
                val episodes=state.episodes.toList()
                val start=saved?.let {p ->episodes.indexOfFirst {it.season==p.season && it.episode==p.episode}.coerceAtLeast(0)} ?: 0
                key(item.cloudId,state.currentSeason) {
                    val episodeScroll=rememberLazyListState(initialFirstVisibleItemIndex=start)
                    LaunchedEffect(episodes.size,start) {if(episodes.isNotEmpty()) episodeScroll.scrollToItem(start)}
                    LazyRow(state=episodeScroll,horizontalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(6.dp)) {
                        items(episodes,key={"${it.season}:${it.episode}"}) {episode ->
                            val play={state.launch {state.playEpisode(episode)};Unit}
                            EpisodeCard(episode,hidden=false,onLongClick=play,watchedRP85=state.episodeWatched(item,episode),largeRP85=true,onClick=play)
                        }
                    }
                }
            }
        }
    }
}
