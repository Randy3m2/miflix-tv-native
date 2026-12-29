package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import java.util.Locale

/** Audio preference first when Spanish is selected; resolution and size break ties. */
internal object StreamOrdering {
    private val fallbackLimit=com.miflix.native2.player.SourceFallbackBudget.MAX_ATTEMPTS
    private val resolution=Regex("(?<!\\d)(4320|2160|1440|1080|720|576|480|360)(?:p)?(?!\\d)",RegexOption.IGNORE_CASE)
    private val size=Regex("(?<![\\d.])(\\d+(?:[.,]\\d+)?)\\s*(GiB|GB|MiB|MB|TiB|TB)\\b",RegexOption.IGNORE_CASE)
    private val eightK = Regex("\\b8k\\b")
    private val fourK = Regex("\\b(4k|uhd)\\b")
    private val pendingDownload = Regex("\\bTB[\\s\\p{P}\\p{S}\\p{M}]*Download\\b",RegexOption.IGNORE_CASE)
    fun quality(stream: StreamChoice): Int {
        val text="${stream.name} ${stream.title} ${stream.filename}".lowercase(Locale.ROOT)
        return maxOf(resolution.findAll(text).map { it.groupValues[1].toInt() }.maxOrNull() ?: 0, when { eightK.containsMatchIn(text) -> 4320; fourK.containsMatchIn(text) -> 2160; else -> 0 })
    }
    fun bytes(stream: StreamChoice): Long {
        if(stream.videoSize>0) return stream.videoSize
        val match=size.find(stream.title+" "+stream.name+" "+stream.filename) ?: return 0
        val value=match.groupValues[1].replace(',','.').toDoubleOrNull() ?: return 0
        val factor=when(match.groupValues[2].lowercase(Locale.ROOT)) { "tib" -> 1099511627776.0; "tb" -> 1000000000000.0; "gib" -> 1073741824.0; "gb" -> 1000000000.0; "mib" -> 1048576.0; else -> 1000000.0 }
        return (value*factor).toLong().coerceAtLeast(0)
    }
    fun playable(stream: StreamChoice): Boolean = !pendingDownload
        .containsMatchIn(stream.name+" "+stream.title)
    fun languageRank(stream: StreamChoice): Int = StreamLanguagePriority.rank(
        stream.audioLanguages.joinToString(" "), "${stream.name}\n${stream.title}\n${stream.filename}")
    fun hasEnglishAudio(stream: StreamChoice): Boolean = StreamLanguagePriority.hasEnglishAudio(
        stream.audioLanguages.joinToString(" "),"${stream.name}\n${stream.title}\n${stream.filename}")
    fun nativeRP77(stream:StreamChoice)=NativeVodPolicyRP77.nativeEntry(stream.nativeSource!=null,stream.url,stream.sourceUrl)
    fun nativeAllowedRP77(stream:StreamChoice,preferredAudio:String,spanishOnly:Boolean)=!nativeRP77(stream) || NativeVodPolicyRP77.accepts(
        preferredAudio,spanishOnly,stream.audioLanguages.joinToString(" "),"${stream.name}\n${stream.title}\n${stream.filename}")
    private fun hasAudioRP62(stream:StreamChoice,language:String)=StreamLanguagePriority.hasAudio(
        stream.audioLanguages.joinToString(" "),"${stream.name}\n${stream.title}\n${stream.filename}",language)
    /** Provider-neutral automatic selection: language precedes resolution, size and add-on order. */
    fun best(streams: List<StreamChoice>,preferredAudio: String = "",bandwidthBps: Long=0,durationSeconds: Int=0,providerOrder:List<String> = emptyList(),secondaryAudio:String = "",nativeSizeAscending:Boolean=false,nativeSpanishOnly:Boolean=false,devicePenalty:(StreamChoice)->Int={0}): StreamChoice? =
        sorted(streams,preferredAudio,bandwidthBps,durationSeconds,providerOrder,secondaryAudio,nativeSizeAscending,nativeSpanishOnly,devicePenalty).firstOrNull()
    fun fallbackCandidates(streams: List<StreamChoice>,preferredAudio: String,bandwidthBps: Long=0,durationSeconds: Int=0,providerOrder:List<String> = emptyList(),secondaryAudio:String = "",nativeSizeAscending:Boolean=false,nativeSpanishOnly:Boolean=false,devicePenalty:(StreamChoice)->Int={0}): List<StreamChoice> {
        val rows=sorted(streams,preferredAudio,bandwidthBps,durationSeconds,providerOrder,secondaryAudio,nativeSizeAscending,nativeSpanishOnly,devicePenalty)
        if(NativePriorityRP295.MARKER in providerOrder) {
            val native=rows.filter(::nativeRP77).distinctBy {it.url}.take(NativePriorityRP295.NATIVE_ATTEMPTS)
            val fallback=rows.filterNot(::nativeRP77).distinctBy {it.url}.take((fallbackLimit-native.size).coerceAtLeast(0))
            return native+fallback
        }
        if(secondaryAudio.isNotBlank()) {
            // Exhaust primary-language sources before secondary, then unknown releases.
            val primary=rows.filter {hasAudioRP62(it,preferredAudio)}.distinctBy {it.url}
            val secondary=rows.filter {!hasAudioRP62(it,preferredAudio) && hasAudioRP62(it,secondaryAudio)}.distinctBy {it.url}.take(fallbackLimit)
            val rest=rows.filter {it !in primary && it !in secondary}.distinctBy {it.url}.take((fallbackLimit-secondary.size).coerceAtLeast(0))
            return (primary+secondary+rest).distinctBy {it.url}
        }
        if(!StreamLanguagePriority.prefersSpanish(preferredAudio)) return rows.take(fallbackLimit)
        // Exhaust every returned Spanish source across providers before English.
        val spanish=rows.filter {languageRank(it)==0}.distinctBy {it.url}
        val english=rows.filter {languageRank(it)==1}.distinctBy {it.url}.take(fallbackLimit)
        val unknown=rows.filter {languageRank(it)==2}.distinctBy {it.url}.take((fallbackLimit-english.size).coerceAtLeast(0))
        return (spanish+english+unknown).distinctBy {it.url}
    }
    private data class Ranked(
        val stream: StreamChoice, val language: Int, val region: Int, val device: Int, val provider: Int,
        val overBudget: Boolean, val excessRate: Long, val quality: Int, val size: Long
    )

    fun sorted(streams: List<StreamChoice>, preferredAudio: String = "",bandwidthBps: Long=0,durationSeconds: Int=0,providerOrder:List<String> = emptyList(),secondaryAudio:String = "",nativeSizeAscending:Boolean=false,nativeSpanishOnly:Boolean=false,devicePenalty:(StreamChoice)->Int={0}): List<StreamChoice> {
        val nativePriority=NativePriorityRP295.MARKER in providerOrder
        val spanish = StreamLanguagePriority.prefersSpanish(preferredAudio)
        val english = StreamLanguagePriority.prefersEnglish(preferredAudio)
        val preferredOther = preferredAudio.isNotBlank() && !spanish && !english
        val preferVariant = spanish || StreamLanguagePriority.prefersSpanish(secondaryAudio)
        // Keep the same stable tie breakers. No regex or language parsing inside the comparator.
        return streams.asSequence().filter { playable(it) && nativeAllowedRP77(it, preferredAudio, nativeSpanishOnly) && (!nativePriority || NativePriorityRP295.allowed(it)) }
            .map { row ->
                val language = when {
                    secondaryAudio.isNotBlank() -> when {
                        hasAudioRP62(row, preferredAudio) -> 0
                        hasAudioRP62(row, secondaryAudio) -> 1
                        languageRank(row) == 2 -> 2
                        else -> 3
                    }
                    spanish -> languageRank(row)
                    english -> if (hasEnglishAudio(row)) 0 else if (languageRank(row) == 2) 1 else 2
                    preferredOther -> if (hasAudioRP62(row, preferredAudio)) 0 else if (languageRank(row) == 2) 1 else 2
                    else -> 0
                }
                val spanishAudio = preferVariant &&
                    (if (spanish && secondaryAudio.isBlank()) language == 0 else languageRank(row) == 0)
                val region = if (spanishAudio) StreamLanguagePriority.spanishVariantRank(
                    row.audioLanguages.joinToString(" "), "${row.name}\n${row.title}\n${row.filename}") else 0
                val provider = providerOrder.indexOf(row.addonName).let { if (it < 0) Int.MAX_VALUE else it }
                val quality = quality(row)
                val bytes = bytes(row)
                val rate = if (bandwidthBps > 0) AdaptiveSourcePolicy.rate(bytes, durationSeconds, quality) else 0L
                val over = bandwidthBps > 0 && !AdaptiveSourcePolicy.fits(rate, bandwidthBps)
                Ranked(row, language, region, devicePenalty(row), provider, over, if (over) rate else 0L, quality,
                    NativeVodPolicyRP77.sizeKey(bytes, nativeSizeAscending && nativeRP77(row)))
            }
            .sortedWith(compareBy<Ranked> {if(nativePriority) NativePriorityRP295.providerRank(it.stream) else 0}.thenBy { it.language }.thenBy { it.region }.thenBy { it.device }.thenBy { it.provider }
                .thenBy { it.overBudget }.thenBy { it.excessRate }.thenByDescending { it.quality }
                .thenByDescending { it.size })
            .map { it.stream }
            .distinctBy { it.addonName to it.url }
            .toList()
    }
}
