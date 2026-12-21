package com.nuvio.app.features.brunio

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** Presentation and provider coordinates must not replace stable TMDB episode IDs. */
internal object BrunioEpisodeNumbering {
    data class Position(val season: Int, val episode: Int)

    private const val SOLO_LEVELING = 127532
    private val tmdbEpisode = Regex("^tmdb:series:([0-9]+):s([0-9]+)e([0-9]+)$")

    fun canonical(id: String): Position? = tmdbEpisode.matchEntire(id)?.let { match ->
        val season = match.groupValues[2].toIntOrNull() ?: return null
        val episode = match.groupValues[3].toIntOrNull() ?: return null
        Position(season, episode).takeIf { season > 0 && episode > 0 }
    }

    private fun split(position: Position): Position =
        if (position.season == 1 && position.episode in 13..25)
            Position(2, position.episode - 12) else position

    fun presentation(
        tmdbId: Int, seasons: List<Int>, canonicalRows: List<Position>,
    ): Map<Position, Position>? {
        if (tmdbId != SOLO_LEVELING || seasons != listOf(1)) return null
        val expected = (1..25).map { Position(1, it) }
        if (canonicalRows.size != expected.size || canonicalRows.toSet() != expected.toSet())
            return null
        return expected.associateWith(::split)
    }

    private data class Layout(val positions: Map<Position, Position>, val imdbId: String?)
    private val groups = MutableStateFlow<Map<Int, Layout>>(emptyMap())
    private val imdbTitle = Regex("^tt[0-9]+$")
    private val imdbEpisode = Regex("^(tt[0-9]+):([0-9]+):([0-9]+)$")

    fun register(tmdbId: Int, positions: Map<Position, Position>, imdbId: String?) {
        groups.update { (it - tmdbId + (tmdbId to Layout(positions, imdbId?.takeIf(imdbTitle::matches))))
            .entries.toList().takeLast(64).associate { entry -> entry.key to entry.value } }
    }

    fun fromAiredSeasons(episodeCount: Int, groups: List<List<Int>>): Map<Position, Position>? {
        if (episodeCount !in 2..1000 || groups.size < 2 || groups.flatten() != (1..episodeCount).toList())
            return null
        return buildMap {
            groups.forEachIndexed { index, episodes ->
                episodes.forEachIndexed { number, original ->
                    put(Position(1, original), Position(index + 1, number + 1))
                }
            }
        }
    }

    private const val SOLO_IMDB = "tt21209876"
    private val soloImdbEpisode = Regex("^$SOLO_IMDB:([0-9]+):([0-9]+)$")

    fun addonCandidates(routeId: String, lookupId: String): List<String> {
        val match = tmdbEpisode.matchEntire(routeId)
        val tmdbId = match?.groupValues?.get(1)?.toIntOrNull()
        val canonical = canonical(routeId)
        val imdbMatch = imdbEpisode.matchEntire(lookupId)
        val imdb = imdbMatch?.groupValues?.get(1)
        val layout = if (tmdbId == null) groups.value.values.singleOrNull { imdb != null && it.imdbId == imdb }
            else groups.value[tmdbId]
        if (layout != null) {
            val shown = imdbMatch?.groupValues?.let {
                Position(it[2].toIntOrNull() ?: 0, it[3].toIntOrNull() ?: 0)
            }
            val original = canonical ?: layout.positions.entries.firstOrNull { it.value == shown }?.key
            val preferred = layout.positions[original]
            val title = imdb ?: layout.imdbId
            if (preferred != null && original != null && title != null) {
                return (listOf(preferred, original).map { "$title:${it.season}:${it.episode}" } + lookupId).distinct()
            }
        }
        val raw = if (tmdbId == SOLO_LEVELING) {
            canonical(routeId)
        } else {
            val parts = soloImdbEpisode.matchEntire(lookupId)?.groupValues
                ?: return listOf(lookupId)
            val season = parts[1].toIntOrNull() ?: return listOf(lookupId)
            val episode = parts[2].toIntOrNull() ?: return listOf(lookupId)
            if (season == 2 && episode in 1..13) Position(1, episode + 12)
            else Position(season, episode)
        }
        if (raw == null || raw.season != 1 || raw.episode !in 1..25) return listOf(lookupId)
        return (listOf(split(raw), raw).map { "$SOLO_IMDB:${it.season}:${it.episode}" } + lookupId)
            .distinct()
    }
}
