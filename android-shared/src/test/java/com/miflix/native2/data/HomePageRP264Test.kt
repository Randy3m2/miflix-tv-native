package com.miflix.native2.data

import com.miflix.native2.model.MediaSummary
import com.miflix.native2.ui.homeTargetsAboveRP264
import com.miflix.native2.ui.compactColumnsRP264
import com.miflix.native2.ui.compactStartRP264
import com.miflix.native2.ui.resumeIndexRP264
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class HomePageRP264Test {
    private fun film(id:Int,kind:String="movie")=MediaSummary(id,kind,"Film $id","",null,null,8.0,"2020")
    private fun films(range:IntRange)=range.map {film(it)}

    @Test fun addsTwentyAcrossDuplicatePagesAndRetainsUnusedResults()=runBlocking {
        val occupied=films(1..30).mapTo(mutableSetOf()) {it.cloudId}
        val requests=mutableListOf<Int>()
        suspend fun page(n:Int):TmdbRepository.GenreSlice {
            requests.add(n)
            return TmdbRepository.GenreSlice(films((n*20-19)..(n*20)),n<4)
        }
        val first=HomePageRP264().extend(films(1..32),{occupied},::page)
        assertEquals(films(31..50),first.added)
        assertEquals(films(51..60),first.pending)
        occupied.addAll(first.added.map {it.cloudId})
        val second=first.extend(emptyList(),{occupied},::page)
        assertEquals(films(31..70),second.added)
        occupied.addAll(second.added.map {it.cloudId})
        val last=second.extend(emptyList(),{occupied},::page)
        assertEquals(films(31..80),last.added)
        assertTrue(last.end)
        assertEquals(listOf(1,2,3,4),requests)
    }

    @Test fun recommendationsKeepPagingWhenTheLastSourceFinishesFirst()=runBlocking {
        val calls=mutableListOf<Pair<String,Int>>()
        val next=HomePageRP264().extend(emptyList(),{emptySet()}) {page ->
            HomePageRP264.recommendations(listOf("A","B"),page) {key,n ->
                calls.add(key to n)
                when {
                    key=="B" -> TmdbRepository.GenreSlice(if(n==1) films(1..2) else emptyList(),false)
                    n==1 -> TmdbRepository.GenreSlice(films(1..10),true)
                    else -> TmdbRepository.GenreSlice(films(11..25),false)
                }
            }
        }
        assertTrue(("A" to 2) in calls)
        assertEquals(films(1..20),next.added)
        assertEquals(films(21..25),next.pending)
        assertTrue(next.end)
        val afterRefresh=next.extend(films(1..2),{emptySet()}) {error("exhausted")}
        assertEquals(films(1..25),afterRefresh.added)
    }

    @Test fun duplicateAndEmptyResponsesDoNotLoopOrChangeTheCursorOnFailure()=runBlocking {
        val start=HomePageRP264()
        val failed=runCatching {start.extend(emptyList(),{emptySet()}) {error("offline")}}
        assertTrue(failed.isFailure)
        assertEquals(1,start.next)
        val retry=start.extend(emptyList(),{emptySet()}) {page ->
            TmdbRepository.GenreSlice(listOf(film(1),film(1),film(0)),true)
        }
        assertEquals(listOf(film(1)),retry.added)
        assertEquals(25,retry.next)
    }

    @Test fun newHistoryWinsOverPreviouslyExpandedGenresAndProviders() {
        val feed=HomePageRP264.display(
            linkedMapOf("movies" to films(1..20),"continue" to listOf(film(40)),"series" to listOf(film(42,"series"))),
            mapOf("movies" to films(21..40),"scifi" to films(30..50),"continue" to listOf(film(42))))
        assertEquals(listOf(film(40),film(42)),feed["continue"])
        val all=feed.values.flatten()
        assertEquals(51,all.size)
        assertEquals(all.size,all.distinctBy {it.cloudId}.size)
    }

    @Test fun coldStartUpSkipsEmptyHistoryAndMissingHeroThenReturnsToMenu() {
        val keys=listOf("brunio-featured","continue","streaming","movies")
        assertEquals(emptyList<String>(),homeTargetsAboveRP264(keys,"streaming",false,false))
        assertEquals(listOf("brunio-featured"),homeTargetsAboveRP264(keys,"streaming",true,false))
        assertEquals(listOf("continue","brunio-featured"),homeTargetsAboveRP264(keys,"streaming",true,true))
        assertEquals(listOf("streaming"),homeTargetsAboveRP264(keys,"movies",false,false))
        assertTrue(homeTargetsAboveRP264(keys,"brunio-featured",true,true).isEmpty())
        assertTrue(homeTargetsAboveRP264(keys,"detached",true,true).isEmpty())
    }

    @Test fun compactLayoutKeepsTheFocusedCardAndPaginationInView() {
        for(width in listOf(540f,880f,1280f,1920f)) {
            val columns=compactColumnsRP264(width)
            assertTrue(columns in 5..12)
            for(count in listOf(1,5,10,20,40,120)) for(i in 0..count) {
                val start=compactStartRP264(i,columns,count,true)
                assertTrue(i in start until start+columns)
            }
        }
    }

    @Test fun dismissalsAndRefillsKeepTheSelectedTitleOrItsNearestNeighbor() {
        assertEquals(1,resumeIndexRP264(listOf("A","C","D"),"B",1))
        assertEquals(0,resumeIndexRP264(listOf("C","D"),"C",1))
        assertEquals(1,resumeIndexRP264(listOf("A","B"),"C",2))
        assertEquals(2,resumeIndexRP264(listOf("A","B","D"),"C",2))
        assertEquals(0,resumeIndexRP264(emptyList(),"A",0))
    }
}
