package com.miflix.native2.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import com.miflix.native2.data.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A LIDOM game as the tablet shows it, whether it came from the scoreboard or from the schedule. */
internal data class MobileTabletGameRP282(val id:String,val away:LidomTeam,val home:LidomTeam,val score:LiveScoreRP11?,val status:String,val time:String) {
    val live get()=score?.state=="live" || (score==null && com.miflix.native2.data.LidomMatchPolicyRP301.liveStatus(status))
    fun liveMatchRP301()=if(live) com.miflix.native2.data.LidomMatchRP301(id,home,away) else null
    val final get()=score?.state=="final"
}

internal object MobileTabletGamesRP282 {
    fun time(iso:String):String=runCatching {DateTimeFormatter.ofPattern("h:mm a",Locale.ENGLISH).withZone(ZoneId.systemDefault()).format(Instant.parse(iso))}.getOrDefault("")
    /** Live first, then what is still to be played, then results. */
    fun order(games:List<MobileTabletGameRP282>)=games.sortedBy {if(it.live) 0 else if(it.final) 2 else 1}
    fun fromScores(scores:List<LiveScoreRP11>,teams:List<LidomTeam>):List<MobileTabletGameRP282> = order(scores.mapNotNull {game->
        val away=teams.firstOrNull {it.mlb.toString()==game.away.id};val home=teams.firstOrNull {it.mlb.toString()==game.home.id}
        // Before it starts, the feed's phase is the game's status ("Scheduled", "Postponed"…).
        if(away==null || home==null) null else MobileTabletGameRP282(game.id,away,home,game,if(game.state=="live") "" else game.phase,time(game.starts))
    })
    fun fromSchedule(games:List<LidomGame>,scores:List<LiveScoreRP11>):List<MobileTabletGameRP282> {
        val byId=scores.associateBy {it.id}
        return order(games.map {MobileTabletGameRP282(it.id.toString(),it.away,it.home,byId[it.id.toString()],it.status,it.time)})
    }
    /** Width of the right column. */
    fun pane(width:Int)=(width*.307f).toInt().coerceIn(320,430)
}

/** Left column of En vivo: the main game lit by both clubs, the others below it. */
@Composable
internal fun MobileTabletGamesRP282(games:List<MobileTabletGameRP282>,heading:String,bottom:Dp,pick:(LidomTeam)->Unit,watchGameRP301:((MobileTabletGameRP282)->Unit)?=null,top:(@Composable ()->Unit)?=null) {
    val margin=mobileMarginRP280()
    val scroll=rememberScrollState()
    // Where the main game sits and how tall it is. The light is drawn outside the scrolling area, which would cut it.
    var place by remember {mutableStateOf(Offset.Zero)}
    val main=games.firstOrNull()
    val glow=Modifier.drawBehind {
        if(main==null || place.y<=0f) return@drawBehind
        val strength=if(main.live) .72f else .5f
        for((x,reach,color) in listOf(Triple(size.width*.04f,.5f,MobileLiveFormatRP277.color(main.away.color)),Triple(size.width*.82f,.42f,MobileLiveFormatRP277.color(main.home.color)))) {
            val radius=size.width*reach;val center=Offset(x,place.x+place.y*.47f-scroll.value)
            scale(1f,place.y*.78f/radius,center) {drawCircle(Brush.radialGradient(0f to color.copy(alpha=strength),.45f to color.copy(alpha=strength*.5f),.75f to color.copy(alpha=strength*.14f),1f to Color.Transparent,center=center,radius=radius),radius,center)}
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().then(glow)) {
        val width=maxWidth-margin-40.dp
        val tall=maxHeight
        val first=main
        Column(Modifier.fillMaxSize().verticalScroll(scroll).padding(bottom=bottom)) {
            if(top!=null) Box(Modifier.padding(start=margin-20.dp).width(width+40.dp)) {top()}
            if(first!=null) {
                val logo=minOf(172.dp,width*.22f,tall*.24f)
                Column(Modifier.fillMaxWidth().onPlaced {place=Offset(it.positionInParent().y,it.size.height.toFloat())}.padding(start=margin).padding(vertical=if(tall>=640.dp) 34.dp else 14.dp),horizontalAlignment=Alignment.Start) {
                    Column(Modifier.width(width),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(if(tall>=640.dp) 32.dp else 18.dp)) {
                        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                            MobileTabletClubRP282(first.away,logo,20.sp,Modifier.weight(1f),pick)
                            Column(Modifier.widthIn(max=width*.42f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)) {MobileTabletScoreRP282(first,true,width.value<560f)}
                            MobileTabletClubRP282(first.home,logo,20.sp,Modifier.weight(1f),pick)
                        }
                        if(first.live) MobilePillRP274(tr("Ver el juego","Watch the game"),Modifier.heightIn(min=54.dp).widthIn(min=260.dp),"play") {if(watchGameRP301!=null) watchGameRP301(first) else pick(first.home)}
                        else MobilePillRP274(tr("Elegir transmisión","Choose broadcast"),Modifier.heightIn(min=54.dp),primary=false) {if(watchGameRP301!=null) watchGameRP301(first) else pick(first.home)}
                    }
                }
                val rest=games.drop(1)
                if(rest.isNotEmpty()) Column(Modifier.padding(start=margin,top=if(tall>=640.dp) 26.dp else 10.dp).width(width),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                    MobileHeadingRP274(heading,0.dp)
                    val across=if(width/LocalConfiguration.current.fontScale.coerceAtLeast(1f)>=620.dp) 2 else 1
                    rest.chunked(across).forEach {line->Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                        line.forEach {game->MobileTabletGameCardRP282(game,Modifier.weight(1f)) {if(watchGameRP301!=null) watchGameRP301(game) else pick(game.home)}}
                        repeat(across-line.size) {Spacer(Modifier.weight(1f))}
                    }}
                }
            }
        }
    }
}

@Composable
private fun MobileTabletClubRP282(team:LidomTeam,logo:Dp,text:TextUnit,modifier:Modifier,pick:((LidomTeam)->Unit)?) {
    Box(modifier,contentAlignment=Alignment.Center) {
        Column(if(pick==null) Modifier else Modifier.clip(RoundedCornerShape(24.dp)).clickable(onClickLabel=tr("Ver transmisiones","See broadcasts"),role=Role.Button) {pick(team)}.padding(horizontal=8.dp),
            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(logo*.08f)) {
            MobileTeamLogoRP277(team.logo,team.name,logo)
            Text(team.short,color=Color.White,fontSize=text,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun MobileTabletScoreRP282(game:MobileTabletGameRP282,large:Boolean,narrow:Boolean=false) {
    val points=MobileLiveFormatRP277.score(game.score)
    if(game.live) MobileLiveDotRP277() else Text(MobileLiveFormatRP277.status(game.status),color=MobileLookRP274.soft,fontSize=if(large) 16.sp else 14.sp,textAlign=TextAlign.Center,maxLines=2)
    // The system text size may grow it, but never past the room between the two clubs.
    val size=if(!large) (if(points!=null) 28.sp else 22.sp) else if(points==null) 38.sp else if(narrow) 48.sp else 78.sp
    val fit=size*(1f/LocalConfiguration.current.fontScale.coerceAtLeast(1f))
    Text(points ?: game.time.ifBlank {tr("Hora por confirmar","Time TBD")},color=Color.White,fontSize=if(points==null && game.time.isBlank()) 17.sp else fit,lineHeight=if(points==null && game.time.isBlank()) 22.sp else fit*1.12f,
        fontWeight=FontWeight.SemiBold,letterSpacing=(-.04).em,textAlign=TextAlign.Center,maxLines=if(points==null && game.time.isBlank()) 2 else 1)
    if(game.live) Text(MobileLiveFormatRP277.phase(game.score?.phase.orEmpty()),color=MobileLookRP274.ink,fontSize=if(large) 16.sp else 14.sp,maxLines=1)
}

@Composable
private fun MobileTabletGameCardRP282(game:MobileTabletGameRP282,modifier:Modifier,open:()->Unit) {
    val shape=RoundedCornerShape(22.dp)
    val left=MobileLiveFormatRP277.color(game.away.color).copy(alpha=.46f);val right=MobileLiveFormatRP277.color(game.home.color).copy(alpha=.46f)
    Row(modifier.clip(shape).background(Color(0xFF111114)).background(Brush.horizontalGradient(0f to left,.42f to Color.Transparent,.58f to Color.Transparent,1f to right)).border(1.dp,Color.White.copy(alpha=.09f),shape)
        .clickable(onClickLabel=tr("Ver transmisiones","See broadcasts"),role=Role.Button,onClick=open).padding(horizontal=10.dp,vertical=18.dp),verticalAlignment=Alignment.CenterVertically) {
        MobileTabletClubRP282(game.away,60.dp,15.sp,Modifier.weight(1f),null)
        Column(Modifier.weight(1.1f),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
            MobileTabletScoreRP282(game,false)
            if(!game.final && !game.live) Text(tr("Elegir transmisión","Choose broadcast"),color=MobileLookRP274.ink,fontSize=13.sp,lineHeight=17.sp,fontWeight=FontWeight.Medium,textAlign=TextAlign.Center,maxLines=2)
        }
        MobileTabletClubRP282(game.home,60.dp,15.sp,Modifier.weight(1f),null)
    }
}

/** Two columns: [left] with the room that remains, [right] with its rows' text on the page margin. */
@Composable
internal fun MobileTabletPanesRP282(left:@Composable ()->Unit,right:@Composable ()->Unit) {
    val margin=mobileMarginRP280()
    val pane=MobileTabletGamesRP282.pane(LocalConfiguration.current.screenWidthDp).dp
    Row(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxHeight()) {left()}
        Box(Modifier.padding(end=margin-20.dp).width(pane+40.dp).fillMaxHeight()) {CompositionLocalProvider(LocalMobilePaneRP281 provides true) {right()}}
    }
}
