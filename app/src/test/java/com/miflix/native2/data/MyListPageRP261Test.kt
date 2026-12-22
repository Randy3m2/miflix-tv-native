package com.miflix.native2.data

import org.junit.Assert.*
import org.junit.Test

class MyListPageRP261Test {
    private val movies=(1..112).map {"tmdb:movie:$it"}
    private val series=(1..60).map {"tmdb:series:$it"}
    private val all=movies+series
    private val step=MyListPageRP261.ROW

    @Test fun rowsAdvanceIndependentlyAndEndOnTheRightPage() {
        var page=MyListPageRP261.rows(all,step,step)
        assertEquals(movies.take(15)+series.take(15),page.ids)
        assertTrue(page.moreMovies && page.moreSeries)
        var movieLimit=step
        while(page.moreMovies) {
            movieLimit+=step
            assertTrue(movieLimit<=120)
            page=MyListPageRP261.rows(all,step,movieLimit)
            assertEquals(movies.take(movieLimit)+series.take(step),page.ids)
        }
        assertTrue(page.moreSeries)
        assertEquals(127,page.ids.size)
        for(limit in 30..60 step 15) {
            page=MyListPageRP261.rows(all,limit,movieLimit)
            assertEquals(movies+series.take(limit),page.ids)
            assertEquals(limit<60,page.moreSeries)
            assertFalse(page.moreMovies)
        }
        assertEquals(172,page.ids.distinct().size)
        assertEquals(all,page.ids)
    }

    @Test fun cachedAndSortedListsHaveTheSamePageBoundaries() {
        val sorted=(series.reversed()+movies.reversed()).sortedBy {it.substringAfterLast(':')}
        val page=MyListPageRP261.rows(sorted,step,2*step)
        assertTrue(page.moreMovies && page.moreSeries)
        assertEquals(sorted.filter {it in movies}.take(30),page.ids.filter {it in movies})
        assertEquals(sorted.filter {it in series}.take(15),page.ids.filter {it in series})
        assertEquals(page.ids,sorted.filter {it in page.ids})
    }

    @Test fun filterMatchesBeyondFirstPageAndExactBoundary() {
        val filtered=movies.drop(96)
        val page=MyListPageRP261.rows(filtered,step,step)
        assertTrue(page.moreMovies)
        assertFalse(page.moreSeries)
        assertEquals(filtered.take(step),page.ids)
        val end=MyListPageRP261.rows(filtered,step,2*step)
        assertFalse(end.moreMovies)
        assertEquals(filtered,end.ids)
        assertFalse(MyListPageRP261.rows(series.take(step),step,step).moreSeries)
        assertFalse(MyListPageRP261.rows(emptyList(),step,step).moreMovies)
    }

    @Test fun mobileAndTvConvergeAfterAnotherDeviceAddsAndRemovesTitles() {
        val editedOnDesktop=listOf("tmdb:series:501")+all.drop(1)
        val editsOnMobile=mapOf("tmdb:movie:302" to true,series.last() to false)
        val merged=FavoriteSyncRP164.merge(editedOnDesktop,editsOnMobile)
        val tv=MyListPageRP261.rows(merged,60,120)
        assertFalse(tv.moreMovies || tv.moreSeries)
        assertFalse(movies.first() in tv.ids || series.last() in tv.ids)
        assertTrue("tmdb:movie:302" in tv.ids && "tmdb:series:501" in tv.ids)
        for(limit in 30..180 step 30) {
            val mobile=MyListPageRP261.grid(merged,limit)
            assertEquals(limit<merged.size,mobile.moreGrid)
            assertEquals(tv.ids.take(limit),mobile.ids)
        }
        assertEquals(merged,tv.ids)
    }
}
