@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class,androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.miflix.native2.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.data.AbsoluteEpisodeRP102
import com.miflix.native2.data.SocialPerson
import com.miflix.native2.model.*

internal object MobileDetailFormatRP275 {
    fun meta(item:MediaSummary,detail:MediaDetails?)=listOf(detail?.genres?.firstOrNull().orEmpty(),item.year,detail?.runtimeText.orEmpty(),
        if(item.rating>0) "★ "+String.format(java.util.Locale.US,"%.1f",item.rating) else "").filter {it.isNotBlank()}.joinToString("  ·  ")
    /** Started and not finished. The app counts 96% as watched everywhere. */
    fun unfinished(progress:PlaybackProgress?)=progress!=null && progress.percent>0 && progress.percent<96.0
    fun playLabel(series:Boolean,progress:PlaybackProgress?,season:Int,episode:Int):String {
        val code=if(series && (progress?.episode ?: 0)>0) " "+tr("T","S")+season+" E"+episode else ""
        return (if(unfinished(progress)) tr("Continuar","Continue") else tr("Reproducir","Play"))+code
    }
    fun episodeProgress(all:Map<String,PlaybackProgress>,cloudId:String,ep:EpisodeSummary)=
        all["$cloudId:s${ep.season}e${ep.episode}"] ?: all[cloudId]?.takeIf {it.season==ep.season && it.episode==ep.episode}
    fun number(ep:EpisodeSummary)=ep.absoluteEpisodeRP102.takeIf {it>0} ?: ep.displayEpisode
}

@Composable
internal fun MobileDetailsRP133(state:AppState) {
    val item=state.selected ?: return
    val detail=state.details
    val series=item.type=="series"
    val absolute=AbsoluteEpisodeRP102.enabled(item.id)
    val resume=state.progress[item.cloudId]
    var sheet by remember(item.cloudId) {mutableStateOf("")}
    var episodeMenu by remember(item.cloudId) {mutableStateOf<EpisodeSummary?>(null)}
    var person by remember(item.cloudId) {mutableStateOf<CastMember?>(null)}
    var friends by remember(item.cloudId) {mutableStateOf<List<SocialPerson>>(emptyList())}
    var tab by rememberSaveable(item.cloudId) {mutableStateOf("episodes")}
    val externalAllowed=!state.kidsMode && !state.selectedUpcoming
    var externalRequest by remember(item.cloudId,state.localExtrasScope()) {mutableStateOf<MobileExternalRequest?>(null)}
    fun external(externalPlayer:Boolean,ep:EpisodeSummary?=null) {
        if(!externalAllowed) return
        val target=ep ?: if(series) state.episodes.firstOrNull {it.season==(resume?.season ?: 1) && it.episode==(resume?.episode ?: 1)} else null
        externalRequest=MobileExternalRequest(externalPlayer,com.miflix.native2.data.MobileExternalPlayback.target(item,target))
    }
    if(externalAllowed) externalRequest?.let {request->MobileExternalPlaybackSheet(state,item,request) {externalRequest=null}}

    LaunchedEffect(item.cloudId,state.watchedFriendsOwnerRP93) {friends=runCatching {state.friendsWhoWatchedRP93(item.cloudId)}.getOrDefault(emptyList())}
    LaunchedEffect(item.cloudId,resume?.season,resume?.episode,(resume?.percent ?: 0.0)>=96.0,detail?.imdbId) {state.refreshPrimaryEpisodeRP292(item)}
    val warmup=state.detailsWarmupKeyRP90(item)
    LaunchedEffect(warmup) {if(warmup!=null) state.prefetchDetailsRP90(item,warmup)}
    DisposableEffect(warmup) {onDispose {state.endVideoWarmupRP91(warmup)}}
    DisposableEffect(item.cloudId) {onDispose {state.leaveDetailsWarmupRP90(item.cloudId)}}

    person?.let {MobileFilmographyRP141(state,it) {person=null}}
    LaunchedEffect(sheet) {if(sheet=="external-player" || sheet=="external-share") {external(sheet=="external-player");sheet=""}}
    when(sheet) {
        "rate"->MobileRatingRP164(state,item) {sheet=""}
        "collection"->MobileCollectionsRP204(state,adding=item) {sheet=""}
        "friends"->MobileSheetRP274(tr("Amigos que ya la vieron","Friends who watched"),{sheet=""}) {
            friends.forEach {friend->Row(Modifier.padding(horizontal=20.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                ProfileAvatar(Profile(friend.id,friend.nickname,friend.avatar),Modifier.size(42.dp));Text(friend.nickname,color=Color.White,fontSize=16.sp)
            }}
        }
        "seasons"->MobileSheetRP274(tr("Temporadas","Seasons"),{sheet=""}) {
            (1..(detail?.seasonCount ?: 1).coerceAtLeast(1)).forEach {season->
                MobileSheetRowRP274(tr("Temporada ","Season ")+season,if(season==state.currentSeason) "check" else null) {sheet="";state.launch {state.loadSeason(season)}}
            }
        }
        "more"->MobileSheetRP274(item.title,{sheet=""}) {
            if(!state.easyModeRP79) {
                // Series open the sources of the episode being watched, or the first one listed.
                val target=if(series) state.episodes.firstOrNull {it.season==resume?.season && it.episode==resume.episode} ?: state.episodes.firstOrNull() else null
                MobileSheetRowRP274(tr("Fuentes","Sources"),"link",target?.let {tr("T","S")+it.displaySeason+" E"+MobileDetailFormatRP275.number(it)}) {
                    sheet="";state.launch {if(series) target?.let {state.chooseEpisodeSources(it)} else state.chooseCurrentSources()}
                }
            }
            if(!state.kidsMode) MobileSheetRowRP274(tr("Puntuar","Rate"),"star",state.ratings[item.cloudId]?.let {"★ $it/10"}) {sheet="rate"}
            MobileSheetRowRP274(tr("Añadir a colección personalizada","Add to custom collection"),"library") {sheet="collection"}
        }
    }
    episodeMenu?.let {ep->MobileSheetRP274("${MobileDetailFormatRP275.number(ep)}. ${ep.title}",{episodeMenu=null}) {
        MobileSheetRowRP274(tr("Reproducir","Play"),"play") {episodeMenu=null;state.launch {state.playEpisode(ep)}}
        MobileSheetRowRP274(tr("Elegir fuente","Choose source"),"link") {episodeMenu=null;state.launch {state.chooseEpisodeSources(ep)}}
        if(externalAllowed) {
            MobileSheetRowRP274(tr("Compartir enlace de reproducción","Share streaming link"),"share") {episodeMenu=null;external(false,ep)}
            MobileSheetRowRP274(tr("Reproducir en reproductor externo","Play on an external player"),"link") {episodeMenu=null;external(true,ep)}
        }
        MobileSheetRowRP274(tr("Marcar visto","Mark watched"),"check") {state.markWatched(item,ep.season,ep.episode);episodeMenu=null}
    }}

    val saved=rememberDownloadsRP291(item.cloudId)
    if(mobileTabletRP280()) {
        MobileTabletDetailRP280(state,item,detail,resume,saved,friends.size,tab,{tab=it},{sheet=it},{episodeMenu=it}) {person=it}
        return
    }
    val width=LocalConfiguration.current.screenWidthDp
    val systemBottom=WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(Modifier.fillMaxSize()) {
        MobileAmbientRP274(item.poster ?: item.backdrop)
        LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentPadding=PaddingValues(bottom=systemBottom+MobileLookRP274.dockSpace+24.dp)) {
            item("hero") {MobileDetailHeroRP275(state,item,detail,friends.size,if(externalAllowed) ({external(false)}) else null) {sheet="friends"}}
            // Actions come before the synopsis: a long text must never push them behind the floating bar.
            item("play") {MobileDetailPlayRP275(state,item,resume,if(externalAllowed) ({external(true)}) else null)}
            item("actions") {MobileDetailActionsRP275(state,item,saved) {sheet="more"}}
            if(item.overview.isNotBlank()) item("synopsis") {MobileDetailSynopsisRP275(item)}
            val cast=detail?.cast.orEmpty()
            if(series) {
                val showCast=tab=="cast" && cast.isNotEmpty()
                item("tabs") {
                    // The season goes to its own line when both do not fit.
                    FlowRow(Modifier.fillMaxWidth().padding(start=20.dp,end=12.dp,top=26.dp,bottom=6.dp),horizontalArrangement=Arrangement.SpaceBetween,itemVerticalAlignment=Alignment.CenterVertically) {
                        Row(Modifier.selectableGroup(),horizontalArrangement=Arrangement.spacedBy(20.dp)) {
                            MobileTextTabRP274(tr("Episodios","Episodes"),!showCast,20.sp) {tab="episodes"}
                            if(cast.isNotEmpty()) MobileTextTabRP274(tr("Reparto","Cast"),showCast,20.sp) {tab="cast"}
                        }
                        if(!showCast) {
                            if(absolute) Text(tr("Serie completa","Complete series"),color=MobileLookRP274.ink,fontSize=15.sp,modifier=Modifier.padding(horizontal=8.dp))
                            else Row(Modifier.heightIn(min=44.dp).clip(CircleShape).clickable(role=Role.Button) {sheet="seasons"}.padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                                Text(tr("Temporada ","Season ")+state.currentSeason,color=Color.White,fontSize=15.sp,fontWeight=FontWeight.Medium,maxLines=1)
                                MobileGlyphRP274("caret",tint=MobileLookRP274.soft,size=17.dp)
                            }
                        }
                    }
                }
                if(showCast) castRP275(cast,width) {person=it}
                else {
                    if(state.episodes.isEmpty() && detail==null) item("episodes-loading") {Text(tr("Cargando episodios…","Loading episodes…"),color=MobileLookRP274.soft,fontSize=14.sp,modifier=Modifier.padding(20.dp))}
                    val columns=if(width>=600) 2 else 1
                    items(state.episodes.chunked(columns),key={row->"${row.first().season}:${row.first().episode}"}) {row->
                        Row(Modifier.padding(horizontal=20.dp).padding(top=8.dp,bottom=16.dp),horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                            row.forEach {ep->MobileEpisodeRP275(state,item,ep,saved,Modifier.weight(1f)) {episodeMenu=ep}}
                            repeat(columns-row.size) {Spacer(Modifier.weight(1f))}
                        }
                    }
                }
            } else if(cast.isNotEmpty()) {
                item("cast-title") {Box(Modifier.padding(top=36.dp,bottom=8.dp)) {MobileHeadingRP274(tr("Reparto","Cast"))}}
                castRP275(cast,width) {person=it}
            }
        }
    }
}

@Composable
private fun MobileDetailHeroRP275(state:AppState,item:MediaSummary,detail:MediaDetails?,friends:Int,shareStreaming:(()->Unit)?,openFriends:()->Unit) {
    val context=LocalContext.current
    val screenHeight=LocalConfiguration.current.screenHeightDp.dp
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide=maxWidth>=600.dp
        val poster=if(wide) null else item.poster
        // Posters carry their own title; the written one stays until the poster is really there.
        var posterReady by remember(poster) {mutableStateOf(false)}
        val height=(if(wide) maxWidth*.56f else maxWidth*1.32f).coerceAtMost(minOf(screenHeight*.62f,screenHeight-180.dp)).coerceAtLeast(180.dp)
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().height(height)) {
                AsyncImage(MobileHomeFormatRP274.largePoster(poster) ?: item.backdrop ?: item.poster,item.title,
                    Modifier.fillMaxSize().mobileFadeRP274(0f to Color.Black,.8f to Color.Black,.88f to Color.Black.copy(alpha=.72f),.95f to Color.Black.copy(alpha=.28f),1f to Color.Transparent).settleRP285(item.cloudId),
                    onSuccess={posterReady=true},contentScale=ContentScale.Crop,alignment=BiasAlignment(0f,.35f))
                Box(Modifier.fillMaxWidth().height(130.dp).background(topShadeRP275))
                if(poster==null || !posterReady) Text(item.title,color=Color.White,fontSize=32.sp,lineHeight=38.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,textAlign=TextAlign.Center,
                    maxLines=3,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.BottomCenter).padding(horizontal=20.dp,vertical=12.dp))
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start=6.dp,end=9.dp,top=6.dp),verticalAlignment=Alignment.CenterVertically) {
                    MobileGlyphButtonRP274("back",tr("Volver","Back")) {state.screen=state.detailsReturnScreen}
                    Spacer(Modifier.weight(1f))
                    if(friends>0) {
                        val label="$friends "+tr("ya la vieron","watched")
                        Row(Modifier.heightIn(min=44.dp).clip(CircleShape).clickable(role=Role.Button,onClick=openFriends).padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                            MobileGlyphRP274("friends",size=20.dp);Text(label,color=Color.White,fontSize=14.sp,fontWeight=FontWeight.Medium,maxLines=1)
                        }
                    }
                    MobileGlyphButtonRP274("share",tr("Compartir","Share")) {shareMobileRP140(context,item,detail?.imdbId,shareStreaming)}
                }
            }
            Text(MobileDetailFormatRP275.meta(item,detail),color=MobileLookRP274.ink,fontSize=14.sp,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(horizontal=20.dp))
        }
    }
}

private val topShadeRP275=Brush.verticalGradient(0f to Color.Black.copy(alpha=.62f),.5f to Color.Black.copy(alpha=.3f),1f to Color.Transparent)

internal fun mobilePlayLabelRP275(state:AppState,item:MediaSummary,resume:PlaybackProgress?):String {
    if(state.selectedUpcoming) return tr("Próximamente","Coming soon")
    val canonical=state.primaryEpisodeRP292(item)
    val target=if(item.type=="series" && canonical!=null) state.tmdb.displayEpisode(item.id,canonical.first,canonical.second) else 1 to 1
    if(item.type=="series" && (resume?.percent ?: 0.0)>=96.0 && canonical!=null) return tr("Reproducir T","Play S")+"${target.first} E${target.second}"
    return MobileDetailFormatRP275.playLabel(item.type=="series",resume,target.first,target.second)
}

@Composable
private fun MobileDetailPlayRP275(state:AppState,item:MediaSummary,resume:PlaybackProgress?,longPlay:(()->Unit)?) {
    Column(Modifier.fillMaxWidth().wrapContentWidth().widthIn(max=460.dp).padding(horizontal=20.dp).padding(top=16.dp)) {
        MobilePillRP274(mobilePlayLabelRP275(state,item,resume),
            Modifier.fillMaxWidth(),if(state.selectedUpcoming) null else "play",enabled=!state.selectedUpcoming,onLongClick=longPlay) {state.launch {playSelectedRP275(state,item)}}
        if(resume!=null && MobileDetailFormatRP275.unfinished(resume)) Row(Modifier.padding(top=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            MobileProgressRP274(resume.percent,Modifier.weight(1f))
            MobileHomeFormatRP274.minutesLeft(resume)?.let {Text(tr("Quedan $it min","$it min left"),color=MobileLookRP274.soft,fontSize=13.sp,maxLines=1)}
        }
    }
}

@Composable
internal fun MobileDetailSynopsisRP275(item:MediaSummary,margin:Dp=20.dp) {
    var expanded by rememberSaveable(item.cloudId) {mutableStateOf(false)}
    var clipped by remember(item.cloudId) {mutableStateOf(false)}
    Column(Modifier.fillMaxWidth().padding(horizontal=margin).padding(top=12.dp).clickable(enabled=clipped || expanded) {expanded=!expanded}) {
        Text(item.overview,color=MobileLookRP274.ink,fontSize=15.sp,lineHeight=22.sp,maxLines=if(expanded) Int.MAX_VALUE else 4,overflow=TextOverflow.Ellipsis,onTextLayout={if(!expanded) clipped=it.hasVisualOverflow})
        if(clipped || expanded) Text(if(expanded) tr("Leer menos","Read less") else tr("Leer más","Read more"),color=Color.White,fontSize=14.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(vertical=8.dp))
    }
}

@Composable
private fun MobileDetailActionsRP275(state:AppState,item:MediaSummary,downloads:State<List<MobileDownloadEntryRP134>?>,more:()->Unit) {
    val context=LocalContext.current
    val saved=item.cloudId in state.favorites
    val series=item.type=="series"
    val mark=mobileTitleMarkRP291(state,item,downloads.value.orEmpty())
    Column(Modifier.fillMaxWidth().wrapContentWidth().widthIn(max=460.dp)) {
        Row(Modifier.fillMaxWidth().padding(horizontal=8.dp).padding(top=8.dp)) {
            MobileDetailActionRP275(if(saved) "check" else "plus",tr("Mi lista","My list"),if(saved) tr("Quitar de Mi lista","Remove from My list") else tr("Añadir a Mi lista","Add to My list")) {state.toggleFavorite(item)}
            if(!state.kidsMode) {
                // For series this saves the whole selected season, so the button says which one.
                val label=DownloadMarksRP291.word(mark) ?: tr("Descargar","Download")+if(series) " "+tr("T","S")+state.currentSeason else ""
                MobileDetailActionRP275("download",label,if(mark.held) tr("Ver descarga","View download") else if(series) tr("Descargar temporada seleccionada","Download selected season") else tr("Descargar película","Download movie"),
                    enabled=mark.held || (!state.mobileDownloadBusyRP134 && !state.selectedUpcoming),mark=mark) {if(mark.held) state.screen=Screen.DOWNLOADS else state.launch {if(series) state.downloadMobileSeasonRP134() else state.downloadMobileItemRP134(item)}}
            }
            MobileDetailActionRP275("trailer",tr("Tráiler","Trailer"),tr("Ver tráiler","Watch trailer")) {state.launch {openTrailerRP274(state,context,item)}}
            if(!state.kidsMode && !state.easyModeRP79) MobileDetailActionRP275("friends","Party",tr("Crear Watch Party","Create Watch Party")) {state.launch {if(state.createWatchParty(true)!=null) state.screen=Screen.WATCH_PARTY}}
            MobileDetailActionRP275("more",tr("Más","More"),tr("Más opciones","More options"),click=more)
        }
        if(!state.kidsMode) MobileDownloadLineRP291(mark,series,downloads.value.orEmpty().count {it.uri!=null},Modifier.align(Alignment.CenterHorizontally).padding(horizontal=20.dp).padding(top=6.dp))
        if(!state.kidsMode && state.mobileDownloadStatusRP134.isNotBlank()) Text(state.mobileDownloadStatusRP134,color=MobileLookRP274.soft,fontSize=13.sp,textAlign=TextAlign.Center,modifier=Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=6.dp))
    }
}

@Composable
private fun RowScope.MobileDetailActionRP275(icon:String,label:String,description:String,enabled:Boolean=true,mark:DownloadMarkRP291?=null,click:()->Unit) {
    // Five labels share the row: on narrow phones a larger system font would split the words.
    val scale=LocalDensity.current.fontScale
    val size=if(LocalConfiguration.current.screenWidthDp<360 && scale>1.05f) 12.sp*(1.05f/scale) else 12.sp
    Column(Modifier.weight(1f).heightIn(min=64.dp).clip(RoundedCornerShape(14.dp)).clickable(enabled=enabled,role=Role.Button,onClick=click)
        .semantics(mergeDescendants=true) {contentDescription=description}.alpha(if(enabled) 1f else .4f).padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)) {
        if(mark!=null) MobileDownloadGlyphRP291(mark) else MobileGlyphRP274(icon)
        Text(label,color=MobileLookRP274.ink,fontSize=size,lineHeight=size*1.25f,fontWeight=FontWeight.Medium,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis)
    }
}

internal fun mobileTitleMarkRP291(state:AppState,item:MediaSummary,downloads:List<MobileDownloadEntryRP134>):DownloadMarkRP291 {
    if(item.type!="series") return DownloadMarksRP291.mark(downloads)
    val today=java.time.LocalDate.now().toString()
    // The button saves the released episodes of the open season, so that is what "complete" means.
    val expected=state.episodes.count {it.season==state.currentSeason && MobileTabletRP280.released(it,today)}
    return DownloadMarksRP291.mark(downloads.filter {it.season==state.currentSeason},expected.coerceAtLeast(1))
}

internal fun mobileEpisodeMarkRP291(downloads:List<MobileDownloadEntryRP134>?,ep:EpisodeSummary)=
    DownloadMarksRP291.mark(downloads?.firstOrNull {it.season==ep.season && it.episode==ep.episode})

@Composable
private fun MobileEpisodeRP275(state:AppState,item:MediaSummary,ep:EpisodeSummary,downloads:State<List<MobileDownloadEntryRP134>?>,modifier:Modifier,menu:()->Unit) {
    val mark by remember(downloads,ep.season,ep.episode) {derivedStateOf {mobileEpisodeMarkRP291(downloads.value,ep)}}
    val shape=RoundedCornerShape(14.dp)
    val watched=state.episodeWatched(item,ep)
    val progress=MobileDetailFormatRP275.episodeProgress(state.progress,item.cloudId,ep).takeIf {!watched && MobileDetailFormatRP275.unfinished(it)}
    val left=MobileHomeFormatRP274.minutesLeft(progress)
    Column(modifier.combinedClickable(onClickLabel=tr("Reproducir","Play"),onLongClickLabel=tr("Más opciones","More options"),onClick={state.launch {state.playEpisode(ep)}},onLongClick=menu)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f/9f).clip(shape).background(MobilePanelRP133)) {
            AsyncImage(ep.still,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.62f).background(Brush.verticalGradient(0f to Color.Transparent,.38f to Color.Black.copy(alpha=.29f),.72f to Color.Black.copy(alpha=.64f),1f to Color.Black.copy(alpha=.86f))))
            Row(Modifier.align(Alignment.TopStart).padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                if(watched) Row(Modifier.clip(CircleShape).background(Color.Black.copy(alpha=.62f)).padding(horizontal=10.dp,vertical=5.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    MobileGlyphRP274("check",size=14.dp);Text(tr("Visto","Watched"),color=Color.White,fontSize=12.sp,fontWeight=FontWeight.Medium)
                }
                if(!state.kidsMode) MobileDownloadBadgeRP291(mark)
            }
            Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(44.dp).clip(CircleShape).clickable(role=Role.Button,onClick=menu).semantics {contentDescription=tr("Opciones del episodio ","Options for episode ")+MobileDetailFormatRP275.number(ep)},contentAlignment=Alignment.Center) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(Color.Black.copy(alpha=.5f)),contentAlignment=Alignment.Center) {MobileGlyphRP274("more",size=20.dp)}
            }
            Column(Modifier.align(Alignment.BottomStart).padding(horizontal=16.dp,vertical=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment=Alignment.Bottom,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Text("${MobileDetailFormatRP275.number(ep)}. ${ep.title}",color=Color.White,fontSize=16.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.015).em,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
                    val time=if(left!=null) tr("Quedan $left min","$left min left") else if(ep.runtimeMinutesRP150>0) "${ep.runtimeMinutesRP150} min" else ""
                    if(time.isNotBlank()) Text(time,color=MobileLookRP274.ink,fontSize=13.sp,maxLines=1)
                }
                if(progress!=null) MobileProgressRP274(progress.percent)
            }
            Box(Modifier.matchParentSize().border(1.dp,Color.White.copy(alpha=.09f),shape))
        }
        if(ep.overview.isNotBlank()) Text(ep.overview,color=MobileLookRP274.soft,fontSize=14.sp,lineHeight=20.sp,maxLines=3,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=10.dp))
    }
}

internal fun LazyListScope.castRP275(cast:List<CastMember>,width:Int,margin:Dp=20.dp,open:(CastMember)->Unit) {
    val columns=(width/124).coerceIn(2,7)
    items(cast.chunked(columns)) {row->
        Row(Modifier.padding(horizontal=margin).padding(top=8.dp,bottom=12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            row.forEach {person->
                Column(Modifier.weight(1f).clickable(enabled=person.id>0,role=Role.Button) {open(person)}) {
                    val shape=RoundedCornerShape(12.dp)
                    Box(Modifier.fillMaxWidth().aspectRatio(.8f).clip(shape).background(Color.White.copy(alpha=.07f)).border(1.dp,Color.White.copy(alpha=.09f),shape),contentAlignment=Alignment.Center) {
                        if(person.profile==null) MobileGlyphRP274("friends",tint=MobileLookRP274.soft,size=30.dp)
                        else AsyncImage(person.profile,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                    }
                    Text(person.name,color=Color.White,fontSize=14.sp,lineHeight=18.sp,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=8.dp))
                    if(person.character.isNotBlank()) Text(person.character,color=MobileLookRP274.soft,fontSize=13.sp,lineHeight=17.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                }
            }
            repeat(columns-row.size) {Spacer(Modifier.weight(1f))}
        }
    }
}
