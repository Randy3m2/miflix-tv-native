package com.miflix.native2.ui

import com.miflix.native2.data.*
import java.time.Duration
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class MobileTabletRP281Test {
    @Test fun gridsFollowTheWidth() {
        assertEquals(7,MobileTabletFormatRP281.columns(1306,true))
        assertEquals(5,MobileTabletFormatRP281.columns(864,true))
        assertEquals(5,MobileTabletFormatRP281.columns(780,false))
        assertEquals(4,MobileTabletFormatRP281.columns(300,false))
        assertEquals(9,MobileTabletFormatRP281.columns(4000,true))
    }

    @Test fun libraryHeroStaysInsideItsLimits() {
        assertEquals(423,MobileTabletFormatRP281.libraryHero(1402,876))
        assertEquals(504,MobileTabletFormatRP281.libraryHero(876,1402))
        assertEquals(270,MobileTabletFormatRP281.libraryHero(900,500))
        assertEquals(560,MobileTabletFormatRP281.libraryHero(1400,2000))
    }

    private fun team(id:String,mlb:Int)=LidomTeam(id,mlb,id,id,"#1763C9","",id)
    private val teams=listOf(team("licey",1),team("aguilas",2),team("toros",3),team("gigantes",4))
    private fun score(id:String,away:String,home:String,state:String,phase:String="")=
        LiveScoreRP11(id,"LIDOM","2026-12-29T23:30:00Z",ScoreTeamRP11(home,"H","H","","2"),ScoreTeamRP11(away,"A","A","","3"),state,phase,"")

    @Test fun liveGamesLeadAndResultsClose() {
        val games=MobileTabletGamesRP282.fromScores(listOf(score("1","1","2","final"),score("2","3","4","scheduled","Scheduled"),score("3","2","1","live","▲ 6")),teams)
        assertEquals(listOf("3","2","1"),games.map {it.id})
        assertTrue(games[0].live);assertEquals("",games[0].status)
        assertEquals("Scheduled",games[1].status);assertTrue(games[2].final)
        assertEquals("aguilas",games[0].away.id);assertEquals("licey",games[0].home.id)
    }

    @Test fun gamesOfUnknownClubsAreLeftOut() {
        assertTrue(MobileTabletGamesRP282.fromScores(listOf(score("1","1","99","live")),teams).isEmpty())
    }

    @Test fun scheduleTakesItsScoreById() {
        val games=MobileTabletGamesRP282.fromSchedule(listOf(LidomGame(7,teams[1],teams[0],"7:30 PM","Scheduled"),LidomGame(8,teams[3],teams[2],"5:00 PM","Final")),listOf(score("8","3","4","final")))
        assertEquals(listOf("7","8"),games.map {it.id})
        assertNull(games[0].score);assertEquals("7:30 PM",games[0].time);assertTrue(games[1].final)
    }

    @Test fun brokenTimesStayBlank() {
        assertEquals("",MobileTabletGamesRP282.time("soon"))
        assertTrue(MobileTabletGamesRP282.time("2026-12-29T23:30:00Z").contains(":30 "))
    }

    @Test fun weekHoldsTheNextSevenDays() {
        val now=Instant.parse("2026-12-29T12:00:00Z")
        fun event(id:String,starts:String)=CalendarEvent(id,"",id,"party",starts,null,0,0,emptyList())
        val rows=listOf(event("late",now.plus(Duration.ofDays(8)).toString()),event("second","2026-12-31T20:00:00+00:00"),event("past",now.minus(Duration.ofHours(3)).toString()),
            event("first",now.minus(Duration.ofHours(1)).toString()),event("broken","tomorrow"))
        assertEquals(listOf("first","second"),MobileTabletWeekRP283.pick(rows,now).map {it.id})
        assertEquals(4,MobileTabletWeekRP283.pick((1..9).map {event("$it",now.plus(Duration.ofHours(it.toLong())).toString())},now).size)
    }
}
