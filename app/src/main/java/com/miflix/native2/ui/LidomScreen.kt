@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.miflix.native2.ui
import androidx.compose.foundation.clickable

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.border
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.miflix.native2.data.*
import com.miflix.native2.model.MediaSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
internal fun LidomScreen(state:AppState) {
    val context=LocalContext.current
    val owner="${state.session?.userId ?: "local"}:${state.activeProfile.id}"
    val repo=remember(owner) {LidomRepository(context,owner)}
    val scope=rememberCoroutineScope()
    var revision by remember {mutableIntStateOf(0)}
    var refresh by remember {mutableIntStateOf(0)}
    var date by remember {mutableStateOf(LidomRepository.today())}
    var games by remember {mutableStateOf<List<LidomGame>>(emptyList())}
    var loading by remember {mutableStateOf(false)}
    var message by remember {mutableStateOf("")}
    var onlyFavorites by remember(owner) {mutableStateOf(false)}
    val grid=androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    var configure by remember(owner) {mutableStateOf(state.lidomConfigure)}
    var team by remember(owner) {mutableStateOf(repo.team(state.lidomTeamId).takeIf {state.lidomShowSources})}
    var autoMatchRP301 by remember(owner) {mutableStateOf<LidomMatchRP301?>(null)}
    LaunchedEffect(Unit) {state.lidomShowSources=false;state.lidomConfigure=false}
    LaunchedEffect(date,refresh) {
        loading=true;message=""
        try {games=repo.games(date)} catch(e:CancellationException) {throw e} catch(_:Exception) {games=emptyList();message=tr("Calendario no disponible. Los equipos y sus fuentes siguen disponibles.","Schedule unavailable. Teams and sources remain available.")}
        finally {loading=false}
    }
    BackHandler {state.screen=com.miflix.native2.ui.Screen.LIVE_TV}
    AppShell(state,Screen.LIVE_TV,{state.screen=it}) {
        LazyVerticalGrid(GridCells.Adaptive(240.dp),Modifier.fillMaxSize().padding(horizontal=tvMarginRP286(32.dp)).smoothVerticalDpad { !grid.isScrollInProgress },state=grid,contentPadding=PaddingValues(vertical=18.dp),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            item(span={GridItemSpan(maxLineSpan)}) {Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(tr("DEPORTES BRUNIO","BRUNIO SPORTS"),color=Accent,fontSize=13.sp,fontWeight=FontWeight.Bold)
                Text("LIDOM 2026–27",color=Color.White,fontSize=32.sp,fontWeight=FontWeight.Black)
                Text(tr("6 equipos · Fuentes por equipo y partido","6 teams · Sources by team and game"),color=Muted,fontSize=14.sp)
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    FocusButton(if(onlyFavorites) tr("Todos los equipos","All teams") else tr("★ Favoritos","★ Favorites")) {onlyFavorites=!onlyFavorites}
                    FocusButton(tr("Actualizar partidos","Refresh games")) {refresh++}
                    FocusButton(tr("Fijar marcador en vivo","PIN Live score")) {state.showLiveScoresRP11=true}
                    FocusButton(tr("Pantalla dividida","SplitScreen")) {
                        state.launch {
                            state.leaveWatchParty()
                            state.miniPlayer=false;state.playerRequest=null
                            state.multiViewRequests.clear();state.screen=Screen.MULTIVIEW
                        }
                    }
                    FocusButton(tr("Configurar fuentes","Source settings")) {configure=true}
                    FocusButton(tr("Volver","Back")) {state.screen=Screen.LIVE_TV}
                }
            }}
            item(span={GridItemSpan(maxLineSpan)}) {Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(tr("Partidos","Games")+" · "+date+" · AST",color=Color.White,fontSize=20.sp,fontWeight=tvHeadRP287)
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    FocusButton("‹ "+tr("Anterior","Previous")) {date=lidomMoveDate(date,-1)}
                    FocusButton(tr("Hoy","Today")) {date=LidomRepository.today()}
                    FocusButton(tr("Siguiente","Next")+" ›") {date=lidomMoveDate(date,1)}
                }
                if(loading) Text(tr("Cargando calendario…","Loading schedule…"),color=Muted)
                if(message.isNotBlank()) Text(noticeRP264(message),color=Muted)
                if(!loading && message.isBlank() && games.isEmpty()) Text(tr("No hay partidos publicados para esta fecha.","No published games for this date."),color=Muted)
                Text(tr("Los juegos en vivo buscan primero una transmisión de YouTube de ambos equipos.","Live games look for a YouTube broadcast from both teams first."),color=Muted,fontSize=12.sp)
            }}
            gridItems(games,key={"game:${it.id}"},span={GridItemSpan(maxLineSpan)}) {game ->
                LidomGameCard(game) {autoMatchRP301=game.liveMatchRP301();team=game.home;state.lidomTeamId=game.home.id}
            }
            val visible=revision.let {repo.teams.filter {!onlyFavorites || repo.favorite(it.id)}}
            if(visible.isEmpty()) item(span={GridItemSpan(maxLineSpan)}) {Text(tr("Agrega equipos a favoritos.","Add teams to favorites."),color=Muted)}
            gridItems(visible,key={it.id}) {club ->
                Column(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(20.dp)).padding(16.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    val drawable=context.resources.getIdentifier(club.logo,"drawable",context.packageName)
                    if(drawable!=0) Image(painterResource(drawable),club.name,Modifier.size(82.dp))
                    Text(club.short,color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold)
                    FocusButton(tr("Ver fuentes","Choose source"),modifier=Modifier.fillMaxWidth(),primary=true,onLongClick={repo.toggleFavorite(club.id);revision++}) {autoMatchRP301=null;team=club;state.lidomTeamId=club.id}
                    FocusButton(if(repo.favorite(club.id)) tr("★ Quitar favorito","★ Remove favorite") else tr("☆ Agregar favorito","☆ Add to favorites"),modifier=Modifier.fillMaxWidth()) {repo.toggleFavorite(club.id);revision++}
                }
            }
        }
    }
    key(owner) {
    team?.let {club -> LidomSourcesSheet(state,repo,club,{team=null;autoMatchRP301=null},{team=null;autoMatchRP301=null;configure=true},autoMatchRP301=autoMatchRP301)}
    if(configure) LidomSourcesSettings(repo,state.lidomTeamId,{configure=false;revision++})
    }
}

@Composable
private fun LidomGameCard(game:LidomGame,onClick:()->Unit) {
    var focused by remember(game.id) {mutableStateOf(false)}
    Column(Modifier.fillMaxWidth().onFocusChanged {focused=it.isFocused}.tvClick(onClick).clickable(onClick=onClick)
        .background(GlassActionBrushRP108(focused),RoundedCornerShape(20.dp))
        .border(if(focused) 2.dp else 1.dp,if(focused) TvInkRP287 else PanelBorder,RoundedCornerShape(20.dp))
        .padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)) {
            LidomGameTeam(game.away,Modifier.weight(1f))
            Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(game.time.ifBlank {tr("Hora por confirmar","Time TBD")},color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
                Text("AST · UTC−4",color=Muted,fontSize=12.sp)
                Text("VS",color=Accent,fontSize=14.sp,fontWeight=FontWeight.Bold)
            }
            LidomGameTeam(game.home,Modifier.weight(1f))
        }
        Text(tr("Transmisión anunciada: ","Listed broadcast: ")+
            game.broadcasts.joinToString(" · ").ifBlank {tr("Por confirmar","To be confirmed")},color=Color.White,fontSize=15.sp)
        Text(game.status+" · "+tr("Seleccionar fuentes del equipo local","Select home team sources"),color=Muted,fontSize=12.sp)
        if(game.broadcasts.any {it.contains("MLB.TV",ignoreCase=true)})
            Text(tr("MLB.TV puede requerir suscripción y abrirse en su plataforma oficial.","MLB.TV may require a subscription and playback on its official platform."),color=Muted,fontSize=12.sp)
    }
}

@Composable
private fun LidomGameTeam(team:LidomTeam,modifier:Modifier) {
    val context=LocalContext.current
    val drawable=remember(team.logo) {context.resources.getIdentifier(team.logo,"drawable",context.packageName)}
    Column(modifier,horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)) {
        if(drawable!=0) Image(painterResource(drawable),team.name,Modifier.size(64.dp))
        Text(team.short,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
    }
}

private fun lidomMoveDate(value:String,days:Int):String {
    val f=java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.US).apply {timeZone=java.util.TimeZone.getTimeZone("America/Santo_Domingo")}
    val c=java.util.Calendar.getInstance(f.timeZone).apply {time=f.parse(value) ?: java.util.Date();add(java.util.Calendar.DATE,days)}
    return f.format(c.time)
}

@Composable
internal fun LidomSourcesSheet(state:AppState,repo:LidomRepository,team:LidomTeam,close:()->Unit,settings:()->Unit,onSplitSelect:((PlayerRequest)->Unit)?=null,autoMatchRP301:LidomMatchRP301?=null) {
    var splitMode by remember {mutableStateOf(false)}
    var showYoutubeQRRP61 by remember(team.id) {mutableStateOf(false)}
    var sourceRevisionRP61 by remember(team.id) {mutableIntStateOf(0)}
    val savedSourcesRP61=remember(team.id,repo,sourceRevisionRP61,autoMatchRP301?.id) {(repo.sources(team.id)+autoMatchRP301?.away?.takeIf {it.id!=team.id}?.let {repo.sources(it.id)}.orEmpty()).distinctBy {it.id}.sortedBy {if(it.kind=="YOUTUBE") 0 else 1}}
    val scope=rememberCoroutineScope();var busy by remember {mutableStateOf(autoMatchRP301!=null)};var error by remember {mutableStateOf("")};var autoMissRP301 by remember {mutableStateOf(false)}
    var youtube by remember {mutableStateOf<LidomSource?>(null)}
    var video by remember {mutableStateOf<Pair<PlayerRequest, String>?>(null)}
    fun requestFor(source:LidomSource,stream:com.miflix.native2.model.StreamChoice): PlayerRequest {
        val item=MediaSummary(team.mlb,"live",autoMatchRP301?.let {it.away.short+" vs "+it.home.short} ?: (team.name+" · "+source.name),tr("Transmisión seleccionada por el usuario. La programación puede variar.","User-selected broadcast. Programming may vary."),null,null,0.0,"LIDOM")
        return PlayerRequest(item,stream,0,0,0,true,"lidom:${source.team}:${source.id}","lidom",liveType=if(source.kind=="YOUTUBE") "youtube" else "tv",liveMime=if(source.kind=="DASH") "application/dash+xml" else if(source.kind=="HLS") "application/x-mpegURL" else "",lidomTeam=source.team,lidomSource=source.id,returnScreen=Screen.LIDOM)
    }
    fun play(request: PlayerRequest, split: Boolean = splitMode) {
        state.lidomTeamId=team.id;state.lidomShowSources=false
        if(onSplitSelect!=null) onSplitSelect(request)
        else if(split) state.launch {state.leaveWatchParty();state.beginMultiView(request)}
        else state.openLivePlayer(request)
        close()
    }
    fun playYoutube(source: LidomSource, id: String) {
        val request = requestFor(source, com.miflix.native2.model.StreamChoice(
            "YouTube", "https://www.youtube.com/watch?v=$id", source.name, addonName = "LIDOM"
        ))
        if (onSplitSelect != null || splitMode) play(request)
        else video = request to id
    }
    LaunchedEffect(autoMatchRP301?.id,repo) {
        val match=autoMatchRP301 ?: return@LaunchedEffect
        busy=true;autoMissRP301=false
        try {
            val found=repo.verifiedMatchLiveRP301(match)
            if(found!=null) playYoutube(found.first,found.second.id) else autoMissRP301=true
        } catch(e:CancellationException) {throw e}
        catch(_:Exception) {autoMissRP301=true}
        finally {busy=false}
    }
    PlayerSideSheet(team.name+" · "+tr("Fuentes","Sources"),close) {
        if(autoMissRP301) item {Text(tr("No encontramos un directo confirmado de este juego en YouTube. Elige otra transmisión.","No verified YouTube live stream for this game. Choose another broadcast."),color=Muted)}

        if(onSplitSelect==null) item {
            FocusButton(if(splitMode) tr("Pantalla dividida activada · elige una fuente","SplitScreen on · choose a source") else tr("Abrir en pantalla dividida","Open in SplitScreen"),primary=splitMode) {if(!busy) splitMode=!splitMode}
        }
        item {
            FocusButton(tr("Actualizar YouTube / fuente por QR","Update YouTube / source by QR"),modifier=Modifier.fillMaxWidth()) {showYoutubeQRRP61=true}
        }
        val sources=savedSourcesRP61
        if(sources.isEmpty()) item {Text(tr("No hay fuentes. Agrega una en configuración.","No sources. Add one in settings."),color=Muted)}
        items(sources,key={it.id}) {source ->
            FocusButton(source.name+(if(repo.last(source.team)==source.id) " · ✓ "+tr("Última funcional","Last working") else ""),modifier=Modifier.fillMaxWidth(),) {
                if(!busy) {
                    error=""
                    if(source.kind=="YOUTUBE") {
                        val id=LidomRepository.youtubeId(source.url)
                        when {
                            id != null -> playYoutube(source, id)
                            !LidomRepository.youtubeChannel(source.url) -> youtube = source
                            else -> scope.launch {
                                busy = true
                                try {
                                    val live = repo.verifiedLive(source)
                                    if (live != null) playYoutube(source, live.id)
                                    else error = tr(
                                        "No se encontró un directo del equipo en los canales configurados.",
                                        "No active stream for this team was found on the configured channels."
                                    )
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                    error = tr(
                                        "No se pudo consultar el canal de YouTube. Intenta de nuevo.",
                                        "Could not check the YouTube channel. Try again."
                                    )
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    }
                    else scope.launch {busy=true;try {
                        val streams=repo.resolve(source,state.calendarLiveManifest("nauta"))
                        val first=streams.firstOrNull()
                        if(first!=null) play(requestFor(source,first))
                        else error=tr("No se encontró una señal compatible en tus canales. Agrega una URL autorizada en configuración o elige otra fuente.","No compatible signal found in your channels. Add an authorized URL in settings or try another source.")
                    } catch(e:CancellationException) {throw e} catch(_:Exception) {error=tr("No se pudo cargar. Prueba otra fuente.","Could not load. Try another source.")} finally {busy=false}}
                }
            }
            Text(source.note,color=Muted,fontSize=11.sp)
        }
        if(busy) item {Text(if(autoMatchRP301!=null) tr("Buscando el juego en YouTube…","Finding the game on YouTube…") else tr("Comprobando opciones…","Checking options…"),color=Muted)}
        if(error.isNotBlank()) item {Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {Text(noticeRP264(error),color=Color(0xFFFFC6C6));FocusButton(tr("Cerrar","Dismiss")) {error=""}}}
        item {FocusButton(tr("Agregar / editar fuentes","Add / edit sources"),modifier=Modifier.fillMaxWidth(),onClick=settings)}
    }
    if(showYoutubeQRRP61) LidomYoutubeQRSheetRP61(state,repo,team,{sourceRevisionRP61++}) {showYoutubeQRRP61=false}
    youtube?.let {source -> LidomYoutubeChooser(repo,source,onPlay={id ->
        youtube=null
        playYoutube(source, id)
    },close={youtube=null})}
    video?.let { (request, id) ->
        DisposableEffect(state) {
            state.lidomYoutubePlayerOpen = true
            onDispose { state.lidomYoutubePlayerOpen = false }
        }
        NativeYoutubeRP200(id, caption=team.name+" · LIVE",
            onWorking={repo.working(request.lidomTeam,request.lidomSource,id)},close={video=null},preview=false,
            onSplitView=if (state.kidsMode) null else {
                { video=null; play(request, split=true) }
            })
    }
}

@Composable
internal fun LidomSourcesSettings(repo:LidomRepository,initialTeam:String,close:()->Unit) {
    var team by remember {mutableStateOf(repo.team(initialTeam) ?: repo.teams.first())};var revision by remember {mutableIntStateOf(0)}
    var editing by remember {mutableStateOf<LidomSource?>(null)}
    PlayerSideSheet(tr("LIDOM · Configuración","LIDOM · Source settings"),close) {
        item {Text(tr("URLs guardadas solo para este perfil en esta TV. Agrega señales que estés autorizado a reproducir.","URLs are stored for this profile on this TV. Add streams you are authorized to play."),color=Muted,fontSize=13.sp)}
        items(repo.teams,key={"team:${it.id}"}) {club ->FocusButton((if(team.id==club.id) "✓ " else "")+club.short) {team=club}}
        item {Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {Text(team.name,color=Color.White,fontSize=21.sp,fontWeight=tvHeadRP287);FocusButton(tr("+ Agregar fuente","+ Add source")) {editing=LidomSource(UUID.randomUUID().toString(),team.id,"","HLS","")}}}
        items(repo.sources(team.id),key={it.id+revision}) {source ->
            Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {
            Text(source.name+" · "+source.kind,color=Color.White,fontSize=16.sp)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(14.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                FocusButton(tr("Editar","Edit")) {editing=source}
                FocusButton(tr("Eliminar","Delete"),destructive=true) {repo.delete(source);revision++}
            }}
        }
    }
    editing?.let {source -> LidomSourceEditor(repo,source,close={editing=null;revision++})}
}

@Composable
private fun LidomSourceEditor(repo:LidomRepository,source:LidomSource,close:()->Unit) {
    var name by remember {mutableStateOf(source.name)};var url by remember {mutableStateOf(source.url)};var kind by remember {mutableStateOf(source.kind)};var error by remember {mutableStateOf("")}
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        LazyColumn(Modifier.consumeOpeningPress().widthIn(max=620.dp).fillMaxWidth(.8f).heightIn(max=490.dp).background(Panel,RoundedCornerShape(20.dp)).padding(22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            item {Text(tr("Fuente autorizada","Authorized source"),color=Color.White,fontSize=22.sp,fontWeight=tvHeadRP287)}
            item {NativeTextField(name,{name=it},tr("Nombre","Name"),modifier=Modifier.fillMaxWidth())}
            item {Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {(listOf("YOUTUBE","HLS","DASH")+if(source.aliases.isNotEmpty()) listOf("TV") else emptyList()).forEach {type ->FocusButton(type,primary=kind==type) {kind=type}}}}
            item {NativeTextField(url,{url=it},"URL",modifier=Modifier.fillMaxWidth())}
            if(error.isNotBlank()) item {Text(noticeRP264(error),color=Color(0xFFFFC6C6))}
            item {FocusButton(tr("Guardar","Save")) {try {repo.save(source.copy(name=name.trim(),url=url.trim(),kind=kind));close()} catch(e:Exception) {error=e.message.orEmpty()}}}
            item {FocusButton(tr("Cancelar","Cancel"),onClick=close)}
        }
    }
}


@Composable
internal fun LidomMultiViewPickerRP9(state:AppState,initialTeam:String="",select:(PlayerRequest)->Unit,close:()->Unit,autoMatchRP301:LidomMatchRP301?=null,normalTvRP301:Boolean=false) {
    val context=LocalContext.current
    val owner="${state.session?.userId ?: "local"}:${state.activeProfile.id}"
    val repo=remember(owner) {LidomRepository(context,owner)}
    var team by remember(owner,initialTeam) {mutableStateOf(repo.team(initialTeam))}
    var configuring by remember {mutableStateOf(false)}
    if(configuring) LidomSourcesSettings(repo,team?.id.orEmpty(),{configuring=false})
    else if(team==null) PlayerSideSheet(tr("Pantalla dividida · equipos LIDOM","SplitScreen · LIDOM teams"),close) {
        item {Text(tr("Elige el equipo y después la transmisión que quieres añadir.","Choose a team, then the broadcast to add."),color=Muted)}
        items(repo.teams,key={it.id}) {club ->FocusButton(club.name,modifier=Modifier.fillMaxWidth()) {team=club}}
    }
    else LidomSourcesSheet(state,repo,team!!,close,{configuring=true},onSplitSelect=if(normalTvRP301) null else select,autoMatchRP301=autoMatchRP301)
}
