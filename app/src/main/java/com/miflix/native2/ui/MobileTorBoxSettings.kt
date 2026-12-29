package com.miflix.native2.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.miflix.native2.data.MobileTorBoxAccount
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
internal fun MobileTorBoxSettings(state:AppState,close:()->Unit) {
    val context=LocalContext.current
    val owner=state.session?.userId
    val scope=rememberCoroutineScope()
    var key by remember(owner) {mutableStateOf("")}
    var mode by remember(owner) {mutableStateOf("settings")}
    var device by remember(owner) {mutableStateOf<MobileTorBoxAccount.DeviceCode?>(null)}
    var busy by remember(owner) {mutableStateOf(false)}
    var message by remember(owner) {mutableStateOf("")}
    fun report() {message=tr("No se pudo conectar con TorBox. Inténtalo de nuevo.","Unable to connect to TorBox. Please try again.")}
    LaunchedEffect(device,owner) {
        val code=device ?: return@LaunchedEffect
        val account=owner ?: return@LaunchedEffect
        try {
            while(System.currentTimeMillis()<code.expiresAtMs && state.session?.userId==account) {
                delay(code.intervalMs)
                when(state.pollMobileTorBoxAuthorization(account,code)) {
                    true -> {message=tr("Cuenta conectada","Account connected");device=null;return@LaunchedEffect}
                    false -> {report();device=null;return@LaunchedEffect}
                    null -> Unit
                }
            }
            message=tr("Código vencido. Solicita otro.","Code expired. Request a new one.");device=null
        } catch(e:CancellationException) {throw e}
        catch(_:Exception) {report();device=null}
    }
    if(mode=="library" && owner!=null) {
        MobileTorBoxLibrary(state,owner) {mode="settings"}
        return
    }
    MobileSheetRP133("BruniO + TorBox",close) {
        Text(if(state.nativeSourceConfigured) tr("Cuenta vinculada","Account linked") else tr("Cuenta sin vincular","Account not linked"),color=MobileTintRP133,fontWeight=FontWeight.Bold)
        if(state.nativeSourceEnabled) Text(tr("Native primero · Instant Play. RenTV / Mandanguita es la única alternativa; todos los demás complementos se pausan.","Native first · Instant Play. RenTV / Mandanguita is the only fallback; all other add-ons are paused."),color=Muted,fontSize=14.sp)
        device?.let {code->
            Text(tr("Autoriza BruniO con este código:","Authorize BruniO using this code:"),color=Muted)
            Text(code.code,color=Color.White,fontSize=30.sp,fontWeight=FontWeight.Bold)
            MobileButtonRP133(tr("Abrir TorBox","Open TorBox"),"link",Modifier.fillMaxWidth(),selected=true) {
                runCatching {context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(code.verificationUrl)))}.onFailure {report()}
            }
            Text(tr("Esperando autorización…","Waiting for authorization…"),color=Muted)
            MobileButtonRP133(tr("Cancelar","Cancel"),"close",Modifier.fillMaxWidth()) {device=null}
        }
        if(device==null && owner!=null) {
            MobileButtonRP133(tr("Vincular cuenta con código","Link account with code"),"link",Modifier.fillMaxWidth(),selected=true,enabled=!busy && !state.nativeSourceSaving && !state.nativeCloudBusyRP295) {
                busy=true;message=""
                scope.launch {
                    try {device=state.startMobileTorBoxAuthorization(owner)}
                    catch(e:CancellationException) {throw e}
                    catch(_:Exception) {report()} finally {busy=false}
                }
            }
            MobileFieldRP133(key,{key=it},"API key",password=true)
            MobileButtonRP133(tr("Guardar y activar","Save and enable"),"check",Modifier.fillMaxWidth(),enabled=key.isNotBlank() && !busy && !state.nativeSourceSaving && !state.nativeCloudBusyRP295) {
                val value=key;key="";busy=true;message=""
                scope.launch {try {state.saveNativeSourceKey(value,true,false);message=tr("Cuenta conectada","Account connected")}
                    catch(e:CancellationException) {throw e} catch(_:Exception) {report()} finally {busy=false}}
            }
        }
        if(owner==null) Text(tr("Inicia sesión en BruniO primero.","Sign in to BruniO first."),color=Muted)
        if(owner!=null && state.nativeSourceConfigured && device==null) {
            MobileButtonRP133(if(state.nativeSourceEnabled) tr("Desactivar motor nativo","Disable native engine") else tr("Activar motor nativo","Enable native engine"),modifier=Modifier.fillMaxWidth(),enabled=!busy && !state.nativeCloudBusyRP295) {state.toggleNativeSources()}
            MobileButtonRP133(tr("Biblioteca personal","My cloud library"),"list",Modifier.fillMaxWidth(),enabled=!busy) {mode="library"}
            if(!state.nativeCloudLinkedRP295) {
                Text(tr("Guarda una copia cifrada de la clave en tu cuenta BruniO para conectarte en otros dispositivos.","Save an encrypted copy of the key to your BruniO account to connect on other devices."),color=Muted,fontSize=13.sp)
                MobileButtonRP133(tr("Sincronizar TorBox con mi cuenta","Sync TorBox with my account"),"refresh",Modifier.fillMaxWidth(),enabled=!busy && !state.nativeCloudBusyRP295) {state.syncNativeAccountRP295()}
            } else Text(tr("Sincronización de cuenta activa","Account sync is active"),color=MobileTintRP133)
            MobileButtonRP133(tr("Desvincular cuenta","Disconnect account"),"close",Modifier.fillMaxWidth(),enabled=!busy && !state.nativeCloudBusyRP295) {state.clearNativeSourceKey();message=""}
        }
        if(state.nativeCloudStatusRP295.isNotBlank()) Text(state.nativeCloudStatusRP295,color=Muted,fontSize=13.sp)
        if(message.isNotBlank()) Text(message,color=Muted,fontSize=13.sp)
    }
}

@Composable
private fun MobileTorBoxLibrary(state:AppState,owner:String,close:()->Unit) {
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    var kind by remember {mutableStateOf(MobileTorBoxAccount.Kind.TORRENTS)}
    var rows by remember(kind) {mutableStateOf<List<MobileTorBoxAccount.CloudFile>>(emptyList())}
    var next by remember(kind) {mutableStateOf<Int?>(0)}
    var load by remember(kind) {mutableIntStateOf(0)}
    var busy by remember(kind) {mutableStateOf(true)}
    var opening by remember(kind) {mutableStateOf(false)}
    var message by remember(kind) {mutableStateOf("")}
    LaunchedEffect(kind,load,owner) {
        val offset=next ?: return@LaunchedEffect
        busy=true;message=""
        try {
            val page=state.mobileTorBoxLibrary(owner,kind,offset)
            rows=(rows+page.files).distinctBy {it.parentId to it.fileId};next=page.nextOffset
        } catch(e:CancellationException) {throw e}
        catch(_:Exception) {message=tr("No se pudo cargar la biblioteca.","Unable to load the library.")}
        finally {busy=false}
    }
    MobileSheetRP133(tr("Biblioteca TorBox","TorBox library"),close) {
        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
            MobileTorBoxAccount.Kind.entries.forEach {type->
                MobileButtonRP133(when(type) {MobileTorBoxAccount.Kind.TORRENTS->"Torrents";MobileTorBoxAccount.Kind.USENET->"Usenet";MobileTorBoxAccount.Kind.WEB->"Web"},modifier=Modifier.weight(1f),selected=kind==type,enabled=!opening) {kind=type}
            }
        }
        Text(tr("Archivos de video de tu cuenta. Se abrirán en un reproductor externo compatible.","Video files from your account. Opens in a compatible external player."),color=Muted,fontSize=12.sp)
        if(message.isNotBlank()) Text(message,color=Muted)
        if(busy) Text(tr("Cargando…","Loading…"),color=Muted)
        if(!busy && rows.isEmpty() && message.isBlank()) Text(tr("No hay videos disponibles en esta página.","No videos available on this page."),color=Muted)
        LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            items(rows,key={"${it.parentId}:${it.fileId}"}) {file->
                Column(Modifier.fillMaxWidth().mobileGlassRP133().padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    Text(file.name,color=Color.White,maxLines=3)
                    Text(String.format(java.util.Locale.US,"%.2f GB",file.size/1_000_000_000.0),color=Muted,fontSize=12.sp)
                    MobileButtonRP133(tr("Abrir reproductor","Open player"),"play",Modifier.fillMaxWidth(),enabled=!opening) {
                        opening=true
                        scope.launch {
                            try {
                                val link=state.mobileTorBoxFileUrl(owner,file)
                                if(state.session?.userId==owner && !state.kidsMode && !state.easyModeRP79) {
                                    val view=Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(link),"video/*")
                                    context.startActivity(Intent.createChooser(view,tr("Elige un reproductor","Choose a player")))
                                }
                            } catch(e:CancellationException) {throw e}
                            catch(_:Exception) {Toast.makeText(context,tr("No se pudo abrir el archivo.","Unable to open file."),Toast.LENGTH_LONG).show()}
                            finally {opening=false}
                        }
                    }
                }
            }
            if(!busy && next!=null) item {MobileButtonRP133(if(message.isNotBlank()) tr("Reintentar","Retry") else tr("Cargar más","Load more"),"refresh",Modifier.fillMaxWidth()) {load++}}
        }
    }
}
