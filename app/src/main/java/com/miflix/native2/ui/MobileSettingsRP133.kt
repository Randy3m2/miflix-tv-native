package com.miflix.native2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.tv.material3.Text
import com.miflix.native2.BuildConfig
import com.miflix.native2.R
import com.miflix.native2.data.*
import com.miflix.native2.model.*
import kotlinx.coroutines.*

internal object MobileUiPrefsRP133 {
    var scale by mutableFloatStateOf(1f)
    fun load(context:android.content.Context,owner:String) {scale=context.getSharedPreferences("brunio_mobile",0).getFloat("font:$owner",1f).coerceIn(1f,1.25f)}
    fun save(context:android.content.Context,owner:String,value:Float) {scale=value;context.getSharedPreferences("brunio_mobile",0).edit().putFloat("font:$owner",value).apply()}
}

/** Profile page: who is watching on top, then every setting as a plain row. Long groups open their own page. */
@Composable
internal fun MobileSettingsRP133(state:AppState,remote:()->Unit) {
    val context=LocalContext.current
    var page by remember {mutableStateOf("")}
    var sheet by remember {mutableStateOf<String?>(null)}
    var email by remember {mutableStateOf("")}
    var password by remember {mutableStateOf("")}
    var key by remember {mutableStateOf("")}
    var update by remember {mutableStateOf(false)}
    val list=rememberLazyListState()
    val langs=MobileProfileFormatRP278.languages
    if(update) MobileUpdateRP133(state) {update=false}
    if(sheet in listOf("interface","audio","secondary","subtitles","size","text")) MobileSheetRP274(when(sheet) {
        "size"->tr("Límite por archivo","File size limit");"text"->tr("Tamaño del texto","Text size");"audio"->tr("Audio principal","Primary audio")
        "secondary"->tr("Audio secundario","Secondary audio");"subtitles"->tr("Subtítulos","Subtitles");else->tr("Idioma","Language")},{sheet=null}) {
        val choices=when(sheet) {
            "interface"->AppLanguagesRP148.choices
            "secondary"->listOf("" to tr("Desactivado","Off"))+langs.filter {it.first!=state.audioLanguage}
            "subtitles"->listOf("off" to tr("Desactivados","Off"))+langs
            "size"->listOf(0,1,2,4,8,15,30).map {it.toString() to MobileProfileFormatRP278.size(it.toDouble())}
            "text"->listOf(1f,1.15f,1.25f).map {it.toString() to MobileProfileFormatRP278.text(it)}
            else->listOf("" to tr("Automático","Auto"))+langs
        }
        val chosen=when(sheet) {
            "interface"->state.interfaceLanguage
            "secondary"->state.secondaryAudioLanguageRP62
            "subtitles"->state.subtitleLanguage
            "size"->choices.firstOrNull {it.first.toDouble()==state.streamSizeLimitGb}?.first
            "text"->choices.lastOrNull {it.first.toFloat()<=MobileUiPrefsRP133.scale}?.first
            else->state.audioLanguage
        }
        choices.forEach {(value,label)->MobileSheetRowRP274(label,if(value==chosen) "check" else null) {
            when(sheet) {
                "interface"->state.launch {state.setInterfaceLanguage(value)}
                "audio"->state.savePlaybackPreferences(value,state.subtitleLanguage,state.autoplayNext)
                "secondary"->state.saveSecondaryAudioRP62(value)
                "subtitles"->state.savePlaybackPreferences(state.audioLanguage,value,state.autoplayNext)
                "size"->state.saveStreamSizeLimit(value.toDouble())
                "text"->MobileUiPrefsRP133.save(context,state.localExtrasScope(),value.toFloat())
            };sheet=null
        }}
    }
    if(sheet=="passport") MobileSheetRP274(tr("Pasaporte BruniO","BruniO Passport"),{sheet=null}) {
        Column(Modifier.padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            MobileNoteRP276(tr("En la TV abre Ajustes → Cuenta → Pasaporte BruniO. Escanea el QR con la cámara de ${if(mobileTabletRP280()) "tu tableta" else "tu celular"} e inicia sesión con esta misma cuenta.","On the TV, open Settings → Account → BruniO Passport. Scan the QR with your ${if(mobileTabletRP280()) "tablet" else "phone"} camera and sign in with this same account."))
            MobileNoteRP276(tr("La TV recupera tus add-ons guardados y tu progreso. Cierra sesión cuando termines en una TV prestada.","The TV restores your saved add-ons and progress. Sign out when you finish using a borrowed TV."))
        }
    }
    if(sheet=="account") MobileSheetRP274(tr("Cuenta","Account"),{sheet=null}) {
        MobileNoteRP276(state.session?.email.orEmpty(),Modifier.padding(horizontal=20.dp))
        MobileSheetRowRP274(tr("Sincronizar cuenta","Sync account"),"refresh") {sheet=null;state.launch {state.syncFromCloud();state.saveSettingsNowRP83()}}
        MobileSheetRowRP274(tr("Cerrar sesión","Sign out"),"logout") {sheet=null;state.signOut()}
    }
    if(sheet=="torbox") MobileSheetRP274("BruniO + TorBox",{sheet=null;key=""}) {
        Column(Modifier.padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            MobileNoteRP276(tr("La clave se guarda con tu configuración existente. No la compartas.","Your key uses the existing secure settings flow. Do not share it."))
            MobileFieldRP278(key,{key=it},"API key",password=true)
            MobilePillRP274(tr("Guardar y activar","Save and enable"),Modifier.fillMaxWidth(),enabled=key.isNotBlank()) {val value=key;key="";sheet=null;state.launch {state.saveNativeSourceKey(value,true,false)}}
            MobilePillRP274(if(state.nativeSourceEnabled) tr("Desactivar","Disable") else tr("Activar","Enable"),Modifier.fillMaxWidth(),primary=false) {state.toggleNativeSources()}
        }
    }
    val signIn=state.session==null || state.sessionNeedsSignIn
    fun login() {if(email.isBlank() || password.isBlank()) return;val pass=password;password="";state.launch {state.login(email.trim(),pass)}}
    val loginForm:@Composable ()->Unit={Column(Modifier.widthIn(max=560.dp).padding(horizontal=20.dp).padding(bottom=16.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        MobileFieldRP278(email,{email=it},tr("Correo electrónico","Email"),keyboard=KeyboardType.Email,action=ImeAction.Next)
        MobileFieldRP278(password,{password=it},tr("Contraseña","Password"),password=true) {login()}
        MobilePillRP274(tr("Iniciar sesión","Sign in"),Modifier.fillMaxWidth(),enabled=email.isNotBlank() && password.isNotBlank()) {login()}
    }}
    val playback:@Composable (()->Unit)->Unit={back->MobileSubPageRP278(state,tr("Reproducción","Playback"),back) {
            item("languages") {
                MobileSettingRP278(tr("Audio principal","Primary audio"),value=MobileProfileFormatRP278.language(state.audioLanguage)) {sheet="audio"}
                MobileSettingRP278(tr("Audio secundario","Secondary audio"),value=if(state.secondaryAudioLanguageRP62.isBlank()) tr("Desactivado","Off") else MobileProfileFormatRP278.language(state.secondaryAudioLanguageRP62)) {sheet="secondary"}
                MobileSettingRP278(tr("Subtítulos","Subtitles"),value=if(state.subtitleLanguage=="off") tr("Desactivados","Off") else MobileProfileFormatRP278.language(state.subtitleLanguage)) {sheet="subtitles"}
                MobileSettingRP278(if(mobileTabletRP280()) tr("Límite de reproducción de la tableta","Tablet playback size limit") else tr("Límite de reproducción del celular","Phone playback size limit"),value=MobileProfileFormatRP278.size(state.streamSizeLimitGb)) {sheet="size"}
                MobileDividerRP278()
            }
            item("switches") {
                MobileSettingRP278(tr("Siguiente episodio","Next episode"),detail=tr("Empieza solo al terminar el anterior.","Starts by itself when the last one ends."),on=state.autoplayNext) {state.savePlaybackPreferences(state.audioLanguage,state.subtitleLanguage,!state.autoplayNext)}
                MobileSettingRP278(tr("Probar otra fuente si falla","Try next source on failure"),on=state.autoplayNextLink) {state.saveAutoplayNextLink(!state.autoplayNextLink)}
                MobileSettingRP278(tr("Precarga en detalles","Preload in details"),on=state.sourcePrefetchEnabledRP90) {state.saveSourcePrefetchRP90(!state.sourcePrefetchEnabledRP90)}
                MobileSettingRP278(tr("Avisos de contenido","Content warnings"),on=state.contentWarningsRP31) {state.saveContentWarningsRP31(!state.contentWarningsRP31)}
            }
        }}
    if(mobileSplitRP281()) {
        MobileTabletSettingsRP283(state,signIn,remote,loginForm,{playback {}},{sheet=it}) {update=true;state.launch {state.checkForUpdates()}}
        return
    }
    when(page) {
        "playback"->{playback {page=""};return}
        "addons"->{MobileAddonsRP278(state,{sheet="torbox"}) {page=""};return}
        "themes"->{MobileThemesRP278(state) {page=""};return}
    }
    val gutter=mobileGutterRP281()
    Box(Modifier.fillMaxSize().imePadding()) {
        MobileAmbientRP274(null)
        LazyColumn(Modifier.fillMaxSize().padding(horizontal=gutter),state=list,contentPadding=PaddingValues(bottom=mobileBottomRP278())) {
            item("header") {Box(Modifier.fillMaxWidth()) {
                Box(Modifier.matchParentSize().bleedRP281(gutter)) {MobileSceneRP278(R.drawable.brunio_profile_landscape,Modifier.fillMaxSize())}
                Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top+WindowInsetsSides.Horizontal))) {
                    MobileHeaderRP278(state,"",{state.screen=Screen.HOME}) {
                        if(!state.kidsMode && !state.easyModeRP79) MobileGlyphButtonRP274("bell",tr("Notificaciones","Notifications")) {state.screen=Screen.NOTIFICATIONS}
                    }
                    Spacer(Modifier.height(mobileSceneGapRP278(if(signIn) .12f else .19f)))
                    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal=20.dp)) {
                        val wide=maxWidth/LocalDensity.current.fontScale>=330.dp
                        val name:@Composable (Modifier)->Unit={modifier->Column(modifier) {
                            Text(state.activeProfile.name,color=Color.White,fontSize=32.sp,lineHeight=38.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.semantics {heading()})
                            Text(when {state.session==null->tr("Sin iniciar sesión","Not signed in");state.sessionNeedsSignIn->tr("Vuelve a iniciar sesión","Sign in again");else->tr("Cuenta conectada","Account connected")},color=MobileLookRP274.ink,fontSize=15.sp)
                        }}
                        if(wide) Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {name(Modifier.weight(1f));MobilePillRP274(tr("Cambiar perfil","Switch profile"),primary=false) {state.screen=Screen.PROFILES}}
                        else Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {name(Modifier);MobilePillRP274(tr("Cambiar perfil","Switch profile"),Modifier.fillMaxWidth(),primary=false) {state.screen=Screen.PROFILES}}
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }}
            if(signIn) item("sign-in") {loginForm()}
            item("tv") {
                if(!state.kidsMode && !state.easyModeRP79) MobileSettingRP278(tr("Control remoto TV","TV remote"),"remote",click=remote)
                MobileSettingRP278(tr("Acceso a otra TV por QR","Access another TV by QR"),"qr") {sheet="passport"}
                MobileDividerRP278()
            }
            item("groups") {
                if(!signIn) MobileSettingRP278(tr("Cuenta","Account"),"person") {sheet="account"}
                MobileSettingRP278(tr("Reproducción","Playback"),"play") {page="playback"}
                MobileSettingRP278(tr("Add-ons y fuentes","Add-ons and sources"),"link") {page="addons"}
                MobileSettingRP278("Theme Studio","brush",value=ThemeStudioRP173.presets.firstOrNull {it.id==ThemeRuntimeRP177.id && it.id!="default"}?.title) {page="themes"}
                MobileSettingRP278(tr("Idioma","Language"),"globe",value=AppLanguagesRP148.label(state.interfaceLanguage)) {sheet="interface"}
                MobileSettingRP278(tr("Tamaño del texto","Text size"),"text",value=MobileProfileFormatRP278.text(MobileUiPrefsRP133.scale)) {sheet="text"}
                MobileDividerRP278()
            }
            item("switches") {
                MobileSettingRP278(tr("Recordar último perfil","Remember last profile"),"clock",tr("Al abrir BruniO, entra directamente al último perfil que usaste.","Open BruniO directly in the last profile you used."),on=state.rememberLastProfile) {state.setRememberProfile(!state.rememberLastProfile)}
                MobileSettingRP278(tr("Modo fácil","Easy mode"),"leaf",tr("Para salir, mantén el logo 15 segundos.","To leave it, hold the logo for 15 seconds."),on=state.easyModeRP79) {state.launch {state.setEasyModeRP79(!state.easyModeRP79)}}
                MobileDividerRP278()
            }
            item("care") {
                MobileSettingRP278(tr("Limpiar caché de imágenes","Clear artwork cache"),"trash") {state.launch {state.clearCache()}}
                MobileSettingRP278(tr("Actualizar canales","Refresh channels"),"live") {state.launch {withContext(Dispatchers.IO) {FinalCatalogRP97.refresh()}}}
                MobileSettingRP278(tr("Buscar actualizaciones","Check updates"),"refresh") {update=true;state.launch {state.checkForUpdates()}}
                MobileNoteRP276("BruniO Mobile · "+BuildConfig.VERSION_NAME,Modifier.padding(horizontal=20.dp,vertical=10.dp))
            }
        }
    }
}

@Composable
internal fun MobileProfilesRP133(state:AppState) {
    var editing by remember {mutableStateOf<Profile?>(null)}
    var deleting by remember {mutableStateOf<Profile?>(null)}
    var creating by remember {mutableStateOf(false)}
    var managing by remember {mutableStateOf(false)}
    deleting?.let {profile->MobileSheetRP274(tr("Eliminar perfil","Delete profile"),{deleting=null}) {
        MobileNoteRP276(tr("¿Eliminar el perfil ","Delete profile ")+profile.name+"?",Modifier.padding(horizontal=20.dp))
        MobileSheetRowRP274(tr("Confirmar eliminación","Confirm deletion"),"trash") {deleting=null;editing=null;state.launch {state.deleteProfile(profile)}}
    }}
    if(creating || editing!=null) {
        key(editing?.id) {MobileProfileEditorRP278(state,editing,{deleting=it}) {creating=false;editing=null}}
        return
    }
    Box(Modifier.fillMaxSize()) {
        ProfileArtworkBackdropRP63(state)
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha=.45f)))
        if(mobileTabletRP280()) MobileTabletProfilesRP283(state,managing,{managing=!managing},{creating=true}) {profile->if(managing) editing=profile else state.launch {state.selectProfile(profile)}}
        else LazyVerticalGrid(GridCells.Adaptive(140.dp),Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),contentPadding=PaddingValues(bottom=mobileBottomRP278()),verticalArrangement=Arrangement.spacedBy(26.dp)) {
            item("header",span={GridItemSpan(maxLineSpan)}) {Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {
                MobileHeaderRP278(state,"",{state.screen=Screen.HOME}) {MobileRowActionRP278(if(managing) tr("Listo","Done") else tr("Editar","Edit")) {managing=!managing}}
                Text(if(managing) tr("Elige qué perfil editar","Choose a profile to edit") else tr("¿Quién va a ver?","Who's watching?"),color=Color.White,fontSize=30.sp,lineHeight=36.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,textAlign=TextAlign.Center,
                    modifier=Modifier.fillMaxWidth().padding(horizontal=20.dp).padding(top=mobileSceneGapRP278(.06f),bottom=10.dp).semantics {heading()})
            }}
            items(state.profiles,key={it.id}) {profile->
                val active=profile.id==state.activeProfile.id
                ProfileTileRP278(profile.name,active,{if(managing) editing=profile else state.launch {state.selectProfile(profile)}}) {
                    ProfileAvatar(profile,Modifier.fillMaxSize(),cornerRadius=60.dp)
                    if(managing) Box(Modifier.fillMaxSize().clip(CircleShape).background(Color.Black.copy(alpha=.55f)),contentAlignment=Alignment.Center) {MobileGlyphRP274("edit",size=28.dp)}
                }
            }
            item("add") {ProfileTileRP278(tr("Agregar perfil","Add profile"),false,{creating=true}) {
                Box(Modifier.fillMaxSize().clip(CircleShape).background(MobileLookRP274.glass),contentAlignment=Alignment.Center) {MobileGlyphRP274("plus",size=30.dp)}
            }}
        }
    }
}

@Composable
internal fun ProfileTileRP278(name:String,active:Boolean,click:()->Unit,size:Dp=108.dp,face:@Composable BoxScope.()->Unit) {
    Column(Modifier.clip(RoundedCornerShape(20.dp)).clickable(role=Role.Button,onClick=click).padding(8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(size).then(if(active) Modifier.border(2.dp,Color.White,CircleShape) else Modifier).padding(6.dp),content=face)
        Text(name,color=Color.White,fontSize=16.sp,lineHeight=21.sp,fontWeight=if(active) FontWeight.SemiBold else FontWeight.Medium,textAlign=TextAlign.Center,maxLines=2,overflow=TextOverflow.Ellipsis)
    }
}