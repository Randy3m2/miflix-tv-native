package com.miflix.native2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.miflix.native2.data.TmdbRepository
import com.miflix.native2.model.MediaSummary
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.time.LocalDate

internal class MoodShelfRP269(val label:String,val years:IntRange?=null,val best:Boolean=false) {
    val titles=mutableStateListOf<MediaSummary>()
    var more by mutableStateOf(true)
    var busy by mutableStateOf(false)
    var failed by mutableStateOf(false)
    var page=1
    val buffer=mutableListOf<MediaSummary>()
    var remote=true
}

internal class MoodHubRP269(val mood:String,val owner:String,val language:String) {
    val scroll=LazyListState()
    private val gate=Semaphore(3)
    private val seen=mutableSetOf<String>()
    private val year=LocalDate.now().year
    val shelves=buildList {
        add(MoodShelfRP269(tr("Selección de hoy","Today's picks")))
        add(MoodShelfRP269(tr("Las mejor valoradas","Top rated"),best=true))
        if(mood!="nostalgia") {
            for(y in year downTo year-3) add(MoodShelfRP269(tr("Estrenos de","Released in")+" $y",y..y))
            if(year-4>=2020) add(MoodShelfRP269("2020 – ${year-4}",2020..year-4))
            add(MoodShelfRP269("2010 – 2019",2010..2019))
            add(MoodShelfRP269("2000 – 2009",2000..2009))
        }
        for(y in 1990 downTo 1960 step 10) add(MoodShelfRP269("$y – ${y+9}",y..y+9))
        add(MoodShelfRP269(tr("Clásicos de siempre","Timeless classics"),1880..1959))
    }
    private var personal:List<MediaSummary>?=null
    suspend fun load(state:AppState,s:MoodShelfRP269) {
        if(s.busy || !s.more) return
        s.busy=true
        s.failed=false
        try {
            gate.withPermit {
                val extra=mutableListOf<MediaSummary>()
                var attempts=0
                while(s.buffer.size<20 && s.remote && attempts++<3) {
                    val slice=if(mood.isEmpty()) {
                        val pool=personal ?: (state.forYou+state.trending+state.movies+state.series+state.topRated)
                            .distinctBy {it.cloudId}.also {personal=it}
                        val eligible=pool.filter {s.years==null || (it.year.toIntOrNull() ?: 0) in s.years}
                        val sorted=if(s.best) eligible.sortedByDescending {it.rating} else eligible
                        val part=sorted.drop((s.page-1)*20).take(20)
                        TmdbRepository.GenreSlice(part,sorted.size>s.page*20)
                    } else state.tmdb.moodPage(mood,s.page,s.years,s.best)
                    currentCoroutineContext().ensureActive()
                    if(owner!=state.localExtrasScope() || language!=state.interfaceLanguage || state.kidsMode) return@withPermit
                    s.page++
                    s.remote=slice.hasMore && s.page<=500
                    s.buffer.addAll(slice.rows.filterNot {it.cloudId in seen})
                }
                while(s.buffer.isNotEmpty() && extra.size<20) {
                    val item=s.buffer.removeAt(0)
                    if(seen.add(item.cloudId)) extra.add(item)
                }
                if(!s.best && mood.isNotEmpty()) extra.shuffle(kotlin.random.Random(LocalDate.now().toEpochDay()))
                s.titles.addAll(extra)
                s.more=s.remote || s.buffer.isNotEmpty()
            }
        } catch(e:CancellationException) {throw e}
        catch(_:Exception) {s.failed=true}
        finally {s.busy=false}
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MoodPageRP269(state:AppState,onBack:()->Unit) {
    BackHandler(onBack=onBack)
    val hub=state.moodHubRP269
    if(hub==null || hub.owner!=state.localExtrasScope() || hub.language!=state.interfaceLanguage || state.kidsMode) {
        LaunchedEffect(Unit) {onBack()}
        return
    }
    var retry by remember(hub) {mutableIntStateOf(0)}
    var loading by remember(hub) {mutableStateOf(true)}
    val scope=rememberCoroutineScope()
    LaunchedEffect(hub,retry) {
        loading=true
        val empty=hub.shelves.filter {(it.titles.isEmpty() || it.failed) && it.more}
        empty.firstOrNull()?.let {hub.load(state,it)}
        coroutineScope {empty.drop(1).map {launch {hub.load(state,it)}}.joinAll()}
        loading=false
    }
    val populated=hub.shelves.filter {it.titles.isNotEmpty()}
    BrowseReturnScope("mood:${hub.mood}:${state.platformEntry}") {
        AppShell(state,Screen.PLATFORM_DETAIL,{state.screen=it}) {
            CompositionLocalProvider(LocalBringIntoViewSpec provides homeVerticalFocusSpec()) {
                LazyColumn(Modifier.fillMaxSize().smoothVerticalDpad {!hub.scroll.isScrollInProgress},
                    state=hub.scroll,contentPadding=PaddingValues(top=8.dp,bottom=100.dp)) {
                    item {
                        Text(state.platformTitle,modifier=Modifier.padding(horizontal=tvMarginRP286(34.dp),vertical=12.dp),
                            color=Color.White,fontSize=29.sp,fontWeight=FontWeight.Black)
                    }
                    items(populated,key={hub.shelves.indexOf(it)}) {s ->
                        val id="mood:${hub.mood}:${hub.shelves.indexOf(s)}"
                        ContentCarouselRow(state,id,s.label,s.titles.toList(),modifier=Modifier.padding(horizontal=tvMarginRP286(34.dp),vertical=8.dp),
                            requestInitialFocus=state.platformEntryFocusPending && s===populated.first(),
                            onFocused={state.platformEntryFocusPending=false},
                            loadingMore=s.busy,loadMore=if(!s.more) null else {{scope.launch {hub.load(state,s)};Unit}},
                            onClick={item->state.launch {state.open(item)}})
                    }
                    if(loading) item {Text(tr("Cargando…","Loading…"),Modifier.padding(34.dp),color=Muted)}
                    else if(populated.isEmpty() || hub.shelves.any {it.failed}) item {
                        FocusButton(tr("Reintentar","Retry"),Modifier.padding(34.dp)) {
                            if(populated.isEmpty()) state.openMoodRP269(hub.mood) else retry++
                        }
                    }
                }
            }
        }
    }
}
