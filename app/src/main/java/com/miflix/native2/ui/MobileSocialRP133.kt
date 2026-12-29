package com.miflix.native2.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.R
import com.miflix.native2.data.*
import com.miflix.native2.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.time.*
import java.time.format.DateTimeFormatter

@Composable
internal fun MobileFriendsRP133(state:AppState,remote:()->Unit) {
    var tab by rememberSaveable {mutableStateOf(if(state.screen==Screen.WATCH_PARTY) "Party" else "Friends")}
    LaunchedEffect(state.openCalendarWidgetRP164) {if(state.openCalendarWidgetRP164) {tab="Calendar";state.openCalendarWidgetRP164=false}}
    var code by rememberSaveable {mutableStateOf("")}
    var nickname by rememberSaveable {mutableStateOf("")}
    var chat by rememberSaveable {mutableStateOf("")}
    var friend by remember {mutableStateOf<FriendActivity?>(null)}
    var joining by remember {mutableStateOf(false)}
    val invited=remember(state.watchParty?.roomCode) {mutableStateListOf<String>()}
    val art=remember(state.localExtrasScope()) {mutableStateMapOf<String,MediaSummary>()}
    val permits=remember {Semaphore(2)}
    LaunchedEffect(state.localExtrasScope()) {state.refreshFriendsTab()}
    LaunchedEffect(state.friendActivity.toList()) {
        state.friendActivity.filter {it.cloudId.isNotBlank() && it.cloudId !in art}.take(20).forEach {person->launch {
            permits.withPermit {runCatching {state.tmdb.byCloudId(person.cloudId)}.getOrNull()?.let {art[person.cloudId]=it}}
        }}
    }
    fun watch(f:FriendActivity) {friend=null;state.launch {state.watchFriendIndependently(f)}}
    fun join(room:String) {friend=null;joining=false;state.launch {state.joinWatchParty(room);if(state.watchParty!=null) tab="Party"}}
    friend?.let {f->MobileSheetRP274(f.nickname,{friend=null}) {
        val title=art[f.cloudId]
        (title?.backdrop ?: title?.poster)?.let {AsyncImage(it,null,Modifier.padding(horizontal=20.dp).fillMaxWidth().aspectRatio(16f/9f).clip(RoundedCornerShape(16.dp)).background(MobileLookRP274.glass),contentScale=ContentScale.Crop)}
        Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            MobileFaceRP278(f.id,f.nickname,f.avatar,50.dp,f.online)
            Column(Modifier.weight(1f)) {
                Text(f.title.ifBlank {title?.title ?: tr("Sin actividad por ahora","No activity right now")},color=Color.White,fontSize=17.sp,lineHeight=22.sp,fontWeight=FontWeight.SemiBold)
                Text(listOfNotNull(if(f.season>0 && f.episode>0) tr("T","S")+f.season+" E"+f.episode else null,if(f.online) tr("En línea","Online") else tr("Sin conexión","Offline")).joinToString("  ·  "),color=MobileLookRP274.soft,fontSize=14.sp)
            }
        }
        if(f.cloudId.isNotBlank()) {
            MobileSheetRowRP274(tr("Ver ahora","Watch"),"play") {watch(f)}
            MobileSheetRowRP274(tr("Ver detalles","View details"),"library") {friend=null;state.launch {state.openRecommendation(f.cloudId)}}
        }
        f.room?.let {room->MobileSheetRowRP274(tr("Solicitar acceso al Party","Request Party access"),"friends") {join(room)}}
    }}
    if(joining) MobileSheetRP274(tr("Unirme a una sala","Join a room"),{joining=false}) {
        Column(Modifier.padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            MobileNoteRP276(tr("Escribe el código de 6 dígitos. El anfitrión debe aprobar tu entrada.","Enter the 6-digit code. The host approves who comes in."))
            MobileFieldRP278(code,{code=MobileSocialFormatRP278.code(it)},tr("Código Party","Party code"),keyboard=KeyboardType.NumberPassword,size=22.sp,center=true) {if(code.length==6) join(code)}
            MobilePillRP274(tr("Unirme","Join"),Modifier.fillMaxWidth(),enabled=code.length==6) {join(code)}
        }
    }

    val party=state.watchParty
    val page=if(tab=="Party" && party==null) "Friends" else tab
    val tablet=mobileTabletRP280()
    val split=mobileSplitRP281()
    val gutter=mobileGutterRP281()
    val header:@Composable ()->Unit={
        val tabs:@Composable (Dp)->Unit={margin->MobileTabsRP277(listOf("Friends" to tr("Amigos","Friends"),"Requests" to tr("Solicitudes","Requests"),"Calendar" to tr("Calendario","Calendar"))+(if(party!=null) listOf("Party" to "Watch Party") else emptyList()),page,margin) {tab=it}}
        if(tablet) Box(Modifier.bleedRP281(gutter)) {MobileTabletBarRP281(state,tr("Amigos","Friends"),null,remote,tabs)}
        else Column {
            MobileTopBarRP274(state,title=tr("Amigos","Friends"),remote=remote)
            tabs(20.dp)
        }
    }
    if(page=="Calendar") {MobileCalendarRP133(state,header);return}
    val messages=state.partyMessages.takeLast(25)
    val list=key(page) {rememberLazyListState()}
    if(page=="Party") {
        var last by remember {mutableStateOf(messages.lastOrNull()?.id)}
        LaunchedEffect(messages.lastOrNull()?.id) {val id=messages.lastOrNull()?.id;if(id!=null && id!=last) {last=id;list.animateScrollToItem((list.layoutInfo.totalItemsCount-1).coerceAtLeast(0))}}
    }
    val signedOut=state.session==null
    val hero:@Composable ()->Unit={
                        if(page!="Party" && party==null) MobilePartyHeroRP278("Watch Party",tr("Vean lo mismo, al mismo tiempo.","Watch the same thing, at the same time."),state.partyStatus) {
                            MobilePillRP274(tr("Crear sala","Create room")) {state.launch {if(state.createWatchParty()!=null) tab="Party"}}
                            MobilePillRP274(tr("Tengo un código","I have a code"),primary=false) {joining=true}
                        } else if(page!="Party" && party!=null) MobilePartyHeroRP278("Watch Party",tr("Tu sala · ","Your room · ")+MobileSocialFormatRP278.room(party.roomCode),state.partyStatus) {
                            MobilePillRP274(tr("Ir a la sala","Go to room")) {tab="Party"}
                        } else if(page=="Party" && party!=null) MobilePartyHeroRP278(MobileSocialFormatRP278.room(party.roomCode),party.title.ifBlank {tr("Elige un título para verlo juntos.","Choose a title to watch together.")},state.partyStatus) {
                            MobilePillRP274(tr("Reproducir","Play"),icon="play") {state.launch {state.switchToPartyState(party,true)}}
                            MobilePillRP274(tr("Salir","Leave"),icon="logout",primary=false) {state.launch {state.leaveWatchParty()}}
                        }
    }
    // Shared plans of the next seven days, read once when the wide page opens.
    val showWeek=split && !signedOut
    LaunchedEffect(showWeek,state.localExtrasScope()) {if(showWeek) state.refreshCalendar()}
    val rows:LazyListScope.()->Unit={
                if(signedOut && page!="Party") item("sign-in") {Column(Modifier.padding(horizontal=20.dp).padding(bottom=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    MobileNoteRP276(tr("Inicia sesión para ver a tus amigos y crear salas.","Sign in to see your friends and create rooms."))
                    MobilePillRP274(tr("Iniciar sesión","Sign in"),icon="person",primary=false) {state.screen=Screen.SETTINGS}
                }}
                when(page) {
                    "Requests"->requestsRP278(state,nickname,{nickname=it},::join)
                    "Party"->if(party!=null) roomRP278(state,messages)
                    else->if(!signedOut) {
                        item("friends-title") {Row(Modifier.fillMaxWidth().padding(end=9.dp),verticalAlignment=Alignment.CenterVertically) {
                            Box(Modifier.weight(1f)) {MobileHeadingRP274(tr("Tus amigos","Your friends"))}
                            MobileGlyphButtonRP274("refresh",tr("Actualizar","Refresh")) {state.refreshFriendsTab()}
                            MobileGlyphButtonRP274("plus",tr("Agregar amigo","Add friend")) {tab="Requests"}
                        }}
                        items(MobileSocialFormatRP278.ordered(state.friendActivity),key={"friend:"+it.id}) {person->
                            // Watching on your own leaves the current room, so inside a room the row only invites.
                            val invite=party!=null && state.partyRole==PartyRole.HOST && person.online && state.partyMembers.none {it.id==person.id}
                            val done=person.id in invited
                            MobileFriendRowRP278(person,when {
                                invite->if(done) tr("Invitado","Invited") else tr("Invitar","Invite")
                                party==null && MobileSocialFormatRP278.watching(person) && person.cloudId.isNotBlank()->tr("Ver ahora","Watch")
                                else->null
                            },if(!invite) "play" else if(done) "check" else "plus",!done,{if(invite) state.launch {state.socialAction {state.inviteToParty(person.id);invited.add(person.id)}} else watch(person)}) {friend=person}
                            if(split) MobileLineRP277(Modifier.padding(horizontal=20.dp))
                        }
                        if(state.friendActivity.isEmpty()) item("no-friends") {MobileNoteRP276(if(state.friendsTabLoading) tr("Cargando amigos…","Loading friends…") else tr("Tus amigos aparecerán aquí al conectarse.","Your friends will appear here when available."),Modifier.padding(horizontal=20.dp))}
                        val week=if(showWeek) MobileTabletWeekRP283.pick(state.calendarEvents,Instant.now()) else emptyList()
                        if(week.isNotEmpty()) {
                            item("week-title") {Box(Modifier.padding(top=28.dp,bottom=4.dp)) {MobileHeadingRP274(tr("Esta semana","This week"))}}
                            items(week,key={"week:"+it.id}) {event->
                                val local=eventLocal(event.starts)
                                val day=runCatching {MobileSocialFormatRP278.day(LocalDate.parse(local.take(10)),state.interfaceLanguage=="es")}.getOrDefault("")
                                EventRowRP278({Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(MobileLookRP274.glass),contentAlignment=Alignment.Center) {MobileGlyphRP274("calendar",size=20.dp)}},event.title,
                                    listOf(day,MobileSocialFormatRP278.time(local)).filter {it.isNotBlank()}.joinToString("  ·  "),
                                    if(event.cloud!=null || event.channelId.isNotBlank()) ({state.launch {state.openCalendarEvent(event)}}) else null)
                            }
                        }
                    }
                }
    }
    val compose:@Composable (Dp)->Unit={bottom->
                fun send() {val text=chat;if(text.isBlank()) return;chat="";state.launch {state.sendPartyEvent("chat",text)}}
                Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal=20.dp).padding(top=8.dp,bottom=bottom),
                    verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    MobileFieldRP278(chat,{chat=it},tr("Mensaje","Message"),Modifier.weight(1f),action=ImeAction.Send) {send()}
                    Box(Modifier.size(50.dp).clip(CircleShape).background(if(chat.isBlank()) MobileLookRP274.glass else Color.White)
                        .clickable(enabled=chat.isNotBlank(),onClickLabel=tr("Enviar","Send"),role=Role.Button) {send()},contentAlignment=Alignment.Center) {
                        MobileGlyphRP274("up",Modifier.describeRP278(tr("Enviar","Send")),tint=if(chat.isBlank()) MobileLookRP274.soft else MobileLookRP274.dark)
                    }
                }
    }
    if(split) {
        MobileTabletFriendsRP283(party?.poster?.takeIf {page=="Party"},header,hero) {
            Column(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(),state=list,contentPadding=PaddingValues(top=10.dp,bottom=if(page=="Party") 12.dp else mobileBottomRP278()),content=rows)
                if(page=="Party" && party!=null) compose(if(mobileKeyboardRP278()) 8.dp else mobileBottomRP278()-12.dp)
            }
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
        MobileAmbientRP274(party?.poster?.takeIf {page=="Party"})
        val scene=if(page=="Requests") 0.dp else mobileSceneGapRP278(.27f)
        Column(Modifier.fillMaxSize().padding(horizontal=gutter)) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(),state=list,contentPadding=PaddingValues(bottom=if(page=="Party") 12.dp else mobileBottomRP278())) {
                item("header") {Box(Modifier.fillMaxWidth()) {
                    if(page!="Requests") Box(Modifier.matchParentSize().bleedRP281(gutter)) {MobileSceneRP278(R.drawable.theme_fogata_rp188,Modifier.fillMaxSize(),.78f)}
                    Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top+WindowInsetsSides.Horizontal))) {
                        header()
                        if(page!="Requests") {Spacer(Modifier.height(scene));hero()}
                        Spacer(Modifier.height(if(page=="Requests") 8.dp else 26.dp))
                    }
                }}
                rows()
            }
            if(page=="Party" && party!=null) compose(if(mobileKeyboardRP278()) 8.dp else mobileBottomRP278()-12.dp)
        }
    }
}

private fun LazyListScope.requestsRP278(state:AppState,nickname:String,change:(String)->Unit,join:(String)->Unit) {
    fun add() {if(nickname.isNotBlank()) state.launch {state.findAndAddFriend(nickname)}}
    item("add-friend") {Column(Modifier.widthIn(max=560.dp).padding(horizontal=20.dp).padding(bottom=22.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        MobileFieldRP278(nickname,change,tr("Apodo de tu amigo","Friend nickname")) {add()}
        MobilePillRP274(tr("Agregar amigo","Add friend"),Modifier.fillMaxWidth(),icon="plus",enabled=nickname.isNotBlank()) {add()}
    }}
    val incoming=MobileSocialFormatRP278.incoming(state.friendRows,state.socialIdentityId)
    val parties=state.partyInvitations.toList()
    if(incoming.isNotEmpty()) item("requests-title") {Box(Modifier.padding(bottom=6.dp)) {MobileHeadingRP274(tr("Quieren ser tus amigos","Friend requests"))}}
    items(incoming,key={"request:"+it.sender+it.receiver}) {row->
        val name=state.friendPeople[row.sender] ?: tr("Solicitud de amistad","Friend request")
        RequestRowRP278(row.sender,name,tr("Quiere agregarte","Wants to add you"),tr("Aceptar","Accept")) {state.launch {state.addFriend(row.sender)}}
    }
    if(parties.isNotEmpty()) item("invites-title") {Box(Modifier.padding(top=if(incoming.isEmpty()) 0.dp else 18.dp,bottom=6.dp)) {MobileHeadingRP274(tr("Invitaciones a Watch Party","Watch Party invitations"))}}
    items(parties,key={"party:"+it.room}) {invite->RequestRowRP278(invite.host,invite.host,invite.title.ifBlank {"Watch Party"},tr("Unirme","Join")) {join(invite.room)}}
    if(incoming.isEmpty() && parties.isEmpty()) item("no-requests") {MobileNoteRP276(tr("No tienes solicitudes pendientes.","You have no pending requests."),Modifier.padding(horizontal=20.dp))}
}

@Composable
private fun RequestRowRP278(id:String,name:String,detail:String,action:String,click:()->Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min=70.dp).padding(start=20.dp,end=8.dp,top=8.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        MobileFaceRP278(id,name,null,46.dp)
        Column(Modifier.weight(1f)) {
            Text(name,color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold,maxLines=1,overflow=TextOverflow.Ellipsis)
            Text(detail,color=MobileLookRP274.soft,fontSize=14.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
        }
        MobileRowActionRP278(action,click=click)
    }
}

private fun LazyListScope.roomRP278(state:AppState,messages:List<PartyEvent>) {
    item("members") {Row(Modifier.fillMaxWidth().padding(horizontal=20.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        state.partyMembers.take(6).forEach {person->MobileFaceRP278(person.id,person.nickname,person.avatar,36.dp)}
        val count=state.partyMembers.size
        if(count>0) Text(if(count==1) tr("1 persona","1 person") else "$count "+tr("personas","people"),color=MobileLookRP274.soft,fontSize=14.sp,maxLines=1,modifier=Modifier.padding(start=4.dp))
    }}
    item("chat-title") {Box(Modifier.padding(top=26.dp)) {MobileHeadingRP274("Chat")}}
    if(messages.isEmpty()) item("no-chat") {MobileNoteRP276(tr("Aún no hay mensajes.","No messages yet."),Modifier.padding(horizontal=20.dp))}
    itemsIndexed(messages,key={_,it->"message:"+it.id}) {index,message->
        val person=state.partyMembers.firstOrNull {it.id==message.userId}
        MobileMessageRP278(person?.nickname.orEmpty(),person,message.body,message.userId==state.socialIdentityId,messages.getOrNull(index-1)?.userId==message.userId)
    }
}

@Composable
internal fun MobileSubscriptionsRP133(state:AppState,initialLeague:String,close:()->Unit) {
    val context=LocalContext.current.applicationContext
    val owner=CalendarStoreRP120.owner(context,state.activeProfile.id)
    var league by rememberSaveable {mutableStateOf(initialLeague)}
    var teams by remember {mutableStateOf<List<CalendarTeamRP120>>(emptyList())}
    val revision by CalendarStoreRP120.revision.collectAsState()
    val subs=remember(revision,owner) {CalendarStoreRP120.subscriptions(context,owner)}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {teams=withContext(Dispatchers.IO) {CalendarSourcesRP120.teams(context)}}
    var feed by remember(owner) {mutableStateOf(CalendarStoreRP120.feed(context,owner))}
    var status by remember {mutableStateOf("")}
    val spanish=state.interfaceLanguage=="es"
    fun toggle(id:String) {
        if(android.os.Build.VERSION.SDK_INT>=33) permission.launch("android.permission.POST_NOTIFICATIONS")
        CalendarStoreRP120.toggle(context,owner,id)
    }
    MobileTallSheetRP278(tr("Tus equipos y ligas","Your teams and leagues"),close) {
        MobileTabsRP277(CalendarSourcesRP120.leagues.map {it to MobileLatestRP139.leagueName(it,spanish)},league,20.dp,small=true) {league=it}
        LazyColumn(Modifier.weight(1f).fillMaxWidth(),contentPadding=PaddingValues(top=8.dp,bottom=24.dp)) {
            item("league") {
                FollowRowRP278(CalendarSourcesRP120.logo(league),tr("Seguir ","Follow ")+MobileLatestRP139.leagueName(league,spanish),league,"$league:*" in subs,true) {toggle("$league:*")}
                MobileLineRP277(Modifier.padding(horizontal=20.dp,vertical=6.dp))
            }
            items(teams.filter {it.league==league},key={it.id}) {team->FollowRowRP278(team.logo,team.name,team.name,"${team.league}:${team.id}" in subs,false) {toggle("${team.league}:${team.id}")}}
            if(league in listOf("BOXING","GRAMMYS","OSCARS","MISS_UNIVERSE")) item("feed") {Column(Modifier.padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                MobileNoteRP276(tr("Fechas confirmadas y eventos de tu fuente JSON opcional.","Confirmed dates and events from your optional JSON feed."))
                MobileFieldRP278(feed,{feed=it},tr("Enlace HTTPS (opcional)","HTTPS link (optional)"),keyboard=KeyboardType.Uri)
                MobilePillRP274(tr("Guardar fuente","Save feed"),Modifier.fillMaxWidth()) {
                    if(MobileLatestRP139.validFeed(feed)) {CalendarStoreRP120.setFeed(context,owner,feed.trim());status=tr("Fuente guardada","Feed saved")}
                    else status=tr("Usa un enlace HTTPS válido","Use a valid HTTPS link")
                }
            }}
            if(status.isNotBlank()) item("status") {MobileNoteRP276(status,Modifier.padding(horizontal=20.dp))}
        }
    }
}

@Composable
private fun FollowRowRP278(logo:String,title:String,caption:String,on:Boolean,strong:Boolean,click:()->Unit) {
    Row(Modifier.fillMaxWidth().toggleRP278(on,click).heightIn(min=62.dp).padding(horizontal=20.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        EventLogoRP120(logo,caption,Modifier.size(if(strong) 46.dp else 38.dp))
        Text(title,color=Color.White,fontSize=if(strong) 17.sp else 16.sp,fontWeight=if(strong) FontWeight.SemiBold else FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
        Box(Modifier.size(30.dp).clip(CircleShape).background(if(on) Color.White else MobileLookRP274.glass),contentAlignment=Alignment.Center) {MobileGlyphRP274(if(on) "check" else "plus",tint=if(on) MobileLookRP274.dark else Color.White,size=17.dp)}
    }
}

/** [header] is the friends header when the calendar is one of its tabs; alone, the page brings its own. */
@Composable
internal fun MobileCalendarRP133(state:AppState,header:(@Composable ()->Unit)?=null) {
    val context=LocalContext.current.applicationContext
    val owner=CalendarStoreRP120.owner(context,state.activeProfile.id)
    var exportRP167 by remember {mutableStateOf(false)}
    if(exportRP167) CalendarExportRP167(state) {exportRP167=false}

    var month by rememberSaveable {mutableStateOf(YearMonth.now().toString())}
    var day by rememberSaveable {mutableStateOf(LocalDate.now().toString())}
    LaunchedEffect(state.calendarDateRP167) {state.calendarDateRP167?.let {date->runCatching {LocalDate.parse(date)}.getOrNull()?.let {day=it.toString();month=YearMonth.from(it).toString()};state.calendarDateRP167=null}}
    var events by remember {mutableStateOf<List<SportEventRP120>>(emptyList())}
    var subscriptions by remember {mutableStateOf(false)}
    val revision by CalendarStoreRP120.revision.collectAsState()
    LaunchedEffect(owner,revision,state.calendarEvents.toList()) {
        val shared=calendarSharedEntriesRP167(state);CalendarFeedRP167.saveShared(context,owner,shared)
        state.session?.let {s->if(CalendarFeedRP167.url(context,owner).isNotBlank())runCatching {CalendarFeedRP167.update(context,s,state.activeProfile.id,CalendarIcsRP167.encode(owner,CalendarIcsRP167.localEntries(context,owner)+shared))}}
    }
    val followed=remember(owner,revision) {CalendarStoreRP120.subscriptions(context,owner)}
    LaunchedEffect(owner,month,revision) {events=withContext(Dispatchers.IO) {CalendarStoreRP120.events(context,owner)}}
    LaunchedEffect(owner) {state.refreshCalendar()}
    LaunchedEffect(owner,month,followed) {
        if(!day.startsWith(month)) day=YearMonth.parse(month).atDay(1).toString()
        withContext(Dispatchers.IO) {CalendarStoreRP120.activate(context,owner,state.activeProfile.name);CalendarStoreRP120.refresh(context,owner,month=YearMonth.parse(month))}
    }
    if(subscriptions) MobileSubscriptionsRP133(state,"NBA") {subscriptions=false}
    val logosByDayRP139=remember(events) {MobileLatestRP139.logosByDay(events)}
    val ym=YearMonth.parse(month);val start=ym.atDay(1).dayOfWeek.value-1
    val spanish=state.interfaceLanguage=="es"
    val today=LocalDate.now()
    val shared=state.calendarEvents.filter {eventLocal(it.starts).startsWith(day)}
    val games=events.filter {it.day()==day}
    val top:@Composable ()->Unit={Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {if(header!=null) header() else MobileHeaderRP278(state,tr("Calendario","Calendar"),{state.screen=Screen.HOME})}}
    val monthRows:LazyListScope.()->Unit={
            item("month") {Row(Modifier.fillMaxWidth().padding(start=20.dp,end=9.dp,top=8.dp),verticalAlignment=Alignment.CenterVertically) {
                Text(MobileSocialFormatRP278.month(ym,spanish),color=Color.White,fontSize=22.sp,lineHeight=27.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.weight(1f))
                MobileGlyphButtonRP274("back",tr("Mes anterior","Previous month")) {month=ym.minusMonths(1).toString()}
                MobileGlyphButtonRP274("next",tr("Mes siguiente","Next month")) {month=ym.plusMonths(1).toString()}
            }}
            item("weekdays") {Row(Modifier.widthIn(max=560.dp).padding(horizontal=12.dp,vertical=6.dp)) {(if(spanish) listOf("L","M","M","J","V","S","D") else listOf("M","T","W","T","F","S","S")).forEach {Box(Modifier.weight(1f),contentAlignment=Alignment.Center) {Text(it,color=MobileLookRP274.soft,fontSize=13.sp)}}}}
            item("days") {Column(Modifier.widthIn(max=560.dp).padding(horizontal=12.dp)) {
                repeat((start+ym.lengthOfMonth()+6)/7) {week->Row {
                    repeat(7) {column->
                        val number=week*7+column-start+1
                        if(number !in 1..ym.lengthOfMonth()) Spacer(Modifier.weight(1f)) else {
                            val at=ym.atDay(number);val date=at.toString()
                            MobileCalendarDayRP278(number,date==day,at==today,MobileSocialFormatRP278.day(at,spanish),logosByDayRP139[date].orEmpty(),state.calendarEvents.any {eventLocal(it.starts).startsWith(date)},Modifier.weight(1f)) {day=date}
                        }
                    }
                }}
            }}
            item("actions") {Row(Modifier.widthIn(max=560.dp).fillMaxWidth().padding(horizontal=20.dp).padding(top=14.dp,bottom=26.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                MobilePillRP274(tr("Suscripciones","Subscriptions"),Modifier.weight(1f),icon="plus",primary=false) {subscriptions=true}
                MobileGlyphButtonRP274("refresh",tr("Actualizar","Refresh"),glass=true) {state.launch {
                    state.refreshCalendar()
                    withContext(Dispatchers.IO) {CalendarStoreRP120.refresh(context,owner,true,YearMonth.parse(month))}
                }}
                MobileGlyphButtonRP274("share",tr("Exportar / Suscribirme · ICS","Export / Subscribe · ICS"),glass=true) {exportRP167=true}
            }}
    }
    val dayRows:LazyListScope.()->Unit={
            item("day") {Box(Modifier.padding(bottom=8.dp)) {MobileHeadingRP274(MobileSocialFormatRP278.day(LocalDate.parse(day),spanish))}}
            items(shared,key={"shared:"+it.id}) {event->
                EventRowRP278({Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(MobileLookRP274.glass),contentAlignment=Alignment.Center) {MobileGlyphRP274("friends",size=20.dp)}},event.title,MobileSocialFormatRP278.time(eventLocal(event.starts)),
                    if(event.cloud!=null || event.channelId.isNotBlank()) ({state.launch {state.openCalendarEvent(event)}}) else null)
            }
            items(games,key={it.key}) {event->
                EventRowRP278({EventLogoRP120(event.logos.firstOrNull() ?: CalendarSourcesRP120.logo(event.league),event.league,Modifier.size(42.dp))},event.title,
                    listOfNotNull(event.league,if(event.timed) DateTimeFormatter.ofPattern("h:mm a",java.util.Locale.ENGLISH).withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(event.starts)) else null).joinToString("  ·  "),null)
            }
            if(games.isEmpty() && shared.isEmpty()) item("no-events") {MobileNoteRP276(tr("Sin eventos seguidos en esta fecha.","No followed events on this date."),Modifier.padding(horizontal=20.dp))}
    }
    Box(Modifier.fillMaxSize()) {
        MobileAmbientRP274(null)
        val area=Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal=mobileGutterRP281())
        if(mobileSplitRP281()) Column(area) {
            top()
            Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(48.dp)) {
                LazyColumn(Modifier.fillMaxWidth(.42f).fillMaxHeight(),contentPadding=PaddingValues(bottom=mobileBottomRP278()),content=monthRows)
                LazyColumn(Modifier.weight(1f).fillMaxHeight(),contentPadding=PaddingValues(top=14.dp,bottom=mobileBottomRP278()),content=dayRows)
            }
        } else LazyColumn(area,contentPadding=PaddingValues(bottom=mobileBottomRP278())) {
            item("header") {top()}
            monthRows();dayRows()
        }
    }
}

@Composable
private fun EventRowRP278(lead:@Composable ()->Unit,title:String,detail:String,open:(()->Unit)?) {
    Row(Modifier.fillMaxWidth().heightIn(min=66.dp).padding(start=20.dp,end=if(open==null) 20.dp else 8.dp,top=8.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        lead()
        Column(Modifier.weight(1f)) {
            Text(title,color=Color.White,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,maxLines=3,overflow=TextOverflow.Ellipsis)
            Text(detail,color=MobileLookRP274.soft,fontSize=14.sp)
        }
        if(open!=null) MobileRowActionRP278(tr("Ver","View"),click=open)
    }
}

@Composable
internal fun MobileNotificationsRP133(state:AppState) {
    LaunchedEffect(state.localExtrasScope(), state.appForeground) {
        if (state.appForeground) {
            state.restoreNotificationHistory()
            state.markNoticesRead()
        }
    }
    var clearing by remember {mutableStateOf(false)}
    if(clearing) MobileSheetRP274(tr("Borrar historial","Clear history"),{clearing=false}) {
        MobileNoteRP276(tr("Se quitarán todas las notificaciones de esta lista.","Every notification in this list will be removed."),Modifier.padding(horizontal=20.dp))
        MobileSheetRowRP274(tr("Borrar todo","Clear all"),"trash") {clearing=false;state.clearNotifications()}
    }
    Box(Modifier.fillMaxSize()) {
        MobileAmbientRP274(state.notifications.firstOrNull()?.item?.poster)
        LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal=mobileGutterRP281()),contentPadding=PaddingValues(bottom=mobileBottomRP278())) {
            item("header") {Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {MobileHeaderRP278(state,tr("Notificaciones","Notifications"),{state.screen=Screen.HOME}) {
                if(state.notifications.isNotEmpty()) MobileGlyphButtonRP274("trash",tr("Borrar historial","Clear history")) {clearing=true}
            }}}
            item("news") {MobileSheetRowRP274(tr("Novedades de BruniO","What's new in BruniO"),"star") {state.changelogOpen=true};MobileLineRP277(Modifier.padding(horizontal=20.dp,vertical=8.dp))}
            items(state.notifications,key={it.id}) {notice->Row(Modifier.fillMaxWidth().clickable(role=Role.Button) {state.launch {state.open(notice.item)}}.padding(horizontal=20.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                AsyncImage(notice.item.poster,null,Modifier.width(54.dp).aspectRatio(2f/3f).clip(RoundedCornerShape(10.dp)).background(MobileLookRP274.glass),contentScale=ContentScale.Crop)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                    Text(notice.item.title,color=Color.White,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis)
                    Text(notice.message,color=MobileLookRP274.ink,fontSize=14.sp,lineHeight=19.sp)
                    Text(notice.date,color=MobileLookRP274.soft,fontSize=13.sp)
                }
            }}
            if(state.notifications.isEmpty()) item("empty") {MobileNoteRP276(tr("Los estrenos de tus títulos aparecerán aquí.","Releases for your titles will appear here."),Modifier.padding(horizontal=20.dp))}
        }
    }
}