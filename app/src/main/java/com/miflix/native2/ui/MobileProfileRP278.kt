package com.miflix.native2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.R
import com.miflix.native2.data.*
import com.miflix.native2.model.Profile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

internal object MobileProfileFormatRP278 {
    val languages=listOf("es" to "Español latino","en" to "English","ko" to "한국어 · Korean","pt" to "Português","fr" to "Français")
    fun language(code:String)=languages.firstOrNull {it.first==code}?.second ?: tr("Automático","Auto")
    fun size(gb:Double)=if(gb<=0.0) tr("Sin límite","Unlimited") else (if(gb%1.0==0.0) gb.toInt().toString() else gb.toString())+" GB"
    fun text(scale:Float)=when {scale>=1.25f->tr("Muy grande","Extra large");scale>1f->tr("Grande","Large");else->tr("Normal","Normal")}
    fun limit(count:Int)=if(count==0) tr("Sin límite de fuentes","Unlimited sources") else tr("Hasta $count fuentes","Up to $count sources")
    fun isTheme(preset:String,active:String)=active==preset || (preset=="default" && active.isBlank())
    /** Avatar family to show first when a profile is edited. */
    fun pack(avatar:String)=avatar.takeIf {it.startsWith("pack:")}?.split(":")?.getOrNull(1) ?: "brunio"
}

/** Settings row. With [on] it is a switch; otherwise it opens something. */
@Composable
internal fun MobileSettingRP278(title:String,icon:String?=null,detail:String?=null,value:String?=null,on:Boolean?=null,click:()->Unit) {
    Row(Modifier.fillMaxWidth().then(if(on!=null) Modifier.toggleRP278(on,click) else Modifier.clickable(role=Role.Button,onClick=click))
        .heightIn(min=if(mobileTabletRP280()) 66.dp else 58.dp).padding(horizontal=20.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)) {
        if(icon!=null) MobileGlyphRP274(icon)
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text(title,color=Color.White,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.Medium)
            if(!detail.isNullOrBlank()) Text(detail,color=MobileLookRP274.soft,fontSize=14.sp,lineHeight=19.sp)
        }
        if(value!=null) Text(value,color=MobileLookRP274.soft,fontSize=14.sp,lineHeight=19.sp,textAlign=TextAlign.End,modifier=Modifier.widthIn(max=if(mobileTabletRP280()) 260.dp else 130.dp))
        if(on!=null) MobileSwitchRP278(on)
    }
}

@Composable
private fun MobileSwitchRP278(on:Boolean) {
    val slide by animateFloatAsState(if(on) 1f else 0f,spring(.72f,520f),label="switch")
    val share=slide.coerceIn(0f,1f)
    Box(Modifier.size(width=46.dp,height=28.dp).clip(CircleShape).background(lerp(Color.White.copy(alpha=.2f),Color.White,share)).padding(3.dp),contentAlignment=Alignment.CenterStart) {
        Box(Modifier.graphicsLayer {translationX=18.dp.toPx()*slide}.size(22.dp).background(lerp(Color.White,MobileLookRP274.dark,share),CircleShape))
    }
}

@Composable
internal fun MobileDividerRP278() {MobileLineRP277(Modifier.padding(horizontal=20.dp,vertical=8.dp))}

/** Page inside the profile: header, then rows. */
@Composable
internal fun MobileSubPageRP278(state:AppState,title:String,back:()->Unit,content:LazyListScope.()->Unit) {
    val pane=LocalMobilePaneRP281.current
    if(!pane) BackHandler(onBack=back)
    Box(Modifier.fillMaxSize().then(if(pane) Modifier else Modifier.imePadding())) {
        if(!pane) MobileAmbientRP274(null)
        LazyColumn(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal=mobileGutterRP281()),contentPadding=PaddingValues(bottom=mobileBottomRP278())) {
            item("header") {Box(if(pane) Modifier else Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {MobileHeaderRP278(state,title,back)}}
            content()
        }
    }
}

private val themePicturesRP278=mapOf("fogata" to R.drawable.theme_fogata_rp188,"sand" to R.drawable.theme_sand_rp188,"christmas" to R.drawable.theme_christmas_rp188,"halloween" to R.drawable.theme_halloween_rp188,
    "summer" to R.drawable.theme_summer_rp188,"storm" to R.drawable.theme_storm_rp188,"nature" to R.drawable.theme_nature_rp188,"sea" to R.drawable.theme_sea_rp188)

@Composable
internal fun MobileThemesRP278(state:AppState,back:()->Unit) {
    val pane=LocalMobilePaneRP281.current
    if(!pane) BackHandler(onBack=back)
    Box(Modifier.fillMaxSize()) {
        if(!pane) MobileAmbientRP274(null)
        LazyVerticalGrid(GridCells.Adaptive(if(mobileTabletRP280()) 200.dp else 140.dp),Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal=mobileGutterRP281()),
            contentPadding=PaddingValues(start=10.dp,end=10.dp,bottom=mobileBottomRP278()),verticalArrangement=Arrangement.spacedBy(18.dp)) {
            item("header",span={GridItemSpan(maxLineSpan)}) {Column(Modifier.offset(x=(-10).dp).then(if(pane) Modifier else Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)))) {
                MobileHeaderRP278(state,"Theme Studio",back)
                MobileNoteRP276(tr("El tema cambia al tocarlo, en toda la aplicación.","The theme changes across the app as soon as you tap it."),Modifier.padding(horizontal=20.dp))
            }}
            items(ThemeStudioRP173.presets,key={it.id}) {preset->
                val on=MobileProfileFormatRP278.isTheme(preset.id,ThemeRuntimeRP177.id)
                val shape=RoundedCornerShape(18.dp)
                Column(Modifier.padding(horizontal=10.dp).clip(shape).clickable(role=Role.Button) {state.saveFocusColor(preset.focus.toInt())}.semantics {selected=on},verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1.35f).clip(shape).then(if(on) Modifier.border(2.dp,Color.White,shape) else Modifier.border(1.dp,MobileLookRP274.line,shape))) {
                        val picture=themePicturesRP278[preset.id]
                        if(picture!=null) {
                            AsyncImage(picture,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
                            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent,Color(preset.background).copy(alpha=.7f)))))
                        } else ThemeSwatchRP185(preset,Modifier.fillMaxSize())
                        if(on) Box(Modifier.align(Alignment.TopEnd).padding(10.dp).size(26.dp).background(Color.White,CircleShape),contentAlignment=Alignment.Center) {MobileGlyphRP274("check",tint=MobileLookRP274.dark,size=15.dp)}
                        Row(Modifier.align(Alignment.BottomStart).padding(12.dp),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                            listOf(preset.focus,preset.primary).distinct().forEach {Box(Modifier.size(12.dp).border(1.dp,Color.Black.copy(alpha=.35f),CircleShape).background(Color(it),CircleShape))}
                        }
                    }
                    Text(preset.title,color=Color.White,fontSize=15.sp,fontWeight=if(on) FontWeight.SemiBold else FontWeight.Medium,modifier=Modifier.padding(horizontal=4.dp).padding(bottom=4.dp))
                }
            }
        }
    }
}

@Composable
internal fun MobileAddonsRP278(state:AppState,torbox:()->Unit,back:()->Unit) {
    var url by remember {mutableStateOf("")}
    var checked by remember {mutableStateOf<AddonManifestRP126?>(null)}
    val metadata=remember {mutableStateMapOf<String,AddonManifestRP126>()}
    var language by remember {mutableStateOf(state.audioLanguage)}
    var status by remember {mutableStateOf("")}
    var busy by remember {mutableStateOf(false)}
    var options by remember {mutableStateOf<String?>(null)}
    var remove by remember {mutableStateOf<String?>(null)}
    val scope=rememberCoroutineScope()
    val permits=remember {Semaphore(3)}
    val activeManifests=state.activeVodManifestsRP295()
    LaunchedEffect(activeManifests) {
        launch {runCatching {state.inspectAddonOrderRP2()}}
        activeManifests.forEach {manifest->launch {permits.withPermit {runCatching {AddonArtworkRP126.load(manifest)}.getOrNull()?.let {metadata[manifest]=it}}}}
    }
    fun name(manifest:String)=metadata[manifest]?.name ?: state.orderedSourceAddonsRP2(language).firstOrNull {it.id==AddonPriorityRP2.id(manifest)}?.name ?: "Add-on"
    fun check() {
        if(busy || url.isBlank()) return
        busy=true;status=""
        scope.launch {try {checked=AddonArtworkRP126.load(AddonManifestRP126.normalize(url))} catch(e:CancellationException) {throw e} catch(e:Exception) {status=e.message.orEmpty()} finally {busy=false}}
    }
    options?.let {manifest->MobileSheetRP274(name(manifest),{options=null}) {
        MobileNoteRP276(tr("Fuentes que puede mostrar este add-on","Sources this add-on can show"),Modifier.padding(horizontal=20.dp))
        listOf(0,5,10,15,25).forEach {limit->MobileSheetRowRP274(MobileProfileFormatRP278.limit(limit),if(state.addonLimitRP7(manifest)==limit) "check" else null) {state.saveAddonLimitRP7(manifest,limit);options=null}}
        MobileDividerRP278()
        MobileSheetRowRP274(tr("Eliminar add-on","Remove add-on"),"trash") {options=null;remove=manifest}
    }}
    remove?.let {manifest->MobileSheetRP274(tr("Eliminar add-on","Remove add-on"),{remove=null}) {
        MobileNoteRP276(name(manifest),Modifier.padding(horizontal=20.dp))
        MobileSheetRowRP274(tr("Confirmar eliminación","Confirm removal"),"trash") {remove=null;state.launch {state.removeAddonManifest(manifest)}}
    }}
    val rows=state.orderedSourceAddonsRP2(language)
    MobileSubPageRP278(state,tr("Add-ons y fuentes","Add-ons and sources"),back) {
        item("torbox") {
            MobileSettingRP278("BruniO + TorBox","link",value=if(state.nativeSourceEnabled) tr("Activado","On") else tr("Desactivado","Off"),click=torbox)
            MobileDividerRP278()
        }
        if(!state.nativePriorityRP295) item("new") {Column(Modifier.widthIn(max=560.dp).padding(horizontal=20.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            MobileFieldRP278(url,{url=it;checked=null},"https://…/manifest.json",keyboard=KeyboardType.Uri) {check()}
            val found=checked
            if(found==null) MobilePillRP274(if(busy) tr("Comprobando…","Checking…") else tr("Comprobar add-on","Check add-on"),Modifier.fillMaxWidth(),primary=false,enabled=!busy && url.isNotBlank()) {check()}
            else {
                Text(found.name,color=Color.White,fontSize=17.sp,fontWeight=FontWeight.SemiBold)
                if(found.description.isNotBlank()) MobileNoteRP276(found.description)
                MobilePillRP274(tr("Instalar","Install"),Modifier.fillMaxWidth(),icon="plus") {state.launch {state.addAddonManifest(found.url);checked=null;url=""}}
            }
            if(status.isNotBlank()) MobileNoteRP276(status)
        }}
        item("order") {Column(Modifier.padding(top=14.dp)) {
            MobileHeadingRP274(tr("Orden de prioridad","Priority order"))
            MobileNoteRP276(if(state.nativePriorityRP295) tr("Solo BruniO + TorBox y RenTV. Los demás complementos permanecen pausados.","Only BruniO + TorBox and RenTV. Your other add-ons remain paused.") else tr("BruniO busca primero en el add-on de arriba. Cada idioma guarda su orden.","BruniO tries the top add-on first. Each language keeps its own order."),Modifier.padding(horizontal=20.dp))
            if(!state.nativePriorityRP295) MobileTabsRP277(listOf("es" to "Español","en" to "English"),language,20.dp) {language=it}
        }}
        if(state.nativePriorityRP295) item("native-priority") {
            MobileSettingRP278("BruniO + TorBox","link",detail=tr("Primera prioridad · Instant Play","First priority · Instant Play"),click=torbox)
        }
        itemsIndexed(rows,key={_,it->it.id}) {index,addon->
            val manifest=activeManifests.firstOrNull {AddonPriorityRP2.id(it)==addon.id}
            val details=metadata[manifest]
            Row(Modifier.fillMaxWidth().then(if(manifest!=null && !state.nativePriorityRP295) Modifier.clickable(onClickLabel=tr("Opciones","Options"),role=Role.Button) {options=manifest} else Modifier).heightIn(min=70.dp).padding(start=20.dp,end=8.dp,top=8.dp,bottom=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(MobileLookRP274.glass),contentAlignment=Alignment.Center) {
                    if(!details?.logo.isNullOrBlank()) AsyncImage(details?.logo,null,Modifier.fillMaxSize()) else MobileGlyphRP274("link",size=19.dp)
                }
                Column(Modifier.weight(1f)) {
                    Text(if(state.nativePriorityRP295) "RenTV / Mandanguita" else details?.name ?: addon.name,color=Color.White,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,maxLines=2,overflow=TextOverflow.Ellipsis)
                    if(manifest!=null) Text(if(state.nativePriorityRP295) tr("Alternativa","Fallback") else MobileProfileFormatRP278.limit(state.addonLimitRP7(manifest)),color=MobileLookRP274.soft,fontSize=14.sp,maxLines=2)
                }
                if(!state.nativePriorityRP295) Row {
                    if(index>0) MobileGlyphButtonRP274("up",tr("Subir prioridad","Raise priority")) {state.moveSourceAddonRP2(addon.id,-1,language)} else Spacer(Modifier.size(44.dp))
                    if(index<rows.lastIndex) MobileGlyphButtonRP274("down",tr("Bajar prioridad","Lower priority")) {state.moveSourceAddonRP2(addon.id,1,language)} else Spacer(Modifier.size(44.dp))
                }
            }
        }
        if(rows.isEmpty()) item("no-addons") {MobileNoteRP276(tr("Aún no tienes add-ons.","No add-ons yet."),Modifier.padding(horizontal=20.dp))}
    }
}

/** New profile when [profile] is null. */
@Composable
internal fun MobileProfileEditorRP278(state:AppState,profile:Profile?,delete:(Profile)->Unit,close:()->Unit) {
    BackHandler(onBack=close)
    var name by remember {mutableStateOf(profile?.name.orEmpty())}
    var avatar by remember {mutableStateOf(profile?.avatarValue ?: "ai:astronaut")}
    var group by remember {mutableStateOf(MobileProfileFormatRP278.pack(avatar))}
    val options=if(CharacterAvatarPacks.none {it.id==group}) ProfileAvatars.map {it.key to null} else CharacterAvatars.filter {it.pack.id==group}.map {it.key to it.label}
    Box(Modifier.fillMaxSize().imePadding()) {
        MobileAmbientRP274(null)
        LazyVerticalGrid(GridCells.Adaptive(if(mobileTabletRP280()) 112.dp else 92.dp),Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)).padding(horizontal=mobileGutterRP281()),
            contentPadding=PaddingValues(bottom=mobileBottomRP278()),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            item("header",span={GridItemSpan(maxLineSpan)}) {Box(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {
                MobileHeaderRP278(state,if(profile==null) tr("Crear perfil","Create profile") else tr("Editar perfil","Edit profile"),close) {
                    profile?.takeUnless {it.primary || it.isKids}?.let {MobileGlyphButtonRP274("trash",tr("Eliminar perfil","Delete profile")) {delete(it)}}
                }
            }}
            item("form",span={GridItemSpan(maxLineSpan)}) {Box(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center) {Column(Modifier.widthIn(max=460.dp).padding(horizontal=20.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(14.dp)) {
                MobileFaceRP278("preview",name,avatar,112.dp)
                MobileFieldRP278(name,{name=it.take(24)},tr("Nombre del perfil","Profile name"))
                MobilePillRP274(tr("Guardar","Save"),Modifier.fillMaxWidth(),enabled=name.isNotBlank()) {close();state.launch {if(profile==null) state.createProfile(name,avatar) else {
                    state.renameProfile(profile,name)
                    // The avatar step saves the profile it is given: pass the renamed one or the old name comes back.
                    state.profiles.firstOrNull {it.id==profile.id}?.let {state.setProfileAvatar(it,avatar)}
                }}}
            }}}
            item("packs",span={GridItemSpan(maxLineSpan)}) {MobileTabsRP277(listOf("brunio" to "BruniO")+CharacterAvatarPacks.map {it.id to it.title},group,20.dp) {group=it}}
            items(options,key={it.first}) {(key,label)->
                val on=avatar==key
                Column(Modifier.clip(RoundedCornerShape(16.dp)).clickable(role=Role.Button) {avatar=key}.semantics {selected=on}.padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(74.dp).then(if(on) Modifier.border(2.dp,Color.White,CircleShape) else Modifier).padding(5.dp)) {ProfileAvatar(Profile("preview",label ?: avatarLabel(key),key),Modifier.fillMaxSize(),cornerRadius=40.dp)}
                    if(label!=null) Text(label,color=if(on) Color.White else MobileLookRP274.soft,fontSize=12.sp,lineHeight=16.sp,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis)
                }
            }
        }
    }
}