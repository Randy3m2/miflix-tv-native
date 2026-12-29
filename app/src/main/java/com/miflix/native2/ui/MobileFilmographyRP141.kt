package com.miflix.native2.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.data.TmdbRepository
import com.miflix.native2.model.CastMember
import com.miflix.native2.model.MediaSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.CancellationException

/** Words for a person's page. Whatever the catalog does not know is left out. */
internal object MobilePersonFormatRP291 {
    /** Cards ask for a small photo; a page needs the tall one. */
    fun photo(url:String?)=url?.replace("/t/p/w185/","/t/p/h632/")
    fun born(raw:String,spanish:Boolean):String {
        val day=runCatching {LocalDate.parse(raw)}.getOrNull() ?: return raw
        val locale=if(spanish) Locale.forLanguageTag("es") else Locale.ENGLISH
        return day.format(DateTimeFormatter.ofPattern(if(spanish) "d 'de' MMMM 'de' yyyy" else "MMMM d, yyyy",locale))
    }
    private val work=mapOf("Acting" to ("Actuación" to "Acting"),"Directing" to ("Dirección" to "Directing"),"Writing" to ("Guion" to "Writing"),"Production" to ("Producción" to "Production"),
        "Sound" to ("Sonido" to "Sound"),"Camera" to ("Fotografía" to "Camera"),"Editing" to ("Edición" to "Editing"),"Art" to ("Arte" to "Art"),"Visual Effects" to ("Efectos visuales" to "Visual effects"),"Creator" to ("Creación" to "Creator"))
    fun department(raw:String)=work[raw]?.let {tr(it.first,it.second)} ?: raw
    /** The titles arrive with the most popular first. */
    fun known(rows:List<MediaSummary>)=rows.take(3).joinToString("  ·  ") {it.title}
    fun titles(rows:List<MediaSummary>,type:String)=if(type.isBlank()) rows else rows.filter {it.type==type}
}

@Composable
internal fun MobileFilmographyRP141(state:AppState,person:CastMember,close:()->Unit) {
    var rows by remember(person.id,person.creditRole,state.interfaceLanguage,state.kidsMode) {mutableStateOf<List<MediaSummary>?>(null)}
    var failure by remember(person.id,person.creditRole,state.interfaceLanguage,state.kidsMode) {mutableStateOf(false)}
    var info by remember(person.id,state.interfaceLanguage) {mutableStateOf<TmdbRepository.PersonInfoRP289?>(null)}
    var retry by remember(person.id) {mutableIntStateOf(0)}
    LaunchedEffect(person.id,state.interfaceLanguage,retry) {if(info==null) try {info=state.tmdb.personInfoRP289(person.id)} catch(e:CancellationException) {throw e} catch(_:Exception) {}}
    LaunchedEffect(person.id,person.creditRole,state.interfaceLanguage,state.kidsMode,retry) {
        rows=null;failure=false
        try {
            val loaded=state.tmdb.personCreditsRP141(person.id,person.creditRole)
            rows=if(state.kidsMode) state.tmdb.kidsFilter(loaded.take(40)) else loaded
        }
        catch(e:CancellationException) {throw e} catch(_:Exception) {failure=true}
    }
    val context=LocalContext.current
    val wikipedia:(()->Unit)?=if(state.kidsMode) null else ({
        val host=if(state.interfaceLanguage=="es") "es" else "en"
        val url="https://$host.wikipedia.org/w/index.php?search="+android.net.Uri.encode(person.name)
        runCatching {context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(url)))}
    })
    val font=LocalTextStyle.current.copy(fontFamily=rememberMobileFontRP274())
    Dialog(close,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        val rise=rememberRiseRP285()
        CompositionLocalProvider(LocalTextStyle provides font) {
            Box(Modifier.fillMaxSize().graphicsLayer {alpha=rise.value;translationY=(1f-rise.value)*48.dp.toPx()}.pointerInput(Unit) {detectTapGestures {}}) {
                MobilePersonPageRP291(person,info,rows,failure,state.interfaceLanguage=="es",{retry++},wikipedia,close,
                    {title->close();state.launch {state.open(title)}},{title->close();state.titleActions(title)})
            }
        }
    }
}

@Composable
internal fun MobilePersonPageRP291(person:CastMember,info:TmdbRepository.PersonInfoRP289?,rows:List<MediaSummary>?,failure:Boolean,spanish:Boolean,retry:()->Unit,wikipedia:(()->Unit)?,close:()->Unit,open:(MediaSummary)->Unit,options:(MediaSummary)->Unit) {
    var type by rememberSaveable(person.id) {mutableStateOf("")}
    val all=rows.orEmpty()
    val both=remember(all) {all.any {it.type=="movie"} && all.any {it.type=="series"}}
    val shown=remember(all,type,both) {MobilePersonFormatRP291.titles(all,if(both) type else "")}
    val facts:@Composable (Dp)->Unit={side->MobilePersonFactsRP291(person,info,all,spanish,wikipedia,side)}
    val header:@Composable ()->Unit={MobilePersonTabsRP291(type,both,all.size) {type=it}}
    val tablet=mobileTabletRP280()
    val screen=LocalConfiguration.current
    val split=mobileSplitRP281()
    val bottom=WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()+28.dp
    val grid=rememberLazyGridState()
    val past by remember(grid) {derivedStateOf {grid.firstVisibleItemIndex>0}}
    fun LazyGridScope.films() {
        item("films",span={GridItemSpan(maxLineSpan)}) {header()}
        if(failure) item("failure",span={GridItemSpan(maxLineSpan)}) {Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
            MobileNoteRP276(tr("No se pudo cargar la filmografía.","The filmography could not be loaded."))
            MobilePillRP274(tr("Reintentar","Retry"),icon="refresh",primary=false,click=retry)
        }}
        else if(rows==null) item("loading",span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(tr("Cargando filmografía…","Loading filmography…"))}
        else if(rows.isEmpty()) item("none",span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(tr("Sin títulos disponibles.","No titles available."))}
        items(shown,key={it.cloudId}) {title->MobilePersonTitleRP291(title,{open(title)}) {options(title)}}
    }
    Box(Modifier.fillMaxSize().background(MobileLookRP274.ground)) {
        MobileAmbientRP274(person.profile)
        if(tablet) {
            val margin=mobileMarginRP280()
            if(split) Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top)).padding(horizontal=margin),horizontalArrangement=Arrangement.spacedBy(52.dp)) {
                Column(Modifier.width((screen.screenWidthDp*.31f).dp.coerceIn(300.dp,420.dp)).fillMaxHeight().verticalScroll(rememberScrollState()).padding(top=84.dp,bottom=bottom)) {
                    MobilePersonPhotoRP291(person,Modifier.fillMaxWidth(.78f).aspectRatio(.8f))
                    Spacer(Modifier.height(22.dp))
                    MobilePersonNameRP291(person,44.sp,0.dp);facts(0.dp)
                }
                LazyVerticalGrid(GridCells.Adaptive(132.dp),Modifier.weight(1f).fillMaxHeight(),contentPadding=PaddingValues(top=72.dp,bottom=bottom),horizontalArrangement=Arrangement.spacedBy(14.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {films()}
            } else LazyVerticalGrid(GridCells.Adaptive(132.dp),state=grid,modifier=Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top)),
                contentPadding=PaddingValues(start=margin,end=margin,top=84.dp,bottom=bottom),horizontalArrangement=Arrangement.spacedBy(14.dp),verticalArrangement=Arrangement.spacedBy(18.dp)) {
                item("person",span={GridItemSpan(maxLineSpan)}) {Row(horizontalArrangement=Arrangement.spacedBy(32.dp)) {
                    MobilePersonPhotoRP291(person,Modifier.width(230.dp).aspectRatio(.75f))
                    Column(Modifier.weight(1f)) {MobilePersonNameRP291(person,44.sp,0.dp);facts(0.dp)}
                }}
                films()
            }
            if(past && !split) MobilePersonBarRP291(person.name,margin+42.dp,72.dp)
            Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top)).padding(start=margin-13.dp,top=14.dp)) {MobileGlyphButtonRP274("back",tr("Volver","Back"),click=close)}
        } else {
            val height=screen.screenHeightDp.dp
            val low=height<480.dp
            LazyVerticalGrid(GridCells.Adaptive(100.dp),state=grid,modifier=Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),contentPadding=PaddingValues(bottom=bottom),horizontalArrangement=Arrangement.spacedBy(0.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
                item("person",span={GridItemSpan(maxLineSpan)}) {Column {
                    if(person.profile==null || low) Column(Modifier.statusBarsPadding().padding(top=58.dp)) {
                        MobilePersonPhotoRP291(person,Modifier.padding(horizontal=20.dp).size(112.dp,140.dp));Spacer(Modifier.height(16.dp));MobilePersonNameRP291(person,32.sp,20.dp)
                    } else Box(Modifier.fillMaxWidth().height((height*.46f).coerceIn(260.dp,430.dp))) {
                        val photo=Modifier.fillMaxSize().mobileFadeRP274(0f to Color.Black,.52f to Color.Black,.8f to Color.Black.copy(alpha=.45f),1f to Color.Transparent)
                        // The small photo from the cast list shows at once; the detailed one covers it.
                        AsyncImage(person.profile,null,photo.settleRP285(person.id),contentScale=ContentScale.Crop,alignment=BiasAlignment(0f,-.55f))
                        MobilePersonFormatRP291.photo(person.profile)?.takeIf {it!=person.profile}?.let {AsyncImage(it,person.name,photo.settleRP285(person.id),contentScale=ContentScale.Crop,alignment=BiasAlignment(0f,-.55f))}
                        Box(Modifier.fillMaxWidth().height(110.dp).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha=.5f),Color.Transparent))))
                        Box(Modifier.align(Alignment.BottomStart)) {MobilePersonNameRP291(person,38.sp,20.dp)}
                    }
                    facts(20.dp)
                }}
                item("films",span={GridItemSpan(maxLineSpan)}) {Box(Modifier.padding(horizontal=20.dp)) {header()}}
                if(failure) item("failure",span={GridItemSpan(maxLineSpan)}) {Column(Modifier.padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    MobileNoteRP276(tr("No se pudo cargar la filmografía.","The filmography could not be loaded."))
                    MobilePillRP274(tr("Reintentar","Retry"),icon="refresh",primary=false,click=retry)
                }}
                else if(rows==null) item("loading",span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(tr("Cargando filmografía…","Loading filmography…"),Modifier.padding(horizontal=20.dp))}
                else if(rows.isEmpty()) item("none",span={GridItemSpan(maxLineSpan)}) {MobileNoteRP276(tr("Sin títulos disponibles.","No titles available."),Modifier.padding(horizontal=20.dp))}
                // Whole rows keep the page margin while the photo above runs edge to edge.
                val columns=((screen.screenWidthDp-30)/118).coerceAtLeast(2)
                items(shown.chunked(columns),key={it.first().cloudId},span={GridItemSpan(maxLineSpan)}) {line->
                    Row(Modifier.padding(horizontal=20.dp),horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                        line.forEach {title->Box(Modifier.weight(1f)) {MobilePersonTitleRP291(title,{open(title)}) {options(title)}}}
                        repeat(columns-line.size) {Spacer(Modifier.weight(1f))}
                    }
                }
            }
            if(past) MobilePersonBarRP291(person.name,64.dp,56.dp)
            Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top)).padding(start=8.dp,top=6.dp)) {
                Box(Modifier.clip(CircleShape).background(Color.Black.copy(alpha=if(past) 0f else .35f))) {MobileGlyphButtonRP274("back",tr("Volver","Back"),click=close)}
            }
        }
    }
}

/** Once the photo is gone the name stays on top, so nothing passes under the back button. */
@Composable
private fun MobilePersonBarRP291(name:String,start:Dp,height:Dp) {
    Box(Modifier.fillMaxWidth().background(MobileLookRP274.ground).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top)).height(height).padding(start=start,end=20.dp),contentAlignment=Alignment.CenterStart) {
        Text(name,color=Color.White,fontSize=18.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

@Composable
private fun MobilePersonPhotoRP291(person:CastMember,modifier:Modifier) {
    val shape=RoundedCornerShape(24.dp)
    Box(modifier.clip(shape).background(Color.White.copy(alpha=.07f)).border(1.dp,Color.White.copy(alpha=.09f),shape),contentAlignment=Alignment.Center) {
        if(person.profile==null) MobileGlyphRP274("person",tint=MobileLookRP274.soft,size=44.dp)
        else {
            AsyncImage(person.profile,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop,alignment=BiasAlignment(0f,-.5f))
            MobilePersonFormatRP291.photo(person.profile)?.takeIf {it!=person.profile}?.let {AsyncImage(it,person.name,Modifier.fillMaxSize(),contentScale=ContentScale.Crop,alignment=BiasAlignment(0f,-.5f))}
        }
    }
}

@Composable
private fun MobilePersonNameRP291(person:CastMember,size:TextUnit,side:Dp) {
    Text(person.name,color=Color.White,fontSize=size,lineHeight=size*1.12f,fontWeight=FontWeight.SemiBold,letterSpacing=(-.035).em,maxLines=3,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(horizontal=side).semantics {heading()})
}

@Composable
private fun MobilePersonFactsRP291(person:CastMember,info:TmdbRepository.PersonInfoRP289?,rows:List<MediaSummary>,spanish:Boolean,wikipedia:(()->Unit)?,side:Dp) {
    Column(Modifier.fillMaxWidth().padding(horizontal=side),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        val job=info?.department.orEmpty().takeIf {it.isNotBlank()}?.let(MobilePersonFormatRP291::department)
        if(job!=null) Text(job,color=MobileLookRP274.ink,fontSize=16.sp,lineHeight=21.sp,modifier=Modifier.padding(top=4.dp))
        val facts=listOf(Triple("calendar",tr("Nacimiento","Born"),info?.birthday.orEmpty().takeIf {it.isNotBlank()}?.let {MobilePersonFormatRP291.born(it,spanish)}.orEmpty()),
            Triple("pin",tr("Lugar de nacimiento","Birthplace"),info?.birthplace.orEmpty()),Triple("star",tr("Conocido por","Known for"),MobilePersonFormatRP291.known(rows))).filter {it.third.isNotBlank()}
        if(facts.isNotEmpty()) Column(Modifier.padding(top=6.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            facts.forEach {(icon,label,value)->Row(Modifier.semantics(mergeDescendants=true) {},horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                MobileGlyphRP274(icon,Modifier.padding(top=2.dp),tint=MobileLookRP274.soft,size=20.dp)
                Column(Modifier.weight(1f)) {
                    Text(label,color=MobileLookRP274.soft,fontSize=13.sp,lineHeight=17.sp)
                    Text(value,color=Color.White,fontSize=15.sp,lineHeight=21.sp,fontWeight=FontWeight.Medium,maxLines=3,overflow=TextOverflow.Ellipsis)
                }
            }}
        }
        info?.biography?.trim()?.takeIf {it.isNotBlank()}?.let {bio->
            var expanded by rememberSaveable(person.id) {mutableStateOf(false)}
            var clipped by remember(person.id) {mutableStateOf(false)}
            Column(Modifier.padding(top=6.dp).clickable(enabled=clipped || expanded,onClickLabel=if(expanded) tr("Leer menos","Read less") else tr("Leer más","Read more")) {expanded=!expanded}) {
                Text(bio,color=MobileLookRP274.ink,fontSize=15.sp,lineHeight=23.sp,maxLines=if(expanded) Int.MAX_VALUE else 5,overflow=TextOverflow.Ellipsis,onTextLayout={if(!expanded) clipped=it.hasVisualOverflow})
                if(clipped || expanded) Text(if(expanded) tr("Leer menos","Read less") else tr("Leer más","Read more"),color=Color.White,fontSize=14.sp,fontWeight=FontWeight.SemiBold,modifier=Modifier.padding(vertical=8.dp))
            }
        }
        if(wikipedia!=null) MobilePillRP274("Wikipedia",Modifier.padding(top=6.dp),icon="globe",primary=false,click=wikipedia)
    }
}

@Composable
private fun MobilePersonTabsRP291(type:String,both:Boolean,count:Int,choose:(String)->Unit) {
    Column(Modifier.padding(top=14.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(tr("Filmografía","Filmography"),color=Color.White,fontSize=20.sp,lineHeight=25.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.02).em,modifier=Modifier.weight(1f).semantics {heading()})
            if(count>0) Text(if(count==1) tr("1 título","1 title") else "$count "+tr("títulos","titles"),color=MobileLookRP274.soft,fontSize=14.sp)
        }
        if(both) Row(Modifier.selectableGroup(),horizontalArrangement=Arrangement.spacedBy(24.dp)) {
            listOf("" to tr("Todo","All"),"movie" to tr("Películas","Movies"),"series" to tr("Series","Series")).forEach {(id,label)->MobileTextTabRP274(label,type==id) {choose(id)}}
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MobilePersonTitleRP291(title:MediaSummary,open:()->Unit,options:()->Unit) {
    val shape=RoundedCornerShape(10.dp)
    Column(Modifier.combinedClickable(role=Role.Button,onLongClickLabel=tr("Más opciones","More options"),onLongClick=options,onClick=open).semantics(mergeDescendants=true) {contentDescription=title.title}) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f/3f).clip(shape).background(MobilePanelRP133).border(1.dp,Color.White.copy(alpha=.09f),shape)) {
            if(title.poster!=null) AsyncImage(title.poster,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
            else MobileGlyphRP274("trailer",Modifier.align(Alignment.Center),tint=MobileLookRP274.soft,size=28.dp)
        }
        Text(title.title,color=Color.White,fontSize=13.sp,lineHeight=17.sp,fontWeight=FontWeight.Medium,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.padding(top=7.dp))
        if(title.year.isNotBlank()) Text(title.year,color=MobileLookRP274.soft,fontSize=12.sp,lineHeight=16.sp)
    }
}
