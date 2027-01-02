package com.nuvio.app.features.streams

import com.nuvio.app.features.player.AudioTrack
import com.nuvio.app.features.player.DeviceLanguagePreferences
import com.nuvio.app.features.player.PlayerSettingsUiState
import com.nuvio.app.features.player.resolvePreferredAudioLanguageTargets

internal const val SPANISH = "es"
internal const val LATIN_AMERICAN_SPANISH = "es-419"
internal const val CASTILIAN_SPANISH = "es-es"

private val latinPattern = Regex(
    "(?<![\\p{L}\\p{N}])(?:es[-_](?:419|la|lat|mx|ar|co|do|cl|pe|ve|ec|uy|bo|cr|gt|hn|ni|pa|pr|py|sv)|latino(?:american[oa]?)?|latina|latam|lat|latin[ ._-]+american)(?![\\p{L}\\p{N}])",
    RegexOption.IGNORE_CASE,
)
private val castilianPattern = Regex(
    "(?<![\\p{L}\\p{N}])(?:es[-_]es|castellano|castilian|spanish[ ._-]+spain)(?![\\p{L}\\p{N}])",
    RegexOption.IGNORE_CASE,
)
private val spanishPattern = Regex(
    "(?<![\\p{L}\\p{N}])(?:spa|esp|spanish|espa[ñn]ol)(?![\\p{L}\\p{N}])|\\[es\\]",
    RegexOption.IGNORE_CASE,
)
private val subtitlePattern = Regex(
    "(?i)\\b(?:subtitles?|subs?|subt[íi]tulos?|subbed|hardsubs?|vose|vosi|vostfr)\\b",
)
private val audioPattern = Regex("(?i)\\b(?:audio|dubbed|doblado|doblaje)\\b")
private val beforeSubtitles = Regex(
    "(?i)(?:spanish|espa[ñn]ol|castellano|latino|latam|spa|esp|es)\\s+(?:subtitles?|subs?|subt[íi]tulos?)\\b.*",
)
private val subtitleSection = Regex("(?i)(?:[|;]|📝|💬|📜)\\s*(?:subtitles?|subs?|subt[íi]tulos?)\\b")
private val uninformative = setOf("", "und", "unknown", "undefined", "n/a", "none", "mul", "multi", "dual")

/** Interpret language codes and explicit Spanish variants, not arbitrary URLs or MULTI. */
internal fun brunioSpanishVariants(value: String, codeField: Boolean = false): Set<String> {
    val normalized = value.trim().lowercase()
    if (normalized in uninformative) return emptySet()
    val latin = latinPattern.containsMatchIn(normalized) || listOf("🇲🇽", "🇩🇴", "🇨🇴", "🇦🇷", "🇨🇱", "🇵🇪", "🇪🇨", "🇻🇪").any(normalized::contains) ||
        (codeField && normalized == "lat")
    val castilian = castilianPattern.containsMatchIn(normalized) || "🇪🇸" in normalized
    val generic = spanishPattern.containsMatchIn(normalized) ||
        (codeField && Regex("(?<![\\p{L}\\p{N}])es(?![\\p{L}\\p{N}])").containsMatchIn(normalized))
    return buildSet {
        if (latin) add(LATIN_AMERICAN_SPANISH)
        if (castilian) add(CASTILIAN_SPANISH)
        if (generic && !latin && !castilian) add(SPANISH)
    }
}

private fun textVariants(values: List<String>): Set<String> =
    values.flatMap { field ->
        field.lineSequence().flatMap { line ->
            val prefix = subtitleSection.find(line)?.let { line.substring(0, it.range.first) } ?: line
            if (subtitlePattern.containsMatchIn(prefix) && !audioPattern.containsMatchIn(prefix)) {
                emptySequence()
            } else {
                val noTrailingSub = beforeSubtitles.replace(prefix, "")
                val noSubtitle = subtitlePattern.find(noTrailingSub)
                    ?.let { noTrailingSub.substring(0, it.range.first) } ?: noTrailingSub
                brunioSpanishVariants(noSubtitle).asSequence()
            }
        }.toList()
    }.toSet()

internal data class BrunioSpanishEvidence(val variants: Set<String>, val reported: Boolean)

/** Explicit non-Spanish audio overrides misleading release titles and subtitle labels. */
internal fun brunioSpanishEvidence(
    declared: List<String>,
    languageHints: List<String>,
    labels: List<String>,
): BrunioSpanishEvidence {
    val meaningful = declared.filter { it.trim().lowercase() !in uninformative }
    val reported = meaningful.flatMap { brunioSpanishVariants(it, codeField = true) }.toSet()
    if (meaningful.isNotEmpty()) {
        // Generic Spanish may be refined by the audio track title or filename, but
        // uncertain regional hints must not be represented as declared metadata.
        return BrunioSpanishEvidence(reported, reported.isNotEmpty())
    }
    val hinted = languageHints.filterNot { subtitlePattern.containsMatchIn(it) }
        .flatMap { brunioSpanishVariants(it, codeField = true) }.toSet() + textVariants(labels)
    return BrunioSpanishEvidence(hinted, false)
}

internal fun StreamItem.brunioSpanishEvidence(): BrunioSpanishEvidence =
    brunioSpanishEvidence(
        declared = declaredAudioLanguages,
        languageHints = languageHints,
        labels = listOfNotNull(name, title, description, behaviorHints.filename),
    )

internal fun brunioSpanishPreference(target: String?): String? =
    target?.let { brunioSpanishVariants(it, codeField = true).firstOrNull() }

internal fun brunioPreferredSpanishTarget(settings: PlayerSettingsUiState): String? =
    brunioSpanishPreference(
        resolvePreferredAudioLanguageTargets(
            preferredAudioLanguage = settings.preferredAudioLanguage,
            secondaryPreferredAudioLanguage = settings.secondaryPreferredAudioLanguage,
            deviceLanguages = DeviceLanguagePreferences.preferredLanguageCodes(),
        ).firstOrNull(),
    )

private fun variantRank(variants: Set<String>, target: String): Int = when {
    variants.isEmpty() -> Int.MAX_VALUE
    target == SPANISH -> if (LATIN_AMERICAN_SPANISH in variants) 0 else if (SPANISH in variants) 1 else 2
    target in variants -> 0
    SPANISH in variants -> 1
    else -> 2
}

/** Stable priority, never drops sources or promotes subtitle-only titles as Spanish. */
internal fun List<StreamItem>.brunioSpanishFirst(target: String?): List<StreamItem> {
    if (target == null) return this
    return map { item ->
        val evidence = item.brunioSpanishEvidence()
        Triple(item, variantRank(evidence.variants, target), !evidence.reported)
    }.sortedWith(compareBy({ it.second }, { it.third })).map { it.first }
}

/** MPV reports generic spa/und frequently; refine it with a track's actual label. */
internal fun brunioPreferredSpanishTrackIndex(tracks: List<AudioTrack>, target: String): Int {
    val normalized = brunioSpanishPreference(target) ?: return -1
    return tracks.mapIndexed { index, track ->
        val declared = track.language.orEmpty().trim().lowercase()
        val code = brunioSpanishVariants(declared, codeField = true)
        val title = textVariants(listOf(track.label))
        val variants = when {
            code.contains(LATIN_AMERICAN_SPANISH) || code.contains(CASTILIAN_SPANISH) -> code
            SPANISH in code -> title.ifEmpty { code }
            declared in uninformative -> title
            else -> emptySet()
        }
        index to variantRank(variants, normalized)
    }.filter { it.second != Int.MAX_VALUE }
        .minByOrNull { it.second }?.first ?: -1
}
