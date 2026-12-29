package com.miflix.native2.data

import org.junit.Assert.*
import org.junit.Test

class SportsMatchupsTest {
    private val roster=listOf(
        CalendarTeamRP120("NBA","9","Golden State Warriors","gs.png"),
        CalendarTeamRP120("NBA","3","New Orleans Pelicans","no.png"),
        CalendarTeamRP120("MLB","147","New York Yankees","nyy.png"),
        CalendarTeamRP120("MLB","111","Boston Red Sox","bos.png")
    )
    private fun channel(name:String,starts:String="")=LiveChannel("provider-event","tv",name,null,"",startsAtRP121=starts)
    private val day="2026-12-28"
    private fun score(id:String="scoreboard-event",starts:String="2026-12-29T01:00:00Z",date:String=day)=LiveScoreRP11(
        id,"NBA",date,ScoreTeamRP11("3","New Orleans Pelicans","NOP","", "92"),
        ScoreTeamRP11("9","Golden State Warriors","GSW","","104"),"live","Q4",starts
    )
    @Test fun abbreviationsAndNames() {
        assertEquals("GSW",SportsMatchups.identify("NBA",channel("GSW vs NOP"),roster)?.left?.code)
        assertEquals("nyy.png",SportsMatchups.identify("MLB",channel("New York Yankees vs Boston Red Sox"),roster)?.left?.logo)
        assertNull(SportsMatchups.identify("NBA",channel("NYY vs BOS"),roster))
        assertNull(SportsMatchups.identify("MLB",channel("LA vs NY"),roster))
    }
    @Test fun attachesScoresInProviderOrderWithoutChangingSource() {
        val source=channel("NOP vs GSW")
        val card=SportsMatchups.identify("NBA",source,roster)!!
        val joined=SportsMatchups.attach(card,listOf(score()),day)
        assertEquals("92",joined.left.score)
        assertEquals("104",joined.right.score)
        assertEquals(source,joined.source)
        assertEquals("scoreboard-event",joined.scoreboardId)
    }
    @Test fun rejectsAmbiguousOrWrongDate() {
        val card=SportsMatchups.identify("NBA",channel("GSW vs NOP"),roster)!!
        assertNull(SportsMatchups.attach(card,listOf(score(),score("other","2026-12-29T03:00:00Z")),day).scoreboardId)
        assertNull(SportsMatchups.attach(card,listOf(score(date="2026-12-27")),day).scoreboardId)
    }
    @Test fun exactTimestampDisambiguates() {
        val card=SportsMatchups.identify("NBA",channel("GSW vs NOP","2026-12-29T01:00:00Z"),roster)!!
        assertEquals("scoreboard-event",SportsMatchups.attach(card,listOf(score(),score("other","2026-12-29T03:00:00Z")),day).scoreboardId)
    }
}
