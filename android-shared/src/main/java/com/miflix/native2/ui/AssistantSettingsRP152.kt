package com.miflix.native2.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.miflix.native2.data.GeminiAssistantRP150

@Composable
internal fun AssistantSettingsRP152(state:AppState) {
    val context=LocalContext.current.applicationContext
    val ai=remember(context) {GeminiAssistantRP150(context)}
    val prefs=remember(context) {context.getSharedPreferences("brunio_gemini_rp150",0)}
    var enabled by remember {mutableStateOf(prefs.getBoolean("enabled",false))}
    var configured by remember {mutableStateOf(ai.configured())}
    var setup by remember {mutableStateOf(false)}
    if(setup) GeminiSetupRP150(state,ai) {configured=ai.configured();if(!configured) {enabled=false;prefs.edit().putBoolean("enabled",false).apply()};setup=false}
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        SettingsHeadingRC103(tr("Asistente de BruniO","BruniO Assistant"),
            tr("Comandos de canales, juegos, posiciones, recordatorios y ayuda de la app.","Channels, games, standings, reminders and app help."))
        SettingsTileRC103(tr("Mostrar asistente","Show assistant"),tr("Muestra el icono AI junto a Ajustes.","Show the AI icon beside Settings."),"taste",checked=state.assistantEnabledRP155) {state.saveAssistantEnabledRP155(!state.assistantEnabledRP155)}
        SettingsHeadingRC103(tr("Descubre a tu manera","Discover your way"),
            tr("Los filtros locales siempre están disponibles. Añade Gemini para interpretar consultas más libres.","Local discovery is always available. Add Gemini for more flexible requests."))
        SettingsTileRC103("Gemini",if(configured) tr("Clave guardada en esta TV.","Key saved on this TV.") else tr("Configura tu clave para activar Gemini.","Set up your key to enable Gemini."),
            "taste",checked=enabled && configured) {
            if(!configured) setup=true else {enabled=!enabled;prefs.edit().putBoolean("enabled",enabled).apply()}
        }
        SettingsTileRC103(tr("Configurar Gemini","Set up Gemini"),tr("Añade o cambia la clave personal cifrada de este dispositivo.","Add or change your personal encrypted key on this device."),"qr") {setup=true}
        SettingsInfoRP278(tr("Privacidad y cuotas","Privacy and quotas"),
            tr("Con Gemini activo pueden enviarse consultas completas. Si falla o alcanza su cuota, BruniO usa filtros locales. Usa un proyecto gratuito sin facturación si deseas evitar cargos.",
                "With Gemini enabled, completed queries may be sent. If it fails or reaches quota, BruniO uses local discovery. Use a Free Tier project without billing to avoid charges."),"info")
    }

}
