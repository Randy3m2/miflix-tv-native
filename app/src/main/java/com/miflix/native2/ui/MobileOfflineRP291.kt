package com.miflix.native2.ui

import android.app.DownloadManager
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.PlaybackProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Downloads only: which pages the app shows. It does not cut the connection and does not touch downloads.
 * When the network side is ready it can set [downloadsOnly] itself, for example after losing the connection.
 */
internal object OfflineModeRP291 {
    var downloadsOnly by mutableStateOf(false)
    private fun prefs(context:Context)=context.getSharedPreferences("brunio_mobile",0)
    fun load(context:Context,owner:String) {downloadsOnly=prefs(context).getBoolean("downloads_only:$owner",false)}
    fun save(context:Context,owner:String,on:Boolean) {downloadsOnly=on;prefs(context).edit().putBoolean("downloads_only:$owner",on).apply()}
    /** Kids profiles have no downloads page and Easy mode has no settings to leave this from. */
    fun active(state:AppState)=downloadsOnly && !state.kidsMode && !state.easyModeRP79
}

internal enum class DownloadLookRP291 {NONE,DOWNLOADING,PAUSED,UNAVAILABLE,PARTIAL,DONE}
internal data class DownloadMarkRP291(val look:DownloadLookRP291=DownloadLookRP291.NONE,val percent:Int?=null,val ready:Int=0,val expected:Int=0) {
    /** Nothing left to ask for: a tap shows the download instead of requesting it again. */
    val held get()=look==DownloadLookRP291.DONE || look==DownloadLookRP291.DOWNLOADING || look==DownloadLookRP291.PAUSED
}

internal object DownloadMarksRP291 {
    fun look(entry:MobileDownloadEntryRP134)=when(entry.status) {
        DownloadManager.STATUS_SUCCESSFUL->if(entry.uri!=null) DownloadLookRP291.DONE else DownloadLookRP291.UNAVAILABLE
        DownloadManager.STATUS_FAILED->DownloadLookRP291.UNAVAILABLE
        DownloadManager.STATUS_PAUSED->DownloadLookRP291.PAUSED
        else->DownloadLookRP291.DOWNLOADING
    }
    fun mark(entry:MobileDownloadEntryRP134?)=if(entry==null) DownloadMarkRP291() else DownloadMarkRP291(look(entry),if(MobileDownloadFormatRP276.pending(entry)) MobileDownloadFormatRP276.percent(entry) else null,if(look(entry)==DownloadLookRP291.DONE) 1 else 0,1)
    /** One movie, or the episodes of a season out of [expected]. */
    fun mark(entries:List<MobileDownloadEntryRP134>,expected:Int=1):DownloadMarkRP291 {
        if(entries.isEmpty()) return DownloadMarkRP291(expected=expected)
        val looks=entries.map(::look);val ready=looks.count {it==DownloadLookRP291.DONE};val all=maxOf(expected,entries.size)
        val pending=entries.filter {MobileDownloadFormatRP276.pending(it)}
        val sized=pending.filter {it.total>0}
        val percent=if(sized.isEmpty()) null else (sized.sumOf {it.bytes}*100/sized.sumOf {it.total}).toInt().coerceIn(0,100)
        val look=when {
            DownloadLookRP291.DOWNLOADING in looks->DownloadLookRP291.DOWNLOADING
            DownloadLookRP291.PAUSED in looks->DownloadLookRP291.PAUSED
            ready==all->DownloadLookRP291.DONE
            ready>0->DownloadLookRP291.PARTIAL
            else->DownloadLookRP291.UNAVAILABLE
        }
        return DownloadMarkRP291(look,percent,ready,all)
    }
    /** Short state, for the button. */
    fun word(mark:DownloadMarkRP291):String?=when(mark.look) {
        DownloadLookRP291.DONE->tr("Descargada","Saved")
        DownloadLookRP291.DOWNLOADING->mark.percent?.let {"$it%"} ?: tr("En cola","Queued")
        DownloadLookRP291.PAUSED->tr("En pausa","Paused")
        DownloadLookRP291.UNAVAILABLE->tr("Reintentar","Retry")
        else->null
    }
    fun line(mark:DownloadMarkRP291,series:Boolean,elsewhere:Int):String=when(mark.look) {
        DownloadLookRP291.DONE->if(series) tr("Temporada disponible sin conexión","Season available offline") else tr("Disponible sin conexión","Available offline")
        DownloadLookRP291.PARTIAL->"${mark.ready} "+tr("de","of")+" ${mark.expected} "+tr("episodios sin conexión","episodes available offline")
        DownloadLookRP291.DOWNLOADING->tr("Descargando","Downloading")+(mark.percent?.let {" · $it%"} ?: "")
        DownloadLookRP291.PAUSED->tr("Descarga en pausa · esperando la red","Download paused · waiting for the network")
        DownloadLookRP291.UNAVAILABLE->tr("El archivo descargado no está disponible","The downloaded file is unavailable")
        DownloadLookRP291.NONE->if(elsewhere<=0) "" else if(elsewhere==1) tr("1 episodio sin conexión","1 episode available offline") else "$elsewhere "+tr("episodios sin conexión","episodes available offline")
    }
}

/** Downloads of this profile, of one title or all of them. Reads again only while something is still arriving. Null until the first read. */
@Composable
internal fun rememberDownloadsRP291(cloudId:String?=null):State<List<MobileDownloadEntryRP134>?> {
    val context=LocalContext.current.applicationContext
    val scope=MobileDownloadsRP134.owner(context)
    val revision by MobileDownloadsRP134.revision.collectAsState()
    return produceState<List<MobileDownloadEntryRP134>?>(null,cloudId,scope,revision) {
        while(true) {
            val rows=withContext(Dispatchers.IO) {MobileDownloadsRP134.entries(context,scope).filter {cloudId==null || it.item.cloudId==cloudId}}
            value=rows
            if(rows.none(MobileDownloadFormatRP276::pending)) break
            delay(2000)
        }
    }
}

/** Arrow, ring, pause, warning or a filled check: each state has its own shape, not only its own color. */
@Composable
internal fun MobileDownloadGlyphRP291(mark:DownloadMarkRP291,size:Dp=22.dp,tint:Color=Color.White) {
    val blue=MobileLookRP274.progress
    when(mark.look) {
        DownloadLookRP291.NONE,DownloadLookRP291.PARTIAL->MobileGlyphRP274("download",tint=tint,size=size)
        DownloadLookRP291.DONE->Box(Modifier.size(size).background(blue,CircleShape),contentAlignment=Alignment.Center) {MobileGlyphRP274("check",size=size*.72f)}
        DownloadLookRP291.UNAVAILABLE->MobileGlyphRP274("alert",tint=Color(0xFFFFB86B),size=size)
        else->Box(Modifier.size(size),contentAlignment=Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val line=2.dp.toPx();val box=Size(this.size.width-line,this.size.height-line);val at=Offset(line/2,line/2)
                drawArc(tint.copy(alpha=.28f),0f,360f,false,at,box,style=Stroke(line))
                val turn=(mark.percent ?: 0)*3.6f
                if(turn>0f) drawArc(if(mark.look==DownloadLookRP291.PAUSED) tint.copy(alpha=.7f) else blue,-90f,turn,false,at,box,style=Stroke(line,cap=StrokeCap.Round))
            }
            MobileGlyphRP274(if(mark.look==DownloadLookRP291.PAUSED) "pause" else "down",tint=tint,filled=mark.look==DownloadLookRP291.PAUSED,size=size*.5f)
        }
    }
}

/** One quiet line on a title's page. */
@Composable
internal fun MobileDownloadLineRP291(mark:DownloadMarkRP291,series:Boolean,elsewhere:Int,modifier:Modifier=Modifier) {
    val text=DownloadMarksRP291.line(mark,series,elsewhere)
    if(text.isBlank()) return
    Row(modifier.semantics(mergeDescendants=true) {},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        MobileDownloadGlyphRP291(if(mark.look==DownloadLookRP291.NONE || mark.look==DownloadLookRP291.PARTIAL) DownloadMarkRP291(DownloadLookRP291.DONE) else mark,16.dp)
        Text(text,color=MobileLookRP274.ink,fontSize=13.sp,lineHeight=18.sp,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f,fill=false))
    }
}

/** Small mark over a still. Nothing while the episode is not downloaded. */
@Composable
internal fun MobileDownloadBadgeRP291(mark:DownloadMarkRP291,modifier:Modifier=Modifier) {
    if(mark.look==DownloadLookRP291.NONE) return
    val spoken=when(mark.look) {DownloadLookRP291.DONE->tr("Descargado","Downloaded");DownloadLookRP291.DOWNLOADING->tr("Descargando","Downloading");DownloadLookRP291.PAUSED->tr("Descarga en pausa","Download paused");else->tr("Descarga no disponible","Download unavailable")}
    Box(modifier.size(28.dp).clip(CircleShape).background(Color.Black.copy(alpha=.62f)).semantics {contentDescription=spoken},contentAlignment=Alignment.Center) {MobileDownloadGlyphRP291(mark,17.dp)}
}

/** Same shape for every page with nothing to show. */
@Composable
internal fun MobileEmptyRP291(icon:String,title:String,text:String,modifier:Modifier=Modifier,action:(@Composable ()->Unit)?=null) {
    Column(modifier.fillMaxWidth().wrapContentWidth().widthIn(max=420.dp).padding(horizontal=32.dp),horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.size(84.dp).background(Color.White.copy(alpha=.07f),CircleShape).border(1.dp,Color.White.copy(alpha=.08f),CircleShape),contentAlignment=Alignment.Center) {MobileGlyphRP274(icon,size=34.dp)}
        Text(title,color=Color.White,fontSize=22.sp,lineHeight=27.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,textAlign=TextAlign.Center,modifier=Modifier.padding(top=20.dp).semantics {heading()})
        Text(text,color=MobileLookRP274.soft,fontSize=15.sp,lineHeight=21.sp,textAlign=TextAlign.Center,modifier=Modifier.padding(top=8.dp))
        if(action!=null) Box(Modifier.padding(top=22.dp)) {action()}
    }
}

internal data class OfflineTitleRP291(val item:MediaSummary,val entries:List<MobileDownloadEntryRP134>) {
    val ready=entries.filter {it.uri!=null}
}

internal object OfflineShelfRP291 {
    fun titles(entries:List<MobileDownloadEntryRP134>)=entries.groupBy {it.item.cloudId}.values.map {rows->OfflineTitleRP291(rows.first().item,rows.sortedWith(compareBy({it.season},{it.episode})))}
    fun ready(entries:List<MobileDownloadEntryRP134>)=titles(entries).filter {it.ready.isNotEmpty()}
    private fun plain(text:String)=java.text.Normalizer.normalize(text.trim().lowercase(),java.text.Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"),"")
    /** Accents and capitals do not matter; every word has to appear. */
    fun search(titles:List<OfflineTitleRP291>,query:String):List<OfflineTitleRP291> {
        val words=plain(query).split(Regex("\\s+")).filter {it.isNotBlank()}
        return if(words.isEmpty()) titles else titles.filter {title->plain(title.item.title+" "+title.item.year).let {name->words.all {it in name}}}
    }
    private fun key(entry:MobileDownloadEntryRP134)=if(entry.season>0) "${entry.item.cloudId}:s${entry.season}e${entry.episode}" else entry.item.cloudId
    fun progress(all:Map<String,PlaybackProgress>,entry:MobileDownloadEntryRP134)=all[key(entry)] ?: all[entry.item.cloudId]?.takeIf {entry.season==0 || (it.season==entry.season && it.episode==entry.episode)}
    /** Started and not finished among what can really play. */
    fun started(title:OfflineTitleRP291,all:Map<String,PlaybackProgress>)=title.ready.firstOrNull {MobileDetailFormatRP275.unfinished(progress(all,it))}
    /** What Play opens: the one being watched, else the first not finished, else the first. */
    fun next(title:OfflineTitleRP291,all:Map<String,PlaybackProgress>)=started(title,all) ?: title.ready.firstOrNull {(progress(all,it)?.percent ?: 0.0)<96.0} ?: title.ready.firstOrNull()
    fun code(entry:MobileDownloadEntryRP134)=if(entry.season>0) tr("T","S")+entry.season+" E"+entry.episode else ""
    fun size(entries:List<MobileDownloadEntryRP134>)=String.format(java.util.Locale.US,"%.1f GB",entries.sumOf {it.bytes.coerceAtLeast(0)}/1_000_000_000.0)
    fun count(titles:Int)=if(titles==1) tr("1 título","1 title") else "$titles "+tr("títulos","titles")
}

@Composable
internal fun MobileOfflineNoticeRP291(state:AppState,modifier:Modifier=Modifier) {
    val context=LocalContext.current
    val shape=RoundedCornerShape(18.dp)
    Row(modifier.fillMaxWidth().clip(shape).background(Color.White.copy(alpha=.07f)).border(1.dp,Color.White.copy(alpha=.08f),shape).padding(start=16.dp,end=6.dp,top=8.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        MobileGlyphRP274("offline",size=20.dp)
        Column(Modifier.weight(1f)) {
            Text(tr("Solo descargas","Downloads only"),color=Color.White,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold)
            Text(if(mobileTabletRP280()) tr("Lo guardado en esta tableta","What is saved on this tablet") else tr("Lo guardado en este celular","What is saved on this phone"),color=MobileLookRP274.soft,fontSize=13.sp,lineHeight=17.sp)
        }
        MobileRowActionRP278(tr("Salir","Exit")) {OfflineModeRP291.save(context,state.localExtrasScope(),false)}
    }
}

@Composable
private fun MobileOfflineEmptyRP291(state:AppState,modifier:Modifier) {
    val context=LocalContext.current
    MobileEmptyRP291("download",tr("Nada descargado todavía","Nothing downloaded yet"),tr("Descarga una película o una temporada desde su página y la verás aquí, aunque no tengas conexión.","Download a movie or a season from its page and it will be here, even without a connection."),modifier) {
        MobilePillRP274(tr("Ver el catálogo","Browse the catalog"),primary=true) {OfflineModeRP291.save(context,state.localExtrasScope(),false);state.screen=Screen.HOME}
    }
}

@Composable
private fun MobileOfflinePosterRP291(state:AppState,title:OfflineTitleRP291,modifier:Modifier,open:()->Unit) {
    val shape=RoundedCornerShape(10.dp)
    val percent=OfflineShelfRP291.started(title,state.progress)?.let {OfflineShelfRP291.progress(state.progress,it)?.percent}
    Column(modifier.clickable(role=Role.Button,onClick=open).semantics(mergeDescendants=true) {contentDescription=title.item.title}) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f/3f).clip(shape).background(MobilePanelRP133).border(1.dp,Color.White.copy(alpha=.09f),shape)) {
            AsyncImage(title.item.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            MobileDownloadBadgeRP291(DownloadMarkRP291(DownloadLookRP291.DONE),Modifier.align(Alignment.TopEnd).padding(7.dp))
            if(percent!=null) MobileProgressRP274(percent,Modifier.align(Alignment.BottomStart).padding(8.dp))
        }
        Text(title.item.title,color=Color.White,fontSize=13.sp,lineHeight=17.sp,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=7.dp))
        val note=if(title.item.type=="series") (if(title.ready.size==1) tr("1 episodio","1 episode") else "${title.ready.size} "+tr("episodios","episodes")) else title.item.year
        if(note.isNotBlank()) Text(note,color=MobileLookRP274.soft,fontSize=12.sp,lineHeight=16.sp)
    }
}

/** Everything of one title that plays without a connection. */
@Composable
private fun MobileOfflineTitleRP291(state:AppState,title:OfflineTitleRP291,returnTo:Screen,close:()->Unit) {
    MobileSheetRP274(title.item.title,close,title.item.year,lead={MobileSheetPosterRP291(title.item)}) {
        title.ready.forEach {entry->
            val progress=OfflineShelfRP291.progress(state.progress,entry)
            val left=MobileHomeFormatRP274.minutesLeft(progress)?.takeIf {MobileDetailFormatRP275.unfinished(progress)}?.let {tr("Quedan $it min","$it min left")}
            MobileSheetRowRP274(if(entry.season>0) OfflineShelfRP291.code(entry) else if(left!=null) tr("Continuar","Continue") else tr("Reproducir","Play"),"play",left ?: if((progress?.percent ?: 0.0)>=96.0) tr("Visto","Watched") else null) {close();state.openMobileDownloadRP134(entry,returnTo=returnTo)}
        }
        MobileDividerRP278()
        MobileSheetRowRP274(tr("Administrar descargas","Manage downloads"),"download") {close();state.screen=Screen.DOWNLOADS}
    }
}

@Composable
internal fun MobileOfflineHomeRP291(state:AppState,remote:()->Unit) {
    val files by rememberDownloadsRP291()
    val entries=files
    val titles=remember(entries) {OfflineShelfRP291.ready(entries.orEmpty())}
    var chosen by remember {mutableStateOf<String?>(null)}
    titles.firstOrNull {it.item.cloudId==chosen}?.let {MobileOfflineTitleRP291(state,it,Screen.HOME) {chosen=null}}
    val watching=titles.filter {OfflineShelfRP291.started(it,state.progress)!=null}
    val hero=watching.firstOrNull() ?: titles.firstOrNull()
    val tablet=mobileTabletRP280();val margin=mobileMarginRP280()
    val arriving=entries.orEmpty().count(MobileDownloadFormatRP276::pending)
    Box(Modifier.fillMaxSize()) {
        MobileAmbientRP274(hero?.item?.poster)
        LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),verticalArrangement=Arrangement.spacedBy(34.dp),contentPadding=PaddingValues(bottom=mobileBottomRP278())) {
            item("header") {
                if(hero==null || tablet) Column(Modifier.statusBarsPadding()) {MobileTopBarRP274(state,remote=remote)}
                else Box {MobileOfflineArtRP291(hero.item);Column(Modifier.statusBarsPadding()) {MobileTopBarRP274(state,remote=remote)};Box(Modifier.align(Alignment.BottomCenter)) {MobileOfflineHeroRP291(state,hero)}}
            }
            item("notice") {MobileOfflineNoticeRP291(state,Modifier.padding(horizontal=margin).widthIn(max=520.dp))}
            if(hero!=null && tablet) item("hero") {Row(Modifier.padding(horizontal=margin),horizontalArrangement=Arrangement.spacedBy(34.dp),verticalAlignment=Alignment.CenterVertically) {
                AsyncImage(hero.item.poster,null,Modifier.width(210.dp).aspectRatio(2f/3f).clip(RoundedCornerShape(20.dp)).background(MobilePanelRP133),contentScale=ContentScale.Crop)
                MobileOfflineHeroRP291(state,hero)
            }}
            if(entries==null) item("loading") {MobileNoteRP276(tr("Leyendo tus descargas…","Reading your downloads…"),Modifier.padding(horizontal=margin))}
            else if(titles.isEmpty()) item("empty") {MobileOfflineEmptyRP291(state,Modifier.padding(top=48.dp))}
            fun shelf(key:String,name:String,rows:List<OfflineTitleRP291>) {
                if(rows.isNotEmpty()) item(key) {Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    MobileHeadingRP274(name,margin)
                    LazyRow(contentPadding=PaddingValues(horizontal=margin),horizontalArrangement=Arrangement.spacedBy(if(tablet) 14.dp else 10.dp)) {items(rows,key={it.item.cloudId}) {title->MobileOfflinePosterRP291(state,title,Modifier.width(if(tablet) 156.dp else 132.dp)) {chosen=title.item.cloudId}}}
                }}
            }
            shelf("watching",tr("Seguir viendo","Continue Watching"),watching)
            shelf("movies",tr("Películas descargadas","Downloaded movies"),titles.filter {it.item.type=="movie"})
            shelf("series",tr("Series descargadas","Downloaded series"),titles.filter {it.item.type=="series"})
            if(arriving>0) item("arriving") {MobileSettingRP278(if(arriving==1) tr("1 descarga en curso","1 download in progress") else "$arriving "+tr("descargas en curso","downloads in progress"),"download") {state.screen=Screen.DOWNLOADS}}
        }
    }
}

@Composable
private fun MobileOfflineArtRP291(item:MediaSummary) {
    val screen=LocalConfiguration.current
    val height=minOf(screen.screenWidthDp*1.2f,screen.screenHeightDp*.62f).dp.coerceAtLeast(200.dp)
    AsyncImage(item.poster,null,Modifier.fillMaxWidth().height(height+92.dp).padding(bottom=92.dp).mobileFadeRP274(0f to Color.Black.copy(alpha=.75f),.2f to Color.Black,.72f to Color.Black,1f to Color.Transparent).settleRP285(item.cloudId),contentScale=ContentScale.Crop,alignment=BiasAlignment(0f,.3f))
}

@Composable
private fun MobileOfflineHeroRP291(state:AppState,title:OfflineTitleRP291) {
    val entry=OfflineShelfRP291.next(title,state.progress) ?: return
    val progress=OfflineShelfRP291.progress(state.progress,entry)
    val tablet=mobileTabletRP280()
    Column(Modifier.padding(horizontal=20.dp).widthIn(max=460.dp),horizontalAlignment=if(tablet) Alignment.Start else Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
        if(tablet) Text(title.item.title,color=Color.White,fontSize=48.sp,lineHeight=52.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.04).em,maxLines=2,overflow=TextOverflow.Ellipsis)
        val meta=listOf(if(tablet) "" else title.item.title,OfflineShelfRP291.code(entry),title.item.year,if(MobileDetailFormatRP275.unfinished(progress)) MobileHomeFormatRP274.minutesLeft(progress)?.let {tr("Quedan $it min","$it min left")}.orEmpty() else "").filter {it.isNotBlank()}.joinToString("  ·  ")
        Text(meta,color=MobileLookRP274.ink,fontSize=if(tablet) 16.sp else 14.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        MobilePillRP274(if(MobileDetailFormatRP275.unfinished(progress)) tr("Continuar","Continue") else tr("Reproducir","Play"),Modifier.padding(top=4.dp).widthIn(min=220.dp),"play") {state.openMobileDownloadRP134(entry,returnTo=Screen.HOME)}
    }
}

@Composable
internal fun MobileOfflineSearchRP291(state:AppState,remote:()->Unit) {
    var query by rememberSaveable {mutableStateOf("")}
    val files by rememberDownloadsRP291()
    val titles=remember(files) {OfflineShelfRP291.ready(files.orEmpty())}
    val found=remember(titles,query) {OfflineShelfRP291.search(titles,query)}
    var chosen by remember {mutableStateOf<String?>(null)}
    titles.firstOrNull {it.item.cloudId==chosen}?.let {MobileOfflineTitleRP291(state,it,Screen.SEARCH) {chosen=null}}
    val tablet=mobileTabletRP280();val margin=mobileMarginRP280()
    Box(Modifier.fillMaxSize()) {
        MobileAmbientRP274(found.firstOrNull()?.item?.poster)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top)).imePadding()) {
            MobileTopBarRP274(state,title=tr("Buscar","Search"),remote=remote)
            if(titles.isNotEmpty()) MobileSearchFieldRP276(query,{query=it},Modifier.padding(horizontal=margin).widthIn(max=666.dp),label=tr("Buscar en tus descargas","Search your downloads"),voice=null)
            LazyVerticalGrid(GridCells.Adaptive(if(tablet) 140.dp else 100.dp),Modifier.weight(1f),contentPadding=PaddingValues(start=margin,end=margin,top=14.dp,bottom=mobileBottomRP278()),horizontalArrangement=Arrangement.spacedBy(if(tablet) 14.dp else 10.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                item("notice",span={GridItemSpan(maxLineSpan)}) {MobileOfflineNoticeRP291(state,Modifier.widthIn(max=520.dp))}
                if(files!=null && titles.isEmpty()) item("empty",span={GridItemSpan(maxLineSpan)}) {MobileOfflineEmptyRP291(state,Modifier.padding(top=40.dp))}
                else if(files!=null && found.isEmpty()) item("none",span={GridItemSpan(maxLineSpan)}) {MobileEmptyRP291("search",tr("No está entre tus descargas","Not in your downloads"),tr("Sal de Solo descargas para buscar en todo el catálogo.","Exit Downloads only to search the whole catalog."),Modifier.padding(top=40.dp))}
                items(found,key={it.item.cloudId}) {title->MobileOfflinePosterRP291(state,title,Modifier.fillMaxWidth()) {chosen=title.item.cloudId}}
            }
        }
    }
}

/** Settings page. The switch only chooses what the app shows, and says so. */
@Composable
internal fun MobileOfflineSettingsRP291(state:AppState,back:()->Unit) {
    val context=LocalContext.current
    val files by rememberDownloadsRP291()
    val all=files.orEmpty();val ready=remember(all) {OfflineShelfRP291.ready(all)}
    val tablet=mobileTabletRP280()
    MobileSubPageRP278(state,tr("Descargas","Downloads"),back) {
        item("mode") {
            MobileSettingRP278(tr("Solo descargas","Downloads only"),"offline",
                if(tablet) tr("Inicio, Buscar y Biblioteca muestran solo lo guardado en esta tableta.","Home, Search and Library show only what is saved on this tablet.") else tr("Inicio, Buscar y Biblioteca muestran solo lo guardado en este celular.","Home, Search and Library show only what is saved on this phone."),
                on=OfflineModeRP291.downloadsOnly) {OfflineModeRP291.save(context,state.localExtrasScope(),!OfflineModeRP291.downloadsOnly)}
            MobileNoteRP276(tr("No desactiva el Wi-Fi ni los datos: BruniO puede seguir usando internet, por ejemplo para guardar tu progreso.","It does not turn off Wi-Fi or mobile data: BruniO may still use the internet, for example to save your progress."),Modifier.padding(horizontal=20.dp))
            MobileDividerRP278()
        }
        item("saved") {
            MobileSettingRP278(tr("Ver descargas","View downloads"),"download",value=if(ready.isEmpty()) tr("Ninguna","None") else OfflineShelfRP291.count(ready.size)+" · "+OfflineShelfRP291.size(all)) {state.screen=Screen.DOWNLOADS}
        }
    }
}
