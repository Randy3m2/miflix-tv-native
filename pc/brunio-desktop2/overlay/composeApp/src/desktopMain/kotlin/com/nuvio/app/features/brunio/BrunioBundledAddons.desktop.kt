package com.nuvio.app.features.brunio

import java.security.MessageDigest
import java.util.prefs.Preferences

internal actual fun brunioDefaultMandanguitaManifest(): String =
    BrunioHomePreferences::class.java.classLoader
        .getResourceAsStream("brunio/default_mandanguita_manifest.txt")
        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText().trim() }.orEmpty()
        .takeIf { it.startsWith("https://") }.orEmpty()

private fun bundledPrefs(scope: String): Preferences {
    val key = MessageDigest.getInstance("SHA-256")
        .digest(scope.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it.toInt() and 255) }
    return Preferences.userRoot().node("brunio/desktop2/bundled-addons/$key")
}

internal actual fun loadBrunioMandanguitaDisabled(scope: String): Boolean =
    runCatching { bundledPrefs(scope).getBoolean("mandanguita-disabled", false) }.getOrDefault(false)

internal actual fun saveBrunioMandanguitaDisabled(scope: String, disabled: Boolean) {
    runCatching {
        bundledPrefs(scope).apply {
            putBoolean("mandanguita-disabled", disabled)
            flush()
        }
    }
}
