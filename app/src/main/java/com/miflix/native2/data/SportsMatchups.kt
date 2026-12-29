package com.miflix.native2.data

import android.content.Context
import kotlinx.coroutines.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Presentation only: preserve LiveChannel for playback, not scoreboard identifiers. */
internal data class MatchupTeam(val id:String,val name:String,val code:String,val logo:String,val score:String?=null)
internal data class SportsMatchup(
    val league:String,val left:MatchupTeam,val right:MatchupTeam,
    val source:LiveChannel,val startsAt:String=source.startsAtRP121,
    val status:String="unknown",val phase:String="",val scoreboardId:String?=null,
    val updatedAt:Long?=null
) {
    val title get()="${left.name} vs ${right.name}"
}

internal object SportsMatchups {
    private val scoreboard=LiveScoresRP11()
    private var catalog:List<CalendarTeamRP120>?=null
    @Synchronized private fun teams(context:Context):List<CalendarTeamRP120> =
        catalog ?: CalendarSourcesRP120.teams(context).also {catalog=it}

    fun identify(league:String,channel:LiveChannel,teams:List<CalendarTeamRP120>):SportsMatchup? {
        if(league !in listOf("NBA","MLB")) return null
        val section=if(league=="NBA") "basketball" else "baseball"
        if(!SportsBrowsePolicyRP121.leagueEvent(section,channel.name+" "+channel.description)) return null
        val roster=teams.filter {it.league==league}
        val pair=MatchupTeams.pair(league,channel.name,roster.associate {it.id to it.name})
        if(pair.size!=2) return null
        fun team(id:String)=roster.firstOrNull {it.id==id}?.let {MatchupTeam(it.id,it.name,MatchupTeams.code(league,id),it.logo)}
        return SportsMatchup(league,team(pair[0]) ?: return null,team(pair[1]) ?: return null,channel)
    }

    /** Exact league, team IDs and date; no arbitrary assignment on doubleheaders. */
    fun attach(card:SportsMatchup,scores:List<LiveScoreRP11>,day:String):SportsMatchup {
        val candidates=scores.filter {it.league==card.league && it.date==day &&
            setOf(it.home.id,it.away.id)==setOf(card.left.id,card.right.id)}
        val exact=card.startsAt.takeIf {it.contains("T")}?.let {runCatching {Instant.parse(it)}.getOrNull()}
        val match=if(exact==null) candidates.singleOrNull() else candidates.filter {
            val start=runCatching {Instant.parse(it.starts)}.getOrNull()
            start!=null && kotlin.math.abs(start.toEpochMilli()-exact.toEpochMilli())<=15*60*1000
        }.singleOrNull()
        if(match==null) return card
        fun scored(team:MatchupTeam)=team.copy(score=(if(match.home.id==team.id) match.home else match.away).score.takeIf {it.toIntOrNull()!=null && match.state in listOf("live","final")})
        return card.copy(left=scored(card.left),right=scored(card.right),startsAt=match.starts,status=match.state,phase=match.phase,scoreboardId=match.id,updatedAt=match.updatedAt)
    }

    private fun day(card:SportsMatchup,today:String):String? {
        val raw=card.startsAt
        if(raw.isBlank()) return today
        return runCatching {
            if(raw.length==10) LocalDate.parse(raw).toString()
            else Instant.parse(raw).atZone(ZoneId.of("America/New_York")).toLocalDate().toString()
        }.getOrNull()
    }

    suspend fun identifyAll(context:Context,league:String,channels:List<LiveChannel>):Map<String,SportsMatchup> = withContext(Dispatchers.IO) {
        if(league !in listOf("NBA","MLB")) return@withContext emptyMap()
        val roster=teams(context)
        channels.mapNotNull {identify(league,it,roster)}.associateBy {it.source.id}
    }

    // One scoreboard request per date, never per card. Provider/date failures leave logo cards intact.
    suspend fun load(context:Context,league:String,channels:List<LiveChannel>):Map<String,SportsMatchup> = withContext(Dispatchers.IO) {
        if(league !in listOf("NBA","MLB")) return@withContext emptyMap()
        val matches=channels.mapNotNull {identify(league,it,teams(context))}
        val today=LocalDate.now(ZoneId.of("America/New_York")).toString()
        val groups=matches.filterNot { SportsRecordingPolicyRP72.recording(it.source.name,it.source.description) }
            .mapNotNull {card->day(card,today)?.let {it to card}}.groupBy({it.first},{it.second})
        val results=matches.associateBy {it.source.id}.toMutableMap()
        for((date,cards) in groups.entries.sortedBy {if(it.key==today) 0 else 1}.take(3)) {
            val scores=try {scoreboard.games(league,date)} catch(e:CancellationException) {throw e} catch(_:Exception) {continue}
            cards.forEach {card->results[card.source.id]=attach(card,scores,date)}
        }
        results
    }
}
