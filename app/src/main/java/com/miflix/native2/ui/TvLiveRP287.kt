@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
package com.miflix.native2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.data.LidomRepository
import com.miflix.native2.data.LidomTeam
import com.miflix.native2.data.LiveScoresRP11
import com.miflix.native2.data.SportsMatchup

/** En vivo: the sports are tabs of one page. Coming here opens TV with today's LIDOM games beside the channels. */
@Composable
internal fun TvLivePageRP287(state:AppState,section:String,contentFocus:FocusRequester,onSection:(String)->Unit,onResume:()->Unit,onSettings:()->Unit,back:()->Unit,content:@Composable (Modifier)->Unit) {
    val context=LocalContext.current
    val teams=remember(state.localExtrasScope()) {LidomRepository(context,state.localExtrasScope()).teams}
    val scores=rememberLidomScoresRP277(LiveScoresRP11.today(),section=="tv")
    val games=if(section=="tv") MobileTabletGamesRP282.fromScores(scores,teams) else emptyList()
    TvLiveFrameRP287(state,section,games,contentFocus,onSection,onResume,onSettings,back,content)
}

@Composable
internal fun TvLiveFrameRP287(state:AppState,section:String,games:List<MobileTabletGameRP282>,contentFocus:FocusRequester,onSection:(String)->Unit,onResume:()->Unit,onSettings:()->Unit,back:()->Unit,content:@Composable (Modifier)->Unit) {
    var broadcast by remember {mutableStateOf<MobileTabletGameRP282?>(null)}
    broadcast?.let {game->LidomMultiViewPickerRP9(state,game.home.id,select={broadcast=null;state.openLivePlayer(it)},close={broadcast=null},autoMatchRP301=game.liveMatchRP301(),normalTvRP301=true)}
    val main=games.firstOrNull()
    CompositionLocalProvider(LocalTvCinemaRP286 provides true) {
    Box(Modifier.fillMaxSize().themePageRP186()) {
        if(main!=null) Box(Modifier.fillMaxSize().drawBehind {
            // The two clubs light the page from their own side.
            val strength=if(main.live) .66f else .46f
            for((x,color) in listOf(size.width*.02f to MobileLiveFormatRP277.color(main.away.color),size.width*.5f to MobileLiveFormatRP277.color(main.home.color))) {
                val radius=size.width*.4f;val center=Offset(x,size.height*.42f)
                scale(1f,.86f,center) {drawCircle(Brush.radialGradient(0f to color.copy(alpha=strength),.45f to color.copy(alpha=strength*.5f),.75f to color.copy(alpha=strength*.14f),1f to Color.Transparent,center=center,radius=radius),radius,center)}
            }
        })
        Column(Modifier.fillMaxSize()) {
            Sidebar(Screen.LIVE_TV,state.activeProfile.name,{state.screen=it},state.unreadNoticeCount,state.activeProfile,
                onMoveDown={runCatching {contentFocus.requestFocus()};Unit},onEditPicture={state.profilePhotoEditor=state.activeProfile},kids=state.kidsMode)
            Column(Modifier.weight(1f).fillMaxWidth().focusRequester(contentFocus).focusGroup()) {
                Row(Modifier.fillMaxWidth().padding(start=TvLookRP286.margin-14.dp,end=TvLookRP286.margin-14.dp,top=2.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically) {
                    if(section=="nauta-source") {
                        TvTextTabRP287(tr("Volver","Back"),false,icon="back",onClick=back)
                        TvHeadingRP287(tr("Fuente de Nauta","Nauta Source"),Modifier.weight(1f).padding(start=10.dp))
                    } else TvTabStripRP287(listOf("tv" to "TV","lidom" to "LIDOM","baseball" to "MLB","basketball" to "NBA","f1" to "F1 · MotoGP","others" to tr("Otros","Others")),section,Modifier.weight(1f)) {
                        if(it=="tv" && section=="tv") onResume() else onSection(it)
                    }
                    if(section=="tv") TvTextTabRP287(tr("Marcadores","Scores"),false,icon="stats") {state.showLiveScoresRP11=true}
                    if(section=="others") TvTextTabRP287(tr("Opciones","Options"),false,icon="tune",onClick=onSettings)
                }
                if(section=="tv" && main!=null) Row(Modifier.weight(1f).fillMaxWidth()) {
                    TvGamesRP287(games,Modifier.weight(1f).fillMaxHeight().padding(start=TvLookRP286.margin,end=26.dp)) {broadcast=it}
                    content(Modifier.width(372.dp).fillMaxHeight().padding(end=TvLookRP286.margin-14.dp))
                } else content(Modifier.weight(1f).fillMaxWidth().padding(horizontal=TvLookRP286.margin-(if(section=="tv") 14.dp else 0.dp)))
            }
        }
    }
    }
}

@Composable
private fun TvGamesRP287(games:List<MobileTabletGameRP282>,modifier:Modifier,pick:(MobileTabletGameRP282)->Unit) {
    val main=games.first()
    Column(modifier.verticalScroll(rememberScrollState()).padding(bottom=40.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth().padding(top=6.dp),verticalAlignment=Alignment.CenterVertically) {
            TvClubRP287(main.away,112.dp,17,Modifier.weight(1f))
            Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)) {TvScoreRP287(main,true)}
            TvClubRP287(main.home,112.dp,17,Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.Center) {
            if(main.live) TvPillRP286(tr("Ver el juego","Watch the game"),"play") {pick(main)}
            else TvPillRP286(tr("Elegir transmisión","Choose broadcast"),"live") {pick(main)}
        }
        val rest=games.drop(1)
        if(rest.isNotEmpty()) {
            TvHeadingRP287(if(rest.none {it.live || it.final}) tr("Más tarde hoy","Later today") else tr("Más juegos hoy","More games today"),Modifier.padding(top=8.dp))
            rest.chunked(2).forEach {line->Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                line.forEach {game->TvGameCardRP287(game,Modifier.weight(1f)) {pick(game)}}
                if(line.size==1) Spacer(Modifier.weight(1f))
            }}
        }
    }
}

@Composable
private fun TvClubRP287(team:LidomTeam,logo:Dp,text:Int,modifier:Modifier) {
    Column(modifier,horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)) {
        MobileTeamLogoRP277(team.logo,team.name,logo)
        Text(team.short,color=Color.White,fontSize=text.sp,lineHeight=(text+5).sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.015).em,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

@Composable
private fun TvScoreRP287(game:MobileTabletGameRP282,large:Boolean) {
    val points=MobileLiveFormatRP277.score(game.score)
    if(game.live) MobileLiveDotRP277() else Text(MobileLiveFormatRP277.status(game.status),color=TvSkinRP287.muted,fontSize=14.sp,lineHeight=18.sp,textAlign=TextAlign.Center,maxLines=2)
    val size=if(large) (if(points!=null) 54 else 32) else if(points!=null) 25 else 18
    Text(points ?: game.time.ifBlank {tr("Hora por confirmar","Time TBD")},color=Color.White,fontSize=size.sp,lineHeight=(size*1.14f).sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.04).em,textAlign=TextAlign.Center,maxLines=if(points!=null) 1 else 2)
    if(game.live) Text(MobileLiveFormatRP277.phase(game.score?.phase.orEmpty()),color=TvLookRP286.ink,fontSize=14.sp,lineHeight=18.sp,maxLines=1)
}

@Composable
internal fun TvGameCardRP287(game:MobileTabletGameRP282,modifier:Modifier,onClick:()->Unit) {
    var focused by remember {mutableStateOf(false)}
    val left=MobileLiveFormatRP277.color(game.away.color).copy(alpha=.5f);val right=MobileLiveFormatRP277.color(game.home.color).copy(alpha=.5f)
    val shape=RoundedCornerShape(16.dp)
    Row(modifier.onFocusChanged {focused=it.isFocused}.outlineRP286(focused,16.dp).remoteRP286(null,onClick).clip(shape).background(Color(0xFF111114)).background(Brush.horizontalGradient(0f to left,.42f to Color.Transparent,.58f to Color.Transparent,1f to right))
        .padding(horizontal=8.dp,vertical=14.dp),verticalAlignment=Alignment.CenterVertically) {
        TvClubRP287(game.away,44.dp,13,Modifier.weight(1f))
        Column(Modifier.weight(1.2f),horizontalAlignment=Alignment.CenterHorizontally) {TvScoreRP287(game,false)}
        TvClubRP287(game.home,44.dp,13,Modifier.weight(1f))
    }
}

/** A channel in the list: logo or number, name and what it is. */
@Composable
internal fun TvChannelRowRP287(name:String,number:Int,logo:String?,detail:String,favorite:Boolean,onHold:()->Unit,onClick:()->Unit) {
    var failed by remember(logo) {mutableStateOf(false)}
    TvRowRP287(name,detail=detail,detailLines=1,onHold=onHold,lead={_,lit->
        Box(Modifier.size(46.dp).background(if(lit) TvSkinRP287.dark.copy(alpha=.88f) else Color.White.copy(alpha=.08f),RoundedCornerShape(11.dp)),contentAlignment=Alignment.Center) {
            if(!logo.isNullOrBlank() && !failed) AsyncImage(logo,null,Modifier.fillMaxSize().padding(7.dp),contentScale=ContentScale.Fit,onError={failed=true})
            else Text(number.toString().padStart(2,'0'),color=Color.White,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
        }
    },end={ink,_->if(favorite) MobileGlyphRP274("heart",tint=ink,filled=true,size=17.dp)},onClick=onClick)
}

/** Event picture with its name over the artwork. */
@Composable
internal fun TvEventCardRP287(title:String,poster:String?,subtitle:String,logo:Boolean,sportLogo:String,height:Dp,onHold:()->Unit,onClick:()->Unit,matchup:SportsMatchup?=null) {
    var focused by remember(title) {mutableStateOf(false)}
    var failed by remember(poster) {mutableStateOf(false)}
    Box(Modifier.fillMaxWidth().height(height).onFocusChanged {focused=it.isFocused}.outlineRP286(focused,16.dp).remotePressRP287(null,onClick,onHold).clip(RoundedCornerShape(16.dp)).background(Color(0xFF17171B))) {
        if(matchup!=null) MatchupArtwork(matchup,Modifier.fillMaxSize().padding(bottom=54.dp))
        else if(!poster.isNullOrBlank() && !failed) AsyncImage(poster,null,Modifier.fillMaxSize().padding(start=if(logo) 26.dp else 0.dp,end=if(logo) 26.dp else 0.dp,top=if(logo) 22.dp else 0.dp,bottom=if(logo) 66.dp else 0.dp),
            contentScale=if(logo) ContentScale.Fit else ContentScale.Crop,onError={failed=true})
        if(matchup==null) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Transparent,.4f to Color.Black.copy(alpha=.12f),1f to Color.Black.copy(alpha=.88f))))
        if(sportLogo.isNotBlank()) EventLogoRP120(sportLogo,"MotoGP",Modifier.align(Alignment.TopStart).padding(10.dp).size(46.dp))
        Column(Modifier.align(Alignment.BottomStart).padding(14.dp),verticalArrangement=Arrangement.spacedBy(3.dp)) {
            Text(title,color=Color.White,fontSize=15.sp,lineHeight=19.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,maxLines=2,overflow=TextOverflow.Ellipsis)
            if(subtitle.isNotBlank()) Text(subtitle,color=TvLookRP286.ink,fontSize=13.sp,lineHeight=17.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
        }
    }
}
