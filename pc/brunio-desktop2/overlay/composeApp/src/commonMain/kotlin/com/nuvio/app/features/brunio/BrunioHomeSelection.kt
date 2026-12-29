package com.nuvio.app.features.brunio

import com.nuvio.app.features.home.HomeCatalogSection
import com.nuvio.app.features.home.HomeUiState
import com.nuvio.app.features.home.MetaPreview

/** Display only. Provider navigation and refreshes still have the complete catalogs. */
internal object BrunioHomeSelection {
    // BruniO IDs include the TMDB kind. Reserve shows by parent, including episode links.
    private fun title(id: String) = if (id.startsWith("tmdb:series:")) {
        "tmdb:series:" + id.removePrefix("tmdb:series:").substringBefore(':')
    } else id

    /** Rotate through core feeds so a single rail doesn't lose all its posters. */
    fun featured(rows: List<HomeCatalogSection>): List<MetaPreview> {
        val candidates = buildList<MetaPreview> {
            repeat(rows.maxOfOrNull { it.items.size } ?: 0) { index ->
                rows.forEach { row -> row.items.getOrNull(index)?.let { add(it) } }
            }
        }.distinctBy { title(it.id) }
        return candidates.take((candidates.size / 4).coerceIn(1, 14))
    }

    fun visible(raw: HomeUiState, reserved: Set<String>, showHero: Boolean): HomeUiState {
        val used = reserved.mapTo(mutableSetOf(), ::title)
        fun claim(item: MetaPreview) = item.id.isNotBlank() && used.add(title(item.id))
        val hero = if (showHero) raw.heroItems.filter(::claim) else emptyList()
        val rows = raw.sections.map { mutableListOf<MetaPreview>() }
        val sources = raw.sections.map { it.items.iterator() }
        // Take turns so even identical feeds share their remaining titles.
        do {
            var added = false
            sources.forEachIndexed { index, items ->
                while (items.hasNext()) {
                    val next = items.next()
                    if (claim(next)) {
                        rows[index].add(next)
                        added = true
                        break
                    }
                }
            }
        } while (added)
        return raw.copy(
            heroItems = hero,
            sections = raw.sections.mapIndexedNotNull { i, section ->
                rows[i].takeIf { it.isNotEmpty() }?.let { section.copy(items = it) }
            },
        )
    }
}
