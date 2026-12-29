package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import com.miflix.native2.model.SubtitleChoice

/** Local, bounded startup policy. Manual sources, Easy/Lite, parties and live playback opt out. */
internal object InstantPlayRP287 {
    const val WARM_JOIN_MS=200L
    const val EARLY_GRACE_MS=1500L
    const val LATE_FALLBACK_WAIT_MS=2500L
    const val NATIVE_PREPARE_MS=15_000L
    const val STARTUP_RETRY_WINDOW_MS=45_000L
    const val START_BUFFER_MS=750
    const val REBUFFER_MS=2000

    fun enabled(easy:Boolean,lite:Boolean,party:Boolean,kids:Boolean=false)=!easy && !lite && !party && !kids
    fun mobile(packageName:String)=packageName=="com.brunio.mobile" || packageName.startsWith("com.brunio.mobile.")
    fun direct(row:StreamChoice)=row.nativeSource==null &&
        (row.url.startsWith("https://",true) || row.url.startsWith("http://",true)) && StreamOrdering.playable(row)

    /** A native row is an exact verified cached-file descriptor, not a playable URL yet. */
    fun nativeWarmable(row:StreamChoice)=row.nativeSource?.let {it.hash.matches(Regex("(?i)[a-f0-9]{40}")) && it.fileSize>0 && it.fileName.isNotBlank()}==true &&
        row.url.startsWith("brunio-native://") && StreamOrdering.playable(row)

    /** Don't start a known wrong-language release to save a fraction of a second. */
    fun earlyRows(rows:List<StreamChoice>,audio:String):List<StreamChoice> {
        val directRows=rows.filter(::direct)
        if(audio.isBlank()) return directRows
        val preferred=directRows.filter {StreamLanguagePriority.hasAudio(
            it.audioLanguages.joinToString(" "),"${it.name}\n${it.title}\n${it.filename}",audio)}
        return preferred.ifEmpty {
            directRows.filter {it.audioLanguages.isEmpty() && StreamLanguagePriority.rank("","${it.name}\n${it.title}\n${it.filename}")==2}
        }
    }

    /** Delay other sidecars until requested; keep all choices in the subtitle picker. */
    fun initialSubtitles(rows:List<SubtitleChoice>,language:String?):List<SubtitleChoice> {
        if(language.isNullOrBlank() || language=="off") return emptyList()
        return rows.filter {StreamLanguagePriority.languageMatches(it.lang,language)}
            .distinctBy {it.url}.take(1)
    }

    fun canWarmTvLink(lowMemory:Boolean,availableBytes:Long,heapHeadroom:Long,unmetered:Boolean):Boolean =
        !lowMemory && availableBytes>=64L*1024*1024 && heapHeadroom>=16L*1024*1024 && unmetered

    // Two simultaneous video decoders are much more expensive than a URL lookup.
    fun canPrebufferTvNext(lowRam:Boolean,lowMemory:Boolean,memoryClass:Int,availableBytes:Long,heapHeadroom:Long):Boolean =
        !lowRam && !lowMemory && memoryClass>=256 && availableBytes>=256L*1024*1024 && heapHeadroom>=64L*1024*1024

    fun canPrebuffer(lowRam:Boolean,lowMemory:Boolean,memoryClass:Int,availableBytes:Long,heapHeadroom:Long,unmetered:Boolean):Boolean =
        !lowRam && !lowMemory && memoryClass>=192 && availableBytes>=160L*1024*1024 &&
            heapHeadroom>=48L*1024*1024 && unmetered
}

/** No URLs, title, tokens or other identifying data. Monotonic milliseconds, local to one playback. */
class InstantPlayTraceRP287(private val startedAt:Long) {
    data class Snapshot(val searchMs:Long?,val preparationMs:Long?,val playerReadyMs:Long?,val firstFrameMs:Long?,val retries:Int,val warmed:Boolean)
    private var sources:Long?=null
    private var prepared:Long?=null
    private var ready:Long?=null
    private var frame:Long?=null
    private var retries=0
    private var warmed=false
    private var bufferingSince:Long?=null
    private var bufferingEvents=0
    private var bufferingMs=0L
    private var playbackErrors=0
    data class Health(val events:Int,val bufferingMs:Long,val errors:Int)
    @Synchronized fun bufferState(now:Long,buffering:Boolean) {
        if(frame==null) return
        if(buffering && bufferingSince==null) {bufferingEvents++;bufferingSince=now}
        else if(!buffering) {bufferingSince?.let {bufferingMs+=(now-it).coerceAtLeast(0)};bufferingSince=null}
    }
    @Synchronized fun recordError() {playbackErrors++}
    @Synchronized fun health(now:Long)=Health(bufferingEvents,bufferingMs+(bufferingSince?.let {(now-it).coerceAtLeast(0)} ?: 0L),playbackErrors)
    @Synchronized fun sourcesReady(now:Long) {if(sources==null) sources=now.coerceAtLeast(startedAt)}
    @Synchronized fun linkReady(now:Long,warm:Boolean) {if(prepared==null) {prepared=now.coerceAtLeast(sources ?: startedAt);warmed=warmed || warm}}
    @Synchronized fun markWarm() {warmed=true}
    @Synchronized fun playerReady(now:Long) {if(ready==null) ready=now.coerceAtLeast(startedAt)}
    @Synchronized fun firstFrame(now:Long) {if(frame==null) frame=now.coerceAtLeast(startedAt)}
    @Synchronized fun mayRetry(now:Long)=frame!=null || now-startedAt<InstantPlayRP287.STARTUP_RETRY_WINDOW_MS
    @Synchronized fun retry() {retries++}
    @Synchronized fun snapshot()=Snapshot(sources?.minus(startedAt),prepared?.let {it-(sources ?: startedAt)},
        ready?.let {(it-(prepared ?: startedAt)).coerceAtLeast(0)},frame?.minus(startedAt),retries,warmed)
}
