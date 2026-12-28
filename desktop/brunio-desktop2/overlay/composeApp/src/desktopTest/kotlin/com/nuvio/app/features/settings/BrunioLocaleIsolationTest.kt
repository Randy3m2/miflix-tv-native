package com.nuvio.app.features.settings

import com.nuvio.app.features.player.DeviceLanguagePreferences
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class BrunioLocaleIsolationTest {
    @Test fun explicitAppLanguageDoesNotChangeDeviceAudioLanguage() {
        val before = Locale.getDefault()
        val deviceLanguage = DeviceLanguagePreferences.preferredLanguageCodes()
        try {
            ThemeSettingsStorage.applySelectedAppLanguage("es")
            assertEquals("es", Locale.getDefault().language)
            assertEquals(deviceLanguage, DeviceLanguagePreferences.preferredLanguageCodes())
            ThemeSettingsStorage.applySelectedAppLanguage("en")
            assertEquals("en", Locale.getDefault().language)
            assertEquals(deviceLanguage, DeviceLanguagePreferences.preferredLanguageCodes())
        } finally {
            Locale.setDefault(before)
        }
    }
}
