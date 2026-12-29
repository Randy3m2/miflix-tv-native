package com.miflix.native2.data

import com.miflix.native2.model.PlaybackProgress

internal object ContinueWatchingPolicyRP10 {
    private val titleId=Regex("^tmdb:(movie|series):\\d+$")
    fun eligible(row:PlaybackProgress):Boolean =
        row.duration>0 && row.position>=5000L && row.percent in 0.0..95.0
    fun dismissalKey(id: String) = "continue-hidden:$id"
    fun listed(id: String, progress: Map<String,PlaybackProgress>): Boolean {
        val row = progress[id] ?: return false
        return eligible(row) && row.updatedAt > (progress[dismissalKey(id)]?.updatedAt ?: -1L)
    }
    fun ids(progress:Map<String,PlaybackProgress>,limit:Int=10):List<String> =
        progress.entries.filter {(id,_) ->titleId.matches(id) && listed(id,progress)}
            .sortedByDescending {it.value.updatedAt}.take(limit).map {it.key}
}
