@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class,androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.miflix.native2.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.data.AbsoluteEpisodeRP102
import com.miflix.native2.model.*

/** Tablet layouts of the mobile app. Phones, also when turned sideways, keep their own. */
internal object MobileTabletRP280 {
    /** Both sides count: a phone on its side is wide but not tall. */
    fun tablet(width:Int,height:Int)=minOf(width,height)>=600
    /** Two columns need room for real text, so a larger system font asks for more width. */
    fun split(width:Int,height:Int,fontScale:Float)=tablet(width,height) && width>height && width/fontScale.coerceAtLeast(1f)>=840f
    fun margin(width:Int,height:Int)=if(!tablet(width,height)) 20 else if(width>=840) 48 else 32
    /** What is left after one row of cards and the floating bar, so "Seguir viendo" shows without scrolling. */
    fun heroHeight(width:Int,height:Int)=if(width>height) (height-354).coerceIn(330,680) else (height*.456f).toInt().coerceIn(420,760)
    fun titleSize(title:String,width:Int,height:Int):Int {
        val base=if(width>=840 && height>=700) 66f else 52f
        return (base*if(title.length<=20) 1f else if(title.length<=36) .78f else .6f).toInt()
    }
    /** Card backdrops are 1280 px wide. A tablet this sharp needs the full picture for full-width art. */
    fun fullArt(url:String?,pixels:Int)=url?.takeIf {pixels>1400 && "/t/p/w1280/" in it}?.replace("/t/p/w1280/","/t/p/original/")
    fun released(ep:EpisodeSummary,today:String)=ep.airDate.isNotBlank() && ep.airDate<=today
}

@Composable
internal fun mobileTabletRP280():Boolean=LocalConfiguration.current.let {MobileTabletRP280.tablet(it.screenWidthDp,it.screenHeightDp)}

@Composable
internal fun mobileMarginRP280():Dp=LocalConfiguration.current.let {MobileTabletRP280.margin(it.screenWidthDp,it.screenHeightDp).dp}

/** Draws [height] tall without taking part in the layout: the artwork runs on behind the next row. */
private fun Modifier.overflowRP280(height:Dp)=layout {measurable,constraints->
    val placed=measurable.measure(constraints.copy(minHeight=height.roundToPx(),maxHeight=height.roundToPx()))
    layout(placed.width,0) {placed.place(0,0)}
}

internal fun Modifier.sideFadeRP280(vararg stops:Pair<Float,Color>)=
    graphicsLayer(compositingStrategy=CompositingStrategy.Offscreen).drawWithContent {
        drawContent()
        drawRect(Brush.horizontalGradient(*stops),blendMode=BlendMode.DstIn)
    }

/** The usual backdrop shows at once; the full-size one covers it when it arrives. */
@Composable
private fun MobileTabletArtRP280(item:MediaSummary,alignment:Alignment) {
    val pixels=with(LocalDensity.current) {LocalConfiguration.current.screenWidthDp.dp.roundToPx()}
    val base=item.backdrop ?: item.poster
    val art=Modifier.fillMaxSize().settleRP285(item.cloudId).arriveRP285(item.cloudId)
    AsyncImage(base,null,art,contentScale=ContentScale.Crop,alignment=alignment)
    MobileTabletRP280.fullArt(base,pixels)?.let {AsyncImage(it,null,art,contentScale=ContentScale.Crop,alignment=alignment)}
}

@Composable
internal fun MobileTabletWideArtRP280(item:MediaSummary,heroHeight:Dp,list:LazyListState) {
    val hero=with(LocalDensity.current) {heroHeight.toPx()}
    Box(Modifier.fillMaxWidth().overflowRP280(heroHeight+180.dp)
        // Gone before the first item leaves the list, so the part behind the next row never cuts off.
        .graphicsLayer {alpha=if(list.firstVisibleItemIndex>0) 0f else 1f-((list.firstVisibleItemScrollOffset/hero-.3f)/.6f).coerceIn(0f,1f)}
        .mobileFadeRP274(0f to Color.Black,.5f to Color.Black,.62f to Color.Black.copy(alpha=.82f),.76f to Color.Black.copy(alpha=.44f),.9f to Color.Black.copy(alpha=.1f),1f to Color.Transparent)) {
        MobileTabletArtRP280(item,BiasAlignment(0f,-.3f))
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(0f to Color.Black.copy(alpha=.74f),.32f to Color.Black.copy(alpha=.42f),.62f to Color.Transparent)))
        Box(Modifier.fillMaxWidth().height(170.dp).background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.62f),.5f to Color.Black.copy(alpha=.3f),1f to Color.Transparent)))
    }
}

@Composable
private fun MobileTabletTitleRP280(title:String,meta:String) {
    val size=LocalConfiguration.current.let {MobileTabletRP280.titleSize(title,it.screenWidthDp,it.screenHeightDp)}.sp
    Text(title,color=Color.White,fontSize=size,lineHeight=size*1.05f,fontWeight=FontWeight.SemiBold,letterSpacing=(-.045).em,maxLines=3,overflow=TextOverflow.Ellipsis,modifier=Modifier.semantics {heading()})
    if(meta.isNotBlank()) Text(meta,color=MobileLookRP274.ink,fontSize=16.sp,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=14.dp))
}

@Composable
internal fun MobileTabletHeroRP280(state:AppState,hero:MediaSummary?,filter:String,choose:(String)->Unit,customize:(()->Unit)?,list:LazyListState,remote:()->Unit) {
    val context=LocalContext.current
    val screen=LocalConfiguration.current
    val margin=mobileMarginRP280()
    val height=MobileTabletRP280.heroHeight(screen.screenWidthDp,screen.screenHeightDp).dp
    Box(Modifier.fillMaxWidth()) {
        if(hero!=null) {
            MobileTabletWideArtRP280(hero,height,list)
            Box(Modifier.matchParentSize().combinedClickable(onClickLabel=tr("Ver detalles","View details"),onClick={state.launch {state.open(hero)}},onLongClick={state.titleActions(hero)}).semantics {contentDescription=hero.title})
            Column(Modifier.heightIn(min=height).padding(start=margin,end=margin,top=100.dp).widthIn(max=600.dp).arriveRP285(hero.cloudId,14.dp),verticalArrangement=Arrangement.Bottom) {
                MobileTabletTitleRP280(hero.title,MobileHomeFormatRP274.meta(hero,title=false))
                if(hero.overview.isNotBlank()) Text(hero.overview,color=MobileLookRP274.ink,fontSize=17.sp,lineHeight=25.sp,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=12.dp))
                FlowRow(Modifier.padding(top=22.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    val saved=hero.cloudId in state.favorites
                    val save=if(saved) tr("Quitar de Mi lista","Remove from My list") else tr("Añadir a Mi lista","Add to My list")
                    MobilePillRP274(tr("Reproducir","Play"),Modifier.heightIn(min=54.dp).widthIn(min=172.dp),"play") {state.launch {playFromHomeRP274(state,hero)}}
                    MobilePillRP274(tr("Mi lista","My list"),Modifier.heightIn(min=54.dp).semantics {contentDescription=save},if(saved) "check" else "plus",primary=false) {state.toggleFavorite(hero)}
                    if(!state.kidsMode) MobilePillRP274(tr("Tráiler","Trailer"),Modifier.heightIn(min=54.dp).semantics {contentDescription=tr("Ver tráiler","Watch trailer")},"trailer",primary=false) {state.launch {openTrailerRP274(state,context,hero)}}
                }
            }
        }
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start=margin-6.dp,end=margin-7.dp,top=12.dp),verticalAlignment=Alignment.CenterVertically) {
            MobileLogoRP274(state)
            Row(Modifier.weight(1f).padding(start=26.dp).horizontalScroll(rememberScrollState()).selectableGroup(),horizontalArrangement=Arrangement.spacedBy(28.dp)) {
                listOf("" to tr("Todo","All"),"movie" to tr("Películas","Movies"),"series" to tr("Series","Series")).forEach {(key,label)->
                    MobileTextTabRP274(label,filter==key,17.sp) {choose(key)}
                }
            }
            if(customize!=null) MobileGlyphButtonRP274("tune",tr("Personalizar Home","Customize Home"),click=customize)
            MobileTopActionsRP274(state,remote)
        }
    }
}

/** Title on the left and episodes on the right; one column when the tablet is upright. */
@Composable
internal fun MobileTabletDetailRP280(state:AppState,item:MediaSummary,detail:MediaDetails?,resume:PlaybackProgress?,friends:Int,tab:String,choose:(String)->Unit,sheet:(String)->Unit,episodeMenu:(EpisodeSummary)->Unit,person:(CastMember)->Unit) {
    val screen=LocalConfiguration.current
    val margin=mobileMarginRP280()
    val split=MobileTabletRP280.split(screen.screenWidthDp,screen.screenHeightDp,screen.fontScale)
    val cast=detail?.cast.orEmpty()
    val series=item.type=="series"
    val showCast=cast.isNotEmpty() && (!series || tab=="cast")
    val bottom=WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()+MobileLookRP274.dockSpace+24.dp
    // Each season, and the cast, opens at its own beginning.
    val list=key(split,showCast,state.currentSeason) {rememberLazyListState()}
    Box(Modifier.fillMaxSize()) {
        MobileAmbientRP274(item.poster ?: item.backdrop)
        BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
            if(split) {
                val height=maxHeight
                val aside=series || detail==null || cast.isNotEmpty()
                val pane=maxWidth*.49f
                val info=maxWidth*.37f
                val fade=if(aside) Modifier.sideFadeRP280(0f to Color.Black,.62f to Color.Black,.8f to Color.Black.copy(alpha=.42f),1f to Color.Transparent) else Modifier
                Box(Modifier.fillMaxWidth(if(aside) .56f else 1f).fillMaxHeight(.88f).then(fade)
                    .mobileFadeRP274(0f to Color.Black,.46f to Color.Black,.66f to Color.Black.copy(alpha=.74f),.86f to Color.Black.copy(alpha=.18f),1f to Color.Transparent)) {
                    MobileTabletArtRP280(item,BiasAlignment(.12f,0f))
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.45f),.26f to Color.Transparent,.42f to Color.Transparent,.82f to Color.Black.copy(alpha=.72f))))
                }
                Column(Modifier.width(margin+info).fillMaxHeight().verticalScroll(rememberScrollState()).heightIn(min=height).padding(start=margin,top=90.dp,bottom=bottom+14.dp),verticalArrangement=Arrangement.Bottom) {
                    MobileTabletInfoRP280(state,item,detail,resume,info,sheet)
                }
                if(aside) Column(Modifier.align(Alignment.TopEnd).padding(end=margin-10.dp).width(pane).fillMaxHeight().statusBarsPadding().padding(top=12.dp)) {
                    MobileTabletHeaderRP280(state,item,detail,showCast,choose,sheet)
                    LazyColumn(Modifier.weight(1f).padding(end=if(showCast) 10.dp else 0.dp).mobileFadeRP274(0f to Color.Transparent,.02f to Color.Black,1f to Color.Black),state=list,contentPadding=PaddingValues(top=14.dp,bottom=bottom)) {
                        if(showCast) castRP275(cast,pane.value.toInt(),0.dp,person)
                        else if(series) episodesRP280(state,item,detail,0.dp,pane*.31f,episodeMenu)
                    }
                }
            } else {
                val hero=MobileTabletRP280.heroHeight(screen.screenWidthDp,screen.screenHeightDp).dp
                val inner=maxWidth-margin*2
                LazyColumn(Modifier.fillMaxSize(),state=list,contentPadding=PaddingValues(bottom=bottom)) {
                    item("hero") {
                        Box(Modifier.fillMaxWidth()) {
                            MobileTabletWideArtRP280(item,hero,list)
                            Column(Modifier.heightIn(min=hero).padding(start=margin,end=margin,top=90.dp).widthIn(max=600.dp),verticalArrangement=Arrangement.Bottom) {MobileTabletInfoRP280(state,item,detail,resume,minOf(inner,600.dp),sheet)}
                        }
                    }
                    if(series || cast.isNotEmpty()) item("header") {Box(Modifier.padding(start=margin,end=margin-10.dp,top=28.dp,bottom=10.dp)) {MobileTabletHeaderRP280(state,item,detail,showCast,choose,sheet)}}
                    if(showCast) castRP275(cast,inner.value.toInt(),margin,person)
                    else if(series) episodesRP280(state,item,detail,margin,(inner*.31f).coerceAtMost(260.dp),episodeMenu)
                }
            }
            MobileTabletDetailBarRP280(state,item,detail,friends,margin,if(split) Modifier else Modifier.graphicsLayer {
                // Upright, the bar belongs to the artwork and leaves with it.
                translationY=if(list.firstVisibleItemIndex>0) -400f*density else -list.firstVisibleItemScrollOffset.toFloat()
            },if(!state.kidsMode && !state.selectedUpcoming) ({sheet("external-share")}) else null) {sheet("friends")}
        }
    }
}

@Composable
private fun MobileTabletDetailBarRP280(state:AppState,item:MediaSummary,detail:MediaDetails?,friends:Int,margin:Dp,modifier:Modifier,shareStreaming:(()->Unit)?,openFriends:()->Unit) {
    val context=LocalContext.current
    Row(modifier.statusBarsPadding().padding(start=margin-13.dp,top=12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        MobileGlyphButtonRP274("back",tr("Volver","Back")) {state.screen=state.detailsReturnScreen}
        MobileGlyphButtonRP274("share",tr("Compartir","Share")) {shareMobileRP140(context,item,detail?.imdbId,shareStreaming)}
        if(friends>0) Row(Modifier.heightIn(min=44.dp).clip(CircleShape).clickable(role=Role.Button,onClick=openFriends).padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
            MobileGlyphRP274("friends",size=20.dp);Text("$friends "+tr("ya la vieron","watched"),color=Color.White,fontSize=15.sp,fontWeight=FontWeight.Medium,maxLines=1)
        }
    }
}

@Composable
private fun ColumnScope.MobileTabletInfoRP280(state:AppState,item:MediaSummary,detail:MediaDetails?,resume:PlaybackProgress?,width:Dp,sheet:(String)->Unit) {
    val context=LocalContext.current
    val series=item.type=="series"
    MobileTabletTitleRP280(item.title,MobileDetailFormatRP275.meta(item,detail))
    if(rememberDownloadedRP289(item)) Text(tr("✓ Disponible sin conexión","✓ Available offline"),color=MobileLookRP274.ink,fontSize=14.sp)
    if(item.overview.isNotBlank()) MobileDetailSynopsisRP275(item,0.dp)
    val saved=item.cloudId in state.favorites
    val play:@Composable (Modifier)->Unit={modifier->
        MobilePillRP274(mobilePlayLabelRP275(state,item,resume),modifier.heightIn(min=54.dp),if(state.selectedUpcoming) null else "play",enabled=!state.selectedUpcoming,onLongClick=if(!state.kidsMode && !state.selectedUpcoming) ({sheet("external-player")}) else null) {state.launch {playSelectedRP275(state,item)}}
    }
    val actions:@Composable ()->Unit={
        MobileRoundRP280(if(saved) "check" else "plus",if(saved) tr("Quitar de Mi lista","Remove from My list") else tr("Añadir a Mi lista","Add to My list")) {state.toggleFavorite(item)}
        // A series downloads by season or episode, beside the episodes themselves.
        if(!state.kidsMode && !series) MobileRoundRP280("download",tr("Descargar película","Download movie"),enabled=!state.mobileDownloadBusyRP134 && !state.selectedUpcoming) {state.launch {state.downloadMobileItemRP134(item)}}
        MobileRoundRP280("trailer",tr("Ver tráiler","Watch trailer")) {state.launch {openTrailerRP274(state,context,item)}}
        if(!state.kidsMode && !state.easyModeRP79) MobileRoundRP280("friends",tr("Crear Watch Party","Create Watch Party")) {state.launch {if(state.createWatchParty(true)!=null) state.screen=Screen.WATCH_PARTY}}
        MobileRoundRP280("more",tr("Más opciones","More options")) {sheet("more")}
    }
    if(width/LocalDensity.current.fontScale.coerceAtLeast(1f)>=500.dp) Row(Modifier.fillMaxWidth().padding(top=20.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {play(Modifier.weight(1f));actions()}
    else {
        play(Modifier.fillMaxWidth().padding(top=20.dp))
        Row(Modifier.padding(top=12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp)) {actions()}
    }
    if(resume!=null && MobileDetailFormatRP275.unfinished(resume)) Row(Modifier.padding(top=16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        MobileProgressRP274(resume.percent,Modifier.weight(1f))
        MobileHomeFormatRP274.minutesLeft(resume)?.let {Text(tr("Quedan $it min","$it min left"),color=MobileLookRP274.ink,fontSize=14.sp,maxLines=1)}
    }
    if(!state.kidsMode && state.mobileDownloadStatusRP134.isNotBlank()) Text(state.mobileDownloadStatusRP134,color=MobileLookRP274.soft,fontSize=14.sp,modifier=Modifier.padding(top=12.dp))
}

@Composable
private fun MobileRoundRP280(icon:String,label:String,enabled:Boolean=true,click:()->Unit) {
    Box(Modifier.size(54.dp).clip(CircleShape).background(MobileLookRP274.glass).border(1.dp,Color.White.copy(alpha=.08f),CircleShape)
        .clickable(enabled=enabled,onClickLabel=label,role=Role.Button,onClick=click).semantics {contentDescription=label},contentAlignment=Alignment.Center) {
        MobileGlyphRP274(icon,tint=if(enabled) Color.White else Color.White.copy(alpha=.4f))
    }
}

@Composable
private fun MobileTabletHeaderRP280(state:AppState,item:MediaSummary,detail:MediaDetails?,showCast:Boolean,choose:(String)->Unit,sheet:(String)->Unit) {
    if(item.type!="series") {
        if(!detail?.cast.isNullOrEmpty()) Box(Modifier.heightIn(min=44.dp),contentAlignment=Alignment.CenterStart) {MobileHeadingRP274(tr("Reparto","Cast"),0.dp)}
        return
    }
    // The season goes to its own line when both do not fit.
    FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,itemVerticalAlignment=Alignment.CenterVertically) {
        Row(Modifier.selectableGroup(),horizontalArrangement=Arrangement.spacedBy(26.dp)) {
            MobileTextTabRP274(tr("Episodios","Episodes"),!showCast,19.sp) {choose("episodes")}
            if(!detail?.cast.isNullOrEmpty()) MobileTextTabRP274(tr("Reparto","Cast"),showCast,19.sp) {choose("cast")}
        }
        if(!showCast) Row(verticalAlignment=Alignment.CenterVertically) {
            if(AbsoluteEpisodeRP102.enabled(item.id)) Text(tr("Serie completa","Complete series"),color=MobileLookRP274.ink,fontSize=16.sp,modifier=Modifier.padding(horizontal=8.dp))
            else Row(Modifier.heightIn(min=44.dp).clip(CircleShape).clickable(role=Role.Button) {sheet("seasons")}.padding(horizontal=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                Text(tr("Temporada ","Season ")+state.currentSeason,color=Color.White,fontSize=16.sp,fontWeight=FontWeight.Medium,maxLines=1)
                MobileGlyphRP274("caret",tint=MobileLookRP274.soft,size=18.dp)
            }
            if(!state.kidsMode) MobileFlatRP280("download",tr("Descargar temporada seleccionada","Download selected season"),!state.mobileDownloadBusyRP134 && !state.selectedUpcoming) {state.launch {state.downloadMobileSeasonRP134()}}
        }
    }
}

@Composable
private fun MobileFlatRP280(icon:String,label:String,enabled:Boolean=true,click:()->Unit) {
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(enabled=enabled,onClickLabel=label,role=Role.Button,onClick=click).semantics {contentDescription=label},contentAlignment=Alignment.Center) {
        MobileGlyphRP274(icon,tint=if(enabled) Color.White else Color.White.copy(alpha=.35f))
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.episodesRP280(state:AppState,item:MediaSummary,detail:MediaDetails?,margin:Dp,still:Dp,menu:(EpisodeSummary)->Unit) {
    if(state.episodes.isEmpty() && detail==null) item("episodes-loading") {Text(tr("Cargando episodios…","Loading episodes…"),color=MobileLookRP274.soft,fontSize=15.sp,modifier=Modifier.padding(horizontal=margin,vertical=20.dp))}
    items(state.episodes.toList(),key={"${it.season}:${it.episode}"}) {ep->MobileTabletEpisodeRP280(state,item,ep,margin,still) {menu(ep)}}
}

@Composable
private fun MobileTabletEpisodeRP280(state:AppState,item:MediaSummary,ep:EpisodeSummary,margin:Dp,still:Dp,menu:()->Unit) {
    val shape=RoundedCornerShape(12.dp)
    val number=MobileDetailFormatRP275.number(ep)
    val watched=state.episodeWatched(item,ep)
    val progress=MobileDetailFormatRP275.episodeProgress(state.progress,item.cloudId,ep).takeIf {!watched && MobileDetailFormatRP275.unfinished(it)}
    val left=MobileHomeFormatRP274.minutesLeft(progress)
    val time=if(left!=null) tr("Quedan $left min","$left min left") else if(ep.runtimeMinutesRP150>0) "${ep.runtimeMinutesRP150} min" else ""
    Row(Modifier.fillMaxWidth().combinedClickable(onClickLabel=tr("Reproducir","Play"),onLongClickLabel=tr("Más opciones","More options"),onClick={state.launch {state.playEpisode(ep)}},onLongClick=menu)
        .padding(start=margin,end=(margin-10.dp).coerceAtLeast(0.dp)).padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)) {
        Box(Modifier.width(still).aspectRatio(16f/9f).clip(shape).background(MobilePanelRP133)) {
            AsyncImage(ep.still,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            if(watched || progress!=null) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.4f).background(Brush.verticalGradient(listOf(Color.Transparent,Color.Black.copy(alpha=.6f)))))
                MobileProgressRP274(if(watched) 100.0 else progress?.percent ?: 0.0,Modifier.align(Alignment.BottomCenter).padding(horizontal=12.dp,vertical=11.dp))
            }
            Box(Modifier.matchParentSize().border(1.dp,Color.White.copy(alpha=.09f),shape))
        }
        Column(Modifier.weight(1f)) {
            Text("$number. ${ep.title}",color=Color.White,fontSize=17.sp,lineHeight=22.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.015).em,maxLines=2,overflow=TextOverflow.Ellipsis)
            val line=listOf(if(watched) tr("Visto","Watched") else "",time).filter {it.isNotBlank()}.joinToString("  ·  ")
            if(line.isNotBlank()) Text(line,color=MobileLookRP274.soft,fontSize=14.sp,maxLines=1,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=2.dp))
            if(ep.overview.isNotBlank()) Text(ep.overview,color=MobileLookRP274.ink,fontSize=14.sp,lineHeight=20.sp,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=6.dp))
        }
        Row {
            if(!state.kidsMode) MobileFlatRP280("download",tr("Descargar episodio ","Download episode ")+number,!state.mobileDownloadBusyRP134 && MobileTabletRP280.released(ep,java.time.LocalDate.now().toString())) {state.launch {state.downloadMobileItemRP134(item,ep.season,ep.episode)}}
            MobileFlatRP280("more",tr("Opciones del episodio ","Options for episode ")+number,click=menu)
        }
    }
}
