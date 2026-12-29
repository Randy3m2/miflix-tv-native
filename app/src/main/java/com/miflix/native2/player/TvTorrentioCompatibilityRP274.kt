package com.miflix.native2.player

/** Select the device-local compatibility path from add-on metadata, never from signed URLs. */
internal object TvTorrentioCompatibilityRP274 {
    private val tbMarker = Regex("""(?:\[\s*TB\+\s*\]|\btorbox\b|\btb\b)""", RegexOption.IGNORE_CASE)
    fun enabled(tvVod: Boolean, name: String, addonName: String, addonHost: String): Boolean {
        if (!tvVod) return false
        val label = "$name $addonName"
        return (label.contains("torrentio", ignoreCase = true) ||
            addonHost.contains("torrentio", ignoreCase = true)) && tbMarker.containsMatchIn(label)
    }
}
