package com.miflix.native2.data

import android.content.Context
import android.app.ActivityManager
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.imageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.CachePolicy
import coil3.request.SuccessResult
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.util.LinkedHashMap
import okio.Path.Companion.toPath

/**
 * RP204: one Coil loader for TV and Mobile. Limits RAM on smaller TV boxes;
 * a shared disk cache avoids fetching the same posters during navigation.
 */
object BrunioImageCacheRP204 {
    fun install(context:Context) {
        SingletonImageLoader.setSafe { app ->
            val am=app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val lowRam=am?.let {it.isLowRamDevice || it.memoryClass<=128}==true
            val mobile=app.packageName.startsWith("com.brunio.mobile")
            val fraction=if(LiteEdition.enabled) 0.07 else if(mobile) MobilePerformancePolicy.memoryFraction(Runtime.getRuntime().maxMemory(),lowRam) else MobilePerformancePolicy.memoryFraction(Runtime.getRuntime().maxMemory(),lowRam)
            ImageLoader.Builder(app)
                .memoryCache {
                    MemoryCache.Builder()
                        .maxSizePercent(app,fraction)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(app.cacheDir.resolve("brunio_images").absolutePath.toPath())
                        .maxSizeBytes(if(LiteEdition.enabled) 50L*1024*1024 else if(lowRam) 70L*1024*1024 else 150L*1024*1024)
                        .build()
                }
                .build()
        }
    }

    // A single cancellable disk warmup at a time on mobile. Do not enqueue
    // several offscreen rails or retain additional decoded bitmaps.
    private val mobileSlot=Semaphore(1)
    private val mobileRecent=LinkedHashMap<String,Long>(48,.75f,true)
    @Synchronized private fun mobileFresh(url:String,now:Long):Boolean =
        mobileRecent[url]?.let {now-it in 0L..119_999L}==true
    @Synchronized private fun mobileRemember(url:String,now:Long) {
        mobileRecent[url]=now
        while(mobileRecent.size>48) mobileRecent.remove(mobileRecent.keys.first())
    }
    suspend fun prefetchMobile(context:Context,urls:List<String>,landscape:Boolean) {
        val app=context.applicationContext
        if(!app.packageName.startsWith("com.brunio.mobile")) return
        if(MobilePerformancePolicy.snapshot(app)?.let(MobilePerformancePolicy::allowArtwork)!=true) return
        if(!mobileSlot.tryAcquire()) return
        try {
            val loader=app.imageLoader
            for(url in urls.distinct().filter {it.startsWith("https://")}.take(2)) {
                currentCoroutineContext().ensureActive()
                if(MobilePerformancePolicy.snapshot(app)?.let(MobilePerformancePolicy::allowArtwork)!=true) break
                if(mobileFresh(url,android.os.SystemClock.elapsedRealtime())) continue
                val image=ImageRequest.Builder(app).data(url)
                    .size(if(landscape) 320 else 240,if(landscape) 180 else 360)
                    .memoryCachePolicy(CachePolicy.DISABLED).build()
                if(loader.execute(image) is SuccessResult) mobileRemember(url,android.os.SystemClock.elapsedRealtime())
            }
        } finally {mobileSlot.release()}
    }
    fun trimMobile(context:Context,level:Int) {
        // Applies to regular TV too. UI_HIDDEN alone is not memory pressure. Keep the disk cache intact.
        if(level==android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            level==android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level>=android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            context.applicationContext.imageLoader.memoryCache?.clear()
        }
    }

    // Constrain preloads: at most the three adjacent posters, with a short
    // same-process suppression window. No cloud logs or Supabase calls.
    private val recent=LinkedHashMap<String,Long>(48,0.75f,true)
    @Synchronized private fun shouldFetch(url:String,now:Long):Boolean {
        val before=recent[url]
        if(before!=null && now-before<120_000L) return false
        recent[url]=now
        while(recent.size>48) recent.remove(recent.keys.first())
        return true
    }
    fun prefetch(context:Context,urls:List<String>) {
        if(LiteEdition.enabled) return
        val app=context.applicationContext
        val am=app.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memory=ActivityManager.MemoryInfo()
        if(am!=null) {am.getMemoryInfo(memory);if(memory.lowMemory || am.isLowRamDevice || am.memoryClass<=128) return}
        val now=android.os.SystemClock.elapsedRealtime()
        val loader=app.imageLoader
        urls.distinct().filter {it.startsWith("https://")}.take(3).forEach {url->
            if(shouldFetch(url,now)) {
                loader.enqueue(ImageRequest.Builder(context.applicationContext)
                    .data(url).size(240,360).build())
            }
        }
    }
}
