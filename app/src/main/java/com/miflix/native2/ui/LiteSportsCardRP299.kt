package com.miflix.native2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.miflix.native2.data.MatchupTeam
import com.miflix.native2.data.SportsMatchup

/** Stable Lite card: no full-size provider artwork, animations, or focus reset when scores arrive. */
@Composable
internal fun LiteSportsCardRP299(title:String,league:String,match:SportsMatchup?,start:String,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val shape=RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().height(176.dp).clip(shape).background(Color(0xFF18181C))
        .border(if(focused) 3.dp else 1.dp,if(focused) Color.White else Color(0xFF333338),shape)
        .onFocusChanged {focused=it.isFocused}.tvClick(onClick).clickable(onClick=onClick).padding(10.dp),
        verticalArrangement=Arrangement.spacedBy(5.dp)) {
        Row(Modifier.fillMaxWidth().weight(1f),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.SpaceEvenly) {
            if(match!=null) {
                LiteTeamMarkRP299(match.left,Modifier.weight(1f))
                Column(Modifier.width(68.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(if(match.left.score!=null && match.right.score!=null) "${match.left.score} – ${match.right.score}" else "vs",
                        color=Color.White,fontSize=15.sp,fontWeight=FontWeight.SemiBold,maxLines=1)
                    val status=when(match.status) {"live"->"En vivo";"final"->"Final";else->start}
                    if(status.isNotBlank()) Text(status,color=Muted,fontSize=10.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
                }
                LiteTeamMarkRP299(match.right,Modifier.weight(1f))
            } else {
                Text(league,color=Color.White,fontSize=22.sp,fontWeight=FontWeight.Bold)
            }
        }
        Text(match?.title ?: title,color=Color.White,fontSize=15.sp,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis)
        if(match==null && start.isNotBlank()) Text(start,color=Muted,fontSize=12.sp,maxLines=1)
    }
}

@Composable
private fun LiteTeamMarkRP299(team:MatchupTeam,modifier:Modifier) {
    val context=LocalContext.current
    var failed by remember(team.logo) {mutableStateOf(false)}
    Column(modifier,horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
        Box(Modifier.size(45.dp),contentAlignment=Alignment.Center) {
            if(team.logo.isNotBlank() && !failed) {
                val image=remember(context,team.logo) {ImageRequest.Builder(context).data(team.logo).size(96,96).build()}
                AsyncImage(image,team.name,Modifier.fillMaxSize(),contentScale=ContentScale.Fit,onError={failed=true})
            } else Text(team.code,color=Color.White,fontSize=15.sp,fontWeight=FontWeight.Bold,maxLines=1)
        }
        Text(team.code,color=Color.White,fontSize=12.sp,maxLines=1)
    }
}
