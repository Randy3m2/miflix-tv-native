package com.miflix.native2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.miflix.native2.data.*
import com.miflix.native2.model.PartyRole
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.StreamChoice
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

private data class TVGroupRP32(val provider:String,val category:LiveCategory) {
    val key:String get()="$provider:${category.type}:${category.id}:${category.genre.orEmpty()}"
}
private data class TVChannelRP32(val provider:String,val channel:LiveChannel) {
    val key:String get()="$provider:${channel.type}:${channel.id}"
}

/** A single browse surface. Original provider/id survives for favorites and playback. */
@Composable
internal fun UnifiedLiveTVRP32(state:AppState,modifier:Modifier=Modifier) {
    val ownerRP46="${state.session?.userId ?: "local"}:${state.activeProfile.id}"
    val context=LocalContext.current
    val customRevisionRP48 by CustomChannelsRP45.changesRP48.collectAsState()
    var customManageRP48 by remember(ownerRP46) {mutableStateOf<CustomChannelRP45?>(null)}
    val repo=remember {LiveRepository()}
    val scope=rememberCoroutineScope()
    val permits=remember {Semaphore(4)}
    var selected by remember {mutableStateOf("")}
    var query by remember {mutableStateOf(state.liveSearch)}
    var groups by remember {mutableStateOf<List<TVGroupRP32>>(emptyList())}
    var rows by remember {mutableStateOf<List<TVChannelRP32>>(emptyList())}
    var more by remember {mutableStateOf(false)}
    var busy by remember {mutableStateOf(false)}
    var message by remember {mutableStateOf("")}
    var generation by remember {mutableIntStateOf(0)}
    var retry by remember {mutableIntStateOf(0)}
    var chosen by remember {mutableStateOf<TVChannelRP32?>(null)}
    var links by remember {mutableStateOf<List<StreamChoice>>(emptyList())}
    val offsets=remember {mutableMapOf<String,Int>()}
    val finished=remember {mutableSetOf<String>()}
    fun manifest(provider:String)=state.calendarLiveManifest(provider)
    val active=remember(groups,selected) {groups.filter {it.key==selected}}
    suspend fun page(reset:Boolean) {
        val stamp=generation
        val requested=active
        if(reset) {offsets.clear();finished.clear();rows=emptyList()}
        busy=true;message=""
        if(requested.any {it.provider==CustomChannelsRP45.provider}) {
            val category=active.firstOrNull()?.category?.id.orEmpty()
            val all=withContext(Dispatchers.IO) {CustomChannelsRP45.list(context,ownerRP46,true)}
            val filtered=all.filter {CustomChannelsRP45.matchesRP61(it,category)}
            rows=filtered.map {TVChannelRP32(CustomChannelsRP45.provider,LiveChannel(it.id,"tv",it.name,it.logo,CustomChannelsRP45.sourceRP61(it),number=it.number))}
            more=false;busy=false
            if(rows.isEmpty()) message=tr("No hay canales en esta categoría.","No channels in this category.")
            return
        }
        try {
            var failed=0
            val batches=coroutineScope {requested.filter {it.key !in finished}.map {group ->async {
                try {
                    val result=permits.withPermit {repo.channels(manifest(group.provider),group.category,offsets[group.key] ?: 0,query)}
                    Triple(group,result,null as Exception?)
                } catch(e:CancellationException) {throw e} catch(e:Exception) {Triple(group,emptyList<LiveChannel>(),e)}
            }}.awaitAll()}
            if(stamp!=generation) return
            val incoming=mutableListOf<TVChannelRP32>()
            for((group,channels,error) in batches) {
                if(error!=null) {failed++;continue}
                offsets[group.key]=(offsets[group.key] ?: 0)+channels.size
                if(!group.category.paginated || channels.isEmpty()) finished.add(group.key)
                incoming.addAll(channels.map {TVChannelRP32(group.provider,it)})
            }
            val oldKeys=rows.map {it.key}.toSet()
            val next=incoming.distinctBy {it.key}.filter {it.key !in oldKeys}
            rows=rows+next
            // Do not repeat a broken/non-advancing source indefinitely.
            if(!reset && next.isEmpty()) requested.forEach {finished.add(it.key)}
            more=requested.any {it.key !in finished}
            if(failed>0) message=tr("Algunas fuentes no respondieron. Los demás canales siguen disponibles.","Some sources did not respond. Other channels remain available.")
            else if(rows.isEmpty()) message=tr("No se encontraron canales en esta selección.","No channels found in this selection.")
        } finally {if(stamp==generation) busy=false}
    }
    LaunchedEffect(retry,customRevisionRP48) {
        busy=true;message="";groups=emptyList()
        withContext(Dispatchers.IO) {CustomChannelsRP45.list(context,ownerRP46,true)}
        val failures=0
        groups=(CustomChannelsRP45.categoriesRP51()+M3UListsRP61.categories(context,ownerRP46)).map {TVGroupRP32(CustomChannelsRP45.provider,it)}+
            listOf(TVGroupRP32(CustomChannelsRP45.provider,CustomChannelsRP45.categoryRP48()))
        val savedRP46=LiveHubMemoryRP46.category(ownerRP46,"tv")
        selected=groups.firstOrNull {it.key==savedRP46}?.key ?: groups.firstOrNull {isMostViewedRP37(it.category)}?.key ?: groups.firstOrNull()?.key.orEmpty()
        busy=false
        if(failures>0) message=tr("Algunas fuentes no están disponibles.","Some sources are unavailable.")
    }
    LaunchedEffect(active,query,if(active.any {it.provider==CustomChannelsRP45.provider}) customRevisionRP48 else 0L) {
        generation++;chosen=null;links=emptyList()
        if(selected.isNotBlank()) LiveHubMemoryRP46.category(ownerRP46,"tv",selected)
        if(groups.isEmpty()) return@LaunchedEffect
        if(query.isNotBlank()) delay(350)
        page(true)
    }
    fun play(entry:TVChannelRP32,stream:StreamChoice) {
        active.firstOrNull()?.let {g ->LiveChannelNavigationRP40.save(state,LiveBrowseSnapshotRP40(
            BrowserCategoryRP34(g.provider,g.category,if(g.provider=="nauta") "Nauta" else "IPTV"),
            rows.filter {query.isBlank() || IptvPlaylist.searchKey(it.channel.name).contains(IptvPlaylist.searchKey(query)) || it.channel.number.toString()==query.trim()}.map {BrowserChannelRP34(it.provider,it.channel)},query,offsets[g.key] ?: rows.size,more))}
        chosen=null;links=emptyList()
        val c=entry.channel
        state.openLivePlayer(PlayerRequest(MediaSummary(c.id.hashCode(),"live",c.name,c.description,null,c.poster,0.0,tr("EN VIVO","LIVE")),stream,0,0,0L,
            live=true,liveChannelId=c.id,liveProvider=entry.provider,liveType=c.type))
    }
    fun openChannel(entry:TVChannelRP32) {
        if(busy) return
        if(state.partyRole==PartyRole.GUEST) {message=tr("El anfitrión elige el canal.","The host chooses the channel.");return}
        if(entry.provider==CustomChannelsRP45.provider) {
            CustomChannelsRP45.findRP48(context,ownerRP46,entry.channel.id)?.let {channel ->if(!state.kidsMode) {
                active.firstOrNull()?.let {g ->LiveChannelNavigationRP40.save(state,LiveBrowseSnapshotRP40(
                    BrowserCategoryRP34(g.provider,g.category,CustomChannelsRP45.sourceRP61(channel)),
                    rows.map {BrowserChannelRP34(it.provider,it.channel)},query,rows.size,false))}
                state.openLivePlayer(CustomChannelsRP45.request(channel))
            }}
            return
        }
        val stamp=generation
        scope.launch {
            busy=true
            try {
                val found=repo.streams(manifest(entry.provider),entry.channel)
                if(stamp!=generation) return@launch
                when {found.isEmpty()->message=tr("El canal no devolvió enlaces.","No links returned for this channel.");found.size==1->play(entry,found.first());else->{chosen=entry;links=found}}
            } catch(e:CancellationException) {throw e} catch(_:Exception) {message=tr("No se pudo abrir el canal.","Could not open this channel.")}
            finally {if(stamp==generation) busy=false}
        }
    }
    if(TvSkinRP287.on && !state.easyModeRP79) {
        var searching by remember {mutableStateOf(query.isNotBlank())}
        val names=remember(rows) {rows.associate {it.key to IptvPlaylist.searchKey(it.channel.name)}}
        val visible=remember(rows,query,names) {val q=IptvPlaylist.searchKey(query);rows.filter {q.isBlank() || names[it.key].orEmpty().contains(q) || it.channel.number.toString()==query.trim()}}
        val numbers=remember(rows) {rows.withIndex().associate {(i,entry)->entry.key to (i+1)}}
        val saved=LiveLibrary.revision
        val favorites by androidx.compose.runtime.produceState(emptySet<String>(),saved,ownerRP46) {value=withContext(Dispatchers.IO) {LiveLibrary.favorites(context,state).map {it.provider+":"+it.channel.id}.toSet()}}
        BoxWithConstraints(modifier) {
            val columns=if(maxWidth>=640.dp) 2 else 1
            Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(),verticalAlignment=androidx.compose.ui.Alignment.CenterVertically) {
                    val names=androidx.compose.foundation.lazy.rememberLazyListState()
                    LazyRow(Modifier.weight(1f).tvEdgeRP287(names),state=names,horizontalArrangement=Arrangement.spacedBy(2.dp)) {items(groups,key={it.key}) {g->TvTextTabRP287(g.category.name,selected==g.key) {selected=g.key}}}
                    TvTextTabRP287("",searching,icon="search",description=tr("Buscar canales","Search channels")) {searching=!searching;if(!searching) {query="";state.liveSearch=""}}
                }
                if(searching) NativeTextField(query,{query=it;state.liveSearch=it},tr("Buscar canales","Search channels"),modifier=Modifier.fillMaxWidth().padding(horizontal=6.dp))
                if(busy) TvNoteRP287(tr("Cargando canales…","Loading channels…"),Modifier.padding(horizontal=14.dp))
                if(message.isNotBlank()) TvNoteRP287(message,Modifier.padding(horizontal=14.dp))
                if(!busy && groups.isEmpty()) FocusButton(tr("Reintentar","Retry")) {retry++}
                LazyVerticalGrid(GridCells.Fixed(columns),Modifier.weight(1f).fillMaxWidth().tvFadeRP287(),horizontalArrangement=Arrangement.spacedBy(16.dp),verticalArrangement=Arrangement.spacedBy(2.dp),contentPadding=PaddingValues(bottom=56.dp)) {
                    items(visible,key={it.key}) {entry->
                        val custom=entry.provider==CustomChannelsRP45.provider
                        TvChannelRowRP287(entry.channel.name,entry.channel.number.takeIf {it>0} ?: numbers.getValue(entry.key),entry.channel.poster,
                            listOf(entry.channel.number.takeIf {it>0 && !entry.channel.poster.isNullOrBlank()}?.toString().orEmpty(),active.firstOrNull()?.category?.name.orEmpty()).filter {it.isNotBlank()}.joinToString(" · "),entry.provider+":"+entry.channel.id in favorites,
                            onHold={if(custom) customManageRP48=CustomChannelsRP45.findRP48(context,ownerRP46,entry.channel.id) else LiveLibrary.toggle(context,state,entry.provider,entry.channel)}) {openChannel(entry)}
                    }
                    if(more && !busy) item(span={GridItemSpan(maxLineSpan)}) {TvTextTabRP287(tr("Cargar más canales","Load more channels"),false,icon="plus") {scope.launch {page(false)}}}
                }
            }
        }
    } else Column(modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Text(tr("CATEGORÍAS","CATEGORIES"),color=Muted)
        LazyRow(horizontalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(horizontal=4.dp,vertical=4.dp)) {
            items(groups,key={it.key}) {g ->HubCategoryChipRP42(g.category.name,selected==g.key) {selected=g.key}}
        }
        NativeTextField(query,{query=it;state.liveSearch=it},tr("Buscar canales","Search channels"),modifier=Modifier.fillMaxWidth())
        if(busy) Text(tr("Cargando canales…","Loading channels…"),color=Color.White)
        if(message.isNotBlank()) Text(message,color=Color.White)
        if(!busy && groups.isEmpty()) FocusButton(tr("Reintentar","Retry")) {retry++}
        val searchNames=remember(rows) {rows.associate {it.key to IptvPlaylist.searchKey(it.channel.name)}}
        val visible=remember(rows,query,searchNames) {val q=IptvPlaylist.searchKey(query);rows.filter {q.isBlank() || searchNames[it.key].orEmpty().contains(q) || it.channel.number.toString()==query.trim()}}
        val channelNumbersRP192 = remember(rows) { rows.withIndex().associate { (index, entry) -> entry.key to (index + 1) } }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
        val channelHeightRP188=(maxHeight-24.dp).coerceIn(150.dp,194.dp)
        LazyVerticalGrid(GridCells.Adaptive(210.dp),modifier=Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(14.dp),verticalArrangement=Arrangement.spacedBy(14.dp),contentPadding=PaddingValues(start=6.dp,end=6.dp,top=6.dp,bottom=18.dp)) {
            items(visible,key={it.key}) {entry ->
                if(entry.provider==CustomChannelsRP45.provider) HubEventCardRP41(entry.channel.number.takeIf {it>0}?.let {"$it · ${entry.channel.name}"} ?: entry.channel.name,entry.channel.poster,tr("EN VIVO · Mantén OK: opciones","LIVE · Hold OK: options"),onHoldRP48={customManageRP48=CustomChannelsRP45.findRP48(context,ownerRP46,entry.channel.id)},logoRP50=true,cardHeightRP188=channelHeightRP188,stableGridFocus=true) {openChannel(entry)}
                else LiveChannelTile(entry.channel,entry.channel.number.takeIf {it>0} ?: channelNumbersRP192.getValue(entry.key),false,{openChannel(entry)}) {LiveLibrary.toggle(context,state,entry.provider,entry.channel)}
            }
            if(more && !busy) item(span={GridItemSpan(maxLineSpan)}) {FocusButton(tr("Cargar más canales","Load more channels")) {scope.launch {page(false)}}}
        }
        }
    }
    if(links.isNotEmpty()) Dialog(onDismissRequest={links=emptyList();chosen=null},properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Column((if(TvSkinRP287.on) Modifier.consumeOpeningPress().width(560.dp).heightIn(max=480.dp).tvPanelRP287() else Modifier.fillMaxSize().background(Bg)).padding(if(TvSkinRP287.on) 22.dp else 30.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text(chosen?.channel?.name.orEmpty(),color=Color.White)
            FocusButton(tr("Cerrar","Close")) {links=emptyList();chosen=null}
            androidx.compose.foundation.lazy.LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)) {items(links) {stream ->FocusButton(stream.name+" · "+stream.title) {chosen?.let {play(it,stream)}}}}
        }
    }
    customManageRP48?.let {channel ->CustomChannelManageRP48(state,channel) {customManageRP48=null}}

}
