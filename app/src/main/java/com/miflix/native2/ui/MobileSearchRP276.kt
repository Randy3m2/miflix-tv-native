@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.miflix.native2.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.miflix.native2.model.MediaSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

internal object MobileDiscoverRP276 {
    /** Alternates two lists so neither movies nor series take over the first rows. */
    fun mix(first:List<MediaSummary>,second:List<MediaSummary>):List<MediaSummary> =
        (0 until maxOf(first.size,second.size)).flatMap {listOfNotNull(first.getOrNull(it),second.getOrNull(it))}
    fun pick(rows:List<MediaSummary>,type:String)=rows.filter {it.id>0 && it.poster!=null && (type.isBlank() || it.type==type)}.distinctBy {it.cloudId}.take(36)
}

/** Uses only lists the app has already loaded for Inicio: opening Buscar makes no extra requests. */
private fun discoverRP276(state:AppState,order:String):List<MediaSummary> = state.localRecommendations(when {
    state.kidsMode->MobileDiscoverRP276.mix(state.kidsMovies,state.kidsSeries)
    order=="rated"->MobileDiscoverRP276.mix(state.topRated,state.bestSeries)
    order=="new"->state.newMovies
    else->state.trending+MobileDiscoverRP276.mix(state.movies,state.series)
})

@Composable
internal fun MobileSearchRP133(state:AppState,remote:()->Unit) {
    var query by rememberSaveable {mutableStateOf(state.searchQuery)}
    var items by remember {mutableStateOf<List<MediaSummary>>(emptyList())}
    var busy by remember {mutableStateOf(false)}
    var filter by rememberSaveable {mutableStateOf("")}
    var order by rememberSaveable {mutableStateOf("")}
    var sheet by remember {mutableStateOf("")}
    var history by remember(state.searchHistoryOwner()) {mutableStateOf(state.searchHistory())}
    LaunchedEffect(query,state.searchHistoryOwner()) {
        if(query.trim().length>=2) {delay(1200);state.rememberSearch(query.trim());history=state.searchHistory()}
    }
    val voice=rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {result->
        result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let {query=it}
    }
    LaunchedEffect(query,state.localExtrasScope(),state.interfaceLanguage) {
        state.searchQuery=query
        if(query.trim().length<2) {items=emptyList();busy=false;return@LaunchedEffect}
        busy=true
        try {delay(350);items=state.searchFlexible(query.trim())}
        catch(e:CancellationException) {throw e} catch(e:Exception) {state.error=e.message}
        finally {busy=false}
    }
    val orders=listOf("" to tr("Popular","Popular"),"rated" to tr("Mejor valoradas","Top rated"),"new" to tr("Películas nuevas","New movies"))
        .filter {(id,_)->id.isBlank() || discoverRP276(state,id).isNotEmpty()}
    when(sheet) {
        "order"->MobileSheetRP274(tr("Mostrar","Show"),{sheet=""}) {
            orders.forEach {(id,label)->MobileSheetRowRP274(label,if(id==order) "check" else null) {order=id;if(id=="new") filter="";sheet=""}}
        }
        "genre"->MobileSheetRP274(tr("Géneros","Genres"),{sheet=""}) {
            state.genres.forEach {genre->MobileSheetRowRP274(genre.title,indent=false) {sheet="";state.launch {state.openGenre(genre)}}}
        }
    }
    val searching=query.trim().length>=2
    fun speak() {
        runCatching {voice.launch(android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE,if(state.interfaceLanguage=="es") "es-US" else "en-US")
            .putExtra("android.speech.extra.ENABLE_LANGUAGE_DETECTION",true)
            .putExtra("android.speech.extra.LANGUAGE_DETECTION_ALLOWED_LANGUAGES",arrayListOf("es-US","en-US")))}.onFailure {state.error=tr("No hay reconocimiento de voz disponible.","Voice recognition unavailable.")}
    }
    fun choose(id:String) {filter=id;if(id=="series" && order=="new") order=""}
    val gridWidth=LocalConfiguration.current.screenWidthDp
    val discover=MobileDiscoverRP276.pick(discoverRP276(state,order),filter)
    val visible=if(searching) items.filter {filter.isBlank() || it.type==filter} else discover
    Box(Modifier.fillMaxSize()) {
        MobileAmbientRP274(visible.firstOrNull()?.poster)
        if(mobileTabletRP280()) MobileTabletSearchRP281(state,remote,query,{query=it},::speak,history,filter,::choose,searching,busy,visible,
            orders.firstOrNull {it.first==order}?.second?.takeIf {!state.kidsMode && orders.size>1}) {sheet="order"}
        else Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top)).imePadding()) {
            MobileTopBarRP274(state,title=tr("Buscar","Search"),remote=remote)
            MobileSearchFieldRP276(query,{query=it},Modifier.padding(horizontal=20.dp),voice=::speak)
            if(query.isBlank() && history.isNotEmpty()) LazyRow(Modifier.padding(top=4.dp),contentPadding=PaddingValues(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(20.dp)) {
                items(history) {term->
                    Row(Modifier.heightIn(min=44.dp).clickable(onClickLabel=tr("Buscar","Search"),role=Role.Button) {query=term},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                        MobileGlyphRP274("clock",tint=MobileLookRP274.soft,size=15.dp)
                        Text(term,color=MobileLookRP274.ink,fontSize=14.sp,fontWeight=FontWeight.Medium,maxLines=1)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(top=4.dp).selectableGroup(),horizontalArrangement=Arrangement.spacedBy(24.dp)) {
                listOf("" to tr("Todo","All"),"movie" to tr("Películas","Movies"),"series" to tr("Series","Series")).forEach {(id,label)->
                    MobileTextTabRP274(label,filter==id) {choose(id)}
                }
            }
            LazyVerticalGrid(GridCells.Adaptive(100.dp),Modifier.weight(1f),contentPadding=PaddingValues(start=20.dp,end=20.dp,bottom=WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()+MobileLookRP274.dockSpace+24.dp),
                horizontalArrangement=Arrangement.spacedBy(10.dp),verticalArrangement=Arrangement.spacedBy(if(searching) 16.dp else 10.dp)) {
                if(searching) {
                    if(busy) item("busy",span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(tr("Buscando…","Searching…"))}
                    else if(visible.isEmpty()) item("none",span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(tr("No encontramos resultados.","No results found."))}
                    items(visible,key={it.cloudId}) {item->
                        Column {
                            MobilePosterRP274(state,item,Modifier.fillMaxWidth())
                            Text(item.title,color=Color.White,fontSize=13.sp,lineHeight=17.sp,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=7.dp))
                            if(item.year.isNotBlank()) Text(item.year,color=MobileLookRP274.soft,fontSize=12.sp)
                        }
                    }
                } else {
                    item("hint",span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(tr("Busca en español o inglés. También por actor o director.","Search in Spanish or English, including actors and directors."))}
                    if(discover.isNotEmpty() || filter.isNotBlank()) {
                        item("discover",span={GridItemSpan(maxLineSpan)}) {
                            FlowRow(Modifier.fillMaxWidth().padding(top=12.dp),horizontalArrangement=Arrangement.SpaceBetween,itemVerticalAlignment=Alignment.CenterVertically) {
                                Text(tr("Descubrir","Discover"),color=Color.White,fontSize=20.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,maxLines=1)
                                Row {
                                    if(!state.kidsMode && orders.size>1) MobileMenuLabelRP276(orders.firstOrNull {it.first==order}?.second.orEmpty()) {sheet="order"}
                                    if(!state.kidsMode && !state.easyModeRP79) MobileMenuLabelRP276(tr("Género","Genre")) {sheet="genre"}
                                }
                            }
                        }
                        // On a three-column phone: one large poster beside two small ones, then the regular grid.
                        val lead=discover.size>=3 && gridWidth in 360..469
                        if(lead) item("lead",span={GridItemSpan(maxLineSpan)}) {
                            BoxWithConstraints {
                                val cell=(maxWidth-20.dp)/3
                                Row(Modifier.height(cell*3f+10.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                                    MobilePosterRP274(state,discover[0],Modifier.width(cell*2+10.dp).fillMaxHeight(),fill=true)
                                    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {discover.subList(1,3).forEach {MobilePosterRP274(state,it,Modifier.width(cell))}}
                                }
                            }
                        }
                        items(if(lead) discover.drop(3) else discover,key={it.cloudId}) {MobilePosterRP274(state,it,Modifier.fillMaxWidth())}
                    }
                }
            }
        }
    }
}

@Composable
internal fun MobileNoteRP276(text:String,modifier:Modifier=Modifier) {
    Text(text,color=MobileLookRP274.soft,fontSize=14.sp,lineHeight=20.sp,modifier=modifier.padding(vertical=6.dp))
}

@Composable
internal fun MobileMenuLabelRP276(label:String,click:()->Unit) {
    Row(Modifier.heightIn(min=44.dp).clip(CircleShape).clickable(role=Role.Button,onClick=click).padding(horizontal=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(3.dp)) {
        Text(label,color=Color.White,fontSize=15.sp,fontWeight=FontWeight.Medium,maxLines=1)
        MobileGlyphRP274("caret",tint=MobileLookRP274.soft,size=17.dp)
    }
}

@Composable
internal fun MobileSearchFieldRP276(value:String,change:(String)->Unit,modifier:Modifier,label:String=tr("Títulos, actores o directores","Titles, actors or directors"),voice:(()->Unit)?) {
    val focus=LocalFocusManager.current
    Row(modifier.fillMaxWidth().heightIn(min=50.dp).clip(CircleShape).background(Color.White.copy(alpha=.11f)).border(1.dp,MobileLookRP274.line,CircleShape).padding(start=17.dp,end=4.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        MobileGlyphRP274("search",tint=Color.White.copy(alpha=.8f),size=20.dp)
        BasicTextField(value,change,Modifier.weight(1f).semantics {contentDescription=label},
            textStyle=LocalTextStyle.current.copy(color=Color.White,fontSize=16.sp),singleLine=true,cursorBrush=SolidColor(Color.White),
            keyboardOptions=KeyboardOptions(imeAction=ImeAction.Search),keyboardActions=KeyboardActions(onSearch={focus.clearFocus()}),
            decorationBox={field->Box(Modifier.padding(vertical=12.dp),contentAlignment=Alignment.CenterStart) {
                if(value.isEmpty()) Text(label,color=MobileLookRP274.soft,fontSize=16.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                field()
            }})
        if(value.isNotEmpty()) MobileGlyphButtonRP274("close",tr("Borrar búsqueda","Clear search")) {change("")}
        if(voice!=null) MobileGlyphButtonRP274("mic",tr("Buscar con voz","Voice search"),click=voice)
    }
}
