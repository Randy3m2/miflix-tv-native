package com.miflix.native2.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NativeSourcesSettings(state: AppState) {
    var draft by remember(state.session?.userId,state.activeProfile.id) { mutableStateOf("") }
    var showQrRP76 by remember(state.session?.userId,state.activeProfile.id) {mutableStateOf(false)}
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Text(tr("Motor nativo · Experimental y opcional","Native engine · Experimental and optional"),color=Color.White,fontSize=22.sp,fontWeight=tvHeadRP287)
        Text(tr("Busca sin instalar complementos. Usa Knaben y tu propia cuenta TorBox; solo muestra archivos disponibles en caché. Actívalo solo cuando desees probarlo.",
            "Search without installing add-ons. Uses Knaben and your own TorBox account; only shows cached files. Enable it only when you want to try it."),color=Muted,fontSize=14.sp)
        FocusButton(tr("Motor nativo: ","Native engine: ")+if(state.nativeSourceEnabled) tr("Encendido","On") else tr("Apagado","Off"),primary=state.nativeSourceEnabled) {
            if(!state.nativeSourceSaving) state.toggleNativeSources()
        }
        if(state.nativeSourceEnabled) Text(tr("1. BruniO Native · prioridad fija e Instant Play\n2. RenTV / Mandanguita · alternativa\nOtros complementos pausados.","1. BruniO Native · fixed priority and Instant Play\n2. RenTV / Mandanguita · fallback\nOther add-ons paused."),color=Color.White,fontSize=14.sp)
        Text(tr("Preferencias de este perfil","This profile's preferences"),color=Color.White,fontSize=18.sp)
        Text(tr("Se usa el idioma de audio de reproducción, no el de la interfaz. En español: latino primero, luego España, castellano y español sin región.",
            "Uses the Playback audio language, not the interface language. For Spanish: Latino first, then Spain, Castilian and unspecified Spanish."),color=Muted,fontSize=13.sp)
        FocusButton(tr("Solo español cuando el audio es español: ","Spanish only when playback audio is Spanish: ")+if(state.nativeSpanishOnlyRP77) tr("Sí","Yes") else tr("No","No"),modifier=Modifier.fillMaxWidth()) {
            state.saveNativeSpanishOnlyRP77(!state.nativeSpanishOnlyRP77)
        }
        FocusButton(if(state.nativeSizeAscendingRP77) tr("Orden: calidad ↓ · tamaño menor primero","Order: quality ↓ · smaller size first")
            else tr("Orden: calidad ↓ · tamaño mayor primero","Order: quality ↓ · larger size first"),modifier=Modifier.fillMaxWidth()) {
            state.saveNativeSizeAscendingRP77(!state.nativeSizeAscendingRP77)
        }
        Text(tr("El filtro de español usa etiquetas del resultado y del archivo; excluye idioma desconocido y subtítulos sin audio español. No verifica las pistas antes de reproducir. Apágalo si quieres permitir otros idiomas.",
            "The Spanish filter uses release and filename labels; it excludes unknown language and subtitles without Spanish audio. Tracks are not probed before playback. Turn it off to allow other languages."),color=Muted,fontSize=12.sp)
        Text(tr("La clave se guarda cifrada en esta TV. Si activas la sincronización, se guarda también cifrada en tu cuenta BruniO. Nunca se comparte con amigos ni se envía al buscador.",
            "The key is encrypted on this TV. If you enable sync, an encrypted copy is also saved to your BruniO account. It is never shared with friends or sent to the search index."),color=Muted,fontSize=14.sp)
        NativeTextField(draft,{ draft=it },if(state.nativeSourceConfigured) tr("Nueva API key de TorBox · reemplazar","New TorBox API key · replace") else tr("Clave de API de TorBox","TorBox API key"),password=true,modifier=Modifier.fillMaxWidth())
        FlowRow(horizontalArrangement=Arrangement.spacedBy(16.dp),verticalArrangement=Arrangement.spacedBy(14.dp)) {
            FocusButton(tr("Pegar API key por QR local","Paste API key via local QR")) {
                if(!state.nativeSourceSaving && state.session!=null && !state.kidsMode && state.partyRole!=com.miflix.native2.model.PartyRole.GUEST) showQrRP76=true
            }
            FocusButton(if(state.nativeSourceSaving) tr("Verificando…","Checking…") else tr("Verificar y guardar","Verify and save")) {
                if(!state.nativeSourceSaving) state.launch { state.socialAction { state.saveNativeSourceKey(draft);draft="" } }
            }
            if(state.nativeSourceConfigured) FocusButton(tr("Eliminar clave y apagar","Remove key and disable")) { if(!state.nativeSourceSaving) state.clearNativeSourceKey() }
        }
        if(state.nativeSourceConfigured && !state.nativeCloudLinkedRP295) FocusButton(tr("Sincronizar TorBox con mi cuenta","Sync TorBox with my account")) {
            if(!state.nativeCloudBusyRP295) state.syncNativeAccountRP295()
        }
        if(state.nativeCloudLinkedRP295) Text(tr("Sincronización de cuenta activa","Account sync is active"),color=Color.White,fontSize=14.sp)
        if(state.nativeCloudStatusRP295.isNotBlank()) Text(state.nativeCloudStatusRP295,color=Muted,fontSize=14.sp)
        if(state.nativeSourceStatus.isNotBlank()) Text(state.nativeSourceStatus,color=Color.White,fontSize=14.sp)
        Text(tr("Con Native activado, se prepara primero el enlace de TorBox. RenTV / Mandanguita queda como única alternativa. Los otros complementos se conservan para cuando desactives Native.",
            "When Native is enabled, TorBox links are prepared first. RenTV / Mandanguita is the only fallback. Other add-ons are retained for when Native is disabled."),color=Muted,fontSize=14.sp)
    }
    if(showQrRP76) TorBoxKeyQrRP76(state,received={draft=it},close={showQrRP76=false})
}
