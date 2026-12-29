package com.miflix.native2.data

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager

/** Conservative, deterministic thresholds for optional mobile work, not normal playback. */
internal object MobilePerformancePolicy {
    private const val MIB=1024L*1024L
    data class Resources(
        val unmetered:Boolean,val validated:Boolean,val powerSave:Boolean,val thermalStatus:Int,
        val batteryPercent:Int,val charging:Boolean,val lowRam:Boolean,val lowMemory:Boolean,
        val availableMemory:Long,val heapHeadroom:Long
    )
    fun allowArtwork(r:Resources)=r.unmetered && r.validated && !r.powerSave &&
        r.thermalStatus<2 && (r.charging || r.batteryPercent>=20) && !r.lowMemory &&
        r.availableMemory>=96*MIB && r.heapHeadroom>=24*MIB
    fun allowSourceWarmup(r:Resources)=allowArtwork(r) && !r.lowRam &&
        (r.charging || r.batteryPercent>=30) && r.availableMemory>=160*MIB && r.heapHeadroom>=48*MIB
    /** URL resolution is metadata-only; it doesn't need the memory budget of a second player. */
    fun allowLinkWarmup(r:Resources)=r.unmetered && r.validated && !r.powerSave && r.thermalStatus<3 &&
        (r.charging || r.batteryPercent>=20) && !r.lowMemory && r.availableMemory>=96*MIB && r.heapHeadroom>=24*MIB
    fun allowNextWindow(durationMs:Long,positionMs:Long,bufferedMs:Long):Boolean {
        val remaining=durationMs-positionMs
        return durationMs>=180_000 && positionMs>=0 && remaining in 8_000..60_000 &&
            bufferedMs-positionMs>=minOf(8_000L,remaining)
    }
    fun memoryFraction(heapBytes:Long,lowRam:Boolean):Double {
        val cap=if(lowRam) 32*MIB else 64*MIB
        return minOf(if(lowRam) .10 else .15, cap.toDouble()/heapBytes.coerceAtLeast(1))
    }

    /** Only resize known TMDB catalogue variants. Never alter foreign/signed URLs. */
    fun cardArtwork(url:String?,targetWidth:Int,isBackdrop:Boolean):String? {
        if(url==null || targetWidth<=0) return url
        val from=if(isBackdrop) "w1280" else "w500"
        val prefix="https://image.tmdb.org/t/p/$from/"
        if(!url.startsWith(prefix) || url.contains('?') || url.contains('#')) return url
        val size=if(isBackdrop) when {
            targetWidth<=300 -> "w300"
            targetWidth<=780 -> "w780"
            else -> from
        } else when {
            targetWidth<=185 -> "w185"
            targetWidth<=342 -> "w342"
            else -> from
        }
        return url.replaceFirst(prefix,"https://image.tmdb.org/t/p/$size/")
    }

    fun snapshot(context:Context):Resources?=runCatching {
        val app=context.applicationContext
        val am=app.getSystemService(ActivityManager::class.java) ?: return null
        val cm=app.getSystemService(ConnectivityManager::class.java) ?: return null
        val power=app.getSystemService(PowerManager::class.java) ?: return null
        val battery=app.getSystemService(BatteryManager::class.java) ?: return null
        val network=cm.getNetworkCapabilities(cm.activeNetwork)
        val memory=ActivityManager.MemoryInfo().also {am.getMemoryInfo(it)}
        val heap=Runtime.getRuntime()
        Resources(
            !cm.isActiveNetworkMetered,network?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)==true,
            power.isPowerSaveMode,if(Build.VERSION.SDK_INT>=29) power.currentThermalStatus else -1,
            battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).takeIf {it in 0..100} ?: -1,
            battery.isCharging,am.isLowRamDevice,memory.lowMemory,memory.availMem,
            heap.maxMemory()-(heap.totalMemory()-heap.freeMemory())
        )
    }.getOrNull()
}
