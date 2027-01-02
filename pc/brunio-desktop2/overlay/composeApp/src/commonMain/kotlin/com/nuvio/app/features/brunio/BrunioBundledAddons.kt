package com.nuvio.app.features.brunio

/**
 * The desktop build embeds the same manifest selected by the Android bundle.
 * Bundled defaults are local; they do not require a shared-account mutation.
 */
internal expect fun brunioDefaultMandanguitaManifest(): String
internal expect fun loadBrunioMandanguitaDisabled(scope: String): Boolean
internal expect fun saveBrunioMandanguitaDisabled(scope: String, disabled: Boolean)

internal fun isBrunioMandanguitaManifest(url: String, bundled: String = brunioDefaultMandanguitaManifest()): Boolean =
    bundled.isNotBlank() && url.trim() == bundled.trim()

internal fun brunioManifestList(
    configured: List<String>,
    sportsManifest: String,
    mandanguitaManifest: String,
): List<String> {
    fun valid(url: String) = url.startsWith("https://") && url.length <= 2048
    val accountUrls = configured.map(String::trim).filter(::valid).distinct().take(40)
    return (accountUrls + listOf(mandanguitaManifest, sportsManifest).map(String::trim).filter(::valid)).distinct()
}

internal fun <T> prioritizeBrunioMandanguita(
    rows: List<T>,
    spanishPreferred: Boolean,
    manifestOf: (T) -> String,
    bundled: String = brunioDefaultMandanguitaManifest(),
): List<T> {
    if (!spanishPreferred || bundled.isBlank()) return rows
    // Stable ordering: only the existing bundled add-on moves, no other edits.
    val (spanish, other) = rows.partition { isBrunioMandanguitaManifest(manifestOf(it), bundled) }
    return spanish + other
}
