package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import com.miflix.native2.model.SubtitleChoice
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URLEncoder

class SubtitleRepository(
    private val v3BaseUrl: String = "https://opensubtitles-v3.strem.io",
    private val officialFallbackBaseUrl: String = "https://opensubtitles.strem.io/stremio/v1",
    private val fetch:suspend (String)->String = {Http.text(it,timeoutMs=12000)}
) {
    suspend fun resolve(
        imdbId: String,
        type: String,
        season: Int = 0,
        episode: Int = 0,
        stream: StreamChoice? = null,
        preferredLanguage:String=""
    ): List<SubtitleChoice> {
        val primary = resolveFrom(v3BaseUrl, "OpenSubtitles v3", imdbId, type, season, episode, stream)
        val hasEs = primary.any { it.lang == "es" }
        val hasEn = primary.any { it.lang == "en" }
        val preferred=normalizeLang(preferredLanguage).takeUnless {it=="off"}.orEmpty()
        val complete=if(preferred.isBlank()) hasEs && hasEn else primary.any {StreamLanguagePriority.languageMatches(it.lang,preferred)}
        if (complete && stream==null) return prioritize(primary,preferred)

        val fallback = resolveFrom(officialFallbackBaseUrl, "OpenSubtitles official fallback", imdbId, type, season, episode, stream)
        return prioritize(primary + fallback,preferred)
    }

    private suspend fun resolveFrom(
        baseUrl: String,
        sourceName: String,
        imdbId: String,
        type: String,
        season: Int,
        episode: Int,
        stream: StreamChoice?
    ): List<SubtitleChoice> {
        val stremioType = if (type == "series") "series" else "movie"
        val videoId = if (stremioType == "series") "$imdbId:$season:$episode" else imdbId
        val extra = buildList {
            stream?.videoHash?.takeIf { it.matches(Regex("(?i)[a-f0-9]{16}")) }?.let { add("videoHash=${enc(it)}") }
            stream?.videoSize?.takeIf { it > 0 }?.let { add("videoSize=$it") }
            stream?.filename?.takeIf { it.isNotBlank() }?.let { add("filename=${enc(it.substringAfterLast('/').substringAfterLast('\\'))}") }
        }.joinToString("&").ifBlank { "*" }

        // Keep the file-specific and generic alternatives, visibly distinguished.
        // The provider may return generic matches even to a file query.
        return coroutineScope {
            suspend fun lookup(query:String,fileQuery:Boolean):List<SubtitleChoice> = try {
                val text=withTimeoutOrNull(6000L) {fetch("$baseUrl/subtitles/$stremioType/$videoId/$query.json")}
                if(text==null) emptyList() else parse(text,sourceName,stream,season,episode,fileQuery)
            } catch(e:CancellationException) {throw e} catch(_:Exception) {emptyList()}
            if(extra=="*") lookup("*",false)
            else {
                val exact=async {lookup(extra,true)}
                val generic=async {lookup("*",false)}
                prioritize(exact.await()+generic.await(),"")
            }
        }
    }

    private fun parse(text: String, sourceName: String, stream:StreamChoice?, season:Int, episode:Int, fileQuery:Boolean): List<SubtitleChoice> {
        val a = JSONObject(text).optJSONArray("subtitles") ?: return emptyList()
        return (0 until minOf(a.length(),100)).mapNotNull { i ->
            val x = a.optJSONObject(i) ?: return@mapNotNull null
            val url = x.optString("url").takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: return@mapNotNull null
            val lang = normalizeLang(x.optString("lang"))
            val release=x.optString("filename").ifBlank {x.optString("release")}.ifBlank {x.optString("releaseName")}
            val remoteHash=x.optString("videoHash").ifBlank {x.optString("moviehash")}
            if(season>0 && episode>0) {
                if(x.has("season") && x.optInt("season",season)!=season || x.has("episode") && x.optInt("episode",episode)!=episode) return@mapNotNull null
                if(release.isNotBlank() && hasEpisodeMarker(release) && !NativeSourceMatching.episodeMatches(release,season,episode)) return@mapNotNull null
            }
            val hashExact=stream?.videoHash?.let {it.matches(Regex("(?i)[a-f0-9]{16}")) && it.equals(remoteHash,true)}==true
            val nameExact=stream?.filename?.let {it.isNotBlank() && release.isNotBlank() && releaseStem(it)==releaseStem(release)}==true
            val match=when {hashExact->"hash match";nameExact->"file match";fileQuery->"file search";else->"episode search"}
            val base=x.optString("label").ifBlank {when(lang) {"es"->"Español";"en"->"English";"ko"->"Korean · 한국어";"fr"->"Français";else->x.optString("lang","Subtitle")}}
            val label=listOf(base,release.take(110),match).filter {it.isNotBlank()}.distinct().joinToString(" · ")
            SubtitleChoice(url,lang,label,source="$sourceName · $match")
        }
    }
    private fun releaseStem(name:String)=NativeSourceMatching.normalize(name.substringAfterLast('/').substringAfterLast('\\').replace(Regex("(?i)\\.(mkv|mp4|avi|srt|vtt|ass|ssa)$"),""))
    private fun hasEpisodeMarker(name:String)=Regex("(?i)(?:^|[^a-z0-9])s\\d{1,2}[ ._\\-]*e\\d{1,3}|(?:^|[^a-z0-9])\\d{1,2}x\\d{1,3}").containsMatchIn(name)
    private fun matchRank(row:SubtitleChoice)=when {row.source.endsWith("hash match")->0;row.source.endsWith("file match")->1;row.source.endsWith("file search")->2;else->3}
    private fun prioritize(rows: List<SubtitleChoice>,preferred:String): List<SubtitleChoice> = rows
        .sortedWith(compareBy<SubtitleChoice> { if(preferred.isNotBlank() && StreamLanguagePriority.languageMatches(it.lang,preferred)) -1 else languageRank(it.lang) }.thenBy {matchRank(it)})
        .distinctBy { it.url }

    private fun normalizeLang(raw: String): String {
        val x = raw.trim().lowercase()
        return when (x) {
            "spa", "esp", "es-es", "es-la", "es_419", "es-419", "es-latam", "es-mx", "spanish", "español" -> "es"
            "eng", "en-us", "en-gb", "english" -> "en"
            "por", "pt-br", "pt-pt", "portuguese" -> "pt"
            "fre", "fra", "fr-fr", "fr-ca", "français", "french" -> "fr"
            else -> StreamLanguagePriority.normalizeKoreanLanguage(x)
        }
    }

    private fun languageRank(lang: String): Int = when (normalizeLang(lang)) {
        "es" -> 0
        "en" -> 1
        else -> 2
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
}
