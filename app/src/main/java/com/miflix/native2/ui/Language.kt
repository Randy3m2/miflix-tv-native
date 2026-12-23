package com.miflix.native2.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf

/** Local device preference. Content names and user chat are never machine-translated. */
object UiLanguage {
    var code by mutableStateOf("en")
}
fun tr(es: String,en: String): String = when(UiLanguage.code) {"es" -> es; "fr","ko" -> AppLanguagesRP148.translate(UiLanguage.code,en);else -> en}

internal fun playbackLanguageRP264(code:String):String=when(code.lowercase()) {
    "" -> tr("Automático","Automatic")
    "off" -> tr("Desactivado","Off")
    "es" -> tr("Español","Spanish")
    "en" -> tr("Inglés","English")
    "fr" -> tr("Francés","French")
    "pt" -> tr("Portugués","Portuguese")
    "ko" -> tr("Coreano","Korean")
    "ja" -> tr("Japonés","Japanese")
    else -> code
}
