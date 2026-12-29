package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice

/** Explicit opt-in policy for the regular app. It never alters the user's installed manifest list. */
internal object NativePriorityRP295 {
    const val MARKER = "__native_priority_rp295__"
    const val NATIVE_ATTEMPTS = 3
    fun manifests(configured:List<String>,enabled:Boolean):List<String> =
        if(enabled) listOf(BundledAddonsRP12.mandanguita) else configured
    fun allowed(row:StreamChoice):Boolean = StreamOrdering.nativeRP77(row) || MandanguitaTracks.matches(row)
    fun providerRank(row:StreamChoice):Int = if(StreamOrdering.nativeRP77(row)) 0 else 1
    /** Early playback must never release a direct fallback while native lookup is pending. */
    fun earlyRows(rows:List<StreamChoice>,audio:String,spanishOnly:Boolean):List<StreamChoice> =
        rows.filter {InstantPlayRP287.nativeWarmable(it) && StreamOrdering.nativeAllowedRP77(it,audio,spanishOnly)}
}
