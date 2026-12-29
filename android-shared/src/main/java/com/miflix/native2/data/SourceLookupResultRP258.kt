package com.miflix.native2.data

/**
 * A TV search can return usable rows before every installed source responds.
 * Incomplete rows are safe to display, never safe to reuse as a completed lookup.
 */
internal data class SourceLookupResultRP258<T>(
    val rows: List<T>,
    val complete: Boolean,
    val reports: Map<String, SourceProviderReport> = emptyMap()
) {
    fun <K> cacheIfComplete(cache: PlaybackLinkCache<K, SourceLookupResultRP258<T>>, key: K) {
        if (complete && rows.isNotEmpty()) cache.put(key, this)
    }

    companion object {
        // Providers retain their own bounded HTTP timeout. Allow queued requests
        // and an episode-number fallback to finish while displaying early batches.
        const val TV_DEADLINE_MS = 40_000L
    }
}
