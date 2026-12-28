package com.nuvio.app.features.streams

import com.nuvio.app.features.player.AudioLanguageOption
import com.nuvio.app.features.player.AvailableLanguageOptions
import com.nuvio.app.features.player.PlayerSettingsUiState
import com.nuvio.app.features.player.normalizeLanguageCode

private val supportedAudioCodes = AvailableLanguageOptions.map { it.code.lowercase() }.toSet()
private val latinAmericanSpanish = setOf(
    "ar", "bo", "cl", "co", "cr", "cu", "do", "ec", "gt", "hn",
    "mx", "ni", "pa", "pe", "pr", "py", "sv", "uy", "ve",
)
private val audioDeclaration = Regex(
    """(?i)(?:^|[|•\[\(])\s*(?:audio(?: languages?)?|languages? audio|idioma(?:s)? de audio|pistas? de audio|dublagem)\s*[:=]\s*([^|•\]\)\r\n]+)""",
)
private val subtitleMarker = Regex(
    """(?i)\b(?:sub|subs|subbed|subtitles?|subtitulado|subtítulos?|legendas?|legendado|vose)\b""",
)
private val explicitLatinDub = Regex("""(?i)\b(?:latino(?:americano)?|es[-_. ]?419|latam)\b""")
private val explicitSpainDub = Regex("""(?i)\b(?:castellano|es[-_.]es)\b""")
private val explicitBrazilDub = Regex("""(?i)\b(?:pt[-_.]br|portugu[eê]s brasileiro)\b""")
private val listSeparator = Regex("""\s*[,/;+&]\s*""")

private fun canonicalAudioCode(raw: String): String? {
    val label = raw.trim()
        .replace('ñ', 'n', ignoreCase = true)
        .replace('é', 'e', ignoreCase = true)
        .replace('ê', 'e', ignoreCase = true)
        .replace('ç', 'c', ignoreCase = true)
    if (label.equals("latino", true) || label.equals("latam", true)) return "es-419"
    val normalized = normalizeLanguageCode(label) ?: return null
    val suffix = normalized.substringAfter('-', "")
    if (normalized.startsWith("es-") && suffix in latinAmericanSpanish) return "es-419"
    if (normalized == "es-es") return normalized
    return normalized.takeIf { it in supportedAudioCodes }
}

internal fun brunioStreamAudioTargets(settings: PlayerSettingsUiState): List<String> {
    // Default/Device/Original are track policies, not claims about add-on links.
    // Keep the historical link order unless a concrete audio language was chosen.
    if (settings.externalPlayerEnabled) return emptyList()
    return listOfNotNull(settings.preferredAudioLanguage, settings.secondaryPreferredAudioLanguage)
        .filterNot { it in setOf(AudioLanguageOption.DEFAULT, AudioLanguageOption.DEVICE, AudioLanguageOption.ORIGINAL) }
        .mapNotNull(::canonicalAudioCode)
        .distinct()
}

private fun advertisedAudio(stream: StreamItem): Set<String> = buildSet {
    sequenceOf(stream.name, stream.title, stream.description, stream.behaviorHints.filename)
        .filterNotNull()
        .flatMap { it.lineSequence() }
        .forEach { line ->
            audioDeclaration.findAll(line).forEach { declaration ->
                val value = declaration.groupValues[1]
                if (!subtitleMarker.containsMatchIn(value)) {
                    value.split(listSeparator).mapNotNull(::canonicalAudioCode).forEach(::add)
                }
            }
            // These variant tags are common on releases without a dedicated audio line.
            // Generic names like "English" and a provider's name are not enough evidence.
            if (!subtitleMarker.containsMatchIn(line)) {
                if (explicitLatinDub.containsMatchIn(line)) add("es-419")
                if (explicitSpainDub.containsMatchIn(line)) add("es-es")
                if (explicitBrazilDub.containsMatchIn(line)) add("pt-br")
            }
        }
}

internal fun rankBrunioAutoPlayByAudio(
    candidates: List<StreamItem>,
    targets: List<String>,
): List<StreamItem> {
    if (targets.isEmpty() || candidates.size < 2) return candidates
    return candidates.sortedBy { stream ->
        val offered = advertisedAudio(stream)
        val firstMatch = targets.indexOfFirst { preferred ->
            offered.any { actual ->
                actual == preferred || (!preferred.contains('-') && actual.substringBefore('-') == preferred)
            }
        }
        // Stable order for unlabelled links and ties; never drop a playable link.
        if (firstMatch < 0) Int.MAX_VALUE else firstMatch
    }
}
