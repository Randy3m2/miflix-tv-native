package com.miflix.native2.data

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class DiscoveryRP269Test {
    @Test fun movieAndSeriesFactsUseOnlyAvailableData() {
        val film=JSONObject("""{"genres":[{"name":"Drama"}],"runtime":152,"release_dates":{"results":[{"iso_3166_1":"ES","release_dates":[{"certification":"16"}]}]}}""")
        assertEquals(CarouselFactsRP269("Drama","2 h 32 min","16"),CarouselFactsRP269.parse(film,false,"es-ES"))
        val show=JSONObject("""{"episode_run_time":[43],"content_ratings":{"results":[{"iso_3166_1":"US","rating":"TV-14"}]}}""")
        assertEquals(CarouselFactsRP269(null,"43 min","TV-14"),CarouselFactsRP269.parse(show,true,"en-US"))
        assertEquals(CarouselFactsRP269(null,null,null),CarouselFactsRP269.parse(JSONObject(),false,"es-MX"))
    }
    @Test fun zombieFindsSubjectsEvenWithoutTitleMatches()=runBlocking {
        val repo=TmdbRepository("fixture") {url,_ ->
            when {
                "/search/keyword" in url && "query=zombie" in url -> """{"results":[{"name":"zombie","id":42}]}"""
                "with_keywords=42" in url && "include_adult=false" in url ->
                    """{"results":[{"title":"Train to Busan","name":"Kingdom","id":7,"poster_path":"/a.jpg"}]}"""
                else -> error("unexpected request")
            }
        }
        for(word in listOf("zombie","zombis")) assertEquals(setOf("Train to Busan","Kingdom"),repo.topicRP269(word,"es-MX").map {it.title}.toSet())
    }
    @Test fun moodPreservesGenreAndYearConstraints()=runBlocking {
        val repo=TmdbRepository("fixture") {url,_ ->
            assertTrue(url.contains("with_genres=10749"))
            assertTrue(url.contains("primary_release_date.gte=2021-01-01"))
            assertTrue(url.contains("primary_release_date.lte=2021-12-31"))
            """{"results":[],"total_pages":1}"""
        }
        assertFalse(repo.moodPage("romantic",1,2021..2021).hasMore)
    }
}
