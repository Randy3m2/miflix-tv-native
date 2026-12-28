package com.nuvio.app.features.brunio

import com.nuvio.app.features.home.HomeUiState
import com.nuvio.app.features.home.MetaPreview
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BrunioHomeSelectionTest {
    private fun card(n: Int, kind: String = "movie") = MetaPreview("tmdb:$kind:$n", kind, "Title $n")
    private fun rail(key: String, items: List<MetaPreview>) =
        BrunioTmdb.section(key, key, items.first().type, items)

    @Test
    fun overlappingGenresShareTheirResultsWithoutMutatingOriginalCatalogs() {
        val titles = (1..18).map { card(it) }
        val rows = listOf("popular", "new", "action", "sci-fi").map { rail(it, titles) }
        val raw = HomeUiState(heroItems = BrunioHomeSelection.featured(rows), sections = rows)
        val view = BrunioHomeSelection.visible(raw, setOf(card(1).id), true)
        val all = view.heroItems + view.sections.flatMap { it.items }
        assertEquals(17, all.size)
        assertEquals(titles.drop(1).toSet(), all.toSet())
        assertEquals(4, view.sections.size)
        assertTrue(view.sections.all { it.items.size >= 3 })
        assertTrue(raw.sections.all { it.items == titles })
        assertEquals(view, BrunioHomeSelection.visible(raw, setOf(card(1).id), true))
    }

    @Test
    fun lateProviderAndRecommendationRowsRespectResumeAndHeroVisibility() {
        val show = card(3, "series")
        val raw = HomeUiState(
            heroItems = listOf(card(1), show),
            sections = listOf(
                rail("popular", listOf(card(1), card(1), card(3))),
                rail("for-you", listOf(show, show)),
                rail("provider", listOf(card(1), card(3), card(5))),
            ),
        )
        val view = BrunioHomeSelection.visible(raw, setOf("tmdb:series:3:s1e2"), true)
        assertEquals(listOf(card(1)), view.heroItems)
        assertEquals(listOf(card(3), card(5)), view.sections.flatMap { it.items })
        val restored = BrunioHomeSelection.visible(raw, emptySet(), false)
        assertTrue(restored.heroItems.isEmpty())
        assertEquals(setOf(card(1), card(3), card(5), show), restored.sections.flatMap { it.items }.toSet())
    }
}
