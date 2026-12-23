package com.miflix.native2.data

import com.miflix.native2.model.MediaSummary

internal data class TvShelfRP262(
    val key: String,
    val after: String,
    val es: String,
    val en: String,
    val series: Boolean,
    val genre: Int? = null,
    val extra: Map<String,String> = emptyMap(),
) {
    fun filters(today: String): Map<String,String> = buildMap {
        put("sort_by","popularity.desc")
        put("vote_count.gte",if (series) "25" else "80")
        put(if (series) "first_air_date.lte" else "primary_release_date.lte",today)
        genre?.let { put("with_genres",it.toString()) }
        putAll(extra)
    }
}

internal object TvHomeCatalogRP262 {
    const val FEATURED="brunio-featured"
    const val UPCOMING="coming_soon_home"
    val themes=listOf(
        TvShelfRP262("tv_detectives","for_you","Crímenes sin resolver","Crime series",true,80),
        TvShelfRP262("film_adventure","ranked_movies","Grandes aventuras","Big adventures",false,12),
        TvShelfRP262("film_spanish","because_you_watched","Cine en español","Spanish-language films",false,
            extra=mapOf("with_original_language" to "es","vote_count.gte" to "40")),
        TvShelfRP262("tv_anime","emmy_picks","Anime japonés","Japanese anime",true,16,mapOf("with_original_language" to "ja")),
        TvShelfRP262("film_short","franchises_home","Películas de hasta 90 minutos","Movies in 90 minutes or less",false,
            extra=mapOf("with_runtime.gte" to "60","with_runtime.lte" to "90")),
        TvShelfRP262("tv_documentary","classic_picks","Series documentales","Documentary series",true,99),
        TvShelfRP262("film_animation","romance_picks","Cine de animación","Animated movies",false,16),
        TvShelfRP262("tv_fantasy","movies","Series de ciencia ficción y fantasía","Sci-fi & fantasy series",true,10765),
        TvShelfRP262("film_nineties","series","Vuelve a los 90","Back to the 90s",false,
            extra=mapOf("primary_release_date.gte" to "1990-01-01","primary_release_date.lte" to "1999-12-31")),
        TvShelfRP262("tv_mystery","top","Series de misterio","Mystery series",true,9648),
        TvShelfRP262("film_history","now_playing","Cine histórico","Historical films",false,36),
        TvShelfRP262("tv_comedy","best_series","Series para reír","Comedy series",true,35),
        TvShelfRP262("film_western","action","El lejano oeste","Westerns",false,37),
        TvShelfRP262("tv_spanish","scifi","Series en español","Spanish-language series",true,
            extra=mapOf("with_original_language" to "es")),
        TvShelfRP262("film_music","comedy","Música en el cine","Music on film",false,10402),
        TvShelfRP262("tv_politics","thrillers","Guerra y política","War & politics series",true,10768),
        TvShelfRP262("film_family","horror_movies","Para ver en familia","Family movies",false,10751),
        TvShelfRP262("film_documentary","christmas_movies","Largometrajes documentales","Documentary films",false,99),
    )
    val byKey=themes.associateBy {it.key}

    /** Older saved orders have no positions for new themes. Never move a user's existing rows. */
    fun order(existing: List<String>): List<String> {
        val result=existing.distinct().filterNot {it==UPCOMING}.toMutableList()
        for (theme in themes) {
            if (theme.key in result) continue
            val anchor=result.indexOf(theme.after)
            if (anchor>=0) result.add(anchor+1,theme.key) else result.add(theme.key)
        }
        return result
    }

    /** Take ownership of titles before lazy composition. Every rail reads the same allocation. */
    fun allocate(
        candidates: Map<String,List<MediaSummary>>,
        order: List<String>,
        hidden: Set<String> = emptySet(),
        rowLimit: Int = 20,
        reserved: Set<String> = emptySet(),
        leadingLimits: Map<String,Int> = mapOf(FEATURED to 10,"ranked_movies" to 10),
    ): Map<String,List<MediaSummary>> {
        val seen=reserved.toHashSet()
        val result=linkedMapOf<String,MutableList<MediaSummary>>()
        val keys=(listOf("continue")+leadingLimits.keys+order).distinct()
            .filter {it !in hidden && it!=UPCOMING && !candidates[it].isNullOrEmpty()}
        val feeds=keys.associateWith {candidates.getValue(it).iterator()}
        fun next(key: String): Boolean {
            val it=feeds[key] ?: return false
            while (it.hasNext()) {
                val title=it.next()
                if (title.id<=0 || !seen.add(title.cloudId)) continue
                result.getOrPut(key) {mutableListOf()}.add(title)
                return true
            }
            return false
        }
        // Keep every in-progress item. The entire rotating hero owns its picks, even off screen.
        while (next("continue")) { /* no card limit on playback history */ }
        for ((key,limit) in leadingLimits) repeat(limit) {next(key)}
        // Share overlapping catalogs fairly instead of letting the broadest category take everything.
        val others=keys.filterNot {it=="continue" || it in leadingLimits}
        repeat(minOf(rowLimit,candidates.values.maxOfOrNull {it.size} ?: 0)) {
            for (key in others) next(key)
        }
        return result
    }
}
