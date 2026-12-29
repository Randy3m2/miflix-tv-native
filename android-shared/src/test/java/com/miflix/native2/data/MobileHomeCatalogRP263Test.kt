package com.miflix.native2.data

import com.miflix.native2.model.MediaSummary
import org.junit.Assert.*
import org.junit.Test

class MobileHomeCatalogRP263Test {
    private fun item(id:Int,kind:String="movie",name:String="Title $id") =
        MediaSummary(id,kind,name,"",null,null,8.1,"2026")
    private fun row(key:String,items:List<MediaSummary>)=MobileShelfRP263(key,key,items)
    private val shared=listOf(item(1,name="Avengers: Doomsday"),item(2,name="Dune: Part Three"),
        item(3,name="Spider-Man: Brand New Day"))
    private val keys=listOf("movies","now_playing","action","scifi")
    private val rows=keys.mapIndexed {i,k -> row(k,shared+(1..5).map {item(100+i*10+it)})}

    @Test fun screenshotOverlapIsUniqueEvenAfterPageTwo() {
        val initial=MobileHomeCatalogRP263.select(rows,emptyList(),emptySet(),keys,emptySet(),"",15)
        assertEquals(keys,initial.refill)
        assertEquals(keys,initial.rows.map {it.key})
        assertEquals(23,initial.rows.flatMap {it.items}.map {it.cloudId}.distinct().size)
        for (title in shared) assertEquals(1,initial.rows.sumOf {r->r.items.count {it.cloudId==title.cloudId}})
        val extended=rows.mapIndexed {i,r->r.copy(items=r.items+shared+(1..20).map {item(500+i*30+it)})}
        val next=MobileHomeCatalogRP263.select(extended,emptyList(),emptySet(),keys,emptySet(),"",15)
        val ids=next.rows.flatMap {it.items}.map {it.cloudId}
        assertEquals(80,ids.size)
        assertEquals(ids.size,ids.distinct().size)
        assertTrue(next.refill.isEmpty())
    }

    @Test fun hiddenRowsFiltersAndLoadMoreOnlyReserveWhatIsDisplayed() {
        val series=row("series",listOf(item(1,"series"),item(3,"series")))
        val all=rows+series
        val priority=listOf("scifi","action","movies","series")
        val reserved=setOf(item(1).cloudId,item(2).cloudId)
        fun select(limit:Int,filter:String)=MobileHomeCatalogRP263.select(
            all,shared,reserved,priority,setOf("scifi"),filter,limit)
        val partial=select(1,"movie")
        assertEquals(shared[2],partial.hero)
        assertEquals(listOf("action"),partial.rows.map {it.key})
        assertTrue(partial.hasMore)
        val full=select(20,"")
        val ids=(listOfNotNull(full.hero)+full.rows.flatMap {it.items}).map {it.cloudId}
        assertFalse(full.hasMore)
        assertFalse(full.rows.any {it.key=="scifi"})
        assertTrue(ids.none {it in reserved})
        assertEquals(ids.size,ids.distinct().size)
        assertTrue(item(1,"series").cloudId in ids)
        val tv=select(1,"series")
        assertNull(tv.hero)
        assertEquals(listOf(series),tv.rows)
        assertFalse(tv.hasMore)
        assertEquals(partial,select(1,"movie"))
    }

    @Test fun bothTopTensReleaseUnusedItemsAndRespectHeroAndHistory() {
        val movies=(1..20).map {item(it)}
        val shows=(1..20).map {item(it,"series")}
        val rows=listOf(row("movies",movies),row("best_series",shows),row("ranked_movies",movies),
            row("series",shows),row("live_favorites",emptyList()))
        val feed=MobileHomeCatalogRP263.select(rows,movies,setOf(shows[0].cloudId),emptyList(),emptySet(),"",15)
        assertEquals(movies[0],feed.hero)
        assertEquals(listOf(9,10,10,9,0),feed.rows.map {it.items.size})
        assertEquals(38,feed.rows.flatMap {it.items}.distinctBy {it.cloudId}.size)
    }
}
