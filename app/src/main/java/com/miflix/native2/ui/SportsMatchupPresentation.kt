package com.miflix.native2.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.miflix.native2.data.*
import kotlinx.coroutines.*

/** Claude can replace the visuals without touching provider IDs or scoreboard matching. */
@Composable
internal fun rememberSportsMatchups(league:String,channels:List<LiveChannel>,foreground:Boolean):Map<String,SportsMatchup> {
    val context=LocalContext.current.applicationContext
    var cards by remember(league,channels) {mutableStateOf<Map<String,SportsMatchup>>(emptyMap())}
    LaunchedEffect(league,channels,foreground) {
        if(league !in listOf("NBA","MLB") || channels.isEmpty() || !foreground) return@LaunchedEffect
        try {
            cards=SportsMatchups.identifyAll(context,league,channels)
            if(cards.isEmpty()) return@LaunchedEffect
            while(isActive) {
                cards=SportsMatchups.load(context,league,channels)
                if(cards.isEmpty() || cards.values.all {it.status=="final"}) break
                delay(if(cards.values.any {it.status=="live"}) 30_000L else 120_000L)
            }
        } catch(e:CancellationException) {throw e} catch(_:Exception) {
            // Optional metadata should never hide the original playable listing.
        }
    }
    return cards
}

@Composable
internal fun MatchupArtwork(card:SportsMatchup,modifier:Modifier=Modifier) {
    Row(modifier.padding(8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceEvenly) {
        MatchupTeamArtwork(card.left,Modifier.weight(1f))
        Column(horizontalAlignment=Alignment.CenterHorizontally) {
            Text(if(card.left.score!=null && card.right.score!=null) "${card.left.score} – ${card.right.score}" else "vs",color=Color.White,fontSize=16.sp,fontWeight=FontWeight.Bold)
            val label=when(card.status) {
                "live"->tr("En vivo","Live")
                "final"->tr("Final","Final")
                "scheduled"->SportsBrowsePolicyRP121.startLabel(card.startsAt)
                else->SportsBrowsePolicyRP121.startLabel(card.startsAt)
            }
            if(label.isNotBlank()) Text(label,color=Muted,fontSize=10.sp)
            if(card.status=="live" && card.phase.isNotBlank()) Text(card.phase,color=Muted,fontSize=10.sp)
        }
        MatchupTeamArtwork(card.right,Modifier.weight(1f))
    }
}

@Composable
private fun MatchupTeamArtwork(team:MatchupTeam,modifier:Modifier) {
    val context=LocalContext.current
    Column(modifier,horizontalAlignment=Alignment.CenterHorizontally) {
        val request=remember(context,team.logo) {ImageRequest.Builder(context).data(team.logo).size(128,128).build()}
        AsyncImage(request,team.name,Modifier.size(58.dp),contentScale=ContentScale.Fit)
        Text(team.code,color=Color.White,fontSize=11.sp,fontWeight=FontWeight.Bold)
    }
}
