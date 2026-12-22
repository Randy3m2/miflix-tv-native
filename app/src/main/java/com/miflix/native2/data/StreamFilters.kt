package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice

internal object StreamFilters {
    private val year=Regex("(?<![\\p{L}\\d])((?:18|19|20)\\d{2})(?![\\p{L}\\d])")
    private val technicalSuffix=Regex("^\\s*(?:[xX×]\\s*\\d|(?:GB|GiB|MB|MiB|TB|TiB|kbps|fps)\\b)",RegexOption.IGNORE_CASE)
    private val technicalStart=Regex("(?<!\\d)(?:4320|2160|1440|1080|720|576|480|360)p?\\b|\\b(?:WEB[- .]?DL|BluRay|BDRip|REMUX|HDTV|HDRip|x26[45]|H[ .]?26[45]|Remaster(?:ed)?)\\b",RegexOption.IGNORE_CASE)
    private val word = Regex("[\\p{L}\\d]+")
    private fun titlePrefix(movieTitle: String?): Regex? {
        val words = word.findAll(movieTitle.orEmpty()).map { Regex.escape(it.value) }.toList()
        if (words.isEmpty()) return null
        return Regex("^\\s*" + words.joinToString("[\\W_]+") + "(?=[\\W_]|$)", RegexOption.IGNORE_CASE)
    }

    fun releaseYear(text: String, movieTitle: String? = null) = parseYear(text, titlePrefix(movieTitle))

    private fun parseYear(text: String, prefix: Regex?): Int? {
        val raw = text.lineSequence().firstOrNull().orEmpty()
        // A number in the actual movie title (1917, 2001, Blade Runner 2049) is not its release year.
        val title = prefix?.replaceFirst(raw, "") ?: raw
        val beforeTechnical=technicalStart.find(title)?.range?.first?.let { title.substring(0,it) } ?: title
        return year.findAll(beforeTechnical).filterNot { match -> technicalSuffix.containsMatchIn(beforeTechnical.substring(match.range.last+1)) }
            .map { it.groupValues[1].toInt() }.filter { it in 1888..2099 }.lastOrNull()
    }
    internal fun allowsUnknownSize(stream:StreamChoice):Boolean =
        stream.sourceAddonHost in setOf("addonlatam.duckdns.org","plus.nuvehub.app","mg.homelabx.qzz.io","x.pepo.ar")
    fun allowed(stream: StreamChoice, type: String, movieYear: String?, maxBytes: Long, movieTitle: String? = null): Boolean =
        matcher(type, movieYear, maxBytes, movieTitle)(stream)

    // Compile a title pattern once per provider batch, not once per filename and display title.
    fun matcher(type: String, movieYear: String?, maxBytes: Long, movieTitle: String?): (StreamChoice) -> Boolean {
        val expected = if (type == "movie") movieYear?.take(4)?.toIntOrNull() else null
        val prefix = if (expected != null) titlePrefix(movieTitle) else null
        return checkRow@{ stream ->
            if (maxBytes > 0) {
                val bytes = StreamOrdering.bytes(stream)
                if ((bytes <= 0 && !allowsUnknownSize(stream)) || bytes > maxBytes) return@checkRow false
            }
            if (expected != null) {
                val actual = parseYear(stream.filename, prefix) ?: parseYear(stream.title, prefix)
                if (actual != null && actual != expected) return@checkRow false
            }
            StreamOrdering.playable(stream)
        }
    }
}
