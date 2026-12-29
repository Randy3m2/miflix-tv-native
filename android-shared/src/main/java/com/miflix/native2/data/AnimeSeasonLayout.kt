package com.miflix.native2.data

import com.miflix.native2.model.EpisodeSummary
import org.json.JSONObject

/** Display/provider coordinates only. TMDB IDs remain canonical for history and Watch Party. */
@ConsistentCopyVisibility
internal data class AnimeSeasonLayout private constructor(val counts: List<Int>) {
    fun coordinate(season: Int, episode: Int): Pair<Int, Int>? {
        if (season != 1 || episode < 1) return null
        var remaining = episode
        for ((index, count) in counts.withIndex()) {
            if (remaining <= count) return (index + 1) to remaining
            remaining -= count
        }
        return null
    }

    fun decorate(row: EpisodeSummary): EpisodeSummary {
        val (season, episode) = coordinate(row.season, row.episode) ?: return row
        return row.copy(displaySeason = season, displayEpisode = episode)
    }

    companion object {
        const val SOLO_LEVELING = 127532
        private const val ORIGINAL_AIR_DATE = 1

        fun known(showId: Int, seasonCount: Int, episodeCount: Int): AnimeSeasonLayout? =
            if (showId == SOLO_LEVELING && seasonCount == 1 && episodeCount == 25) AnimeSeasonLayout(listOf(12, 13)) else null

        fun groupIds(index: JSONObject, episodeCount: Int): List<String> {
            val a = index.optJSONArray("results") ?: return emptyList()
            return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.filter {
                it.optInt("type") == ORIGINAL_AIR_DATE && it.optInt("group_count") in 2..40 &&
                    it.optInt("episode_count") >= episodeCount
            }.map { it.optString("id") }.filter { it.matches(Regex("[a-fA-F0-9]{24}")) }.distinct().take(4)
        }

        /** Reject story arcs, reorders, duplicates, gaps, and groups crossing other canonical seasons. */
        fun fromAiredGroups(group: JSONObject, episodeCount: Int): AnimeSeasonLayout? {
            if (group.optInt("type") != ORIGINAL_AIR_DATE || episodeCount !in 2..1000) return null
            val raw = group.optJSONArray("groups") ?: return null
            if (raw.length() !in 2..45) return null
            val groups = (0 until raw.length()).map { raw.optJSONObject(it) ?: return null }
            if (groups.any { !it.has("order") } || groups.map { it.optInt("order") }.distinct().size != groups.size) return null
            val seasons = groups.sortedBy { it.optInt("order") }.mapNotNull { entry ->
                val a = entry.optJSONArray("episodes") ?: return null
                if (a.length() == 0) return null
                val episodes = (0 until a.length()).map { a.optJSONObject(it) ?: return null }
                if (episodes.all { it.optInt("season_number", -1) == 0 }) return@mapNotNull null
                if (episodes.any { it.optInt("season_number", -1) != 1 || !it.has("order") } ||
                    episodes.map { it.optInt("order") }.distinct().size != episodes.size) return null
                episodes.sortedBy { it.optInt("order") }.map { it.optInt("episode_number") }
            }
            if (seasons.size < 2 || seasons.flatten() != (1..episodeCount).toList()) return null
            return AnimeSeasonLayout(seasons.map { it.size })
        }
    }
}

internal suspend fun <T> withAnimeEpisodeFallback(
    canonical: Pair<Int, Int>,
    display: Pair<Int, Int>,
    resolve: suspend (Pair<Int, Int>) -> List<T>
): List<T> {
    val preferred = resolve(display)
    return if (preferred.isEmpty() && canonical != display) resolve(canonical) else preferred
}
