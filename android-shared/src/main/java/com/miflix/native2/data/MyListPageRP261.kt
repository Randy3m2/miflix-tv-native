package com.miflix.native2.data

/** Page the ordered membership, independently of which posters have been fetched. */
internal data class MyListPageRP261(
    val ids: List<String>,
    val moreSeries: Boolean = false,
    val moreMovies: Boolean = false,
    val moreGrid: Boolean = false,
) {
    companion object {
        const val ROW = FavoriteSyncRP164.PAGE / 2

        fun rows(ordered: List<String>, seriesLimit: Int, movieLimit: Int): MyListPageRP261 {
            var series = 0
            var movies = 0
            val visible = ordered.filter {
                if (it.startsWith("tmdb:series:")) ++series <= seriesLimit else ++movies <= movieLimit
            }
            return MyListPageRP261(visible, moreSeries = series > seriesLimit, moreMovies = movies > movieLimit)
        }

        fun grid(ordered: List<String>, limit: Int) =
            MyListPageRP261(ordered.take(limit), moreGrid = ordered.size > limit)
    }
}
