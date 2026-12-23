package com.miflix.native2.data

import com.miflix.native2.model.MediaSummary
import org.junit.Assert.*
import org.junit.Test

class TvHomeCatalogRP262Test {
    private val catalog=TvHomeCatalogRP262
    private fun title(id:Int,type:String="movie") =
        MediaSummary(id,type,"Title $id","",null,null,8.1,"1997")

    @Test fun continueAndAllFeaturedSlotsAreReservedBeforeOrdinaryRows() {
        val titles=(1..90).map {title(it)}
        val rows=linkedMapOf(
            "popular" to titles,
            "genre" to titles,
            "ranked_movies" to titles,
            catalog.FEATURED to titles,
            "continue" to listOf(title(4),title(5),title(4),title(6,"series")),
        )
        val result=catalog.allocate(rows,rows.keys.toList())
        assertEquals(listOf(title(4),title(5),title(6,"series")),result["continue"])
        assertEquals(10,result.getValue(catalog.FEATURED).size)
        assertEquals(10,result.getValue("ranked_movies").size)
        assertEquals(20,result.getValue("popular").size)
        assertEquals(20,result.getValue("genre").size)
        val visible=result.values.flatten()
        assertEquals(visible.size,visible.distinctBy {it.cloudId}.size)
        assertTrue(title(6) in visible)
    }

    @Test fun hiddenAndRemovedRowsCannotConsumeTitles() {
        val movies=(1..12).map {title(it)}
        val source=mapOf("genre" to movies,"movies" to movies,catalog.UPCOMING to movies)
        val rows=catalog.allocate(source,listOf("genre",catalog.UPCOMING,"movies"),setOf("genre"))
        assertEquals(mapOf("movies" to movies),rows)
        val both=catalog.allocate(source,listOf("movies","genre"))
        assertEquals(6,both.getValue("genre").size)
        assertEquals(6,both.getValue("movies").size)
    }

    @Test fun defaultsHaveEighteenThemesAndPreserveExistingCustomPositions() {
        val saved=listOf("continue","series",catalog.UPCOMING,"franchises_home","movies","top")
        val upgraded=catalog.order(saved)
        assertEquals(18,catalog.themes.size)
        assertEquals(18,catalog.byKey.size)
        assertFalse(catalog.UPCOMING in upgraded)
        assertEquals(saved-catalog.UPCOMING,upgraded.filter {it in saved})
        assertEquals(upgraded,catalog.order(upgraded))
        assertEquals(upgraded.indexOf("movies")+1,upgraded.indexOf("tv_fantasy"))
        assertEquals(listOf("film_music","series","movies"),catalog.order(listOf("film_music","series","movies"))
            .filter {it in setOf("film_music","series","movies")})
        assertEquals(18,catalog.themes.map {it.series to it.filters("2026-12-23")}.distinct().size)
    }

    @Test fun partialRefreshDuplicatesAndPaginationDoNotChangeTheInvariant() {
        val keys=catalog.themes.map {it.key}
        val hidden=setOf(keys[2],keys[5])
        val source=linkedMapOf<String,List<MediaSummary>>()
        for ((index,key) in keys.withIndex()) {
            val type=if(catalog.byKey.getValue(key).series) "series" else "movie"
            val shared=(1..20).map {title(it,type)}
            source[key]=shared+shared.reversed()+(1..20).map {title(100+index*100+it,type)}
            val visible=catalog.allocate(source,keys,hidden)
            assertTrue(visible.keys.none {it in hidden})
            assertTrue(visible.values.all {it.size==20})
            val ids=visible.values.flatten().map {it.cloudId}
            assertEquals(ids.size,ids.toSet().size)
            assertEquals(visible,catalog.allocate(source.toList().reversed().toMap(),keys,hidden))
        }
        val titles=catalog.allocate(source,keys).values.flatten()
        assertEquals(360,titles.size)
        assertEquals(360,titles.distinctBy {it.cloudId}.size)
    }

    @Test fun loadingMoreProgressMovesThatTitleOutOfOtherRows() {
        val movies=(1..35).map {title(it)}
        val progress=movies.take(22)
        val rows=catalog.allocate(mapOf("movies" to movies,"continue" to progress),
            listOf("movies","continue"),rowLimit=Int.MAX_VALUE)
        assertEquals(progress,rows["continue"])
        assertEquals(movies.drop(22),rows["movies"])
    }
}
