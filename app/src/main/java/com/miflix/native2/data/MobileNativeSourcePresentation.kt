package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import java.util.Locale

/** Mobile picker presentation only; never changes automatic playback or provider preferences. */
internal object MobileNativeSourcePresentation {
    const val ADDON = "BruniO Native"
    enum class Sort { QUALITY, SIZE_DESC, SIZE_ASC }

    data class Info(
        val resolution: Int,
        val bytes: Long,
        val video: List<String>,
        val audio: List<String>,
        val languages: List<String>,
        val source: String,
        val release: String,
        val title: String
    ) {
        val qualityLabel get() = when(resolution) {
            4320 -> "8K"
            2160 -> "4K"
            0 -> ""
            else -> "${resolution}p"
        }
        val sizeLabel get() = when {
            bytes >= 1_000_000_000 -> String.format(Locale.US,"%.2f GB",bytes / 1_000_000_000.0)
            bytes > 0 -> String.format(Locale.US,"%.1f MB",bytes / 1_000_000.0)
            else -> ""
        }
    }

    fun native(stream: StreamChoice) = StreamOrdering.nativeRP77(stream) || stream.addonName == ADDON
    fun addons(names: List<String>) = names.distinct().sortedBy { it != ADDON }

    private fun token(text: String, pattern: String) =
        Regex("(?<![a-z0-9])(?:$pattern)(?![a-z0-9])", RegexOption.IGNORE_CASE).containsMatchIn(text)
    private val resolutionPattern = Regex("(?i)(?<![a-z0-9])(4320|2160|1440|1080|720|576|480|360)p(?![a-z0-9])")
    private val episodeMarker = Regex("(?i)(?<![a-z0-9])s\\d{1,2}[ ._-]*e\\d{1,3}(?!\\d)|(?<![a-z0-9])\\d{1,2}x\\d{1,3}(?!\\d)")
    private val yearMarker = Regex("(?<!\\d)(?:19|20)\\d{2}(?!\\d)")
    private val languagePatterns = listOf(
        "ES-LAT" to "la|lat|latino|latam|es[-_. ]419|es[-_. ]mx|es[-_. ]la",
        "ES-ES" to "cas|castellano|castilian|es[-_. ]es",
        "ES" to "es|spa|esp|spanish|español",
        "EN" to "en|eng|english",
        "IT" to "it|ita|italian",
        "FR" to "fr|fre|fra|french",
        "DE" to "deu|ger|german",
        "PT" to "por|pt[-_. ]br|portuguese",
        "JA" to "jpn|jap|japanese",
        "KO" to "kor|korean",
        "RU" to "rus|russian",
        "UK" to "ukr|ukrainian",
        "HI" to "hin|hindi"
    )

    fun info(stream: StreamChoice): Info {
        val release = stream.title.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        val filename = stream.nativeSource?.fileName.orEmpty().ifBlank { stream.filename }
            .substringAfterLast('/').substringAfterLast('\\')
        val file = filename.replace(Regex("(?i)\\.(mkv|mp4|m4v|avi|mov|ts|m2ts|webm)$"),"")
        val original = release.ifBlank { file }.ifBlank { stream.name }
        // Strip the media title before technical parsing, so a movie called "Atmos" or "Dual" isn't a tag.
        fun technical(value: String): String {
            val marker = episodeMarker.find(value) ?: yearMarker.findAll(value).firstOrNull { it.range.first>0 }
            val tail = if(marker != null) value.substring(marker.range.last + 1) else value
            return tail
        }
        val text = technical(file) + " " + technical(original)
        val resolution = maxOf(resolutionPattern.findAll(text).map { it.groupValues[1].toInt() }.maxOrNull() ?: 0,
            when { token(text,"8k") -> 4320; token(text,"4k|uhd") -> 2160; else -> 0 })
        val video = buildList {
            when {
                token(text,"av1") -> add("AV1")
                token(text,"hevc|[xh][. -]?265") -> add("HEVC")
                token(text,"avc|[xh][. -]?264") -> add("H.264")
                token(text,"vp9") -> add("VP9")
            }
            if(token(text,"dv|dovi|dolby[ ._-]?vision")) add("Dolby Vision")
            if(token(text,"hdr10[+]|hdr10plus")) add("HDR10+")
            else if(token(text,"hdr10")) add("HDR10")
            else if(token(text,"hdr")) add("HDR")
            if(token(text,"hlg")) add("HLG")
            if(token(text,"sdr") && none { it in listOf("Dolby Vision","HDR10+","HDR10","HDR","HLG") }) add("SDR")
            if(token(text,"10[ ._-]?bit|hi10p")) add("10-bit")
        }
        val audio = buildList {
            if(token(text,"atmos")) add("Dolby Atmos")
            when {
                token(text,"true[ ._-]?hd") -> add("TrueHD")
                token(text,"ddp(?:[257][.][01])?|e[ ._-]?ac[ ._-]?3|dd[+]|dolby[ ._-]?digital[ ._-]?plus") -> add("Dolby Digital Plus")
                token(text,"dd(?:[257][.][01])?|ac[ ._-]?3|dolby[ ._-]?digital") -> add("Dolby Digital")
            }
            when {
                token(text,"dts[ ._-]?hd[ ._-]?ma|dtshdma") -> add("DTS-HD MA")
                token(text,"dts[ ._-]?hd|dtshd") -> add("DTS-HD")
                token(text,"dts[ ._-]?x") -> add("DTS:X")
                token(text,"dts") -> add("DTS")
            }
            if(token(text,"aac(?:[257][.][01])?|heaac")) add("AAC")
            if(token(text,"flac")) add("FLAC")
            if(token(text,"opus")) add("Opus")
            if(token(text,"pcm|lpcm")) add("PCM")
            val channels = Regex("(?i)(?<![0-9])(?:ddp?|aac|e?ac3|truehd|dts)?[ ._-]*(7[.]1|5[.]1|2[.]0)(?![0-9])")
                .findAll(text).map { it.groupValues[1] }.distinct().toList()
            addAll(channels)
        }
        val languageText = stream.audioLanguages.joinToString(" ") + " " + text
        val languages = languagePatterns.filter { token(languageText,it.second) }.map { it.first }.toMutableList()
        // Region tags already identify Spanish; don't repeat the generic code for the same region token.
        if("ES" in languages && ("ES-LAT" in languages || "ES-ES" in languages)) languages.remove("ES")
        if(token(text,"multi|multilang|multilingual")) languages.add("MULTI")
        if(token(text,"dual[ ._-]?audio")) languages.add("Dual audio")
        val source = when {
            token(text,"remux") -> "Remux"
            token(text,"web[ ._-]?dl") -> "WEB-DL"
            token(text,"web[ ._-]?rip") -> "WEBRip"
            token(text,"blu[ ._-]?ray|bdrip|brrip") -> "Blu-ray"
            token(text,"hdtv") -> "HDTV"
            token(text,"dvd[ ._-]?rip") -> "DVDRip"
            token(text,"web") -> "WEB"
            else -> ""
        }
        val titleEnd = episodeMarker.find(original)?.range?.last?.plus(1)
            ?: yearMarker.findAll(original).firstOrNull { it.range.first>0 }?.range?.last?.plus(1)
            ?: resolutionPattern.find(original)?.range?.first
        val readable = (titleEnd?.let { original.take(it) } ?: original)
            .replace(Regex("[._]+")," ").trim()
        return Info(resolution,stream.nativeSource?.fileSize?.takeIf { it>0 } ?: StreamOrdering.bytes(stream),video,audio,languages,source,
            original,readable.ifBlank { original })
    }

    fun visible(streams: List<StreamChoice>,sort: Sort): List<StreamChoice> {
        val (native,others) = streams.partition(::native)
        val ranked = native.map { it to info(it) }
        val comparator = when(sort) {
            Sort.QUALITY -> compareByDescending<Pair<StreamChoice,Info>> { it.second.resolution }
                .thenByDescending { it.second.bytes }
            Sort.SIZE_DESC -> compareByDescending<Pair<StreamChoice,Info>> { it.second.bytes }
                .thenByDescending { it.second.resolution }
            Sort.SIZE_ASC -> compareBy<Pair<StreamChoice,Info>> { it.second.bytes.takeIf { size -> size>0 } ?: Long.MAX_VALUE }
                .thenByDescending { it.second.resolution }
        }
        return ranked.sortedWith(comparator).map { it.first } + others
    }
}
