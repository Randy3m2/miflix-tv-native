package com.miflix.native2.ui

import androidx.compose.runtime.*
import com.miflix.native2.data.TvHomeCatalogRP262
import com.miflix.native2.model.MediaSummary
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

private val refillable=listOf(
    "movies","series","top","best_series","now_playing","action","scifi","comedy","thrillers",
    "romance_picks","classic_picks","korean_picks","horror_movies",
)

private fun AppState.tvCandidates(
    discovery: List<MediaSummary>, simple: Boolean, extras: Map<String,List<MediaSummary>>,
    hidden: Set<String>, today: String,
): Map<String,List<MediaSummary>> = buildMap {
    fun add(key: String, source: List<MediaSummary>) {
        if (key in hidden) return
        val pool=source+extras[key].orEmpty()
        if (pool.isEmpty()) return
        // Upcoming releases have their own catalog under Franchises.
        put(key,localRecommendations(pool).filter { it.releaseDate.length!=10 || it.releaseDate<=today })
    }
    if ("continue" !in hidden) put("continue",continueWatching.toList())
    val popular=trending+movies
    add(TvHomeCatalogRP262.FEATURED,popular)
    add("discovery-picks",discovery)
    if (comfortComedyMatch) add("comfort_comedies",comfortComedyPicks)
    if (novelasMatch) add("novelas",novelasPicks)
    add("for_you",forYou)
    if (becauseWatchedMatches) add("because_you_watched",becauseWatchedPicks)
    if (familiarHomeMatches) {
        add("oscar_picks",oscarPicks)
        add("emmy_picks",emmyPicks)
        add("romance_picks",romancePicks)
        add("korean_picks",koreanPicks)
        add("classic_picks",classicPicks)
    }
    add("seasonal",seasonalItems)
    add("movies",movies)
    add("series",series)
    add("comedy",comedy)
    if (holidayHomeMatches) {
        add("horror_movies",horrorPicks)
        add("christmas_movies",christmasPicks)
    }
    if (!simple) {
        add("ranked_movies",(popular+extras["movies"].orEmpty()).filter {it.type=="movie"})
        val films=(topRated+extras["top"].orEmpty()).filter {it.rating>=8.0}
        val shows=(bestSeries+extras["best_series"].orEmpty()).filter {it.rating>=8.0}
        add("rewatch_favorites",(0 until maxOf(films.size,shows.size)).flatMap {i ->
            listOfNotNull(films.getOrNull(i),shows.getOrNull(i))
        })
        add("top",topRated)
        add("now_playing",newMovies)
        add("best_series",bestSeries)
        add("action",action)
        add("scifi",sciFi)
        add("thrillers",thrillers)
        TvHomeCatalogRP262.themes.forEach {add(it.key,emptyList())}
    }
}

@Composable
internal fun tvHomeFeedRP262(
    state: AppState, position: HomePositionRP165, discovery: List<MediaSummary>,
    order: List<String>, simple: Boolean, hidden: Set<String>, mood:String,
): TvPagingRP264 {
    val today=remember(state.appForeground) {LocalDate.now().toString()}
    val extras=position.tvShelfPages
    val candidates=remember(state,position,discovery,simple,hidden,today) {
        derivedStateOf {state.tvCandidates(discovery,simple,extras,hidden,today)}
    }
    val feed=remember(candidates,order) {
        derivedStateOf {
            TvHomeCatalogRP262.allocate(candidates.value,order,hidden)
        }
    }
    LaunchedEffect(position,hidden,simple,state.appForeground,today,state.tmdb.token.isNotBlank()) {
        if (simple || state.kidsMode || !state.appForeground || state.tmdb.token.isBlank()) return@LaunchedEffect
        if (position.tvShelfDate!=today) {
            extras.clear()
            position.expanded.clear()
            position.tvRefilled.clear()
            position.tvShelfDate=today
        }
        // Let the built-in shelves draw first. Cache by profile, language and day across detail visits.
        delay(1_200)
        suspend fun load(keys: List<String>, page: Int) {
            for (batch in keys.chunked(3)) {
                val slices=coroutineScope {
                    batch.map { key -> async {
                        try {
                            val slice=state.tmdb.homeShelfPage(key,page,"","")
                            key to slice.rows
                        } catch (e: CancellationException) { throw e }
                        catch (_: Exception) { null }
                    } }.awaitAll().filterNotNull()
                }
                for ((key,rows) in slices) extras[key]=(extras[key].orEmpty()+rows).distinctBy {it.cloudId}
            }
        }
        val enabled=TvHomeCatalogRP262.byKey.keys.filterNot {it in hidden}
        load(enabled.filterNot {it in extras},1)
        // Backfill short rails from the next page of their own genre, at most once each.
        val short=feed.value
        val refill=(refillable+enabled).filter {key ->
            key !in hidden && short[key].orEmpty().size<12 &&
                if (key in TvHomeCatalogRP262.byKey) key in extras else key !in extras
        }
        load(refill.filterNot {it in position.tvRefilled},2)
        position.tvRefilled.addAll(refill.filter {it in extras})
    }
    return rememberTvPagingRP264(state,position,feed.value,candidates.value,mood)
}
