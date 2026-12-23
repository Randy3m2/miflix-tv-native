package com.miflix.native2.data

import com.miflix.native2.model.MediaSummary

internal data class MobileShelfRP263(val key:String, val label:String, val items:List<MediaSummary>)

internal data class MobileHomeCatalogRP263(
    val hero: MediaSummary?,
    val rows: List<MobileShelfRP263>,
    val hasMore: Boolean,
    val refill: List<String>,
) {
    companion object {
        private val limits=mapOf(TvHomeCatalogRP262.FEATURED to 1,"ranked_movies" to 10,"best_series" to 10)
        private val paged=setOf("movies","series","action","scifi","comedy","thrillers","now_playing",
            "romance_picks","classic_picks","horror_movies","best_series","ranked_movies")

        fun select(
            source: List<MobileShelfRP263>, featured: List<MediaSummary>, reserved: Set<String>,
            order: List<String>, hidden: Set<String>, filter: String, count: Int,
        ): MobileHomeCatalogRP263 {
            fun eligible(item:MediaSummary) = item.id>0 && (filter.isEmpty() || item.type==filter)
            val available=source.filterNot {it.key in hidden}.map {row ->
                row.copy(items=row.items.filter(::eligible))
            }.filter {it.items.isNotEmpty() || it.key=="live_favorites"}
                .sortedBy {row -> order.indexOf(row.key).let {if (it<0) Int.MAX_VALUE else it}}
            val visible=available.take(count)
            val candidates=visible.associate {it.key to it.items} +
                (TvHomeCatalogRP262.FEATURED to featured.filter(::eligible))
            val selected=TvHomeCatalogRP262.allocate(
                candidates,visible.map {it.key},hidden,reserved=reserved,leadingLimits=limits,
            )
            val rows=visible.mapNotNull {row ->
                if (row.key=="live_favorites") row else selected[row.key]?.let {row.copy(items=it)}
            }
            // Only fetch a second page for a visible, depleted feed, using its original endpoint.
            val refill=visible.mapNotNull {row ->
                val key=row.key
                if (key in paged && selected[key].orEmpty().size<(limits[key] ?: 12)) key else null
            }
            return MobileHomeCatalogRP263(
                selected[TvHomeCatalogRP262.FEATURED]?.firstOrNull(),rows,available.size>count,refill,
            )
        }
    }
}
