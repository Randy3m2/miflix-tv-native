package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import com.miflix.native2.model.SubtitleChoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import org.json.JSONObject
import java.net.URI

class StreamRepository internal constructor(initialManifestUrl:String,
    private val fetch:suspend (String,Int)->String) {
    constructor(initialManifestUrl:String):this(initialManifestUrl,{url,timeout ->AddonHttpRP12.text(url,timeout)})
    private val torrentCounts=java.util.concurrent.ConcurrentHashMap<String,Int>()
    fun hasTorrentOnlyResults():Boolean = manifests().any {(torrentCounts[it] ?: 0)>0}

    private data class ManifestInfo(val name:String,val streams:Boolean,val at:Long)
    private val statuses=java.util.concurrent.ConcurrentHashMap<String,String>()
    fun status(manifest:String):String = statuses[manifest].orEmpty()
    fun addonLabel(manifest:String):String = label(manifest,manifests().indexOf(manifest).coerceAtLeast(0))
    private val metadata=java.util.concurrent.ConcurrentHashMap<String,ManifestInfo>()
    private fun label(manifest:String,position:Int):String {
        val host=runCatching {URI(manifest.replace("|","%7C")).host}.getOrNull().orEmpty().ifBlank {"Add-on"}
        val known=when(host) {"peerflix.mov","addon.peerflix.mov"->"Peerflix";"addonlatam.duckdns.org"->"Addon Latam";"mg.homelabx.qzz.io"->"Deepflix";"torrentio.strem.fun"->"Torrentio";"comet.feels.legal","comet.elfhosted.com"->"Comet";else->host}
        return if(manifest==BundledAddonsRP12.mandanguita) "Mandanguita TV" else (metadata[manifest]?.name?.takeIf {it.isNotBlank()} ?: known)+" · "+(position+1)
    }
    suspend fun inspectSourceAddons() = coroutineScope {
        manifests().map {manifest ->async {info(manifest)}}.awaitAll()
        Unit
    }
    internal fun sourceAddons():List<InstalledSourceAddonRP2> = manifests().mapIndexedNotNull {index,url ->
        if(metadata[url]?.streams==false) null else InstalledSourceAddonRP2(AddonPriorityRP2.id(url),label(url,index),runCatching {URI(url).host.orEmpty()}.getOrDefault(""))
    }
    fun sourceAddonNames():List<String> = manifests().mapIndexedNotNull {index,url ->if(metadata[url]?.streams==false) null else label(url,index)}
    private suspend fun info(manifest:String):ManifestInfo {
        val now=System.currentTimeMillis()
        metadata[manifest]?.takeIf {now-it.at<6*60*60_000L}?.let {return it}
        return try {
            val json=JSONObject(fetch(manifest,2000))
            val resources=json.optJSONArray("resources")
            if(json.optJSONObject("behaviorHints")?.optBoolean("configurationRequired")==true)
                statuses[manifest]="Configuration required"
            val streams=resources==null || (0 until resources.length()).any {i ->val r=resources.opt(i);r=="stream" || (r as? JSONObject)?.optString("name")=="stream"}
            ManifestInfo(json.optString("name").replace(Regex("[\\r\\n]")," ").take(64),streams,now).also {metadata[manifest]=it}
        } catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {ManifestInfo("",true,now).also {metadata[manifest]=it}}
    }
    private val manifestUrls = linkedSetOf<String>()

    init {
        addManifest(initialManifestUrl)
    }

    var manifestUrl: String
        get() = manifestUrls.firstOrNull().orEmpty()
        set(value) {
            if (value.isNotBlank()) {
                manifestUrls.remove(value.trim().replace("|","%7C"))
                val copy = manifestUrls.toList()
                manifestUrls.clear()
                manifestUrls.add(value.trim().replace("|","%7C"))
                manifestUrls.addAll(copy)
            }
        }

    fun manifests(): List<String> = manifestUrls.toList()

    fun setManifests(values: Collection<String>) {
        manifestUrls.clear()
        values.map { it.trim() }.filter { it.isNotBlank() }.forEach { addManifest(it) }
    }

    fun addManifest(value: String): Boolean {
        val clean = value.trim().replace("|","%7C")
        if (clean.isBlank()) return false
        val normalized = if (clean.endsWith("/manifest.json")) clean else clean.trimEnd('/') + "/manifest.json"
        return manifestUrls.add(normalized)
    }

    fun removeManifest(value: String) {
        manifestUrls.remove(value.trim().replace("|","%7C"))
    }

    // TV records every provider independently and ranks the combined rows only once.
    internal suspend fun resolveForTv(
        lookup: TvSourceLookup, imdbId: String, type: String, season: Int, episode: Int,
        movieYear: String?, maxBytes: Long, movieTitle: String?
    ): List<StreamChoice> = coroutineScope {
        val manifests = manifestUrls.toList()
        check(manifests.isNotEmpty()) { "No stream add-on is configured" }
        manifests.mapIndexed { index, manifest ->
            async {
                val key = SourcePickerGroupingRP259.installedKey(AddonPriorityRP2.id(manifest))
                lookup.provider(key) { timeout ->
                    readBatch(manifest, index, imdbId, type, season, episode, movieYear,
                        maxBytes, movieTitle, timeout, checkManifest = false, requireStreams = true)
                }
            }
        }.awaitAll().flatten()
    }

    /** Mobile uses one bounded attempt per provider and publishes successful rows immediately. */
    internal suspend fun resolveForMobile(
        lookup:TvSourceLookup, imdbId:String, type:String, season:Int, episode:Int,
        movieYear:String?, maxBytes:Long, movieTitle:String?
    ):List<StreamChoice> = coroutineScope {
        val manifests=manifestUrls.toList()
        check(manifests.isNotEmpty()) { "No stream add-on is configured" }
        manifests.mapIndexed { index,manifest -> async {
            val key=SourcePickerGroupingRP259.installedKey(AddonPriorityRP2.id(manifest))
            lookup.provider(key,timeouts=listOf(8_000)) {timeout->
                readBatch(manifest,index,imdbId,type,season,episode,movieYear,maxBytes,movieTitle,timeout,checkManifest=true,requireStreams=true)
            }
        }}.awaitAll().flatten()
    }

    private suspend fun readBatch(
        manifest: String, index: Int, imdbId: String, type: String, season: Int, episode: Int,
        movieYear: String?, maxBytes: Long, movieTitle: String?, timeout: Int,
        checkManifest: Boolean, requireStreams: Boolean = false
    ): ProviderBatch = withContext(Dispatchers.Default) {
        val raw = resolveOne(manifest, index, imdbId, type, season, episode, timeoutMs = timeout,
            checkManifest = checkManifest, requireStreams = requireStreams)
        val allowed = StreamFilters.matcher(type, movieYear, maxBytes, movieTitle)
        val context = currentCoroutineContext()
        val accepted = raw.filterIndexed { i, row ->
            if (i % 32 == 0) context.ensureActive()
            allowed(row)
        }
        val unknownSize = if (maxBytes > 0)
            raw.count { StreamOrdering.bytes(it) <= 0 && !StreamFilters.allowsUnknownSize(it) } else 0
        val torrents = torrentCounts[manifest] ?: 0
        statuses[manifest] = "Returned: ${raw.size} · Available: ${accepted.size}" +
            (if (unknownSize > 0) " · Hidden (unknown size): $unknownSize" else "") +
            (if (torrents > 0) " · Torrents ignored: $torrents" else "")
        ProviderBatch(accepted, raw.size, torrents)
    }

    suspend fun resolve(imdbId: String, type: String, season: Int = 0, episode: Int = 0, movieYear: String? = null, maxBytes: Long = 0, movieTitle: String? = null, preferredAudio: String = "", onProviderFailure: (() -> Unit)? = null, onBatch: (suspend (List<StreamChoice>) -> Unit)? = null): List<StreamChoice> = coroutineScope {
        val manifests = manifestUrls.toList()
        if (manifests.isEmpty()) throw IllegalStateException("No stream add-on is configured")
        val rows = manifests.mapIndexed { index,manifest ->
            async {
                val batch = try {
                    readBatch(manifest, index, imdbId, type, season, episode, movieYear, maxBytes,
                        movieTitle, if (onBatch == null) 8000 else 15000, checkManifest = onBatch == null).rows
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val configured = statuses[manifest] == "Configuration required"
                    statuses[manifest] = if (configured) "Configuration required" else
                        if (e is AddonHttpFailureRP12) "HTTP ${e.status}" else if (e is HttpFailure) "HTTP ${e.status}" else "Request failed"
                    null
                }
                if (batch == null) onProviderFailure?.invoke()
                else if (batch.isNotEmpty()) onBatch?.invoke(batch)
                batch.orEmpty()
            }
        }.awaitAll().flatten()
        withContext(Dispatchers.Default) { StreamOrdering.sorted(rows, preferredAudio) }
    }

    /** Availability probe: two providers at a time, stop at the first accepted direct source. */
    internal suspend fun firstSourceRP182(imdbId:String,type:String,season:Int=0,episode:Int=0,
        movieYear:String?=null,maxBytes:Long=0,movieTitle:String?=null):List<StreamChoice> {
        for(batch in manifests().withIndex().toList().chunked(2)) {
            val result=coroutineScope {
                val channel=kotlinx.coroutines.channels.Channel<List<StreamChoice>>(2)
                val jobs=batch.map {entry->async(kotlinx.coroutines.Dispatchers.Default) {
                    val rows=try {
                        resolveOne(entry.value,entry.index,imdbId,type,season,episode,maxAccepted=1,timeoutMs=4000,
                            accept={StreamFilters.allowed(it,type,movieYear,maxBytes,movieTitle)})
                    } catch(e:kotlinx.coroutines.CancellationException) {throw e} catch(_:Exception) {emptyList()}
                    channel.send(rows)
                }}
                try {
                    var found=emptyList<StreamChoice>()
                    for(index in jobs.indices) {
                        val rows=channel.receive()
                        if(rows.isNotEmpty()) {found=rows;break}
                    }
                    found
                } finally {jobs.forEach {it.cancel()};channel.cancel()}
            }
            if(result.isNotEmpty()) return result
        }
        return emptyList()
    }

    private suspend fun resolveOne(manifest: String, index:Int, imdbId: String, type: String, season: Int, episode: Int,
        maxAccepted:Int=Int.MAX_VALUE,timeoutMs:Int=8000,checkManifest:Boolean=true,requireStreams:Boolean=false,accept:(StreamChoice)->Boolean={true}): List<StreamChoice> = coroutineScope {
        val base = manifest.removeSuffix("/manifest.json")
        val stremioType = if (type == "series") "series" else "movie"
        val mediaId = if (stremioType == "series") "$imdbId:$season:$episode" else imdbId
        torrentCounts[manifest]=0
        if(metadata[manifest]?.streams==false) return@coroutineScope emptyList()
        // The manual picker can use the installed add-on label even on a cold cache.
        // Its first playable batch only depends on the stream endpoint.
        val manifestInfo=if(checkManifest) async {info(manifest)} else null
        val json=JSONObject(fetch("$base/stream/$stremioType/$mediaId.json",timeoutMs))
        if(manifestInfo?.await()?.streams==false) return@coroutineScope emptyList()
        val addonName = label(manifest,index)
        val addonId = AddonPriorityRP2.id(manifest)
        val a = if (requireStreams) json.getJSONArray("streams")
            else json.optJSONArray("streams") ?: return@coroutineScope emptyList()
        val context=kotlinx.coroutines.currentCoroutineContext()
        torrentCounts[manifest]=if(maxAccepted!=Int.MAX_VALUE) 0 else (0 until a.length()).count {i ->
            if(i%32==0) context.ensureActive()
            val row=a.optJSONObject(i)
            row!=null && row.optString("url").let {url ->
                !url.startsWith("http://") && !url.startsWith("https://") &&
                    (row.optString("infoHash").isNotBlank() || url.startsWith("magnet:"))
            }
        }
        (0 until a.length()).asSequence().mapNotNull { i ->
            if(i%32==0) context.ensureActive()
            val s = a.optJSONObject(i) ?: return@mapNotNull null
            val rawUrl=s.optString("url").trim()
            val direct=rawUrl.takeIf {it.startsWith("http://") || it.startsWith("https://")}
            val url=direct ?: return@mapNotNull null
            val hints = s.optJSONObject("behaviorHints")
            val filename = hints?.optString("filename").orEmpty().ifBlank {s.optString("filename")}
            val videoHash = hints?.optString("videoHash").orEmpty()
            val videoSize = hints?.optLong("videoSize", 0L) ?: 0L
            // Only explicit audio fields; subtitle language is not audio evidence.
            fun languageValues(value: Any?): List<String> = when(value) {
                is org.json.JSONArray -> (0 until value.length()).mapNotNull { value.optString(it).takeIf { x -> x.isNotBlank() } }
                is String -> value.split(Regex("[,;|/\\s]+" )).filter { it.isNotBlank() }
                else -> emptyList()
            }
            val audioLanguages = (languageValues(s.opt("audioLanguages")) + languageValues(s.opt("languages")) +
                languageValues(s.opt("audioLanguage")) + languageValues(hints?.opt("audioLanguages"))).map {if(manifest==BundledAddonsRP12.mandanguita) MandanguitaLanguage.canonical(it) else it}.distinct()
            val subs = s.optJSONArray("subtitles")?.let { sa ->
                (0 until sa.length()).mapNotNull { si ->
                    val sub = sa.optJSONObject(si) ?: return@mapNotNull null
                    val su = sub.optString("url").takeIf { it.startsWith("http") } ?: return@mapNotNull null
                    SubtitleChoice(su, normalizeLang(if(manifest==BundledAddonsRP12.mandanguita) MandanguitaLanguage.canonical(sub.optString("lang")) else sub.optString("lang")), sub.optString("label"), source = addonName)
                }
            } ?: emptyList()
            val proxy=hints?.optJSONObject("proxyHeaders")?.optJSONObject("request")
            val headers=proxy?.keys()?.asSequence()?.associateWith {proxy.optString(it)} ?: emptyMap()
            StreamChoice(
                name = if(manifest==BundledAddonsRP12.mandanguita) "Mandanguita TV" else s.optString("name", addonName),
                title = listOf(s.optString("title").ifBlank {s.optString("name","Stream")},s.optString("description"))
                    .filter {it.isNotBlank()}.distinct().joinToString("\n"),
                url = url,
                subtitles = subs,
                filename = filename,
                videoHash = videoHash,
                videoSize = videoSize,
                addonName = addonName,
                requestHeaders = headers,
                sourceAddonHost = runCatching {URI(manifest).host.orEmpty().lowercase(java.util.Locale.ROOT)}.getOrDefault(""),
                sourceAddonId = addonId,
                audioLanguages = audioLanguages
            )
        }.filter(accept).take(maxAccepted).toList()
    }

    private fun normalizeLang(raw: String): String {
        val x = raw.trim().lowercase()
        return when (x) {
            "spa", "es-es", "es_419", "spanish", "español" -> "es"
            "eng", "en-us", "en-gb", "english" -> "en"
            else -> StreamLanguagePriority.normalizeKoreanLanguage(x).ifBlank {raw}
        }
    }

}
