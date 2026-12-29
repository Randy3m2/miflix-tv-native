package com.miflix.native2.ui

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.runtime.*
import com.miflix.native2.model.StreamChoice
import kotlinx.coroutines.*
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** One native extractor at a time, even if a provider ignores coroutine cancellation. */
private object SceneFramesRP151 {
    private val cache=object:android.util.LruCache<String,Bitmap>(12*1024) {override fun sizeOf(key:String,value:Bitmap)=value.allocationByteCount/1024}
    private fun key(source:StreamChoice,time:Long)=source.url+source.requestHeaders.toSortedMap().toString()+"@"+time
    fun cached(source:StreamChoice,time:Long)=cache.get(key(source,time))
    val executor=Executors.newSingleThreadExecutor {r->Thread(r,"brunio-scene-preview").apply {isDaemon=true}}
    val busy=AtomicBoolean(false)
    private var sourceKey:String?=null
    private var reader:MediaMetadataRetriever?=null
    // Cache survives closing the scrub popup; the single reader is released after idle time.
    private val cleanup=Executors.newSingleThreadScheduledExecutor {r->Thread(r,"brunio-preview-idle").apply {isDaemon=true}}
    private var releaseTask:java.util.concurrent.ScheduledFuture<*>?=null
    @Synchronized fun active(){releaseTask?.cancel(false);releaseTask=null}
    @Synchronized fun release(){releaseTask?.cancel(false);releaseTask=cleanup.schedule({executor.execute {runCatching {reader?.release()};reader=null;sourceKey=null}},45,java.util.concurrent.TimeUnit.SECONDS)}
    suspend fun frame(source:StreamChoice,position:Long):Bitmap? {
        cached(source,position)?.let {return it}
        active()
        if(!source.url.startsWith("https://") && !source.url.startsWith("http://")) return null
        while(!busy.compareAndSet(false,true)) {delay(60);currentCoroutineContext().ensureActive()}
        return suspendCancellableCoroutine {continuation ->
            executor.execute {
                var retriever:MediaMetadataRetriever?=null
                var bitmap:Bitmap?=null
                try {
                    if(continuation.isActive) {
                        val key=source.url+source.requestHeaders.toSortedMap().toString()
                        if(sourceKey!=key || reader==null) {
                            runCatching {reader?.release()};reader=null;sourceKey=null
                            val next=MediaMetadataRetriever()
                            try {next.setDataSource(source.url,source.requestHeaders);reader=next;sourceKey=key} catch(e:Exception) {runCatching {next.release()};throw e}
                        }
                        retriever=reader!!
                        if(continuation.isActive) {
                            bitmap=if(android.os.Build.VERSION.SDK_INT>=27) retriever.getScaledFrameAtTime(position*1000L,MediaMetadataRetriever.OPTION_CLOSEST_SYNC,320,180)
                            else null // Older TVs retain the timestamp without allocating a full-resolution frame.
                        }
                    }
                } catch(_:Exception) {runCatching {reader?.release()};reader=null;sourceKey=null} finally {busy.set(false)}
                bitmap?.let {cache.put(key(source,position),it)}
                if(continuation.isActive) continuation.resumeWith(Result.success(bitmap))
            }
        }
    }
}

/** Picture near [position], or null until it is ready. The last one stays while the next loads. */
@Composable
internal fun rememberSceneFrameRP298(source:StreamChoice,position:Long,allowed:Boolean):Bitmap? {
    val key=position/10_000L*10_000L
    var image by remember(source.url,source.requestHeaders) {mutableStateOf<Bitmap?>(SceneFramesRP151.cached(source,key))}
    DisposableEffect(source.url,source.requestHeaders) {SceneFramesRP151.active();onDispose {SceneFramesRP151.release()}}
    LaunchedEffect(source.url,source.requestHeaders,key,allowed) {
        SceneFramesRP151.cached(source,key)?.let {image=it;return@LaunchedEffect}
        if(!allowed) {image=null;return@LaunchedEffect}
        delay(160)
        image=withTimeoutOrNull(6_500) {SceneFramesRP151.frame(source,key)}
    }
    return image
}
