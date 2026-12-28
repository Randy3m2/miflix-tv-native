package com.miflix.native2.data

import com.miflix.native2.model.EpisodeSummary
import com.miflix.native2.model.MediaSummary
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AnimeSeasonLayoutTest {
    private fun row(n: Int) = EpisodeSummary(1,n,"Episode $n","",null,0.0,"2025-01-04")
    private fun group(type: Int, vararg sections: List<Pair<Int,Int>>) = JSONObject()
        .put("type",type).put("groups", JSONArray(sections.mapIndexed { order, episodes ->
            JSONObject().put("order",order).put("episodes",JSONArray(episodes.mapIndexed { index, ep ->
                JSONObject().put("order",index).put("season_number",ep.first).put("episode_number",ep.second)
            }))
        }))

    @Test fun soloLevelingPreservesIdentityAndUsesAiredSeasons() {
        val layout = AnimeSeasonLayout.known(127532,1,25)!!
        assertEquals(listOf(12,13),layout.counts)
        val last = layout.decorate(row(12))
        val opener = layout.decorate(row(13))
        assertEquals(1 to 12,last.displaySeason to last.displayEpisode)
        assertEquals(2 to 1,opener.displaySeason to opener.displayEpisode)
        assertEquals(1 to 13,opener.season to opener.episode)
        assertEquals(2 to 13,layout.coordinate(1,25))
        assertNull(layout.coordinate(1,26))
        assertNull(AnimeSeasonLayout.known(127532,2,25))
        assertNull(AnimeSeasonLayout.known(127532,1,24))
        assertNull(AnimeSeasonLayout.known(42,1,25))
    }

    @Test fun acceptsOnlyCompleteOrderedOfficialGroups() {
        val first = listOf(1 to 1,1 to 2)
        val second = listOf(1 to 3,1 to 4)
        assertEquals(listOf(2,2),AnimeSeasonLayout.fromAiredGroups(group(1,first,second,listOf(0 to 1)),4)?.counts)
        assertNull(AnimeSeasonLayout.fromAiredGroups(group(5,first,second),4))
        assertNull(AnimeSeasonLayout.fromAiredGroups(group(1,first,listOf(1 to 2,1 to 3)),4))
        assertNull(AnimeSeasonLayout.fromAiredGroups(group(1,second,first),4))
        assertNull(AnimeSeasonLayout.fromAiredGroups(group(1,first,listOf(2 to 1,2 to 2)),4))
        assertNull(AnimeSeasonLayout.fromAiredGroups(group(1,first,second),5))
    }

    @Test fun androidRepositoryKeepsTheTmdbEpisodeForBrowseAndResume() = runBlocking {
        val requested = mutableListOf<String>()
        val repo = TmdbRepository("test") { url, _ ->
            requested.add(url.substringBefore("?"))
            when {
                url.contains("/tv/127532/season/1?") -> JSONObject().put("episodes", JSONArray((1..25).map {
                    JSONObject().put("episode_number",it).put("name","Canonical $it").put("air_date","2025-01-04")
                })).toString()
                url.contains("/tv/127532?") -> """{"number_of_seasons":1,"number_of_episodes":25,"external_ids":{"imdb_id":"tt21209876"}}"""
                else -> error("Unexpected metadata route: $url")
            }
        }
        val item = MediaSummary(127532,"series","Solo Leveling","",null,null,0.0,"2024")
        assertEquals(2,repo.details(item).seasonCount)
        assertEquals(12,repo.browseSeason(item,1).size)
        val second = repo.browseSeason(item,2)
        assertEquals(13,second.size)
        assertEquals(1 to 13,second.first().let {it.season to it.episode})
        assertEquals(2 to 1,second.first().let {it.displaySeason to it.displayEpisode})
        assertEquals("Canonical 13",repo.episodeInfo(item,1,13)?.title)
        assertEquals(2,repo.displaySeason(item.id,1,13))
        assertTrue(requested.none {it.endsWith("/season/2")})
    }

    @Test fun triesAiredNumberingThenCanonicalWithoutMixing() = runBlocking {
        val queries = mutableListOf<Pair<Int,Int>>()
        val result = withAnimeEpisodeFallback(1 to 13,2 to 1) {
            queries += it
            if(it == (1 to 13)) listOf("canonical") else emptyList()
        }
        assertEquals(listOf(2 to 1,1 to 13),queries)
        assertEquals(listOf("canonical"),result)
        queries.clear()
        assertEquals(listOf("aired"),withAnimeEpisodeFallback(1 to 13,2 to 1) { queries += it;listOf("aired") })
        assertEquals(listOf(2 to 1),queries)
        queries.clear()
        assertTrue(withAnimeEpisodeFallback<String>(1 to 12,1 to 12) { queries += it;emptyList() }.isEmpty())
        assertEquals(listOf(1 to 12),queries)
    }
}
