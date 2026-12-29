@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.miflix.native2.ui

import android.app.DownloadManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.data.FavoriteSyncRP164
import com.miflix.native2.data.MyListPageRP261
import com.miflix.native2.data.ReleaseAlertsRP164
import com.miflix.native2.model.MediaSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

internal object MobileDownloadFormatRP276 {
    private val active=listOf(DownloadManager.STATUS_PENDING,DownloadManager.STATUS_RUNNING,DownloadManager.STATUS_PAUSED)
    fun pending(entry:MobileDownloadEntryRP134)=entry.status in active
    /** Null while the size is unknown. */
    fun percent(entry:MobileDownloadEntryRP134):Int?=if(entry.total>0) (entry.bytes*100/entry.total).toInt().coerceIn(0,100) else null
    fun status(entry:MobileDownloadEntryRP134)=when(entry.status) {
        DownloadManager.STATUS_SUCCESSFUL->if(entry.uri!=null) tr("Lista","Ready") else tr("Archivo no disponible","File unavailable")
        DownloadManager.STATUS_FAILED->tr("Falló · código ","Failed · code ")+entry.reason
        DownloadManager.STATUS_PAUSED->tr("En espera de red / sistema","Waiting for network / system")
        else->percent(entry)?.let {"$it%"} ?: "${entry.bytes/1024/1024} MB"
    }
}

/** Mi lista, Colecciones and Descargas share one page, so the header stays in place between tabs. */
@Composable
internal fun MobileLibraryRP276(state:AppState,destination:Screen,collections:Boolean,showCollections:(Boolean)->Unit,remote:()->Unit,offline:Boolean=false) {
    val context=LocalContext.current
    val app=context.applicationContext
    // Downloads only: the other two tabs need the network, so the page stays on Descargas.
    val downloads=offline || destination==Screen.DOWNLOADS
    val owner=state.myListKey
    var sheet by remember {mutableStateOf("")}
    var editing by remember(owner) {mutableStateOf<String?>(null)}
    var removing by remember {mutableStateOf<MobileDownloadEntryRP134?>(null)}
    var bulkRemove by remember(owner) {mutableStateOf<List<MobileDownloadEntryRP134>>(emptyList())}

    // Mi lista
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {state.configureReleaseAlertsRP164()}
    var limit by rememberSaveable(owner) {mutableIntStateOf(FavoriteSyncRP164.PAGE)}
    var retry by remember(owner) {mutableIntStateOf(0)}
    val ids=state.favorites.filter(FavoriteSyncRP164::valid).distinct()
    val page=MyListPageRP261.grid(ids,limit)
    LaunchedEffect(owner,page.ids,retry,downloads) {if(!downloads) state.loadMyListPage(owner,page.ids)}
    val cached=state.myListRows(owner).associateBy {it.cloudId}
    val saved=page.ids.mapNotNull {cached[it]}

    // Descargas
    val scope=MobileDownloadsRP134.owner(app)
    val revision by MobileDownloadsRP134.revision.collectAsState()
    var files by remember(scope) {mutableStateOf<List<MobileDownloadEntryRP134>?>(null)}
    LaunchedEffect(scope,revision,downloads) {
        if(!downloads) return@LaunchedEffect
        do {
            val rows=withContext(Dispatchers.IO) {MobileDownloadsRP134.entries(app,scope)}
            files=rows
            val pending=rows.any(MobileDownloadFormatRP276::pending)
            if(pending) delay(1500)
        } while(pending && isActive)
    }

    val watched=files.orEmpty().filter {entry->
        val key=if(entry.season>0) "${entry.item.cloudId}:s${entry.season}e${entry.episode}" else entry.item.cloudId
        val progress=state.progress[key] ?: state.progress[entry.item.cloudId]?.takeIf {
            entry.season==0 || (it.season==entry.season && it.episode==entry.episode)
        }
        entry.status==DownloadManager.STATUS_SUCCESSFUL && entry.uri!=null && (progress?.percent ?: 0.0)>=90
    }
    val freeBytes by produceState(0L,revision,downloads) {
        if(downloads) value=withContext(Dispatchers.IO) {app.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)?.usableSpace ?: 0L}
    }
    fun gb(bytes:Long)=String.format(java.util.Locale.US,"%.2f GB",bytes/1_000_000_000.0)
    if(bulkRemove.isNotEmpty()) MobileSheetRP274(tr("Eliminar descargas vistas","Remove watched downloads"),{bulkRemove=emptyList()}) {
        MobileNoteRP276(tr("Se eliminarán ${bulkRemove.size} archivos de este perfil.","${bulkRemove.size} files from this profile will be removed.")+" · "+gb(bulkRemove.sumOf {it.bytes.coerceAtLeast(0)}),Modifier.padding(horizontal=20.dp))
        MobileSheetRowRP274(tr("Eliminar archivos","Delete files"),"trash") {
            val chosen=bulkRemove;bulkRemove=emptyList()
            state.launch {withContext(Dispatchers.IO) {chosen.forEach {MobileDownloadsRP134.remove(app,it.id,scope)}}}
        }
    }
    fun refresh() {state.launch {state.refreshFavoritesRP164();retry++}}
    when(sheet) {
        "more"->MobileSheetRP274(tr("Mi lista","My list"),{sheet=""}) {
            MobileSheetRowRP274(tr("Actualizar","Refresh"),"refresh") {sheet="";refresh()}
            MobileSheetRowRP274(tr("Importar de Trakt","Import from Trakt"),"download") {sheet="";state.launch {state.traktImport();state.refreshFavoritesRP164()}}
            if(!ReleaseAlertsRP164.allowed(context)) MobileSheetRowRP274(tr("Activar avisos de estrenos","Enable release alerts"),"bell") {
                sheet="";if(android.os.Build.VERSION.SDK_INT>=33) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
            if(!state.kidsMode && !state.easyModeRP79) MobileSheetRowRP274(tr("Calendario de estrenos","Release calendar"),"calendar") {sheet="";state.screen=Screen.CALENDAR}
        }
        "collections"->MobileCollectionsRP204(state,initial=editing) {sheet="";editing=null}
    }
    removing?.let {entry->MobileSheetRP274(tr("Eliminar descarga","Remove download"),{removing=null}) {
        MobileNoteRP276(entry.item.title+(if(entry.season>0) " · "+tr("T","S")+entry.season+" E"+entry.episode else "")+"\n"+(if(mobileTabletRP280()) tr("Se eliminará el archivo guardado en esta tableta.","The file saved on this tablet will be removed.") else tr("Se eliminará el archivo guardado en este celular.","The file saved on this phone will be removed.")),Modifier.padding(horizontal=20.dp))
        MobileSheetRowRP274(tr("Eliminar archivo","Delete file"),"trash") {MobileDownloadsRP134.remove(app,entry.id,scope);removing=null}
    }}

    val resume=if(offline || "continue" in state.hiddenHomeRows) null else state.localRecommendations(if(state.kidsMode) state.kidsContinue.toList() else state.continueWatching.toList()).firstOrNull {it.id>0}
    val width=LocalConfiguration.current.screenWidthDp
    val tablet=mobileTabletRP280()
    val margin=mobileMarginRP280()
    val columns=if(tablet) MobileTabletFormatRP281.columns(width-margin.value.toInt()*2,width>LocalConfiguration.current.screenHeightDp) else if(width>=600) (width/170).coerceIn(3,8) else 2
    val gap=if(tablet) 14.dp else 12.dp
    val split=mobileSplitRP281()
    val list=rememberLazyListState()
    val listActions:@Composable ()->Unit={
        MobileGlyphButtonRP274("refresh",tr("Actualizar","Refresh")) {refresh()}
        MobileGlyphButtonRP274("more",tr("Más opciones de Mi lista","More My list options")) {sheet="more"}
    }
    val count=if(ids.size==1) tr("1 título","1 title") else "${ids.size} "+tr("títulos","titles")
    Box(Modifier.fillMaxSize()) {
        MobileAmbientRP274(resume?.poster ?: resume?.backdrop ?: saved.firstOrNull()?.poster)
        LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),state=list,
            contentPadding=PaddingValues(bottom=WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()+MobileLookRP274.dockSpace+24.dp)) {
            item("header") {if(tablet) MobileTabletLibraryHeroRP281(state,resume,list,remote) else MobileLibraryHeaderRP276(state,resume,remote)}
            if(offline) item("offline") {MobileOfflineNoticeRP291(state,Modifier.padding(horizontal=margin).padding(bottom=8.dp).widthIn(max=520.dp))}
            else item("tabs") {
                val size=if(tablet) 20.sp else 18.sp
                val tabs:@Composable (Modifier)->Unit={modifier->FlowRow(modifier.selectableGroup(),horizontalArrangement=Arrangement.spacedBy(if(tablet) 30.dp else 22.dp)) {
                    MobileTextTabRP274(tr("Mi lista","My list"),!downloads && !collections,size) {showCollections(false);state.screen=Screen.MY_LIST}
                    MobileTextTabRP274(tr("Colecciones","Collections"),!downloads && collections,size) {showCollections(true);state.screen=Screen.MY_LIST}
                    if(!state.kidsMode) MobileTextTabRP274(tr("Descargas","Downloads"),downloads,size) {state.screen=Screen.DOWNLOADS}
                }}
                if(!tablet) tabs(Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(top=if(resume==null) 4.dp else 22.dp))
                else FlowRow(Modifier.fillMaxWidth().padding(start=margin,end=margin-11.dp).padding(top=if(resume==null) 4.dp else 18.dp,bottom=8.dp),horizontalArrangement=Arrangement.SpaceBetween,itemVerticalAlignment=Alignment.CenterVertically) {
                    tabs(Modifier)
                    if(!downloads && !collections) Row(verticalAlignment=Alignment.CenterVertically) {
                        Text(count,color=MobileLookRP274.soft,fontSize=15.sp,modifier=Modifier.padding(end=12.dp))
                        listActions()
                    }
                }
            }
            when {
                downloads && files!=null && files.orEmpty().isEmpty()->item("download-empty") {
                    if(state.mobileDownloadStatusRP134.isNotBlank()) MobileNoteRP276(state.mobileDownloadStatusRP134,Modifier.padding(horizontal=margin))
                    MobileEmptyRP291("download",tr("Nada descargado todavía","Nothing downloaded yet"),tr("Descarga una película o una temporada desde su página y la verás aquí, aunque no tengas conexión.","Download a movie or a season from its page and it will be here, even without a connection."),Modifier.padding(top=56.dp))
                }
                downloads->{
                    item("storage-rp290") {
                        Column(Modifier.fillMaxWidth().padding(horizontal=margin,vertical=12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text(tr("Almacenamiento","Storage"),color=Color.White,fontSize=18.sp,fontWeight=FontWeight.SemiBold)
                            Text(tr("Descargas de este perfil","This profile’s downloads")+" · "+gb(files.orEmpty().sumOf {it.bytes.coerceAtLeast(0)}),color=MobileLookRP274.soft,fontSize=14.sp)
                            Text(tr("Espacio disponible","Free space")+" · "+gb(freeBytes),color=MobileLookRP274.soft,fontSize=14.sp)
                            if(watched.isNotEmpty()) MobilePillRP274(tr("Eliminar vistas","Remove watched")+" (${watched.size})",Modifier.fillMaxWidth(),"trash",primary=false) {bulkRemove=watched.toList()}
                        }
                    }
                    downloadsRP276(state,files,app,scope,margin,if(split) 2 else 1) {removing=it}
                }
                collections->collectionsRP276(state,margin,if(tablet) 160.dp else 118.dp) {editing=it;sheet="collections"}
                else->{
                    if(!tablet) item("list-actions") {
                        Row(Modifier.fillMaxWidth().padding(start=20.dp,end=9.dp),verticalAlignment=Alignment.CenterVertically) {
                            Text(count,color=MobileLookRP274.soft,fontSize=14.sp,modifier=Modifier.weight(1f))
                            listActions()
                        }
                    }
                    listOf("sync" to state.favoritesSyncMessageRP164,"load" to state.myListMessage).filter {it.second.isNotBlank()}.forEach {(key,text)->item("message-$key") {MobileNoteRP276(text,Modifier.padding(horizontal=margin))}}
                    if(ids.isEmpty()) item("list-empty") {MobileNoteRP276(tr("Toca + en un título para guardarlo aquí.","Tap + on a title to save it here."),Modifier.padding(horizontal=margin))}
                    else if(saved.isEmpty() && state.myListLoading) item("list-loading") {MobileNoteRP276(tr("Cargando…","Loading…"),Modifier.padding(horizontal=margin))}
                    items(saved.chunked(columns),key={row->row.first().cloudId}) {row->
                        Row(Modifier.padding(horizontal=margin).padding(top=4.dp,bottom=if(tablet) 10.dp else 8.dp),horizontalArrangement=Arrangement.spacedBy(gap)) {
                            row.forEach {MobilePosterRP274(state,it,Modifier.weight(1f))}
                            repeat(columns-row.size) {Spacer(Modifier.weight(1f))}
                        }
                    }
                    if(page.moreGrid && !state.myListLoading) item("list-more") {MobilePillRP274(tr("Cargar más","Load more"),Modifier.padding(horizontal=margin,vertical=12.dp).fillMaxWidth(),"plus",primary=false) {limit+=FavoriteSyncRP164.PAGE}}
                }
            }
        }
    }
}

@Composable
private fun MobileLibraryHeaderRP276(state:AppState,item:MediaSummary?,remote:()->Unit) {
    val title=tr("Biblioteca","Library")
    if(item==null) {Box(Modifier.statusBarsPadding()) {MobileTopBarRP274(state,title=title,remote=remote)};return}
    val screenHeight=LocalConfiguration.current.screenHeightDp.dp
    val progress=state.progress[item.cloudId]
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val height=(if(maxWidth>=600.dp) maxWidth*.5f else maxWidth*.98f).coerceAtMost(minOf(screenHeight*.5f,screenHeight-170.dp)).coerceAtLeast(200.dp)
        Column {
            Box(Modifier.fillMaxWidth().height(height)) {
                AsyncImage(item.backdrop ?: MobileHomeFormatRP274.largePoster(item.poster),null,Modifier.fillMaxSize()
                    .mobileFadeRP274(0f to Color.Black,.5f to Color.Black,.8f to Color.Black.copy(alpha=.5f),1f to Color.Transparent)
                    .clickable(onClickLabel=tr("Ver detalles","View details")) {state.launch {state.open(item)}},contentScale=ContentScale.Crop)
                Box(Modifier.fillMaxWidth().height(170.dp).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha=.68f),Color.Transparent))))
                Box(Modifier.statusBarsPadding()) {MobileTopBarRP274(state,title=title,remote=remote)}
                Text(item.title,color=Color.White,fontSize=28.sp,lineHeight=33.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.BottomStart).padding(horizontal=20.dp))
            }
            Column(Modifier.widthIn(max=460.dp).padding(horizontal=20.dp)) {
                val target=if(item.type=="series" && progress!=null && progress.episode>0) state.tmdb.displayEpisode(item.id,progress.season,progress.episode) else null
                Row(Modifier.fillMaxWidth().padding(top=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                    if(target!=null) Text(tr("T","S")+target.first+" E"+target.second,color=MobileLookRP274.ink,fontSize=14.sp)
                    if((progress?.percent ?: 0.0)>0) MobileProgressRP274(progress?.percent ?: 0.0,Modifier.weight(1f))
                    MobileHomeFormatRP274.minutesLeft(progress)?.let {Text(tr("Quedan $it min","$it min left"),color=MobileLookRP274.ink,fontSize=14.sp,maxLines=1)}
                }
                MobilePillRP274(if(MobileDetailFormatRP275.unfinished(progress)) tr("Continuar","Continue") else tr("Reproducir","Play"),Modifier.padding(top=16.dp).fillMaxWidth(),"play") {state.launch {playFromHomeRP274(state,item)}}
            }
        }
    }
}

private fun LazyListScope.collectionsRP276(state:AppState,margin:androidx.compose.ui.unit.Dp,poster:androidx.compose.ui.unit.Dp,edit:(String?)->Unit) {
    val extras=state.localExtras
    val rows=extras.lists(state.localExtrasScope())
    item("collections-new") {
        MobilePillRP274(if(rows.isEmpty()) tr("Crear colección","Create collection") else tr("Crear u ordenar colecciones","Create or sort collections"),Modifier.padding(horizontal=margin).padding(top=8.dp,bottom=8.dp).then(if(margin>20.dp) Modifier else Modifier.fillMaxWidth()),"plus",primary=false) {edit(null)}
    }
    if(rows.isEmpty()) item("collections-empty") {MobileNoteRP276(tr("Agrupa títulos a tu manera, por ejemplo “Para el fin de semana”.","Group titles your way, for example “For the weekend”."),Modifier.padding(horizontal=margin))}
    items(rows,key={"collection:"+it.optString("id")}) {row->
        val titles=extras.listItems(row)
        Column(Modifier.padding(top=14.dp)) {
            Row(Modifier.fillMaxWidth().padding(start=margin,end=margin-8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(row.optString("name"),color=Color.White,fontSize=18.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
                Text(titles.size.toString(),color=MobileLookRP274.soft,fontSize=15.sp)
                Box(Modifier.heightIn(min=44.dp).clickable(onClickLabel=tr("Editar colección","Edit collection")) {edit(row.optString("id"))}.padding(horizontal=8.dp),contentAlignment=Alignment.Center) {Text(tr("Editar","Edit"),color=Color.White,fontSize=15.sp,fontWeight=FontWeight.Medium)}
            }
            if(titles.isEmpty()) MobileNoteRP276(tr("Añade títulos desde Más, en su página.","Add titles from More, on their page."),Modifier.padding(horizontal=margin))
            else LazyRow(contentPadding=PaddingValues(horizontal=margin),horizontalArrangement=Arrangement.spacedBy(if(margin>20.dp) 14.dp else 10.dp)) {items(titles,key={it.cloudId}) {MobilePosterRP274(state,it,Modifier.width(poster))}}
        }
    }
}

private fun LazyListScope.downloadsRP276(state:AppState,files:List<MobileDownloadEntryRP134>?,app:android.content.Context,scope:String,margin:androidx.compose.ui.unit.Dp,across:Int,remove:(MobileDownloadEntryRP134)->Unit) {
    if(state.mobileDownloadStatusRP134.isNotBlank()) item("download-status") {MobileNoteRP276(state.mobileDownloadStatusRP134,Modifier.padding(horizontal=margin))}
    files.orEmpty().groupBy {it.item.cloudId+":"+it.season}.toList().chunked(across).forEach {line->
        item("download:"+line.first().first) {Row(Modifier.padding(horizontal=margin),horizontalArrangement=Arrangement.spacedBy(48.dp)) {
            line.forEach {(_,entries)->
            val first=entries.first();val ready=entries.count {it.uri!=null}
            val expected=MobileDownloadsRP134.planned(app,scope,first.item,first.season).coerceAtLeast(entries.size)
            Column(Modifier.weight(1f).padding(top=14.dp)) {
                Row(horizontalArrangement=Arrangement.spacedBy(16.dp),verticalAlignment=Alignment.CenterVertically) {
                    AsyncImage(first.item.poster,null,Modifier.width(72.dp).aspectRatio(2f/3f).clip(RoundedCornerShape(10.dp)).background(MobilePanelRP133),contentScale=ContentScale.Crop)
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                        Text(first.item.title,color=Color.White,fontSize=17.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.015).em,maxLines=2,overflow=TextOverflow.Ellipsis)
                        Text(if(first.season>0) tr("Temporada ","Season ")+first.season+" · $ready / $expected "+tr("listos","ready") else if(ready>0) tr("Lista para ver sin conexión","Ready to watch offline") else DownloadMarksRP291.line(DownloadMarksRP291.mark(entries),false,0),color=MobileLookRP274.soft,fontSize=14.sp)
                    }
                }
                entries.forEach {entry->
                    Row(Modifier.fillMaxWidth().heightIn(min=52.dp),verticalAlignment=Alignment.CenterVertically) {
                        Box(Modifier.padding(end=12.dp)) {MobileDownloadGlyphRP291(DownloadMarksRP291.mark(entry),20.dp)}
                        Column(Modifier.weight(1f).padding(end=8.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                            Text((if(entry.season>0) "E${entry.episode} · " else "")+MobileDownloadFormatRP276.status(entry),color=MobileLookRP274.ink,fontSize=14.sp)
                            if(MobileDownloadFormatRP276.pending(entry)) MobileDownloadFormatRP276.percent(entry)?.let {MobileProgressRP274(it.toDouble())}
                        }
                        if(entry.status==DownloadManager.STATUS_FAILED) MobileGlyphButtonRP274("refresh",tr("Reintentar descarga","Retry download")) {state.launch {state.downloadMobileItemRP134(entry.item,entry.season,entry.episode)}}
                        if(entry.uri!=null) MobileGlyphButtonRP274("play",tr("Reproducir sin conexión","Play offline")) {state.openMobileDownloadRP134(entry)}
                        MobileGlyphButtonRP274("trash",tr("Eliminar descarga","Remove download")) {remove(entry)}
                    }
                }
                Box(Modifier.fillMaxWidth().padding(top=8.dp).height(1.dp).background(MobileLookRP274.line))
            }}
            repeat(across-line.size) {Spacer(Modifier.weight(1f))}
        }}
    }
}
