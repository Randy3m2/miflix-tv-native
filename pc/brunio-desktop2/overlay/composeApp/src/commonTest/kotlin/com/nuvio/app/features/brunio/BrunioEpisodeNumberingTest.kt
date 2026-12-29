package com.nuvio.app.features.brunio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BrunioEpisodeNumberingTest {
    private fun position(season: Int, episode: Int) =
        BrunioEpisodeNumbering.Position(season, episode)

    private val flat = (1..25).map { position(1, it) }

    @Test fun exactSoloLevelingCatalogHasTwoSeasonsWithoutChangingEpisodeIds() {
        val positions = BrunioEpisodeNumbering.presentation(127532, listOf(1), flat)!!
        assertEquals(position(1, 12), positions[position(1, 12)])
        assertEquals(position(2, 1), positions[position(1, 13)])
        assertEquals(position(2, 13), positions[position(1, 25)])
        assertEquals(position(1, 13), BrunioEpisodeNumbering.canonical("tmdb:series:127532:s1e13"))
        assertEquals(25, positions.values.toSet().size)
    }

    @Test fun otherLongSeasonsAndIncompleteOrAlreadySplitDataStayUntouched() {
        assertNull(BrunioEpisodeNumbering.presentation(123, listOf(1), flat))
        assertNull(BrunioEpisodeNumbering.presentation(127532, listOf(1), flat.dropLast(1)))
        assertNull(BrunioEpisodeNumbering.presentation(127532, listOf(1, 2), flat))
        assertNull(BrunioEpisodeNumbering.presentation(127532, listOf(1), flat.dropLast(1) + flat.first()))
    }

    @Test fun confirmGenericGroupsOnlyWhenOrderedAndComplete() {
        val layout = BrunioEpisodeNumbering.fromAiredSeasons(5, listOf(listOf(1, 2), listOf(3, 4, 5)))!!
        assertEquals(position(2, 1), layout[position(1, 3)])
        assertNull(BrunioEpisodeNumbering.fromAiredSeasons(5, listOf(listOf(1, 3), listOf(2, 4, 5))))
        assertNull(BrunioEpisodeNumbering.fromAiredSeasons(5, listOf(listOf(1, 2), listOf(2, 3, 4))))
        BrunioEpisodeNumbering.register(567, layout, "tt12345")
        assertEquals(listOf("tt12345:2:1", "tt12345:1:3", "tmdb:series:567:s1e3"),
            BrunioEpisodeNumbering.addonCandidates("tmdb:series:567:s1e3", "tmdb:series:567:s1e3"))
    }

    @Test fun providersTrySeasonTwoOpenerBeforeLinearEpisodeThirteen() {
        val canonical = "tmdb:series:127532:s1e13"
        val split = "tt21209876:2:1"
        val linear = "tt21209876:1:13"
        assertEquals(listOf(split, linear), BrunioEpisodeNumbering.addonCandidates(canonical, split))
        assertEquals(listOf(split, linear, canonical), BrunioEpisodeNumbering.addonCandidates(canonical, canonical))
        assertEquals(listOf(split, linear), BrunioEpisodeNumbering.addonCandidates(split, split))
        val other = "tt12345678:1:13"
        assertEquals(listOf(other), BrunioEpisodeNumbering.addonCandidates("tmdb:series:123:s1e13", other))
    }
}
