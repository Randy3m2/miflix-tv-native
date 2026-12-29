package com.miflix.native2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Text
import com.miflix.native2.data.MobileTorBoxAccount
import com.miflix.native2.data.TorBoxFilesRP298
import com.miflix.native2.model.PartyRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Everything about the person's TorBox account on the TV: connect, library, preferences, sync and disconnect. */
@Composable
internal fun TvTorBoxRP298(state:AppState) {
    val owner=state.session?.userId
    val scope=rememberCoroutineScope()
    var device by remember(owner) {mutableStateOf<MobileTorBoxAccount.DeviceCode?>(null)}
    var manual by remember(owner) {mutableStateOf(false)}
    var key by remember(owner,state.activeProfile.id) {mutableStateOf("")}
    var qr by remember(owner,state.activeProfile.id) {mutableStateOf(false)}
    var leaving by remember(owner) {mutableStateOf(false)}
    var busy by remember(owner) {mutableStateOf(false)}
    var message by remember(owner) {mutableStateOf("")}
    val waiting=busy || state.nativeSourceSaving || state.nativeCloudBusyRP295
    val main=remember {FocusRequester()}
    val shelf=remember {FocusRequester()}
    fun problem() {message=tr("No se pudo conectar con TorBox. Inténtalo de nuevo.","Unable to connect to TorBox. Please try again.")}
    fun land(to:FocusRequester=main) {scope.launch {for(attempt in 0 until 8) {withFrameNanos {};if(runCatching {to.requestFocus()}.getOrDefault(false)) break}}}
    fun code() {
        if(waiting || owner==null) return
        busy=true;message=""
        scope.launch {
            try {device=state.startMobileTorBoxAuthorization(owner);manual=false;land()}
            catch(e:CancellationException) {throw e} catch(_:Exception) {problem()} finally {busy=false}
        }
    }
    LaunchedEffect(device,owner) {
        val open=device ?: return@LaunchedEffect
        val account=owner ?: return@LaunchedEffect
        try {
            while(System.currentTimeMillis()<open.expiresAtMs && state.session?.userId==account) {
                delay(open.intervalMs)
                when(state.pollMobileTorBoxAuthorization(account,open)) {
                    true->{message=tr("Cuenta conectada. Ya puedes ver con BruniO + TorBox.","Account connected. You can now watch with BruniO + TorBox.");device=null;land();return@LaunchedEffect}
                    false->{problem();device=null;land();return@LaunchedEffect}
                    null->Unit
                }
            }
            message=tr("Código vencido. Solicita otro.","Code expired. Request a new one.");device=null;land()
        } catch(e:CancellationException) {throw e} catch(_:Exception) {problem();device=null;land()}
    }
    if(state.torBoxLibraryRP298 && owner!=null && state.nativeSourceConfigured) TvTorBoxLibraryRP298(state,owner) {state.torBoxLibraryRP298=false;land(shelf)}
    if(qr) TorBoxKeyQrRP76(state,received={key=it;manual=true},close={qr=false})
    if(leaving) TvSideRP287(tr("¿Desvincular TorBox?","Disconnect TorBox?"),{leaving=false},tr("Se elimina la clave de esta TV y, si estaba sincronizada, de tu cuenta BruniO. Tus archivos de TorBox no cambian.","The key is removed from this TV and, if it was synced, from your BruniO account. Your TorBox files do not change.")) {first->
        TvRowRP287(tr("Cancelar","Cancel"),Modifier.focusRequester(first)) {leaving=false}
        TvRowRP287(tr("Desvincular","Disconnect")) {leaving=false;message="";state.clearNativeSourceKey();land()}
    }
    val linked=state.nativeSourceConfigured
    val arrow:@Composable (Color,Boolean)->Unit={ink,_->TvArrowRP287(ink)}
    SettingsSectionCard {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            TvHeadingRP287(tr("Tu cuenta de TorBox","Your TorBox account"),Modifier.weight(1f))
            Text(if(owner==null) "" else if(!linked) tr("Sin vincular","Not linked") else if(state.nativeSourceEnabled) tr("Activado","On") else tr("En pausa","Paused"),
                color=if(linked && state.nativeSourceEnabled) Color(0xFF7FD6A4) else TvSkinRP287.muted,fontSize=15.sp,fontWeight=FontWeight.SemiBold)
        }
        TvNoteRP287(if(linked) tr("BruniO busca primero en tu cuenta de TorBox y prepara el enlace mientras lees la sinopsis. RenTV / Mandanguita queda como alternativa.","BruniO looks in your TorBox account first and gets the link ready while you read the synopsis. RenTV / Mandanguita is the fallback.")
            else tr("Conecta tu cuenta de TorBox para ver películas y series sin instalar complementos.","Connect your TorBox account to watch movies and series without installing add-ons."))
        val open=device
        if(owner==null) TvRowRP287(tr("Iniciar sesión en BruniO","Sign in to BruniO"),Modifier.focusRequester(main),detail=tr("Hace falta para guardar tu cuenta de TorBox.","Needed to save your TorBox account."),lead={ink,_->MobileGlyphRP274("person",tint=ink,size=20.dp)},end=arrow) {state.assistantSettingsCategoryRP155="account"}
        else if(open!=null) {
            Row(Modifier.fillMaxWidth().padding(vertical=6.dp),horizontalArrangement=Arrangement.spacedBy(24.dp),verticalAlignment=Alignment.CenterVertically) {
                QrCode(open.verificationUrl,168.dp)
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text(tr("Escanea con tu celular o abre ","Scan with your phone or open ")+open.verificationUrl.removePrefix("https://").substringBefore('?'),color=TvLookRP286.ink,fontSize=16.sp,lineHeight=22.sp)
                    Text(open.code,color=Color.White,fontSize=40.sp,lineHeight=46.sp,fontWeight=FontWeight.SemiBold,letterSpacing=.08.em)
                    TvNoteRP287(tr("Escribe este código en TorBox. La TV se conecta sola.","Enter this code in TorBox. The TV connects by itself."))
                }
            }
            TvRowRP287(tr("Cancelar","Cancel"),Modifier.focusRequester(main),lead={ink,_->MobileGlyphRP274("close",tint=ink,size=20.dp)}) {device=null;land()}
        } else {
            if(linked) {
                TvRowRP287(tr("Usar BruniO + TorBox","Use BruniO + TorBox"),Modifier.focusRequester(main),detail=if(state.nativeSourceEnabled) tr("Los demás complementos están en pausa.","Your other add-ons are paused.") else tr("Ahora se usan tus complementos.","Your add-ons are used now."),
                    lead={ink,_->MobileGlyphRP274("play",tint=ink,size=20.dp)},end={_,lit->TvSwitchRP287(state.nativeSourceEnabled,lit)}) {if(!waiting) state.toggleNativeSources()}
                TvRowRP287(tr("Mi biblioteca de TorBox","My TorBox library"),Modifier.focusRequester(shelf),detail=tr("Los videos guardados en tu cuenta. Se ven aquí mismo.","The videos saved in your account. They play right here."),lead={ink,_->MobileGlyphRP274("library",tint=ink,size=20.dp)},end=arrow) {state.torBoxLibraryRP298=true}
            } else TvRowRP287(if(busy) tr("Pidiendo código…","Getting a code…") else tr("Vincular con un código","Link with a code"),Modifier.focusRequester(main),detail=tr("Lo más fácil: escanéalo con tu celular.","The easiest way: scan it with your phone."),lead={ink,_->MobileGlyphRP274("link",tint=ink,size=20.dp)},end=arrow) {code()}
            if(linked) TvRowRP287(if(busy) tr("Pidiendo código…","Getting a code…") else tr("Cambiar de cuenta con un código","Switch account with a code"),lead={ink,_->MobileGlyphRP274("link",tint=ink,size=20.dp)},end=arrow) {code()}
            TvRowRP287(if(linked) tr("Reemplazar la API key","Replace the API key") else tr("Usar una API key","Use an API key"),lead={ink,_->MobileGlyphRP274("edit",tint=ink,size=20.dp)},end={ink,_->MobileGlyphRP274(if(manual) "up" else "down",tint=ink.copy(alpha=.7f),size=17.dp)}) {manual=!manual}
            if(manual) Column(Modifier.padding(horizontal=14.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                NativeTextField(key,{key=it},if(linked) tr("Nueva API key de TorBox","New TorBox API key") else tr("API key de TorBox","TorBox API key"),password=true,modifier=Modifier.fillMaxWidth())
                Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    FocusButton(tr("Pegar desde el celular","Paste from your phone")) {if(!waiting && !state.kidsMode && state.partyRole!=PartyRole.GUEST) qr=true}
                    FocusButton(if(state.nativeSourceSaving) tr("Verificando…","Checking…") else tr("Verificar y guardar","Verify and save"),primary=key.isNotBlank()) {
                        if(!waiting && key.isNotBlank()) {
                            val value=key;busy=true;message=""
                            scope.launch {
                                try {state.saveNativeSourceKey(value,true,false);key="";manual=false;message=tr("Cuenta conectada. Ya puedes ver con BruniO + TorBox.","Account connected. You can now watch with BruniO + TorBox.");land()}
                                catch(e:CancellationException) {throw e} catch(e:Exception) {message=e.message ?: tr("No se pudo verificar la clave.","Could not verify the key.")} finally {busy=false}
                            }
                        }
                    }
                }
                TvNoteRP287(tr("La clave se guarda cifrada en esta TV. Nunca se comparte con amigos.","The key is stored encrypted on this TV. It is never shared with friends."))
            }
        }
        if(message.isNotBlank()) TvNoteRP287(message,Modifier.padding(horizontal=14.dp))
        if(state.nativeCloudStatusRP295.isNotBlank()) TvNoteRP287(state.nativeCloudStatusRP295,Modifier.padding(horizontal=14.dp))
        else if(state.nativeSourceStatus.isNotBlank() && message.isBlank()) TvNoteRP287(state.nativeSourceStatus,Modifier.padding(horizontal=14.dp))
    }
    if(linked && device==null) {
        Spacer(Modifier.height(14.dp))
        SettingsSectionCard {
            TvHeadingRP287(tr("Preferencias de este perfil","This profile's preferences"),Modifier.padding(start=14.dp))
            TvRowRP287(tr("Solo español cuando el audio es español","Spanish only when the audio is Spanish"),detail=tr("Oculta los enlaces que no dicen tener audio en español. Apágalo para permitir otros idiomas.","Hides links that are not labelled with Spanish audio. Turn it off to allow other languages."),
                lead={ink,_->MobileGlyphRP274("globe",tint=ink,size=20.dp)},end={_,lit->TvSwitchRP287(state.nativeSpanishOnlyRP77,lit)}) {state.saveNativeSpanishOnlyRP77(!state.nativeSpanishOnlyRP77)}
            TvRowRP287(tr("Archivos más pequeños primero","Smaller files first"),detail=tr("La mejor calidad siempre va primero. Entre iguales, elige el archivo más ligero.","The best quality always comes first. Among equals, picks the lighter file."),
                lead={ink,_->MobileGlyphRP274("tune",tint=ink,size=20.dp)},end={_,lit->TvSwitchRP287(state.nativeSizeAscendingRP77,lit)}) {state.saveNativeSizeAscendingRP77(!state.nativeSizeAscendingRP77)}
        }
        Spacer(Modifier.height(14.dp))
        SettingsSectionCard {
            TvHeadingRP287(tr("Sincronización","Sync"),Modifier.padding(start=14.dp))
            TvRowRP287(if(state.nativeCloudLinkedRP295) tr("Sincronizado con tu cuenta BruniO","Synced with your BruniO account") else tr("Sincronizar con mi cuenta BruniO","Sync with my BruniO account"),
                detail=if(state.nativeCloudLinkedRP295) tr("TorBox ya aparece en tus otros dispositivos.","TorBox already appears on your other devices.") else tr("Guarda una copia cifrada de la clave para conectarte en otros dispositivos.","Saves an encrypted copy of the key so your other devices connect too."),
                lead={ink,_->MobileGlyphRP274("refresh",tint=ink,size=20.dp)},end={ink,_->if(state.nativeCloudLinkedRP295) MobileGlyphRP274("check",tint=ink,size=18.dp)}) {if(!waiting && !state.nativeCloudLinkedRP295) state.syncNativeAccountRP295()}
            TvRowRP287(tr("Desvincular cuenta","Disconnect account"),lead={ink,_->MobileGlyphRP274("logout",tint=ink,size=20.dp)}) {if(!waiting) leaving=true}
        }
    }
}

/** The person's own videos. OK plays them in BruniO. */
@Composable
internal fun TvTorBoxLibraryRP298(state:AppState,owner:String,close:()->Unit) {
    val scope=rememberCoroutineScope()
    var tab by rememberSaveable {mutableStateOf(MobileTorBoxAccount.Kind.TORRENTS.name)}
    val kind=MobileTorBoxAccount.Kind.valueOf(tab)
    var rows by remember(kind) {mutableStateOf<List<MobileTorBoxAccount.CloudFile>>(emptyList())}
    var next by remember(kind) {mutableStateOf<Int?>(0)}
    var load by remember(kind) {mutableIntStateOf(0)}
    var busy by remember(kind) {mutableStateOf(true)}
    var opening by remember {mutableStateOf<String?>(null)}
    var message by remember(kind) {mutableStateOf("")}
    val first=remember {FocusRequester()}
    LaunchedEffect(kind,load,owner) {
        val offset=next ?: return@LaunchedEffect
        busy=true;message=""
        try {
            val page=state.mobileTorBoxLibrary(owner,kind,offset)
            rows=(rows+page.files).distinctBy {it.parentId to it.fileId};next=page.nextOffset
        } catch(e:CancellationException) {throw e} catch(_:Exception) {message=tr("No se pudo cargar la biblioteca.","Unable to load the library.")} finally {busy=false}
    }
    LaunchedEffect(kind,rows.isNotEmpty()) {if(rows.isNotEmpty()) for(attempt in 0 until 8) {withFrameNanos {};if(runCatching {first.requestFocus()}.getOrDefault(false)) break}}
    Dialog(close,DialogProperties(usePlatformDefaultWidth=false)) {
        BackHandler(onBack=close)
        Column(Modifier.fillMaxSize().background(Color(0xFF0A0A0C)).consumeOpeningPress().padding(horizontal=TvLookRP286.margin).padding(top=30.dp)) {
            TvTitleRP287(tr("Mi biblioteca de TorBox","My TorBox library"),size=32)
            TvTabStripRP287(listOf("TORRENTS" to "Torrents","USENET" to "Usenet","WEB" to "Web"),tab,Modifier.fillMaxWidth().padding(top=10.dp)) {tab=it}
            LazyColumn(Modifier.weight(1f).fillMaxWidth().tvFadeRP287(),contentPadding=PaddingValues(top=10.dp,bottom=56.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                itemsIndexed(rows,key={_,it->"${it.kind}:${it.parentId}:${it.fileId}"}) {index,file->
                    val id="${file.parentId}:${file.fileId}"
                    TvRowRP287(TorBoxFilesRP298.title(file.name),if(index==0) Modifier.focusRequester(first) else Modifier,detail=file.name,detailLines=1,
                        lead={ink,_->Box(Modifier.size(38.dp).background(ink.copy(alpha=.1f),RoundedCornerShape(10.dp)),contentAlignment=Alignment.Center) {MobileGlyphRP274("play",tint=ink,filled=true,size=14.dp)}},
                        end={ink,_->TvValueRP298(if(opening==id) tr("Abriendo…","Opening…") else TorBoxFilesRP298.detail(file.name,file.size),ink)}) {
                        if(opening==null) {
                            opening=id;message=""
                            scope.launch {
                                try {state.playTorBoxFileRP298(owner,file)}
                                catch(e:CancellationException) {throw e} catch(e:Exception) {message=(e as? IllegalStateException)?.message?.takeIf {state.watchParty!=null} ?: tr("No se pudo abrir el archivo.","Unable to open file.")}
                                finally {opening=null}
                            }
                        }
                    }
                }
                if(message.isNotBlank()) item(key="message") {TvNoteRP287(message,Modifier.padding(14.dp))}
                if(busy) item(key="busy") {TvNoteRP287(tr("Cargando…","Loading…"),Modifier.padding(14.dp))}
                else {
                    if(rows.isEmpty() && message.isBlank()) item(key="empty") {TvNoteRP287(tr("No hay videos aquí.","No videos here."),Modifier.padding(14.dp))}
                    if(next!=null) item(key="more") {TvRowRP287(if(message.isNotBlank()) tr("Reintentar","Retry") else tr("Cargar más","Load more"),lead={ink,_->MobileGlyphRP274("refresh",tint=ink,size=20.dp)}) {load++}}
                }
            }
        }
    }
}
