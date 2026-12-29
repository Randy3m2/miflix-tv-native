@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.miflix.native2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.R
import com.miflix.native2.data.CalendarEvent
import com.miflix.native2.data.FriendActivity
import com.miflix.native2.data.FriendRecommendation
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.PlaybackProgress
import com.miflix.native2.model.Profile
import kotlinx.coroutines.delay

/** Headings without a weight of their own are drawn semibold on TV; phones keep theirs. */
internal val tvHeadRP287:FontWeight? get()=if(TvSkinRP287.on) FontWeight.SemiBold else null

@Composable
internal fun TvHeadingRP287(text:String,modifier:Modifier=Modifier) {
    Text(text,modifier,color=Color.White,fontSize=20.sp,lineHeight=25.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,maxLines=1,overflow=TextOverflow.Ellipsis)
}

// ---- Mi lista ----

internal class TvListStateRP287(val series:List<MediaSummary>,val movies:List<MediaSummary>,val all:List<MediaSummary>,val total:Int,val loading:Boolean,val message:String,val notice:String,val empty:String,
    val moreSeries:(()->Unit)?,val moreMovies:(()->Unit)?)

/** The title under the remote fills the page; every saved title is in one row of posters. */
@Composable
internal fun TvMyListRP287(state:AppState,owner:String,rows:TvListStateRP287,order:String,orders:List<Pair<String,String>>,onOrder:(String)->Unit,filtered:Boolean,onFilters:(()->Unit)?,
        onTrakt:()->Unit,onRefresh:()->Unit,onRetry:()->Unit) {
    var tab by rememberSaveable(owner) {mutableStateOf("all")}
    var spot by rememberSaveable(owner) {mutableStateOf<String?>(null)}
    var sorting by remember {mutableStateOf(false)}
    var more by remember {mutableStateOf(false)}
    val titles=when(tab) {"movies"->rows.movies;"series"->rows.series;else->rows.all}
    val loadMore:(()->Unit)?=when(tab) {
        "movies"->rows.moreMovies
        "series"->rows.moreSeries
        else->if(rows.moreMovies==null && rows.moreSeries==null) null else {{rows.moreSeries?.invoke();rows.moreMovies?.invoke()}}
    }
    val picked=titles.firstOrNull {it.cloudId==spot} ?: titles.firstOrNull()
    if(sorting) TvSideRP287(tr("Ordenar","Sort"),{sorting=false},width=340.dp) {first->
        orders.forEach {(id,label)->TvRowRP287(label,if(id==order) Modifier.focusRequester(first) else Modifier,end={ink,_->if(id==order) MobileGlyphRP274("check",tint=ink,size=18.dp)}) {sorting=false;onOrder(id)}}
    }
    if(more) TvSideRP287(tr("Mi lista","My List"),{more=false},width=340.dp) {first->
        TvRowRP287(tr("Actualizar lista","Refresh list"),Modifier.focusRequester(first),lead={ink,_->MobileGlyphRP274("refresh",tint=ink,size=20.dp)}) {more=false;onRefresh()}
        TvRowRP287(tr("Importar de Trakt","Import from Trakt"),lead={ink,_->MobileGlyphRP274("download",tint=ink,size=20.dp)}) {more=false;onTrakt()}
    }
    AppShell(state,Screen.MY_LIST,{state.screen=it},stage={TvStageRP287(picked?.let {it.backdrop ?: it.poster},.7f)}) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val margin=TvLookRP286.margin
            val gap=14.dp
            val cell=(maxWidth-margin*2-gap*6)/7
            Column(Modifier.fillMaxSize().padding(bottom=34.dp),verticalArrangement=Arrangement.Bottom) {
                Column(Modifier.padding(horizontal=margin).widthIn(max=620.dp).focusGroup(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    if(picked==null) {
                        TvTitleRP287(tr("Mi lista","My List"),size=42)
                        TvNoteRP287(if(rows.loading) tr("Cargando tu lista…","Loading your list…") else rows.empty)
                    } else {
                        val progress=state.progress[picked.cloudId]
                        TvTitleRP287(picked.title,size=tvHeroSizeRP287(picked.title)-4,lines=2)
                        val caption=TvLookRP286.resumeCaption(progress,picked.type=="series")
                        if((progress?.percent ?: 0.0) in 1.0..95.0) Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                            MobileProgressRP274(progress?.percent ?: 0.0,Modifier.width(220.dp))
                            if(caption.isNotBlank()) Text(caption,color=Color.White,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium)
                        } else Text(listOf(if(picked.type=="series") tr("Serie","Series") else tr("Película","Movie"),picked.year,if(picked.rating>0) "★ %.1f".format(picked.rating) else "").filter {it.isNotBlank()}.joinToString("  ·  "),
                            color=Color.White,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium)
                        if(picked.overview.isNotBlank()) Text(picked.overview,color=TvLookRP286.ink,fontSize=15.sp,lineHeight=21.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
                        Row(Modifier.padding(top=6.dp)) {
                            TvPillRP286(if((progress?.percent ?: 0.0) in 1.0..95.0) tr("Continuar","Continue") else tr("Ver detalles","View details"),if((progress?.percent ?: 0.0) in 1.0..95.0) "play" else "info",onHold={state.titleActions(picked)}) {state.launch {state.open(picked)}}
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start=margin-14.dp,end=margin-14.dp,top=22.dp,bottom=12.dp),verticalAlignment=Alignment.CenterVertically) {
                    TvTabStripRP287(listOf("all" to tr("Todo","All"),"movies" to tr("Películas","Movies"),"series" to tr("Series","Series")),tab) {tab=it}
                    Text("${titles.size} / ${rows.total}",color=TvSkinRP287.muted,fontSize=14.sp,modifier=Modifier.padding(start=12.dp))
                    Spacer(Modifier.weight(1f))
                    if(onFilters!=null) TvTextTabRP287(tr("Filtros","Filters"),filtered,icon="tune",onClick=onFilters)
                    TvTextTabRP287(orders.firstOrNull {it.first==order}?.second.orEmpty(),false,icon="caret") {sorting=true}
                    TvTextTabRP287(tr("Más","More"),false,icon="more") {more=true}
                }
                TvPosterRowRP287(state,"mylist:$owner",titles,cell,rows.loading,loadMore) {spot=it.cloudId}
                val note=rows.message.ifBlank {rows.notice}
                if(note.isNotBlank()) Row(Modifier.padding(start=margin,end=margin,top=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    TvNoteRP287(note,Modifier.weight(1f,fill=false))
                    if(rows.message.isNotBlank()) TvTextTabRP287(tr("Reintentar","Retry"),false,icon="refresh",onClick=onRetry)
                }
            }
        }
    }
}

@Composable
private fun TvPosterRowRP287(state:AppState,key:String,titles:List<MediaSummary>,cell:androidx.compose.ui.unit.Dp,loading:Boolean,loadMore:(()->Unit)?,onFocused:(MediaSummary)->Unit) {
    val list=rememberLazyListState()
    val arrived=remember {FocusRequester()}
    // After "Load more", the remote moves to the first new poster.
    var waiting by remember {mutableIntStateOf(-1)}
    LaunchedEffect(titles.size) {
        if(waiting in 0 until titles.size) {
            list.scrollToItem((waiting-3).coerceAtLeast(0))
            withFrameNanos {};runCatching {arrived.requestFocus()}
            waiting=-1
        }
    }
    LazyRow(Modifier.fillMaxWidth().height(cell*1.5f+16.dp).smoothHorizontalDpad(),state=list,contentPadding=PaddingValues(horizontal=TvLookRP286.margin,vertical=8.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        itemsIndexed(titles,key={_,it->it.cloudId}) {i,item->
            TvPosterRP287(item,Modifier.width(cell).then(homeReturnFocus("$key:${item.cloudId}")).then(if(i==waiting) Modifier.focusRequester(arrived) else Modifier),
                state.progress[item.cloudId]?.percent,onHold={state.titleActions(item)},onFocused={onFocused(item)}) {state.launch {state.open(item)}}
        }
        if(titles.isEmpty() && loading) items(7) {Box(Modifier.width(cell).fillMaxHeight().background(Color.White.copy(alpha=.07f),RoundedCornerShape(14.dp)))}
        if(loadMore!=null) item(key="load-more") {
            TvTileRP287(if(loading) tr("Cargando…","Loading…") else tr("Cargar más","Load more"),"plus",Modifier.width(cell).fillMaxHeight()) {if(!loading) {waiting=titles.size;loadMore()}}
        }
    }
}

@Composable
internal fun TvTileRP287(label:String,icon:String,modifier:Modifier,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    Column(modifier.onFocusChanged {focused=it.isFocused}.outlineRP286(focused,14.dp).remoteRP286(null,onClick).background(Color.White.copy(alpha=if(focused) .16f else .08f),RoundedCornerShape(14.dp)).padding(10.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp,Alignment.CenterVertically)) {
        MobileGlyphRP274(icon,size=26.dp)
        Text(label,color=Color.White,fontSize=14.sp,lineHeight=18.sp,fontWeight=FontWeight.SemiBold,maxLines=2)
    }
}

// ---- Ajustes ----

private val settingsGlyphRP287=mapOf("account" to "person","torbox" to "library","playback" to "play","language" to "globe","appearance" to "brush","sources" to "link","ai" to "spark","system" to "info")

/** Left menu of Ajustes. Moving over a category opens it; coming back lands on the open one. */
@Composable
internal fun TvSettingsMenuRP287(state:AppState,category:String,modifier:Modifier,onSelect:(String)->Unit) {
    val current=remember {FocusRequester()}
    var candidate by remember {mutableStateOf<String?>(null)}
    val latest by rememberUpdatedState(onSelect)
    LaunchedEffect(candidate) {candidate?.takeIf {it!=category}?.let {delay(260);latest(it)}}
    Column(modifier.focusProperties {onEnter={runCatching {current.requestFocus()}}}.focusGroup().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(2.dp)) {
        TvRowRP287(state.activeProfile.name,detail=tr("Cambiar perfil","Switch profile"),radius=22.dp,lead={_,_->ProfileAvatar(state.activeProfile,Modifier.size(42.dp).clip(CircleShape))}) {state.screen=Screen.PROFILES}
        Spacer(Modifier.height(8.dp))
        SettingsCategories.forEach {tab->
            TvRowRP287(if(tab.id=="sources") tr("Complementos","Add-ons") else tr(tab.spanish,tab.english),if(tab.id==category) Modifier.focusRequester(current) else Modifier,selected=tab.id==category,radius=24.dp,
                onFocus={if(it) candidate=tab.id else if(candidate==tab.id) candidate=null},
                lead={ink,_->MobileGlyphRP274(settingsGlyphRP287[tab.id] ?: "info",tint=ink,size=19.dp)}) {candidate=null;latest(tab.id)}
        }
    }
}

// ---- Amigos ----

@Composable
internal fun TvFriendsHomeRP287(state:AppState,search:String,onSearch:(String)->Unit,recommendations:List<FriendRecommendation>,loadingPicks:Boolean,problem:String?,
        onPerson:(FriendActivity)->Unit,onPicks:()->Unit,onRefresh:()->Unit,onAdd:()->Unit,onCalendar:()->Unit,next:CalendarEvent?) {
    // Two columns, and the remote returns to the place it left in each one: friends on the left, the party and plans on the right.
    val firstFriend=remember {FocusRequester()}
    val party=remember {FocusRequester()}
    val people=remember {FocusRequester()}
    val friends=state.friendActivity.filter {it.nickname.contains(search,true)}.sortedByDescending {(if(it.online) 2 else 0)+(if(it.title.isNotBlank()) 1 else 0)}
    Row(Modifier.fillMaxSize().padding(start=TvLookRP286.margin-14.dp,end=TvLookRP286.margin),horizontalArrangement=Arrangement.spacedBy(40.dp)) {
        LazyColumn(Modifier.width(390.dp).fillMaxHeight().focusRequester(people).focusRestorer(if(friends.isNotEmpty() && state.session!=null) firstFriend else FocusRequester.Default).focusGroup().tvFadeRP287(),contentPadding=PaddingValues(top=2.dp,bottom=56.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            item(key="head") {
                Row(Modifier.fillMaxWidth().padding(start=14.dp,bottom=2.dp),verticalAlignment=Alignment.CenterVertically) {
                    TvHeadingRP287(tr("Tus amigos","Your friends"),Modifier.weight(1f))
                    TvTextTabRP287(if(state.friendsTabLoading) tr("Actualizando…","Refreshing…") else tr("Actualizar","Refresh"),false,icon="refresh",onClick=onRefresh)
                    if(state.session!=null) TvTextTabRP287(tr("Agregar","Add"),false,icon="plus",onClick=onAdd)
                }
            }
            if(state.session==null) item(key="signed-out") {TvNoteRP287(tr("Inicia sesión para ver a tus amigos.","Sign in to see your friends."),Modifier.padding(14.dp))}
            else {
                if(state.friendActivity.size>6) item(key="find") {NativeTextField(search,onSearch,tr("Buscar amigos","Search friends"),modifier=Modifier.fillMaxWidth().padding(horizontal=6.dp,vertical=6.dp))}
                if(friends.isEmpty()) item(key="none") {TvNoteRP287(if(state.friendsTabLoading) tr("Cargando amigos…","Loading friends…") else tr("No hay resultados · pulsa Actualizar para cargar tus amigos","No results · Select Refresh to load your friends"),Modifier.padding(14.dp))}
                itemsIndexed(friends,key={_,it->it.id}) {i,friend->TvFriendRP287(friend,if(i==0) Modifier.focusRequester(firstFriend) else Modifier) {onPerson(friend)}}
            }
            if(problem!=null) item(key="problem") {TvNoteRP287(tr("No se pudo actualizar parte de la información. Pulsa Actualizar.","Some information could not refresh. Select Refresh."),Modifier.padding(14.dp))}
        }
        LazyColumn(Modifier.weight(1f).fillMaxHeight().focusRestorer(party).focusGroup().tvFadeRP287(),contentPadding=PaddingValues(top=8.dp,bottom=56.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            items(state.partyInvitations.take(2),key={"invite:${it.room}"}) {invitation->
                TvRowRP287(invitation.title,Modifier.background(TvSkinRP287.panel,RoundedCornerShape(16.dp)),detail=tr("Invitación de ","Invitation from ")+invitation.host,end={ink,_->Text(tr("Unirme","Join"),color=ink,fontSize=15.sp,fontWeight=FontWeight.SemiBold)}) {
                    state.launch {state.socialAction {state.joinWatchParty(invitation.room)}}
                }
            }
            item(key="party") {
                Column(Modifier.padding(start=14.dp,top=10.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    TvTitleRP287("Watch Party",size=40)
                    Text(if(state.watchParty==null) tr("Vean lo mismo, al mismo tiempo.","Watch the same thing, at the same time.") else tr("Tu sala está abierta.","Your party is open."),color=TvLookRP286.ink,fontSize=16.sp,lineHeight=22.sp)
                    Row(Modifier.padding(top=6.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        if(state.session==null) TvPillRP286(tr("Iniciar sesión","Sign in"),"person",Modifier.focusRequester(party)) {state.screen=Screen.SETTINGS}
                        else {
                            TvPillRP286(if(state.watchParty==null) tr("Crear sala","Create party") else tr("Mi sala","My party"),"friends",Modifier.focusRequester(party)) {state.screen=Screen.WATCH_PARTY}
                            if(state.watchParty==null) TvPillRP286(tr("Tengo un código","I have a code"),"link") {state.screen=Screen.WATCH_PARTY}
                        }
                    }
                    if(state.partyStatus.isNotBlank()) TvNoteRP287(noticeRP264(state.partyStatus))
                }
            }
            item(key="week") {
                Column(Modifier.padding(top=22.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    TvHeadingRP287(tr("Próximo evento","Next event"),Modifier.padding(start=14.dp))
                    TvEventRP287(state,next,onCalendar)
                }
            }
            item(key="picks") {
                Column(Modifier.padding(top=16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth().padding(start=14.dp),verticalAlignment=Alignment.CenterVertically) {
                        TvHeadingRP287(tr("Tus amigos recomiendan","Friends recommend"),Modifier.weight(1f))
                        TvTextTabRP287(tr("Ver todas","View all"),false,Modifier.focusProperties {left=people},onClick=onPicks)
                    }
                    if(recommendations.isEmpty()) TvNoteRP287(if(loadingPicks) tr("Cargando…","Loading…") else tr("Las recomendaciones de tus amigos aparecerán aquí.","Your friends' picks will appear here."),Modifier.padding(horizontal=14.dp))
                    else Row(Modifier.padding(horizontal=14.dp),horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                        recommendations.take(4).forEach {pick->FriendPreviewCard(pick,Modifier.weight(1f)) {state.launch {state.socialAction {state.tmdb.byCloudId(pick.cloud)?.let {state.open(it)}}}}}
                        repeat(4-recommendations.take(4).size) {Spacer(Modifier.weight(1f))}
                    }
                }
            }
        }
    }
}

@Composable
internal fun TvFriendRP287(friend:FriendActivity,modifier:Modifier=Modifier,onClick:()->Unit) {
    val status=when {
        !friend.online->tr("Sin conexión","Offline")
        friend.title.isBlank()->tr("En línea","Online")
        else->tr("Viendo ","Watching ")+friend.title+if(friend.season>0) " · "+tr("T","S")+"${friend.season} E${friend.episode}" else ""
    }
    TvRowRP287("@"+friend.nickname,modifier,detail=status,detailLines=1,lead={_,lit->
        Box {
            ProfileAvatar(Profile(friend.id,friend.nickname,friend.avatar),Modifier.size(42.dp).clip(CircleShape))
            if(friend.online) Box(Modifier.align(Alignment.BottomEnd).size(12.dp).background(if(lit) Color.White else Color(0xFF0C0C0E),CircleShape).padding(2.dp).background(Color(0xFF43C97F),CircleShape))
        }
    },end={ink,_->if(friend.room!=null) Text(tr("Pedir acceso","Ask to join"),color=ink,fontSize=14.sp,fontWeight=FontWeight.SemiBold)
        else if(friend.online && friend.title.isNotBlank()) Text(tr("Ver ahora","Watch now"),color=ink,fontSize=14.sp,fontWeight=FontWeight.SemiBold) else TvArrowRP287(ink)},onClick=onClick)
}

@Composable
private fun TvEventRP287(state:AppState,event:CalendarEvent?,onCalendar:()->Unit) {
    var art by remember(event?.id) {mutableStateOf<String?>(null)}
    LaunchedEffect(event?.id,state.session?.userId) {
        val id=event?.cloud ?: return@LaunchedEffect
        try {art=state.tmdb.byCloudId(id)?.let {it.backdrop ?: it.poster}} catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {art=null}
    }
    TvRowRP287(event?.title ?: tr("Sin eventos próximos","No upcoming events"),detail=if(event==null) tr("Abrir calendario","Open calendar") else eventLocal(event.starts)+" · ${event.guests.size} "+tr("amigos invitados","friends invited"),
        lead={ink,_->if(art!=null) AsyncImage(art,null,Modifier.width(96.dp).aspectRatio(16f/9f).clip(RoundedCornerShape(9.dp)),contentScale=ContentScale.Crop) else MobileGlyphRP274("calendar",tint=ink)},
        end={ink,_->TvArrowRP287(ink)},onClick=onCalendar)
}

/** Page frame of screens that place the bar themselves. */
@Composable
internal fun TvFriendsStageRP287() {TvStageRP287(R.drawable.theme_fogata_rp188,.7f)}
