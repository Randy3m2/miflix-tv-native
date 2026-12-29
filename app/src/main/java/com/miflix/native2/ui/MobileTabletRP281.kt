@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.miflix.native2.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.model.*

/** True inside the right column of a tablet page: that column already has its margins and its way back. */
internal val LocalMobilePaneRP281=staticCompositionLocalOf {false}

@Composable
internal fun mobileSplitRP281():Boolean=LocalConfiguration.current.let {MobileTabletRP280.split(it.screenWidthDp,it.screenHeightDp,it.fontScale)}

/** What a tablet adds to the 20 dp that rows already keep at their sides. Nothing on a phone. */
@Composable
internal fun mobileGutterRP281():Dp=if(LocalMobilePaneRP281.current) 0.dp else mobileMarginRP280()-20.dp

/** Lets full-width art out of the gutter around a list. */
internal fun Modifier.bleedRP281(gutter:Dp)=if(gutter<=0.dp) this else layout {measurable,constraints->
    val extra=gutter.roundToPx()
    val placed=measurable.measure(constraints.copy(minWidth=constraints.maxWidth+extra*2,maxWidth=constraints.maxWidth+extra*2))
    layout(constraints.maxWidth,placed.height) {placed.place(-extra,0)}
}

internal object MobileTabletFormatRP281 {
    /** Posters across a grid of [inner] dp. Upright tablets take slightly smaller ones. */
    fun columns(inner:Int,landscape:Boolean)=((inner+14)/(if(landscape) 174 else 150)).coerceIn(4,9)
    fun libraryHero(width:Int,height:Int)=if(width>height) (height*.484f).toInt().coerceIn(270,460) else (height*.36f).toInt().coerceIn(330,560)
}

/** Page title, its tabs and the usual actions on one line; the tabs move below when they do not fit. */
@Composable
internal fun MobileTabletBarRP281(state:AppState,title:String?,back:(()->Unit)?,remote:()->Unit,tabs:(@Composable (Dp)->Unit)?=null) {
    val screen=LocalConfiguration.current
    val margin=mobileMarginRP280()
    val inline=tabs!=null && screen.screenWidthDp/screen.fontScale.coerceAtLeast(1f)>=840f
    Column(Modifier.fillMaxWidth().padding(top=12.dp,bottom=8.dp)) {
        Row(Modifier.fillMaxWidth().padding(start=if(back==null && title!=null && !state.easyModeRP79) margin else margin-13.dp,end=margin-7.dp),verticalAlignment=Alignment.CenterVertically) {
            if(back!=null) MobileGlyphButtonRP274("back",tr("Volver","Back"),click=back)
            if(title==null || state.easyModeRP79) MobileLogoRP274(state)
            if(title!=null) Text(title,color=Color.White,fontSize=34.sp,lineHeight=40.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.035).em,maxLines=1,overflow=TextOverflow.Ellipsis,
                modifier=Modifier.padding(start=if(back!=null || state.easyModeRP79) 8.dp else 0.dp).semantics {heading()})
            if(inline) Box(Modifier.weight(1f).padding(start=6.dp,end=16.dp)) {tabs?.invoke(30.dp)} else Spacer(Modifier.weight(1f))
            MobileTopActionsRP274(state,remote)
        }
        if(tabs!=null && !inline) tabs(margin)
    }
}

/** Search field in the header, filters and recent searches below, then the poster wall. */
@Composable
internal fun MobileTabletSearchRP281(state:AppState,remote:()->Unit,query:String,change:(String)->Unit,voice:()->Unit,history:List<String>,filter:String,choose:(String)->Unit,
    searching:Boolean,busy:Boolean,rows:List<MediaSummary>,order:String?,openOrder:()->Unit) {
    val screen=LocalConfiguration.current
    val margin=mobileMarginRP280()
    val room=screen.screenWidthDp/screen.fontScale.coerceAtLeast(1f)
    val recent=query.isBlank() && history.isNotEmpty()
    val genres=!state.kidsMode && !state.easyModeRP79
    val field:@Composable (Modifier)->Unit={modifier->MobileSearchFieldRP276(query,change,modifier.heightIn(min=54.dp),voice=voice)}
    val terms:@Composable (Modifier,Dp)->Unit={modifier,side->LazyRow(modifier,contentPadding=PaddingValues(horizontal=side),horizontalArrangement=Arrangement.spacedBy(26.dp,if(side==0.dp) Alignment.End else Alignment.Start)) {
        items(history) {term->
            Row(Modifier.heightIn(min=44.dp).clickable(onClickLabel=tr("Buscar","Search"),role=Role.Button) {change(term)},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                MobileGlyphRP274("clock",tint=MobileLookRP274.soft,size=16.dp)
                Text(term,color=MobileLookRP274.ink,fontSize=15.sp,fontWeight=FontWeight.Medium,maxLines=1)
            }
        }
    }}
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top)).imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start=if(state.easyModeRP79) margin-6.dp else margin,end=margin-7.dp,top=12.dp),verticalAlignment=Alignment.CenterVertically) {
            if(state.easyModeRP79) MobileLogoRP274(state)
            Text(tr("Buscar","Search"),color=Color.White,fontSize=34.sp,lineHeight=40.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.035).em,maxLines=1,modifier=Modifier.padding(start=if(state.easyModeRP79) 8.dp else 0.dp).semantics {heading()})
            Box(Modifier.weight(1f).padding(start=30.dp,end=20.dp)) {if(room>=640) field(Modifier.widthIn(max=666.dp))}
            MobileTopActionsRP274(state,remote)
        }
        if(room<640) field(Modifier.padding(horizontal=margin).padding(top=10.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal=margin).padding(top=8.dp),verticalAlignment=Alignment.CenterVertically) {
            Row(Modifier.selectableGroup(),horizontalArrangement=Arrangement.spacedBy(30.dp)) {
                listOf("" to tr("Todo","All"),"movie" to tr("Películas","Movies"),"series" to tr("Series","Series")).forEach {(id,label)->MobileTextTabRP274(label,filter==id,17.sp) {choose(id)}}
            }
            if(recent && room>=700) terms(Modifier.weight(1f).padding(start=40.dp),0.dp)
        }
        if(recent && room<700) terms(Modifier,margin)
        BoxWithConstraints(Modifier.weight(1f)) {
            val inner=maxWidth-margin*2
            val columns=MobileTabletFormatRP281.columns(inner.value.toInt(),screen.screenWidthDp>screen.screenHeightDp)
            LazyVerticalGrid(GridCells.Fixed(columns),Modifier.fillMaxSize(),contentPadding=PaddingValues(start=margin,end=margin,bottom=mobileBottomRP278()),horizontalArrangement=Arrangement.spacedBy(14.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                if(searching) {
                    if(busy) item("busy",span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(tr("Buscando…","Searching…"))}
                    else if(rows.isEmpty()) item("none",span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(tr("No encontramos resultados.","No results found."))}
                    else item("results",span={GridItemSpan(maxLineSpan)}) {Box(Modifier.heightIn(min=48.dp),contentAlignment=Alignment.CenterStart) {MobileHeadingRP274(tr("Resultados","Results"),0.dp)}}
                    items(rows,key={it.cloudId}) {item->
                        Column {
                            MobilePosterRP274(state,item,Modifier.fillMaxWidth())
                            Text(item.title,color=Color.White,fontSize=15.sp,lineHeight=19.sp,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=9.dp))
                            if(item.year.isNotBlank()) Text(item.year,color=MobileLookRP274.soft,fontSize=14.sp)
                        }
                    }
                } else {
                    item("discover",span={GridItemSpan(maxLineSpan)}) {
                        FlowRow(Modifier.fillMaxWidth().padding(top=6.dp),horizontalArrangement=Arrangement.SpaceBetween,itemVerticalAlignment=Alignment.CenterVertically) {
                            Box(Modifier.heightIn(min=44.dp),contentAlignment=Alignment.CenterStart) {MobileHeadingRP274(tr("Descubrir","Discover"),0.dp)}
                            if(order!=null) Box(Modifier.offset(x=8.dp)) {MobileMenuLabelRP276(order,openOrder)}
                        }
                    }
                    if(rows.isEmpty()) item("hint",span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(tr("Busca en español o inglés. También por actor o director.","Search in Spanish or English, including actors and directors."))}
                    // One poster twice as large, beside two rows of regular ones.
                    val beside=(columns-2)*2
                    val lead=rows.size>beside
                    if(lead) item("lead",span={GridItemSpan(maxLineSpan)}) {
                        val cell=(inner-14.dp*(columns-1))/columns
                        Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                            Box(Modifier.width(cell*2+14.dp).height(cell*3f+14.dp)) {
                                val first=rows.first()
                                MobilePosterRP274(state,first,Modifier.fillMaxSize(),fill=true)
                                // The card poster shows at once; the detailed one covers it when it arrives.
                                MobileHomeFormatRP274.largePoster(first.poster)?.takeIf {it!=first.poster}?.let {AsyncImage(it,null,Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),contentScale=ContentScale.Crop)}
                            }
                            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(14.dp)) {
                                rows.subList(1,beside+1).chunked(columns-2).forEach {line->Row(Modifier.height(cell*1.5f),horizontalArrangement=Arrangement.spacedBy(14.dp)) {line.forEach {MobilePosterRP274(state,it,Modifier.weight(1f).fillMaxHeight(),fill=true)}}}
                            }
                        }
                    }
                    items(if(lead) rows.drop(beside+1) else rows,key={it.cloudId}) {MobilePosterRP274(state,it,Modifier.fillMaxWidth())}
                    if(genres) {
                        item("genres",span={GridItemSpan(maxLineSpan)}) {Box(Modifier.padding(top=16.dp)) {MobileHeadingRP274(tr("Explorar por género","Browse by genre"),0.dp)}}
                        item("genre-list",span={GridItemSpan(maxLineSpan)}) {
                            val across=if(columns>=7) 5 else if(columns>=5) 4 else 3
                            Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {state.genres.chunked(across).forEach {line->Row(horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                                line.forEach {genre->MobileGenreRP281(genre,state.genreCovers[genre.id],Modifier.weight(1f)) {state.launch {state.openGenre(genre)}}}
                                repeat(across-line.size) {Spacer(Modifier.weight(1f))}
                            }}}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileGenreRP281(genre:GenreDefinition,cover:String?,modifier:Modifier,click:()->Unit) {
    val shape=RoundedCornerShape(16.dp)
    Box(modifier.height(84.dp).clip(shape).background(MobileLookRP274.glass).clickable(role=Role.Button,onClick=click)) {
        if(!cover.isNullOrBlank()) {
            AsyncImage(cover,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.5f)))
        }
        Box(Modifier.matchParentSize().border(1.dp,Color.White.copy(alpha=.09f),shape))
        Text(genre.title,color=Color.White,fontSize=17.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.015).em,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.align(Alignment.CenterStart).padding(horizontal=18.dp))
    }
}

/** Top of Biblioteca: what was being watched, over its own picture. */
@Composable
internal fun MobileTabletLibraryHeroRP281(state:AppState,item:MediaSummary?,list:LazyListState,remote:()->Unit) {
    val screen=LocalConfiguration.current
    val margin=mobileMarginRP280()
    val bar:@Composable ()->Unit={Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {MobileTabletBarRP281(state,tr("Biblioteca","Library"),null,remote)}}
    if(item==null) {bar();return}
    val height=MobileTabletFormatRP281.libraryHero(screen.screenWidthDp,screen.screenHeightDp).dp
    val progress=state.progress[item.cloudId]
    val target=if(item.type=="series" && progress!=null && progress.episode>0) state.tmdb.displayEpisode(item.id,progress.season,progress.episode) else null
    Box(Modifier.fillMaxWidth()) {
        MobileTabletWideArtRP280(item,height,list)
        Box(Modifier.matchParentSize().clickable(onClickLabel=tr("Ver detalles","View details")) {state.launch {state.open(item)}}.semantics {contentDescription=item.title})
        Column(Modifier.heightIn(min=height).padding(start=margin,end=margin,top=90.dp).widthIn(max=520.dp),verticalArrangement=Arrangement.Bottom) {
            Text(item.title,color=Color.White,fontSize=48.sp,lineHeight=51.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.04).em,maxLines=2,overflow=TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth().padding(top=14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
                if(target!=null) Text(tr("T","S")+target.first+" E"+target.second,color=MobileLookRP274.ink,fontSize=15.sp)
                if((progress?.percent ?: 0.0)>0) MobileProgressRP274(progress?.percent ?: 0.0,Modifier.weight(1f))
                MobileHomeFormatRP274.minutesLeft(progress)?.let {Text(tr("Quedan $it min","$it min left"),color=MobileLookRP274.ink,fontSize=15.sp,maxLines=1)}
            }
            MobilePillRP274(if(MobileDetailFormatRP275.unfinished(progress)) tr("Continuar","Continue") else tr("Reproducir","Play"),Modifier.padding(top=22.dp).heightIn(min=54.dp).widthIn(min=210.dp),"play") {state.launch {playFromHomeRP274(state,item)}}
        }
        bar()
    }
}
