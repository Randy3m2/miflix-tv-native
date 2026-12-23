package com.miflix.native2.ui

import com.miflix.native2.data.TvHomeCatalogRP262
import org.junit.Assert.*
import org.junit.Test

class SpanishHomeRP264Test {
    @Test fun switchingLanguagesRefreshesMenuNamesWithoutChangingKeys() {
        val old=UiLanguage.code
        try {
            UiLanguage.code="en"
            val english=localizedHomeRowsRP264().toMap()
            assertEquals("Continue Watching",english["continue"])
            UiLanguage.code="es"
            val spanish=localizedHomeRowsRP264().toMap()
            assertEquals(english.keys,spanish.keys)
            assertEquals("Seguir viendo",spanish["continue"])
            assertEquals("Películas populares",spanish["movies"])
            assertEquals("Asistente",SettingsCategories.first {it.id=="ai"}.spanish)
            assertEquals("Inglés",playbackLanguageRP264("en"))
            assertEquals("No hay espacio suficiente para la actualización.",noticeRP264("Not enough storage for the update"))
            assertEquals("Torrentio TB · HTTP 502",noticeRP264("Torrentio TB · HTTP 502"))
            assertEquals("No se pudo guardar la foto de perfil (HTTP 413). La foto supera el tamaño permitido.",
                noticeRP264("Avatar upload failed (HTTP 413). Avatar exceeds the storage size limit (512000 bytes)."))
            assertEquals("Desactivado",playbackLanguageRP264("off"))
            assertEquals("Acción",NightGenres.toMap()[28])
            for(theme in TvHomeCatalogRP262.themes) assertEquals(theme.es,spanish[theme.key])
            UiLanguage.code="en"
            assertEquals(english,localizedHomeRowsRP264().toMap())
            assertEquals("Action",NightGenres.toMap()[28])
            assertEquals("Invalid APK",noticeRP264("Invalid APK"))
        } finally {UiLanguage.code=old}
    }
}
