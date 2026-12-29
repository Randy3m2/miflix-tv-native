@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.miflix.native2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

internal object MobileLiveFormatRP277 {
    /** The league feed answers in English; unknown words are shown as they come. */
    fun status(raw:String):String=when(raw.trim().lowercase(Locale.ROOT)) {
        "scheduled","pre-game"->tr("Programado","Scheduled")
        "warmup"->tr("Calentamiento","Warmup")
        "in progress","live"->tr("En vivo","Live")
        "final","game over","completed early"->tr("Final","Final")
        "postponed"->tr("Pospuesto","Postponed")
        "cancelled","canceled"->tr("Cancelado","Cancelled")
        "suspended"->tr("Suspendido","Suspended")
        "delayed","delayed start"->tr("Retrasado","Delayed")
        else->raw.trim()
    }
    /** "▲ 6" is the top of the sixth inning in the score feed. */
    fun phase(raw:String):String {
        val inning=raw.drop(1).trim().toIntOrNull() ?: return status(raw)
        return when(raw.first()) {'▲'->tr("Alta del $inning.º","Top $inning");'▼'->tr("Baja del $inning.º","Bottom $inning");else->status(raw)}
    }
    fun score(game:LiveScoreRP11?):String? =
        game?.takeIf {it.state!="scheduled" && it.away.score.toIntOrNull()!=null && it.home.score.toIntOrNull()!=null}?.let {it.away.score+" – "+it.home.score}
    /** The game to feature on the TV tab: only one being played right now. */
    fun featured(games:List<LiveScoreRP11>,teams:List<LidomTeam>):Triple<LiveScoreRP11,LidomTeam,LidomTeam>? = games.filter {it.state=="live"}.firstNotNullOfOrNull {game->
        val away=teams.firstOrNull {it.mlb.toString()==game.away.id};val home=teams.firstOrNull {it.mlb.toString()==game.home.id}
        if(away==null || home==null) null else Triple(game,away,home)
    }
    /** Characters each value column needs, so a figure is never cut to fit. */
    fun columns(group:StandingGroupRP120):List<Int> = group.columns.mapIndexed {i,title->(group.rows.map {it.values.getOrNull(i).orEmpty().length}+title.length).max()}
    fun color(hex:String)=runCatching {Color(android.graphics.Color.parseColor(hex))}.getOrDefault(Color.Gray)
}

/** One reader for the page, so moving between tabs reuses its 30-second cache. */
private val mobileScoresRP277=LiveScoresRP11()

/** Scores are an extra: when they cannot load, the games stay as they were. Stops while the app is in the background. */
@Composable
internal fun rememberLidomScoresRP277(day:String,enabled:Boolean=true):List<LiveScoreRP11> {
    var games by remember(day) {mutableStateOf<List<LiveScoreRP11>>(emptyList())}
    val lifecycle=LocalLifecycleOwner.current
    LaunchedEffect(day,enabled,lifecycle) {
        if(enabled) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var failures=0
            while(true) {
                try {games=mobileScoresRP277.games("LIDOM",day);failures=0} catch(e:CancellationException) {throw e} catch(_:Exception) {failures++}
                val pending=games.filter {it.state!="final"}
                if(day!=LiveScoresRP11.today() || (failures==0 && pending.isEmpty())) break
                delay(ScorePolicyRP11.delayMs(if(pending.any {it.state=="live"}) "live" else "scheduled",failures))
            }
        }
    }
    return games
}

/** Team art comes as a packaged drawable name or as a web address. */
@Composable
internal fun MobileTeamLogoRP277(logo:String,name:String,size:Dp,modifier:Modifier=Modifier,crop:Boolean=false) {
    val context=LocalContext.current
    var failed by remember(logo) {mutableStateOf(false)}
    val model:Any?=remember(logo) {when {
        logo.isBlank()->null
        "://" in logo->logo
        else->context.resources.getIdentifier(logo.substringAfter(":"),"drawable",context.packageName).takeIf {it!=0}
    }}
    Box(modifier.size(size).clip(CircleShape),contentAlignment=Alignment.Center) {
        if(model==null || failed) Box(Modifier.fillMaxSize().background(MobileLookRP274.glass),contentAlignment=Alignment.Center) {
            Text(name.split(" ").filter {it.length>2}.take(2).joinToString("") {it.take(1)},color=Color.White,fontSize=(size.value*.32f).sp,fontWeight=FontWeight.SemiBold)
        } else AsyncImage(model,name,Modifier.fillMaxSize(),contentScale=if(crop) ContentScale.Crop else ContentScale.Fit,onError={failed=true})
    }
}

/** Two clubs facing each other, lit by their own colors. */
@Composable
internal fun MobileGameFaceRP277(away:LidomTeam,home:LidomTeam,logo:Dp,glow:Float,modifier:Modifier=Modifier,pick:((LidomTeam)->Unit)?,middle:@Composable ColumnScope.()->Unit) = BoxWithConstraints(modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {
    // Small phones and large text: the logos give way, never the score.
    val logoSize=minOf(logo,maxWidth*(if(LocalDensity.current.fontScale>1.15f) .2f else .25f))
    val left=MobileLiveFormatRP277.color(away.color);val right=MobileLiveFormatRP277.color(home.color)
    Row(Modifier.widthIn(max=560.dp).fillMaxWidth().drawBehind {
        val radius=size.width*.52f
        for((x,color) in listOf(size.width*.06f to left,size.width*.94f to right)) {
            val center=Offset(x,size.height/2)
            // Flattened so the light ends inside the row instead of being cut.
            scale(1f,(size.height/2)/radius,center) {drawCircle(Brush.radialGradient(listOf(color.copy(alpha=glow),color.copy(alpha=glow*.45f),Color.Transparent),center,radius),radius,center)}
        }
    }.padding(horizontal=12.dp,vertical=20.dp),verticalAlignment=Alignment.CenterVertically) {
        @Composable fun club(team:LidomTeam) {
            Column(Modifier.width(logoSize+16.dp).clip(RoundedCornerShape(16.dp)).then(if(pick==null) Modifier else Modifier.clickable(onClickLabel=tr("Ver transmisiones","See broadcasts"),role=Role.Button) {pick(team)}),
                horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
                MobileTeamLogoRP277(team.logo,team.name,logoSize)
                Text(team.short,color=Color.White,fontSize=15.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.015).em,maxLines=1,overflow=TextOverflow.Ellipsis)
            }
        }
        club(away)
        Column(Modifier.weight(1f).padding(horizontal=4.dp),horizontalAlignment=Alignment.CenterHorizontally,content=middle)
        club(home)
    }
}

@Composable
internal fun MobileLiveDotRP277() {
    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(6.dp).pulseRP285().background(Color(0xFFFF5A5F),CircleShape))
        Text(tr("En vivo","Live"),color=Color(0xFFFF8184),fontSize=13.sp,fontWeight=FontWeight.Medium,maxLines=1)
    }
}

/** Score, inning or start time between the two clubs. */
@Composable
internal fun MobileGameMiddleRP277(score:LiveScoreRP11?,status:String,time:String,large:Boolean) {
    val points=MobileLiveFormatRP277.score(score)
    val live=score?.state=="live"
    if(live) MobileLiveDotRP277() else Text(MobileLiveFormatRP277.status(status),color=MobileLookRP274.soft,fontSize=13.sp,textAlign=TextAlign.Center,maxLines=2)
    Text(points ?: time.ifBlank {tr("Hora por confirmar","Time TBD")},color=Color.White,fontSize=if(points!=null) (if(large) 38.sp else 32.sp) else if(time.isBlank()) 15.sp else 22.sp,
        lineHeight=if(points!=null) 44.sp else 28.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,textAlign=TextAlign.Center,maxLines=if(points!=null) 1 else 2,softWrap=points==null)
    if(live) Text(MobileLiveFormatRP277.phase(score?.phase.orEmpty()),color=MobileLookRP274.ink,fontSize=13.sp,maxLines=1)
}

@Composable
internal fun MobileLineRP277(modifier:Modifier=Modifier) {Box(modifier.fillMaxWidth().height(1.dp).background(MobileLookRP274.line))}

/** Text tabs that scroll sideways instead of cutting a name. */
@Composable
internal fun MobileTabsRP277(options:List<Pair<String,String>>,selected:String,side:Dp,modifier:Modifier=Modifier,small:Boolean=false,choose:(String)->Unit) {
    val list=rememberLazyListState()
    val index=options.indexOfFirst {it.first==selected}
    LaunchedEffect(index) {if(index>=0 && list.layoutInfo.visibleItemsInfo.none {it.index==index && it.offset>=0 && it.offset+it.size<=list.layoutInfo.viewportEndOffset-list.layoutInfo.afterContentPadding}) list.scrollToItem(index)}
    // Names dissolve at the edge while there is more to swipe to, so none looks cut.
    LazyRow(modifier.graphicsLayer(compositingStrategy=CompositingStrategy.Offscreen).drawWithContent {
        drawContent()
        if(list.canScrollBackward) drawRect(Brush.horizontalGradient(listOf(Color.Transparent,Color.Black),0f,44.dp.toPx()),blendMode=BlendMode.DstIn)
        if(list.canScrollForward) drawRect(Brush.horizontalGradient(listOf(Color.Black,Color.Transparent),size.width-44.dp.toPx(),size.width),blendMode=BlendMode.DstIn)
    }.selectableGroup(),state=list,contentPadding=PaddingValues(horizontal=side),horizontalArrangement=Arrangement.spacedBy(if(small) 20.dp else 24.dp)) {
        items(options,key={it.first}) {(id,label)->MobileTextTabRP274(label,id==selected,if(small) 15.sp else 16.sp) {choose(id)}}
    }
}

/** A year each way is always one swipe away; the month above names the days in view. */
@Composable
internal fun MobileDayStripRP277(day:LocalDate,spanish:Boolean,side:Dp,choose:(LocalDate)->Unit) {
    val today=LocalDate.now()
    val locale=if(spanish) Locale.forLanguageTag("es") else Locale.ENGLISH
    val base=remember {day.minusDays(366)}
    val list=rememberLazyListState((java.time.temporal.ChronoUnit.DAYS.between(base,day)-3).toInt().coerceIn(0,732))
    LaunchedEffect(day) {
        val index=java.time.temporal.ChronoUnit.DAYS.between(base,day).toInt()
        if(index in 0..732 && list.layoutInfo.visibleItemsInfo.isNotEmpty() && list.layoutInfo.visibleItemsInfo.none {it.index==index}) list.scrollToItem((index-3).coerceAtLeast(0))
    }
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min=44.dp).padding(start=side,end=(side-8.dp).coerceAtLeast(0.dp)),verticalAlignment=Alignment.CenterVertically) {
            Text(day.format(DateTimeFormatter.ofPattern(if(spanish) "EEEE d 'de' MMMM" else "EEEE, MMMM d",locale)).replaceFirstChar {it.titlecase(locale)},color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.015).em,modifier=Modifier.weight(1f).semantics {heading()})
            if(day!=today) Box(Modifier.heightIn(min=44.dp).clip(CircleShape).clickable(role=Role.Button) {choose(today)}.padding(horizontal=8.dp),contentAlignment=Alignment.Center) {Text(tr("Hoy","Today"),color=Color.White,fontSize=15.sp,fontWeight=FontWeight.Medium)}
        }
        BoxWithConstraints {
            val cell=((maxWidth-side)/7).coerceIn(44.dp,64.dp)
            LazyRow(Modifier.selectableGroup(),state=list,contentPadding=PaddingValues(horizontal=side/2)) {
                items(733,key={it}) {offset->
                    val date=base.plusDays(offset.toLong());val on=date==day
                    Column(Modifier.width(cell).clip(RoundedCornerShape(14.dp)).selectable(selected=on,role=Role.Tab) {choose(date)}
                        .semantics(mergeDescendants=true) {contentDescription=date.format(DateTimeFormatter.ofPattern(if(spanish) "EEEE d 'de' MMMM" else "EEEE, MMMM d",locale))}.padding(vertical=5.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text(date.dayOfWeek.getDisplayName(TextStyle.NARROW,locale),color=if(date==today) Color.White else MobileLookRP274.soft,fontSize=12.sp)
                        Box(Modifier.size(38.dp).background(if(on) Color.White else Color.Transparent,CircleShape),contentAlignment=Alignment.Center) {
                            Text(date.dayOfMonth.toString(),color=if(on) MobileLookRP274.dark else Color.White,fontSize=16.sp,fontWeight=if(on) FontWeight.SemiBold else FontWeight.Medium,maxLines=1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MobileChannelRowRP277(channel:CustomChannelRP45,favorite:Boolean,last:Boolean,side:Dp,play:()->Unit,options:()->Unit,toggle:()->Unit) {
    var failed by remember(channel.logo) {mutableStateOf(false)}
    val number=channel.number.takeIf {it>0}?.toString()
    Row(Modifier.fillMaxWidth().combinedClickable(onClickLabel=tr("Reproducir","Play"),onLongClickLabel=tr("Opciones del canal","Channel options"),onLongClick=options,onClick=play)
        .heightIn(min=70.dp).padding(start=side,end=(side-11.dp).coerceAtLeast(0.dp)),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(50.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha=.08f)),contentAlignment=Alignment.Center) {
            if(channel.logo.isNullOrBlank() || failed) Text(number ?: channel.name.take(2),color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold,maxLines=1)
            else AsyncImage(channel.logo,null,Modifier.fillMaxSize().padding(6.dp),contentScale=ContentScale.Fit,onError={failed=true})
        }
        Column(Modifier.weight(1f).padding(vertical=8.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text(channel.name,color=Color.White,fontSize=16.sp,lineHeight=20.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.015).em,maxLines=2,overflow=TextOverflow.Ellipsis)
            Text(listOfNotNull(number,channel.category,tr("Último canal visto","Last watched").takeIf {last}).joinToString(" · "),color=MobileLookRP274.soft,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        MobileGlyphButtonRP274("heart",if(favorite) tr("Quitar de favoritos: ","Remove from favorites: ")+channel.name else tr("Añadir a favoritos: ","Add to favorites: ")+channel.name,filled=favorite,click=toggle)
    }
}

@Composable
internal fun MobileEventCardRP277(game:LiveChannel,motoGp:Boolean,opening:Boolean,play:()->Unit,matchup:com.miflix.native2.data.SportsMatchup?=null,sources:()->Unit) {
    var failed by remember(game.poster) {mutableStateOf(false)}
    val start=SportsBrowsePolicyRP121.startLabel(game.startsAtRP121)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).combinedClickable(onClickLabel=tr("Reproducir","Play"),onLongClickLabel=tr("Elegir transmisión","Choose broadcast"),onLongClick=sources,onClick=play)) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f/9f).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha=.08f)),contentAlignment=Alignment.Center) {
            if(matchup!=null) MatchupArtwork(matchup,Modifier.fillMaxSize())
            else if(game.poster.isNullOrBlank() || failed) MobileGlyphRP274("live",tint=MobileLookRP274.soft,size=30.dp)
            else AsyncImage(game.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop,onError={failed=true})
            if(motoGp) EventLogoRP120(CalendarSourcesRP120.logo("MOTOGP"),"MotoGP",Modifier.align(Alignment.TopStart).padding(8.dp).size(32.dp))
        }
        Text(game.name,color=Color.White,fontSize=15.sp,lineHeight=19.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.015).em,maxLines=3,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=9.dp))
        val note=if(opening) tr("Abriendo…","Opening…") else start
        if(note.isNotBlank()) Text(note,color=MobileLookRP274.soft,fontSize=13.sp,modifier=Modifier.padding(top=2.dp))
        Spacer(Modifier.height(6.dp))
    }
}

/** A table has a fixed number of columns, so its text grows less than the rest of the page. */
@Composable
private fun MobileTableTextRP277(content:@Composable (narrow:Boolean)->Unit) {
    val density=LocalDensity.current
    val narrow=LocalConfiguration.current.screenWidthDp<360
    CompositionLocalProvider(LocalDensity provides Density(density.density,density.fontScale.coerceAtMost(if(narrow) 1.1f else 1.2f))) {content(narrow)}
}

@Composable
private fun RowScope.MobileTableValueRP277(text:String,chars:Int,head:Boolean) {
    Text(text,color=if(head) MobileLookRP274.soft else MobileLookRP274.ink,fontSize=if(head) 12.sp else 14.sp,textAlign=TextAlign.End,maxLines=1,softWrap=false,
        modifier=Modifier.width(with(LocalDensity.current) {(chars*8.4f+9f).sp.toDp()}))
}

@Composable
internal fun MobileStandingHeadRP277(columns:List<String>,sizes:List<Int>,side:Dp) = MobileTableTextRP277 {
    Row(Modifier.fillMaxWidth().padding(horizontal=side,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) {
        Text(tr("Equipo","Team"),color=MobileLookRP274.soft,fontSize=12.sp,modifier=Modifier.weight(1f))
        columns.forEachIndexed {i,title->MobileTableValueRP277(title,sizes[i],true)}
    }
}

@Composable
internal fun MobileStandingRowRP277(row:StandingRowRP120,sizes:List<Int>,side:Dp) = MobileTableTextRP277 {narrow->
    Column(Modifier.padding(horizontal=side)) {
        Row(Modifier.fillMaxWidth().heightIn(min=56.dp),verticalAlignment=Alignment.CenterVertically) {
            Text(row.rank,color=MobileLookRP274.soft,fontSize=14.sp,fontWeight=FontWeight.Medium,maxLines=1,modifier=Modifier.widthIn(min=24.dp))
            if(!narrow) {MobileTeamLogoRP277(row.logo,row.name,30.dp);Spacer(Modifier.width(10.dp))}
            Text(row.name,color=Color.White,fontSize=14.sp,lineHeight=17.sp,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
            row.values.take(sizes.size).forEachIndexed {i,value->MobileTableValueRP277(value,sizes[i],false)}
        }
        MobileLineRP277()
    }
}
@Composable
internal fun MobileSportPersonRP277(person:SportsPersonRP121,value:String,rank:String,side:Dp) {
    Row(Modifier.fillMaxWidth().heightIn(min=64.dp).padding(horizontal=side,vertical=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
        if(rank.isNotBlank()) Text(rank,color=MobileLookRP274.soft,fontSize=14.sp,fontWeight=FontWeight.Medium,modifier=Modifier.widthIn(min=16.dp))
        MobileTeamLogoRP277(person.photo.ifBlank {person.logo},person.name,46.dp,Modifier.background(Color.White.copy(alpha=.08f),CircleShape),crop=person.photo.isNotBlank())
        Column(Modifier.weight(1f)) {
            Text(person.name,color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.015).em,maxLines=2,overflow=TextOverflow.Ellipsis)
            if(person.team.isNotBlank()) Text(person.team,color=MobileLookRP274.soft,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
        Text(value,color=Color.White,fontSize=18.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em)
    }
}

@Composable
internal fun MobileLiveHeadingRP277(text:String,side:Dp,top:Dp=20.dp) {
    Text(text,color=Color.White,fontSize=20.sp,lineHeight=25.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,modifier=Modifier.padding(start=side,end=side,top=top,bottom=4.dp).semantics {heading()})
}
