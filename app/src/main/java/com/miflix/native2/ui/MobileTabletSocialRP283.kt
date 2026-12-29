@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.miflix.native2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.BuildConfig
import com.miflix.native2.R
import com.miflix.native2.data.*
import com.miflix.native2.model.Profile
import java.time.Duration
import java.time.Instant
import java.time.OffsetDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal object MobileTabletWeekRP283 {
    /** The account sends either "…Z" or "…+00:00". */
    fun at(raw:String):Instant?=runCatching {OffsetDateTime.parse(raw).toInstant()}.getOrNull() ?: runCatching {Instant.parse(raw)}.getOrNull()
    /** What is planned from now to seven days ahead, soonest first. Something that just began still counts. */
    fun pick(events:List<CalendarEvent>,now:Instant)=events.mapNotNull {event->at(event.starts)?.let {it to event}}
        .filter {(start,_)->start.isAfter(now.minus(Duration.ofHours(2))) && start.isBefore(now.plus(Duration.ofDays(7)))}.sortedBy {it.first}.take(4).map {it.second}
}

/** Watch Party on the left over the campfire, people or chat on the right. */
@Composable
internal fun MobileTabletFriendsRP283(poster:String?,header:@Composable ()->Unit,hero:@Composable ()->Unit,right:@Composable ()->Unit) {
    val margin=mobileMarginRP280()
    val gutter=margin-20.dp
    val pane=(LocalConfiguration.current.screenWidthDp*.357f).dp.coerceIn(380.dp,500.dp)
    Box(Modifier.fillMaxSize().imePadding()) {
        MobileAmbientRP274(poster)
        if(ThemeRuntimeRP177.id.isBlank()) Box(Modifier.fillMaxHeight().fillMaxWidth(.66f).sideFadeRP280(0f to Color.Black,.6f to Color.Black,1f to Color.Transparent)) {
            AsyncImage(R.drawable.theme_fogata_rp188,null,Modifier.fillMaxSize(),contentScale=ContentScale.Crop,alignment=BiasAlignment(.72f,0f))
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha=.6f),.26f to Color.Transparent,.4f to Color.Transparent,.88f to Color.Black.copy(alpha=.86f))))
        }
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top)).padding(horizontal=gutter)) {
            header()
            Row(Modifier.weight(1f)) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                    val height=maxHeight
                    // Right under the tabs; the campfire keeps the free room below.
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top=if(height<520.dp) 8.dp else 26.dp,bottom=mobileBottomRP278()+14.dp)) {hero()}
                }
                Box(Modifier.width(pane+40.dp).fillMaxHeight()) {right()}
            }
        }
    }
}

/** Settings as two columns: the list stays on the left while the chosen page opens on the right. */
@Composable
internal fun MobileTabletSettingsRP283(state:AppState,signIn:Boolean,remote:()->Unit,login:@Composable ()->Unit,playback:@Composable ()->Unit,sheet:(String)->Unit,update:(Boolean)->Unit) {
    val context=LocalContext.current
    val margin=mobileMarginRP280()
    var chosen by rememberSaveable {mutableStateOf("")}
    val page=chosen.ifBlank {if(signIn) "account" else "playback"}
    val width=(LocalConfiguration.current.screenWidthDp*.27f).dp.coerceIn(280.dp,370.dp)
    BackHandler {state.screen=Screen.HOME}
    Box(Modifier.fillMaxSize().imePadding()) {
        MobileAmbientRP274(null)
        if(ThemeRuntimeRP177.id.isBlank()) AsyncImage(R.drawable.brunio_profile_landscape,null,Modifier.fillMaxWidth().height(420.dp)
            .mobileFadeRP274(0f to Color.Black.copy(alpha=.55f),.3f to Color.Black.copy(alpha=.5f),1f to Color.Transparent),contentScale=ContentScale.Crop,alignment=BiasAlignment(0f,.2f))
        Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top)).padding(start=margin-20.dp,end=margin-20.dp)) {
            Column(Modifier.width(width+40.dp).fillMaxHeight()) {
                Row(Modifier.padding(start=6.dp,top=12.dp),verticalAlignment=Alignment.CenterVertically) {
                    MobileGlyphButtonRP274("back",tr("Volver","Back")) {state.screen=Screen.HOME}
                    if(!state.kidsMode && !state.easyModeRP79) MobileGlyphButtonRP274("bell",tr("Notificaciones","Notifications")) {state.screen=Screen.NOTIFICATIONS}
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom=mobileBottomRP278())) {
                    Row(Modifier.padding(start=20.dp,end=8.dp,top=8.dp,bottom=16.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(18.dp)) {
                        ProfileAvatar(state.activeProfile,Modifier.size(72.dp),cornerRadius=36.dp)
                        Column {
                            Text(state.activeProfile.name,color=Color.White,fontSize=28.sp,lineHeight=33.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.semantics {heading()})
                            Box(Modifier.heightIn(min=44.dp).clickable(role=Role.Button) {state.screen=Screen.PROFILES},contentAlignment=Alignment.CenterStart) {Text(tr("Cambiar perfil","Switch profile"),color=MobileLookRP274.ink,fontSize=15.sp,fontWeight=FontWeight.Medium)}
                        }
                    }
                    Column(Modifier.selectableGroup(),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                        val open:(String)->Unit={chosen=it}
                        MobileTabletNavRP283("qr",tr("Acceso a otra TV por QR","Access another TV by QR"),page=="passport") {open("passport")}
                        MobileTabletNavRP283("person",if(signIn) tr("Iniciar sesión","Sign in") else tr("Cuenta","Account"),page=="account") {open("account")}
                        MobileTabletNavRP283("play",tr("Reproducción","Playback"),page=="playback") {open("playback")}
                        MobileTabletNavRP283("link",tr("Add-ons y fuentes","Add-ons and sources"),page=="addons") {open("addons")}
                        if(!state.kidsMode && !state.easyModeRP79) MobileTabletNavRP283("download",tr("Descargas","Downloads"),page=="offline") {open("offline")}
                        MobileTabletNavRP283("brush","Theme Studio",page=="themes") {open("themes")}
                        MobileTabletNavRP283("globe",tr("Idioma","Language"),page=="language") {open("language")}
                        MobileTabletNavRP283("text",tr("Tamaño del texto","Text size"),page=="text") {open("text")}
                        MobileTabletNavRP283("leaf",tr("Inicio","Startup"),page=="start") {open("start")}
                        MobileTabletNavRP283("refresh",tr("Mantenimiento","Maintenance"),page=="care") {open("care")}
                    }
                }
            }
            Spacer(Modifier.width(if(width>=340.dp) 36.dp else 12.dp))
            Box(Modifier.weight(1f).fillMaxHeight().padding(top=if(width>=340.dp) 54.dp else 10.dp)) {CompositionLocalProvider(LocalMobilePaneRP281 provides true) {key(page) {Box(Modifier.fillMaxSize().arriveRP285(page,18.dp,first=true)) {
                when(page) {
                    "playback"->playback()
                    "addons"->MobileAddonsRP278(state,{sheet("torbox")}) {}
                    "themes"->MobileThemesRP278(state) {}
                    "offline"->MobileOfflineSettingsRP291(state) {}
                    "account"->MobileSubPageRP278(state,if(signIn) tr("Iniciar sesión","Sign in") else tr("Cuenta","Account"),{}) {item("account") {
                        if(signIn) {
                            if(state.sessionNeedsSignIn) MobileNoteRP276(tr("Vuelve a iniciar sesión","Sign in again"),Modifier.padding(horizontal=20.dp))
                            login()
                        } else {
                            MobileNoteRP276(state.session?.email.orEmpty(),Modifier.padding(horizontal=20.dp))
                            MobileSettingRP278(tr("Sincronizar cuenta","Sync account"),"refresh") {state.launch {state.syncFromCloud();state.saveSettingsNowRP83()}}
                            MobileLineRP277(Modifier.padding(horizontal=20.dp))
                            // Asks first, in the same sheet as on a phone.
                            MobileSettingRP278(tr("Cerrar sesión","Sign out"),"logout") {sheet("account")}
                        }
                    }}
                    "passport"->MobileSubPageRP278(state,tr("Pasaporte BruniO","BruniO Passport"),{}) {item("passport") {Column(Modifier.widthIn(max=640.dp).padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        MobileNoteRP276(tr("En la TV abre Ajustes → Cuenta → Pasaporte BruniO. Escanea el QR con la cámara de tu tableta e inicia sesión con esta misma cuenta.","On the TV, open Settings → Account → BruniO Passport. Scan the QR with your tablet camera and sign in with this same account."))
                        MobileNoteRP276(tr("La TV recupera tus add-ons guardados y tu progreso. Cierra sesión cuando termines en una TV prestada.","The TV restores your saved add-ons and progress. Sign out when you finish using a borrowed TV."))
                    }}}
                    "language"->MobileSubPageRP278(state,tr("Idioma","Language"),{}) {item("languages") {
                        AppLanguagesRP148.choices.forEach {(code,label)->MobileChoiceRP279(label,selected=code==state.interfaceLanguage) {state.launch {state.setInterfaceLanguage(code)}};MobileLineRP277(Modifier.padding(horizontal=20.dp))}
                    }}
                    "text"->MobileSubPageRP278(state,tr("Tamaño del texto","Text size"),{}) {item("sizes") {
                        val sizes=listOf(1f,1.15f,1.25f)
                        sizes.forEach {size->MobileChoiceRP279(MobileProfileFormatRP278.text(size),selected=size==sizes.lastOrNull {it<=MobileUiPrefsRP133.scale}) {MobileUiPrefsRP133.save(context,state.localExtrasScope(),size)};MobileLineRP277(Modifier.padding(horizontal=20.dp))}
                    }}
                    "start"->MobileSubPageRP278(state,tr("Inicio","Startup"),{}) {item("start") {
                        MobileSettingRP278(tr("Personalizar Home","Customize Home"),"tune") {sheet("home-studio")}
                        MobileSettingRP278(tr("Recordar último perfil","Remember last profile"),detail=tr("Al abrir BruniO, entra directamente al último perfil que usaste.","Open BruniO directly in the last profile you used."),on=state.rememberLastProfile) {state.setRememberProfile(!state.rememberLastProfile)}
                        MobileLineRP277(Modifier.padding(horizontal=20.dp))
                    }}
                    else->MobileSubPageRP278(state,tr("Mantenimiento","Maintenance"),{}) {item("care") {
                        MobileSettingRP278(tr("Buscar actualizaciones","Check updates"),"refresh") {update(false)}
                        MobileSettingRP278(tr("Actualizar versión beta","Update Beta Version"),"refresh") {update(true)}
                        MobileLineRP277(Modifier.padding(horizontal=20.dp))
                        MobileSettingRP278(tr("Limpiar caché de imágenes","Clear artwork cache"),"trash") {state.launch {state.clearCache()}}
                        MobileLineRP277(Modifier.padding(horizontal=20.dp))
                        MobileSettingRP278(tr("Actualizar canales","Refresh channels"),"live") {state.launch {withContext(Dispatchers.IO) {FinalCatalogRP97.refresh()}}}
                        MobileNoteRP276("BruniO Mobile · "+BuildConfig.VERSION_NAME,Modifier.padding(horizontal=20.dp,vertical=10.dp))
                    }}
                }
            }}}}
        }
    }
}

/** [on] is null for an entry that opens something instead of a page. */
@Composable
private fun MobileTabletNavRP283(icon:String,label:String,on:Boolean?,click:()->Unit) {
    val tint by animateColorAsState(if(on==true) MobileLookRP274.dark else Color.White,tween(200),label="entry")
    val fill by animateColorAsState(if(on==true) Color.White else Color.White.copy(alpha=0f),tween(200),label="entry")
    Row(Modifier.fillMaxWidth().heightIn(min=52.dp).clip(CircleShape).background(fill)
        .then(if(on==null) Modifier.clickable(role=Role.Button,onClick=click) else Modifier.selectable(selected=on,role=Role.Tab,onClick=click)).padding(horizontal=20.dp,vertical=6.dp),
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)) {
        MobileGlyphRP274(icon,tint=tint)
        Text(label,color=tint,fontSize=16.sp,lineHeight=20.sp,fontWeight=if(on==true) FontWeight.SemiBold else FontWeight.Medium,letterSpacing=(-.01).em,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.weight(1f))
    }
}

/** "Who's watching?" centered on the screen, however many profiles there are. */
@Composable
internal fun MobileTabletProfilesRP283(state:AppState,managing:Boolean,manage:()->Unit,create:()->Unit,choose:(Profile)->Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal+WindowInsetsSides.Top)).padding(horizontal=mobileGutterRP281())) {
        val height=maxHeight
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min=height).padding(top=80.dp,bottom=mobileBottomRP278()),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally) {
            Text(if(managing) tr("Elige qué perfil editar","Choose a profile to edit") else tr("¿Quién va a ver?","Who's watching?"),color=Color.White,fontSize=46.sp,lineHeight=52.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.04).em,textAlign=TextAlign.Center,
                modifier=Modifier.padding(horizontal=20.dp).padding(bottom=36.dp).semantics {heading()})
            FlowRow(horizontalArrangement=Arrangement.spacedBy(24.dp,Alignment.CenterHorizontally),verticalArrangement=Arrangement.spacedBy(26.dp)) {
                state.profiles.forEach {profile->Box(Modifier.width(172.dp),contentAlignment=Alignment.TopCenter) {
                    ProfileTileRP278(profile.name,profile.id==state.activeProfile.id,{choose(profile)},148.dp) {
                        ProfileAvatar(profile,Modifier.fillMaxSize(),cornerRadius=80.dp)
                        if(managing) Box(Modifier.fillMaxSize().clip(CircleShape).background(Color.Black.copy(alpha=.55f)),contentAlignment=Alignment.Center) {MobileGlyphRP274("edit",size=32.dp)}
                    }
                }}
                Box(Modifier.width(172.dp),contentAlignment=Alignment.TopCenter) {ProfileTileRP278(tr("Agregar perfil","Add profile"),false,create,148.dp) {
                    Box(Modifier.fillMaxSize().clip(CircleShape).background(MobileLookRP274.glass),contentAlignment=Alignment.Center) {MobileGlyphRP274("plus",size=34.dp)}
                }}
            }
        }
        MobileHeaderRP278(state,"",{state.screen=Screen.HOME}) {MobileRowActionRP278(if(managing) tr("Listo","Done") else tr("Editar","Edit"),click=manage)}
    }
}
