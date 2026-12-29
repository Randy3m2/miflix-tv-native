package com.miflix.native2.ui

import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.miflix.native2.data.AwardSelections
import com.miflix.native2.data.ContinueWatchingPolicyRP10
import com.miflix.native2.data.HomePageRP264
import com.miflix.native2.data.TmdbRepository.GenreSlice
import com.miflix.native2.model.MediaSummary
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

internal class TvPagingRP264(
    val rows:Map<String,List<MediaSummary>>,
    val loading:Set<String>,
    val more:(String)->Unit,
)
internal val LocalTvPagingRP264=compositionLocalOf<TvPagingRP264?> {null}

private suspend fun AppState.progressPageRP264(ids:List<String>,page:Int):GenreSlice = coroutineScope {
    val limit=page*HomePageRP264.SIZE
    val known=(continueWatching+kidsContinue).associateBy {it.cloudId}
    val gate=Semaphore(4)
    val items=ids.drop(limit-HomePageRP264.SIZE).take(HomePageRP264.SIZE)
        .map {id -> async {known[id] ?: gate.withPermit {tmdb.byCloudId(id)}}}.awaitAll().filterNotNull()
    GenreSlice(if(kidsMode) tmdb.kidsFilter(items) else items,ids.size>limit)
}

private suspend fun AppState.moreTvTitlesRP264(
    key:String, page:Int, mood:String, seed:String, theme:String, today:String,
):GenreSlice {
    if(kidsMode) {
        require(key=="movies" || key=="series")
        return tmdb.kidsPageRP264(key=="series",page)
    }
    val raw=when(key) {
        "oscar_picks","emmy_picks" -> {
            val kind=key.substringBefore('_')
            val years=AwardSelections.years(kind)
            val year=years.getOrNull(page-1) ?: return GenreSlice(emptyList(),false)
            GenreSlice(tmdb.awardCatalog(kind,year),page<years.size)
        }
        "discovery-picks" -> when(mood) {
            "christmas" -> tmdb.christmasPage(page)
            "halloween" -> tmdb.homeShelfPage("horror_movies",page,"","")
            else -> tmdb.moodPage(mood,page)
        }
        "for_you" -> {
            // Extend the personalized pool with recommendations for the profile's seeds.
            val seeds=seed.split('|').filter {it.isNotBlank()}
            if(seeds.isEmpty()) tmdb.homeShelfPage("rewatch_favorites",page,"","")
            else HomePageRP264.recommendations(seeds,page) {source,n ->
                tmdb.homeShelfPage("because_you_watched",n,source,"")
            }
        }
        "classics" -> tmdb.homeShelfPage("classic_picks",page,"","")
        else -> tmdb.homeShelfPage(key,page,seed,theme)
    }
    val personal=key=="because_you_watched" || key=="for_you"
    return GenreSlice(localRecommendations(raw.rows).filter {item ->
        (item.releaseDate.length!=10 || item.releaseDate<=today) &&
            (!personal || (item.cloudId !in seed.split('|') && (progress[item.cloudId]?.percent ?: 0.0)<90 &&
                (ratings[item.cloudId] ?: 6)>4))
    },raw.hasMore)
}

@Composable
internal fun rememberTvPagingRP264(
    state:AppState,position:HomePositionRP165,base:Map<String,List<MediaSummary>>,
    candidates:Map<String,List<MediaSummary>>,mood:String="",
):TvPagingRP264 {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val busy=remember(position) {mutableStateMapOf<String,Boolean>()}
    val owner=state.localExtrasScope()
    val language=state.interfaceLanguage
    val today=remember(state.appForeground) {LocalDate.now().toString()}
    val history by remember(state) {derivedStateOf {state.discoveryHistoryKey}}
    val theme=state.seasonalTheme
    val kids=state.kidsMode
    val easy=state.easyModeRP79
    val resumeIds by remember(state) {derivedStateOf {
        ContinueWatchingPolicyRP10.ids(state.progress,Int.MAX_VALUE)
    }}
    val seed=history.ifEmpty {candidates["for_you"]?.firstOrNull()?.cloudId.orEmpty()}
    fun id(key:String)=key+"|"+when(key) {
        "discovery-picks" -> mood
        "because_you_watched","for_you" -> seed
        "seasonal" -> theme
        else -> ""
    }
    // History can shrink while its overflow still contains valid titles. The viewport already
    // belongs to the profile and language. Never discard a full page on a single dismissal.
    val keys=if("continue" in candidates) base.keys+"continue" else base.keys
    val extra=keys.associateWith {key ->
        val rows=position.expanded[id(key)]?.added.orEmpty()
        when {
            rows.isEmpty() -> rows
            key=="continue" -> rows.filter {ContinueWatchingPolicyRP10.listed(it.cloudId,state.progress)}
            else -> state.localRecommendations(rows)
        }
    }
    val rows=HomePageRP264.display(base,extra)
    val current by rememberUpdatedState(rows)
    val currentIds by rememberUpdatedState(keys.associateWith(::id))
    fun notify(message:String)=Toast.makeText(context,message,Toast.LENGTH_SHORT).show()
    fun load(key:String) {
        val slot=id(key)
        if(slot in busy || key !in current) return
        busy[slot]=true
        scope.launch {
            try {
                val saved=position.expanded[slot] ?: HomePageRP264()
                val continuing=key=="continue"
                val historyAtStart=if(continuing) resumeIds else emptyList()
                val previous=when {
                    continuing -> HomePageRP264(added=extra[key].orEmpty())
                    saved.pending.isEmpty() -> saved
                    else -> saved.copy(pending=state.localRecommendations(saved.pending))
                }
                val missing=if(continuing) {
                    val shown=current[key].orEmpty().mapTo(hashSetOf()) {it.cloudId}
                    historyAtStart.filterNot {it in shown}
                } else emptyList()
                val next=previous.extend(candidates[key].orEmpty(),{
                    current.asSequence().filter {!continuing || it.key==key}
                        .flatMap {it.value.asSequence()}.map {it.cloudId}.toHashSet()
                }) {page ->
                    if(continuing) state.progressPageRP264(missing,page)
                    else state.moreTvTitlesRP264(key,page,mood,if(key=="because_you_watched") history.substringBefore('|') else seed,theme,today)
                }
                currentCoroutineContext().ensureActive()
                if(owner!=state.localExtrasScope() || language!=state.interfaceLanguage || kids!=state.kidsMode ||
                    easy!=state.easyModeRP79 || currentIds[key]!=slot ||
                    (continuing && historyAtStart!=resumeIds)) return@launch
                position.expanded.keys.filter {it.startsWith("$key|") && it!=slot}.forEach {position.expanded.remove(it)}
                position.expanded[slot]=next
                if(next.added.size==previous.added.size) {
                    notify(if(next.end) tr("No hay más títulos disponibles en esta fila.","No more titles in this row.")
                        else tr("Sin títulos nuevos en este bloque. Pulsa Cargar más para seguir.","No new titles here. Press Load more to keep looking."))
                }
            } catch(e:CancellationException) {throw e}
            catch(_:Exception) {notify(tr("No se pudo cargar la fila. Vuelve a intentarlo.","Could not load this row. Try again."))}
            finally {busy.remove(slot)}
        }
    }
    return TvPagingRP264(rows,keys.filter {id(it) in busy}.toSet(),::load)
}
