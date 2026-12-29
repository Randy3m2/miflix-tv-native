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
    Column(Modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        SettingsHeadingRC103(tr("Motor nativo · Experimental y opcional","Native engine · Experimental and optional"),
            tr("Busca sin instalar complementos. Usa Knaben y tu propia cuenta TorBox; solo muestra archivos en caché.",
                "Search without installing add-ons. Uses Knaben and your own TorBox account; only shows cached files."))
        SettingsTileRC103(tr("Motor nativo","Native engine"),tr("Actívalo solo cuando desees probarlo.","Enable it only when you want to try it."),"links",checked=state.nativeSourceEnabled) {
            if(!state.nativeSourceSaving) state.toggleNativeSources()
        }
        if(state.nativeSourceConfigured) SettingsTileRC103(tr("Solo motor nativo","Native engine only"),
            tr("Busca enlaces VOD sin consultar complementos.","Find VOD sources without querying add-ons."),"links",checked=state.nativeOnlyRP75) {
            if(!state.nativeSourceSaving) state.setNativeOnlyRP75(!state.nativeOnlyRP75)
        }
        SettingsHeadingRC103(tr("Preferencias de este perfil","This profile’s preferences"),
            tr("Se usa el idioma de reproducción, no el de interfaz. Español latino primero, seguido de España, castellano y español sin región.",
                "Uses playback audio language, not interface language. Latino first, followed by Spain, Castilian and unspecified Spanish."))
        SettingsTileRC103(tr("Solo español cuando el audio es español","Spanish only when playback audio is Spanish"),
            tr("Usa las etiquetas del archivo; excluye idioma desconocido y subtítulos sin audio español. No verifica pistas antes de reproducir.",
                "Uses release labels; excludes unknown language and subtitles without Spanish audio. Tracks are not probed before playback."),"audio",checked=state.nativeSpanishOnlyRP77) {
            state.saveNativeSpanishOnlyRP77(!state.nativeSpanishOnlyRP77)
        }
        SettingsTileRC103(tr("Tamaño menor primero","Smaller size first"),tr("Mantiene calidad descendente; cambia el orden de tamaños dentro de cada calidad.","Keeps descending quality; changes size order within each quality."),"filters",checked=state.nativeSizeAscendingRP77) {
            state.saveNativeSizeAscendingRP77(!state.nativeSizeAscendingRP77)
        }
        SettingsHeadingRC103(tr("Configuración de TorBox","TorBox setup"),
            tr("La clave se guarda cifrada en esta TV. No se comparte con amigos ni con el buscador. Configúrala de nuevo en otros dispositivos.",
                "The key is encrypted on this TV. It is not shared with friends or the search index. Set it up separately on other devices."))
        NativeTextField(draft,{draft=it},if(state.nativeSourceConfigured) tr("Nueva API key de TorBox · reemplazar","New TorBox API key · replace") else tr("Clave de API de TorBox","TorBox API key"),password=true,modifier=Modifier.fillMaxWidth())
        SettingsTileRC103(tr("Pegar API key por QR local","Paste API key via local QR"),tr("Introduce la clave desde otro dispositivo de la misma red.","Enter the key from another device on the same network."),"qr") {
            if(!state.nativeSourceSaving && state.session!=null && !state.kidsMode && state.partyRole!=com.miflix.native2.model.PartyRole.GUEST) showQrRP76=true
        }
        SettingsTileRC103(if(state.nativeSourceSaving) tr("Verificando…","Checking…") else tr("Verificar y guardar","Verify and save"),tr("Comprueba la clave y guarda la configuración en esta TV.","Check the key and save configuration on this TV."),"backup") {
            if(!state.nativeSourceSaving) state.launch {state.socialAction {state.saveNativeSourceKey(draft);draft=""}}
        }
        if(state.nativeSourceConfigured) SettingsTileRC103(tr("Eliminar clave y apagar","Remove key and disable"),tr("Borra la clave local y desactiva el motor.","Remove the local key and disable the engine."),"logout") {
            if(!state.nativeSourceSaving) state.clearNativeSourceKey()
        }
        if(state.nativeSourceStatus.isNotBlank()) SettingsInfoRP278(tr("Estado","Status"),state.nativeSourceStatus,"info")
        SettingsInfoRP278(tr("Cómo funciona","How it works"),if(state.nativeOnlyRP75 && state.nativeSourceEnabled)
            tr("Solo motor nativo activo: no se consultan complementos para VOD. Usa Knaben y TorBox; no instala P2P.",
                "Native-only mode is active: add-ons are not queried for VOD. Uses Knaben and TorBox; no P2P engine is installed.")
            else tr("Al reproducir, TorBox añade el archivo elegido a tu cuenta y genera su enlace. Combina resultados con complementos.",
                "On playback, TorBox adds the selected file to your account and generates its link. Results are combined with add-ons."),"info")
    }
    if(showQrRP76) TorBoxKeyQrRP76(state,received={draft=it},close={showQrRP76=false})
}
