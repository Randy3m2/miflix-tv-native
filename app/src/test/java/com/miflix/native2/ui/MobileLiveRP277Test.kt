package com.miflix.native2.ui

import com.miflix.native2.data.LidomTeam
import com.miflix.native2.data.LiveScoreRP11
import com.miflix.native2.data.ScoreTeamRP11
import org.junit.Assert.*
import org.junit.Test

class MobileLiveRP277Test {
    private fun game(state:String,away:String="3",home:String="2",homeId:String="672",phase:String="▲ 6")=
        LiveScoreRP11("1","LIDOM","2026-12-29",ScoreTeamRP11(homeId,"H","H","",home),ScoreTeamRP11("667","A","A","",away),state,phase,"")
    private fun team(id:String,mlb:Int)=LidomTeam(id,mlb,id,id,"#1763C9","",id)

    @Test fun scoreNeedsAStartedGameAndRealPoints() {
        assertEquals("3 – 2",MobileLiveFormatRP277.score(game("live")))
        assertEquals("0 – 0",MobileLiveFormatRP277.score(game("final","0","0")))
        assertNull(MobileLiveFormatRP277.score(game("scheduled")))
        assertNull(MobileLiveFormatRP277.score(game("live","—","—")))
        assertNull(MobileLiveFormatRP277.score(null))
    }

    @Test fun onlyALiveGameWithKnownTeamsIsFeatured() {
        val teams=listOf(team("away",667),team("home",672))
        assertNull(MobileLiveFormatRP277.featured(listOf(game("scheduled"),game("final")),teams))
        assertNull(MobileLiveFormatRP277.featured(listOf(game("live",homeId="1")),teams))
        val found=MobileLiveFormatRP277.featured(listOf(game("final"),game("live")),teams)!!
        assertEquals("away" to "home",found.second.id to found.third.id)
    }

    @Test fun everyTableColumnFitsItsLongestValue() {
        val rows=listOf(listOf("31","-",".620"),listOf("9","10.5",".6")).mapIndexed {i,v->com.miflix.native2.data.StandingRowRP120("$i","$i","T","",v)}
        assertEquals(listOf(2,4,4),MobileLiveFormatRP277.columns(com.miflix.native2.data.StandingGroupRP120("G",listOf("W","GB","PCT"),rows)))
        assertEquals(listOf(3),MobileLiveFormatRP277.columns(com.miflix.native2.data.StandingGroupRP120("G",listOf("PTS"),emptyList())))
    }

    @Test fun phasesAndStatusesReadNaturally() {
        assertTrue("6" in MobileLiveFormatRP277.phase("▲ 6"));assertNotEquals(MobileLiveFormatRP277.phase("▲ 6"),MobileLiveFormatRP277.phase("▼ 6"))
        assertEquals("",MobileLiveFormatRP277.phase(""));assertEquals("Rain hold",MobileLiveFormatRP277.phase("Rain hold"))
        assertEquals(MobileLiveFormatRP277.status("Scheduled"),MobileLiveFormatRP277.status("Pre-Game"))
        assertEquals("Manager challenge",MobileLiveFormatRP277.status("Manager challenge"))
    }
}