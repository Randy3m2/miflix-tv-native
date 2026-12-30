package com.miflix.native2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
import androidx.tv.material3.Text
import com.miflix.native2.data.*
import com.miflix.native2.model.*
import kotlinx.coroutines.*
import java.time.LocalDate

private val mobileLeagueMemoryRP133=linkedMapOf<String,String>()

@Composable
internal fun MobileLiveRP133(state:AppState,select:((PlayerRequest)->Unit)?=null,initial:String="TV",back:(()->Unit)?=null,remote:(()->Unit)?=null) {
    val liveOwner=state.localExtrasScope()
    var league by rememberSaveable(liveOwner) {mutableStateOf(if(initial!="TV") initial else mobileLeagueMemoryRP133[liveOwner] ?: initial)}
    val latestLeague by rememberUpdatedState(league)
    DisposableEffect(liveOwner) {onDispose {mobileLeagueMemoryRP133.remove(liveOwner);mobileLeagueMemoryRP133[liveOwner]=latestLeague;while(mobileLeagueMemoryRP133.size>6) mobileLeagueMemoryRP133.remove(mobileLeagueMemoryRP133.keys.first())}}

    // The player and Multi-view open this same page inside a sheet, which brings its own title and margins.
    val page=remote!=null
    val side=if(page) mobileMarginRP280() else 4.dp
    val bottom=if(page) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()+MobileLookRP274.dockSpace+24.dp else 24.dp
    Box(Modifier.fillMaxSize()) {
        if(page) MobileAmbientRP274(null)
        Column(Modifier.fillMaxSize().then(if(page) Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top)).imePadding() else Modifier)) {
            val leagues:@Composable (Dp)->Unit={margin->MobileTabsRP277(listOf("TV" to "TV","LIDOM" to "LIDOM","MLB" to "MLB","NBA" to "NBA","F1" to "F1 · MotoGP","Others" to tr("Otros","Others")),if(league=="Tirso 24/7") "TV" else league,margin) {league=it}}
            // Above the page, so the clubs' colors pass behind it.
            if(remote!=null && mobileTabletRP280()) Box(Modifier.zIndex(1f)) {MobileTabletBarRP281(state,tr("En vivo","Live"),back,remote,leagues)}
            else {
                if(remote!=null) MobileTopBarRP274(state,back=back,title=tr("En vivo","Live"),remote=remote)
                leagues(side)
            }
            Box(Modifier.weight(1f).arriveRP285(league,16.dp,overflow=true)) {
                if(league=="TV" || league=="Tirso 24/7") MobileChannelsRP133(state,select,side,bottom,featured=page)
                else MobileSportsRP133(state,league,select,side,bottom)
            }
        }
    }
}

@Composable
private fun MobileChannelsRP133(state:AppState,select:((PlayerRequest)->Unit)?,pageSide:Dp,bottom:Dp,featured:Boolean) {
    val context=LocalContext.current
    val owner=CustomChannelsRP45.owner(state)
    val revision by CustomChannelsRP45.changesRP48.collectAsState()
    val favoriteRevision=LiveLibrary.revision
    var channels by remember(owner) {mutableStateOf<List<CustomChannelRP45>>(emptyList())}
    var loaded by remember(owner) {mutableStateOf(false)}
    var favorites by remember(owner) {mutableStateOf<List<FavoriteChannel>>(emptyList())}
    val saved=remember(owner) {LiveChannelNavigationRP40.matching(state,state.playerRequest)}
    var category by rememberSaveable(owner) {mutableStateOf(saved?.category?.value?.name ?: "Favorites")}
    var query by rememberSaveable(owner) {mutableStateOf(saved?.search ?: "")}
    var count by rememberSaveable(category,query) {mutableIntStateOf((saved?.offset ?: 10).coerceAtLeast(10))}
    val scroll=rememberLazyListState(saved?.scrollIndex ?: 0,saved?.scrollOffset ?: 0)
    var initialCategory by remember {mutableStateOf(true)}
    LaunchedEffect(category,query) {if(initialCategory) initialCategory=false else {count=10;if(scroll.firstVisibleItemIndex>1) scroll.scrollToItem(1)}}
    var searching by rememberSaveable(owner) {mutableStateOf(query.isNotBlank())}
    val teams=remember(owner) {LidomRepository(context,state.localExtrasScope()).teams}
    val scores=rememberLidomScoresRP277(LiveScoresRP11.today(),featured)
    // On a wide tablet the games of the day have their own column; without games the channels use both.
    val wide=featured && mobileSplitRP281()
    val games=if(wide) MobileTabletGamesRP282.fromScores(scores,teams) else emptyList()
    val panes=games.isNotEmpty()
    val side=if(panes) 20.dp else pageSide
    val across=if(wide && !panes) 2 else 1
    val live=if(panes) null else MobileLiveFormatRP277.featured(scores,teams)
    var broadcast by remember {mutableStateOf<String?>(null)}
    var autoMatchRP301 by remember {mutableStateOf<LidomMatchRP301?>(null)}
    broadcast?.let {id->LidomMultiViewPickerRP9(state,id,select={req->broadcast=null;if(select!=null) select(req) else state.openLivePlayer(req)},close={broadcast=null;autoMatchRP301=null},autoMatchRP301=autoMatchRP301)}
    var options by remember {mutableStateOf<CustomChannelRP45?>(null)}
    var rokuRequest by remember {mutableStateOf<PlayerRequest?>(null)}
    rokuRequest?.let {request->RokuCastSheetRP182(request) {rokuRequest=null}}
    LaunchedEffect(owner,revision,favoriteRevision) {
        val snapshot=withContext(Dispatchers.IO) {CustomChannelsRP45.list(context,owner,true) to LiveLibrary.favorites(context,state)}
        channels=snapshot.first;favorites=snapshot.second;loaded=true
    }
    val favoriteIds=remember(favorites) {favorites.map {it.channel.id}.toSet()}
    val visible=remember(channels,category,query,favoriteIds) {
        channels.filter {(category!="Favorites" || it.id in favoriteIds) &&
            (category=="Favorites" || category=="All" || it.category==category) &&
            (query.isBlank() || it.name.contains(query,true) || it.number.toString()==query.trim())}
    }
    fun tune(channel:CustomChannelRP45) {
        val request=CustomChannelsRP45.request(channel)
        val cat=LiveCategory("tv","mobile:"+category,category,genre=category)
        LiveChannelNavigationRP40.save(state,LiveBrowseSnapshotRP40(BrowserCategoryRP34(CustomChannelsRP45.provider,cat,""),
            visible.map {BrowserChannelRP34(CustomChannelsRP45.provider,LiveChannel(it.id,"tv",it.name,it.logo,it.category,it.number))},query,count,count<visible.size,scroll.firstVisibleItemIndex,scroll.firstVisibleItemScrollOffset))
        if(select!=null) select(request) else state.openLivePlayer(request)
    }
    fun favorite(channel:CustomChannelRP45) {LiveLibrary.toggle(context,state,CustomChannelsRP45.provider,LiveChannel(channel.id,"tv",channel.name,channel.logo,channel.category,channel.number))}
    options?.let {channel->MobileSheetRP274(channel.name,{options=null}) {
        MobileSheetRowRP274(tr("Reproducir","Play"),"play") {options=null;tune(channel)}
        MobileSheetRowRP274("Roku Media Player","remote") {options=null;rokuRequest=CustomChannelsRP45.request(channel)}
        MobileSheetRowRP274(tr("Favorito","Favorite"),"heart",if(channel.id in favoriteIds) tr("Guardado","Saved") else null) {favorite(channel)}
        MobileSheetRowRP274(tr("Eliminar canal","Remove channel"),"trash") {state.launch {withContext(Dispatchers.IO) {CustomChannelsRP45.remove(context,owner,channel.id)};options=null}}
    }}
    val filters:@Composable (Modifier)->Unit={modifier->Column(modifier.fillMaxWidth()) {
        if(searching) Row(Modifier.fillMaxWidth().padding(start=side,end=(side-11.dp).coerceAtLeast(0.dp),top=4.dp),verticalAlignment=Alignment.CenterVertically) {
            MobileSearchFieldRP276(query,{query=it},Modifier.weight(1f),tr("Buscar canales…","Search channels…"),voice=null)
            MobileGlyphButtonRP274("close",tr("Cerrar búsqueda","Close search")) {searching=false;query=""}
        }
        Row(Modifier.fillMaxWidth().padding(end=(side-11.dp).coerceAtLeast(0.dp)),verticalAlignment=Alignment.CenterVertically) {
            MobileTabsRP277((listOf("Favorites")+channels.map {it.category}.distinct()+"All").distinct().map {cat->cat to when(cat) {"Favorites"->tr("Favoritos","Favorites");"All"->tr("Todos","All");else->cat}},
                category,side,Modifier.weight(1f),small=true) {category=it}
            if(!searching) MobileGlyphButtonRP274("search",tr("Buscar canales","Search channels")) {searching=true}
        }
    }}
    val list:@Composable (Modifier)->Unit={modifier->LazyColumn(modifier.fillMaxSize(),state=scroll,contentPadding=PaddingValues(bottom=bottom)) {
        // Always present, so the featured game can appear without moving the saved channel position.
        item("featured") {
            Column(Modifier.fillMaxWidth().heightIn(min=1.dp)) {
                if(live!=null) {
                    MobileGameFaceRP277(live.second,live.third,if(pageSide>20.dp) 132.dp else 96.dp,.62f,Modifier.padding(top=6.dp),pick={autoMatchRP301=null;broadcast=it.id}) {MobileGameMiddleRP277(live.first,"","",true)}
                    MobilePillRP274(tr("Ver el juego","Watch the game"),Modifier.align(Alignment.CenterHorizontally).widthIn(max=560.dp).fillMaxWidth().padding(horizontal=side).padding(bottom=14.dp),"play") {autoMatchRP301=LidomMatchRP301(live.first.id,live.third,live.second);broadcast=live.third.id}
                }
            }
        }
        if(panes) item("filters") {Spacer(Modifier.height(1.dp))}
        else stickyHeader("filters") {
            filters(Modifier.background(if(!featured) MobileBgRP133 else if(ThemeRuntimeRP177.id.isBlank()) MobileLookRP274.ground else MobileLookRP274.ground.copy(alpha=.9f)))
        }
        if(across==1) items(visible.take(count),key={it.id}) {channel->
            MobileChannelRowRP277(channel,channel.id in favoriteIds,state.playerRequest?.liveChannelId==channel.id,side,{tune(channel)},{options=channel}) {favorite(channel)}
            MobileLineRP277(Modifier.padding(start=side+64.dp,end=if(wide || pageSide>20.dp) side else 0.dp))
        } else items(visible.take(count).chunked(across),key={it.first().id}) {line->
            Row(Modifier.padding(horizontal=side-20.dp)) {
                line.forEach {channel->Column(Modifier.weight(1f)) {
                    MobileChannelRowRP277(channel,channel.id in favoriteIds,state.playerRequest?.liveChannelId==channel.id,20.dp,{tune(channel)},{options=channel}) {favorite(channel)}
                    MobileLineRP277(Modifier.padding(start=84.dp,end=20.dp))
                }}
                repeat(across-line.size) {Spacer(Modifier.weight(1f))}
            }
        }
        if(!loaded) item("loading") {MobileNoteRP276(tr("Cargando…","Loading…"),Modifier.padding(horizontal=side))}
        else if(visible.isEmpty()) item("empty") {
            Column(Modifier.padding(horizontal=side)) {
                MobileNoteRP276(if(category=="Favorites" && query.isBlank()) tr("Toca el corazón de un canal para tenerlo aquí.","Tap a channel's heart to keep it here.") else tr("No hay canales aquí. Selecciona otra categoría.","No channels here. Choose another category."))
                if(category!="All" && channels.isNotEmpty()) MobilePillRP274(tr("Ver todos los canales","See all channels"),Modifier.padding(top=10.dp).fillMaxWidth(),primary=false) {category="All"}
            }
        }
        if(count<visible.size) item("more") {MobilePillRP274(tr("Cargar 10 más","Load 10 more"),Modifier.padding(horizontal=side,vertical=16.dp).fillMaxWidth(),"plus",primary=false) {count+=10}}
    }}
    if(!panes) list(Modifier)
    else MobileTabletPanesRP282({MobileTabletGamesRP282(games,if(games.drop(1).none {it.live || it.final}) tr("Más tarde hoy","Later today") else tr("Más juegos hoy","More games today"),bottom,{autoMatchRP301=null;broadcast=it.id},watchGameRP301={game->autoMatchRP301=game.liveMatchRP301();broadcast=game.home.id})}) {
        Column(Modifier.fillMaxSize()) {
            filters(Modifier.padding(bottom=4.dp))
            list(Modifier.weight(1f))
        }
    }
}
@Composable
private fun MobileSportsRP133(state:AppState,league:String,select:((PlayerRequest)->Unit)?,side:Dp,bottom:Dp) {
    var tab by rememberSaveable(league) {mutableStateOf("Games")}
    var subscriptions by remember {mutableStateOf(false)}
    Column(Modifier.fillMaxSize()) {
        // "Others" mixes several sports, so it has no table, leaders or teams to follow.
        if(league!="Others") Row(Modifier.fillMaxWidth().padding(end=(side-8.dp).coerceAtLeast(0.dp)),verticalAlignment=Alignment.CenterVertically) {
            MobileTabsRP277(listOf("Games" to tr("Juegos","Games"),"Table" to tr("Tabla","Table"),"Stats" to tr("Líderes","Leaders"),"Players" to tr("Jugadores","Players")),tab,side,Modifier.weight(1f),small=true) {tab=it}
            // Four tabs and this action share the row: the word shows only where all of it fits.
            if(LocalConfiguration.current.screenWidthDp<370 || LocalDensity.current.fontScale>1.1f) MobileGlyphButtonRP274("plus",tr("Seguir","Follow")) {subscriptions=true}
            else Row(Modifier.heightIn(min=44.dp).clickable(role=Role.Button) {subscriptions=true}.padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically) {
                Text(tr("Seguir","Follow"),color=Color.White,fontSize=15.sp,fontWeight=FontWeight.Medium,maxLines=1)
            }
        }
        if(tab!="Games" && league!="Others") MobileLeagueDataRP133(league,tab,side,bottom)
        else if(league=="LIDOM") MobileLidomRP133(state,select,side,bottom)
        else MobileSportGamesRP133(state,league,select,side,bottom)
    }
    if(subscriptions) MobileSubscriptionsRP133(state,league) {subscriptions=false}
}
@Composable
private fun MobileSportGamesRP133(state:AppState,league:String,select:((PlayerRequest)->Unit)?,side:Dp,bottom:Dp) {
    val repo=remember {LiveRepository()}
    var categories by remember(league) {mutableStateOf<List<LiveCategory>>(emptyList())}
    var category by remember(league) {mutableStateOf<LiveCategory?>(null)}
    var games by remember(league) {mutableStateOf<List<LiveChannel>>(emptyList())}
    var busy by remember {mutableStateOf(false)}
    var message by remember {mutableStateOf("")}
    var skip by remember(league) {mutableIntStateOf(0)}
    var nextSkip by remember(league) {mutableIntStateOf(0)}
    var more by remember(league) {mutableStateOf(false)}
    var resolving by remember {mutableStateOf<String?>(null)}
    val owner=state.localExtrasScope()
    var links by remember {mutableStateOf<Pair<LiveChannel,List<StreamChoice>>?>(null)}
    val manifest=state.calendarLiveManifest("sports")
    val section=when(league) {"NBA"->"basketball";"MLB"->"baseball";"F1"->"f1";else->"others"}
    LaunchedEffect(manifest,league) {
        busy=true;message=""
        try {categories=repo.categories(manifest).filter {
            if(section=="others") (SportsRecordingPolicyRP72.recording(it.name,it.id,it.genre) || liveSportGroupRP41(it) in listOf("others","soccer","football","basketball")) && !liveAggregateRP41(it)
            else liveSportGroupRP41(it)==section && SportsBrowsePolicyRP121.leagueEvent(section,it.name+" "+it.genre.orEmpty())
        };category=categories.firstOrNull()}
        catch(e:CancellationException) {throw e} catch(e:Exception) {message=e.message.orEmpty()}
        finally {busy=false}
    }
    LaunchedEffect(category,skip,manifest) {
        val cat=category ?: return@LaunchedEffect
        busy=true;message=""
        try {
            val page=repo.channels(manifest,cat,skip)
            val allowed=page.filter {
                val text=it.name+" "+it.description+" "+cat.name+" "+cat.genre.orEmpty()
                SportsBrowsePolicyRP121.leagueEvent(section,text) && (section!="others" || liveSportGroupRP41(cat)!="basketball" || SportsBrowsePolicyRP121.collegeBasketball(it.name+" "+it.description))
            }
            games=(if(skip==0) allowed else games+allowed).distinctBy {it.id}
            nextSkip=skip+page.size;more=cat.paginated && page.isNotEmpty()
        }
        catch(e:CancellationException) {throw e} catch(e:Exception) {message=e.message.orEmpty()}
        finally {busy=false}
    }
    fun play(channel:LiveChannel,stream:StreamChoice,all:List<StreamChoice>) {
        if(owner!=state.localExtrasScope()) return
        val req=PlayerRequest(MediaSummary(channel.id.hashCode(),"live",channel.name,channel.description,channel.poster,channel.poster,0.0,"LIVE"),
            stream,0,0,0L,live=true,liveChannelId=channel.id,liveProvider="sports",liveType=channel.type,returnScreen=Screen.LIVE_TV,
            sportsRecordingRP72=SportsRecordingPolicyRP72.recording(category?.name.orEmpty(),category?.id.orEmpty(),category?.genre,channel.name,channel.description))
        if(select!=null) select(req) else state.openLivePlayer(if(all.isEmpty()) req else state.sportsRequestRP71(req,all.take(5)))
    }
    links?.let {(channel,streams)->MobileSheetRP274(channel.name,{links=null}) {
        if(streams.isEmpty()) MobileNoteRP276(tr("Sin fuentes disponibles","No sources available"),Modifier.padding(horizontal=20.dp))
        streams.forEach {stream->MobileSheetRowRP274(listOf(stream.name,stream.title).filter {it.isNotBlank()}.distinct().joinToString(" · "),"play") {links=null;play(channel,stream,emptyList())}}
    }}
    var recordingFilter by rememberSaveable(league,category?.id,category?.genre) {mutableStateOf("all")}
    val recording=remember(league,category,games) {MobileLatestRP139.recordingMode(league,category,games)}
    val recordingKeys=remember(games,category) {games.associate {it.id to MobileLatestRP139.recordingGroup(it,category)}}
    val recordingGroups=remember(recordingKeys) {recordingKeys.values.distinct()}
    val shown=remember(games,recording,recordingFilter,recordingKeys) {if(recording && recordingFilter!="all") games.filter {recordingKeys[it.id]==recordingFilter} else games}
    val matchups=rememberSportsMatchups(league,shown,state.appForeground)
    Column(Modifier.fillMaxSize()) {
        if(categories.size>1) MobileTabsRP277(categories.map {cat->cat.id+"\n"+cat.genre to (cat.genre ?: cat.name)}.distinctBy {it.first},category?.let {it.id+"\n"+it.genre}.orEmpty(),side,small=true) {key->
            categories.firstOrNull {it.id+"\n"+it.genre==key}?.takeIf {it!=category}?.let {skip=0;games=emptyList();category=it}
        }
        if(recording) MobileTabsRP277((listOf("all")+recordingGroups).distinct().map {sport->sport to when(sport) {
            "all"->tr("Todas las grabaciones","All recordings");"basketball"->"NBA";"baseball"->tr("Béisbol","Baseball");"football"->"NFL";"soccer"->tr("Fútbol","Soccer");"f1"->"F1 / MotoGP";"combat"->tr("Combate","Combat");"tennis"->tr("Tenis","Tennis");"hockey"->"Hockey";else->tr("Otros","Other")
        }},recordingFilter,side,small=true) {recordingFilter=it}
        LazyVerticalGrid(GridCells.Adaptive(if(side>20.dp) 236.dp else 152.dp),Modifier.weight(1f),contentPadding=PaddingValues(start=side,end=side,top=8.dp,bottom=bottom),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            if(busy) item(span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(tr("Cargando eventos…","Loading events…"))}
            if(message.isNotBlank()) item(span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(message)}
            gridItems(shown,key={it.id}) {game->
                MobileEventCardRP277(game,MotoGpCalendarRP138.matches(game.name+" "+category?.name.orEmpty()+" "+category?.genre.orEmpty()),resolving==game.id,{state.launch {
                    if(resolving==null) {resolving=game.id;try {
                        val streams=repo.streams(manifest,game);require(streams.isNotEmpty()) {tr("Sin fuentes disponibles","No sources available")};play(game,streams.first(),streams)
                    } finally {resolving=null}}
                }},matchup=matchups[game.id]) {state.launch {links=game to repo.streams(manifest,game)}}
            }
            if(more && !busy) item(span={GridItemSpan(maxLineSpan)}) {MobilePillRP274(tr("Cargar más juegos","Load more games"),Modifier.fillMaxWidth(),"plus",primary=false) {skip=nextSkip}}
            if(!busy && message.isBlank() && shown.isEmpty()) item(span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(tr("La fuente aún no ha publicado eventos.","No events published by this source yet."))}
        }
    }
}

@Composable
private fun MobileLidomRP133(state:AppState,select:((PlayerRequest)->Unit)?,side:Dp,bottom:Dp) {
    val context=LocalContext.current
    val repo=remember(state.localExtrasScope()) {LidomRepository(context,state.localExtrasScope())}
    var day by rememberSaveable {mutableStateOf(LocalDate.now().toString())}
    var games by remember(day) {mutableStateOf<List<LidomGame>>(emptyList())}
    var busy by remember(day) {mutableStateOf(true)}
    var failed by remember(day) {mutableStateOf(false)}
    var team by remember {mutableStateOf<String?>(null)}
    var autoMatchRP301 by remember {mutableStateOf<LidomMatchRP301?>(null)}
    LaunchedEffect(day) {try {games=repo.games(day)} catch(e:CancellationException) {throw e} catch(e:Exception) {failed=true;state.error=e.message} finally {busy=false}}
    val scores=rememberLidomScoresRP277(day)
    team?.let {id->LidomMultiViewPickerRP9(state,id,select={req->team=null;if(select!=null) select(req) else state.openLivePlayer(req)},close={team=null;autoMatchRP301=null},autoMatchRP301=autoMatchRP301)}
    MobileLidomDayRP277(LocalDate.parse(day),state.interfaceLanguage=="es",games,scores,repo.teams,busy,failed,side,bottom,{day=it.toString()},watchGameRP301={game->autoMatchRP301=game.liveMatchRP301();team=game.home.id}) {autoMatchRP301=null;team=it.id}
}

@Composable
internal fun MobileLidomDayRP277(day:LocalDate,spanish:Boolean,games:List<LidomGame>,scores:List<LiveScoreRP11>,teams:List<LidomTeam>,busy:Boolean,failed:Boolean,side:Dp,bottom:Dp,choose:(LocalDate)->Unit,watchGameRP301:((MobileTabletGameRP282)->Unit)?=null,watch:(LidomTeam)->Unit) {
    if(side>20.dp && mobileSplitRP281()) {
        MobileTabletPanesRP282({MobileTabletGamesRP282(if(busy) emptyList() else MobileTabletGamesRP282.fromSchedule(games,scores),tr("Más juegos","More games"),bottom,watch,watchGameRP301=watchGameRP301) {
            Column {
                MobileDayStripRP277(day,spanish,20.dp,choose)
                if(busy) MobileNoteRP276(tr("Cargando juegos…","Loading games…"),Modifier.padding(horizontal=20.dp,vertical=12.dp))
                else if(games.isEmpty()) MobileNoteRP276(if(failed) tr("No se pudieron cargar los juegos. Prueba otra vez en un momento.","Games could not load. Try again in a moment.") else tr("No hay juegos este día.","No games this day."),Modifier.padding(horizontal=20.dp,vertical=12.dp))
            }
        }}) {LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=bottom)) {teamChannelsRP277(teams,20.dp,watch)}}
        return
    }
    val byId=remember(scores) {scores.associateBy {it.id}}
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=bottom)) {
        item("days") {MobileDayStripRP277(day,spanish,side,choose)}
        if(busy) item("busy") {MobileNoteRP276(tr("Cargando juegos…","Loading games…"),Modifier.padding(horizontal=side,vertical=12.dp))}
        else if(games.isEmpty()) item("empty") {MobileNoteRP276(if(failed) tr("No se pudieron cargar los juegos. Prueba otra vez en un momento.","Games could not load. Try again in a moment.") else tr("No hay juegos este día.","No games this day."),Modifier.padding(horizontal=side,vertical=12.dp))}
        items(games.sortedBy {when(byId[it.id.toString()]?.state) {"live"->0;"final"->2;else->1}},key={it.id}) {game->
            val score=byId[game.id.toString()];val card=MobileTabletGameRP282(game.id.toString(),game.away,game.home,score,game.status,game.time);val live=card.live
            Column {
                MobileGameFaceRP277(game.away,game.home,if(live) 88.dp else 70.dp,if(live) .62f else .42f,Modifier.padding(top=if(live) 10.dp else 4.dp),pick=watch) {
                    MobileGameMiddleRP277(score,game.status,game.time,live)
                }
                Box(Modifier.fillMaxWidth().padding(start=side,end=side,bottom=18.dp),contentAlignment=Alignment.Center) {
                    if(live) MobilePillRP274(tr("Ver el juego","Watch the game"),Modifier.widthIn(max=560.dp).fillMaxWidth(),"play") {if(watchGameRP301!=null) watchGameRP301(card) else watch(game.home)}
                    else MobilePillRP274(tr("Elegir transmisión","Choose broadcast"),primary=false) {if(watchGameRP301!=null) watchGameRP301(card) else watch(game.home)}
                }
                MobileLineRP277(Modifier.padding(horizontal=side))
            }
        }
        teamChannelsRP277(teams,side,watch)
    }
}

private fun LazyListScope.teamChannelsRP277(teams:List<LidomTeam>,side:Dp,watch:(LidomTeam)->Unit) {
        item("channels") {MobileLiveHeadingRP277(tr("Canales de equipos","Team channels"),side,26.dp)}
        items(teams.chunked(3),key={row->"teams:"+row.first().id}) {row->
            Row(Modifier.fillMaxWidth().padding(horizontal=side-4.dp)) {
                row.forEach {club->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(onClickLabel=tr("Ver transmisiones","See broadcasts"),role=Role.Button) {watch(club)}.padding(vertical=12.dp,horizontal=4.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(9.dp)) {
                        MobileTeamLogoRP277(club.logo,club.name,62.dp)
                        Text(club.short,color=MobileLookRP274.ink,fontSize=14.sp,fontWeight=FontWeight.Medium,maxLines=1,overflow=TextOverflow.Ellipsis)
                    }
                }
                repeat(3-row.size) {Spacer(Modifier.weight(1f))}
            }
        }
}

@Composable
private fun MobileLeagueDataRP133(league:String,tab:String,side:Dp,bottom:Dp) {
    val context=LocalContext.current.applicationContext
    var groups by remember(league,tab) {mutableStateOf<List<StandingGroupRP120>>(emptyList())}
    var leaders by remember(league,tab) {mutableStateOf<List<SportsLeadersRP121>>(emptyList())}
    var players by remember(league,tab) {mutableStateOf<List<SportsPersonRP121>>(emptyList())}
    var busy by remember(league,tab) {mutableStateOf(true)}
    var message by remember(league,tab) {mutableStateOf("")}
    LaunchedEffect(league,tab) {
        busy=true
        try {when(tab) {
            "Table"->groups=StandingsRP120.load(context,league,SportsBrowseRepositoryRP121.season(league)).first
            "Stats"->leaders=SportsBrowseRepositoryRP121.leaders(context,league).rows
            else->players=SportsBrowseRepositoryRP121.players(context,league).rows
        }} catch(e:CancellationException) {throw e} catch(e:Exception) {message=e.message.orEmpty()}
        finally {busy=false}
    }
    MobileLeagueListRP277(groups,leaders,players,busy,message,side,bottom)
}

@Composable
internal fun MobileLeagueListRP277(groups:List<StandingGroupRP120>,leaders:List<SportsLeadersRP121>,players:List<SportsPersonRP121>,busy:Boolean,message:String,side:Dp,bottom:Dp) {
    if(side>20.dp && mobileSplitRP281()) {
        // Whole tables side by side: a table never breaks between columns.
        LazyVerticalGrid(GridCells.Fixed(2),Modifier.fillMaxSize(),contentPadding=PaddingValues(start=side-20.dp,end=side-20.dp,bottom=bottom)) {
            if(busy) item(span={GridItemSpan(2)}) {MobileNoteRP276(tr("Cargando…","Loading…"),Modifier.padding(horizontal=20.dp))}
            if(message.isNotEmpty()) item(span={GridItemSpan(2)}) {MobileNoteRP276(message,Modifier.padding(horizontal=20.dp))}
            else if(!busy && groups.isEmpty() && leaders.isEmpty() && players.isEmpty()) item(span={GridItemSpan(2)}) {MobileNoteRP276(tr("Aún no hay datos de esta temporada.","No data for this season yet."),Modifier.padding(horizontal=20.dp))}
            gridItems(groups,span={GridItemSpan(if(groups.size==1) 2 else 1)}) {group->Column {
                val sizes=MobileLiveFormatRP277.columns(group)
                MobileLiveHeadingRP277(group.title,20.dp);MobileStandingHeadRP277(group.columns,sizes,20.dp)
                group.rows.forEach {MobileStandingRowRP277(it,sizes,20.dp)}
            }}
            gridItems(leaders) {leader->Column {
                MobileLiveHeadingRP277(leader.title,20.dp)
                leader.rows.forEach {MobileSportPersonRP277(it.person,it.value,it.rank,20.dp)}
            }}
            gridItems(players,key={it.id}) {person->MobileSportPersonRP277(person,person.position,"",20.dp)}
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(),contentPadding=PaddingValues(bottom=bottom)) {
        if(busy) item {MobileNoteRP276(tr("Cargando…","Loading…"),Modifier.padding(horizontal=side))}
        if(message.isNotEmpty()) item {MobileNoteRP276(message,Modifier.padding(horizontal=side))}
        else if(!busy && groups.isEmpty() && leaders.isEmpty() && players.isEmpty()) item {MobileNoteRP276(tr("Aún no hay datos de esta temporada.","No data for this season yet."),Modifier.padding(horizontal=side))}
        groups.forEach {group->
            val sizes=MobileLiveFormatRP277.columns(group)
            item {MobileLiveHeadingRP277(group.title,side)}
            item {MobileStandingHeadRP277(group.columns,sizes,side)}
            items(group.rows,key={group.title+it.id}) {row->MobileStandingRowRP277(row,sizes,side)}
        }
        leaders.forEach {leader->
            item {MobileLiveHeadingRP277(leader.title,side)}
            items(leader.rows,key={leader.key+it.person.id}) {row->MobileSportPersonRP277(row.person,row.value,row.rank,side)}
        }
        items(players,key={it.id}) {person->MobileSportPersonRP277(person,person.position,"",side)}
    }
}