package com.miflix.native2.player

/** In-memory, device-local diagnostic data. No source URLs, headers, identifiers or telemetry. */
internal class TvPlaybackProbeRP275 {
    data class Sample(val position: Long, val buffered: Long, val state: Int, val playing: Boolean,
        val wantsPlay: Boolean, val suppression: Int, val audioFrames: Int, val videoFrames: Int,
        val audioSelected: Boolean, val videoSelected: Boolean)
    private var firstPlaying: Sample? = null
    private var recent: Sample? = null
    private var lastPlaying: Sample? = null
    var audioClockStarts = 0
        private set
    var loadErrors = 0
        private set
    var lastHttpStatus: Int? = null
        private set
    fun observe(sample: Sample) {
        recent = sample
        if (sample.playing) {
            if (firstPlaying == null) firstPlaying = sample
            lastPlaying = sample
        }
    }
    fun audioClockStarted() { audioClockStarts++ }
    fun loadError(httpStatus: Int?) { loadErrors++; lastHttpStatus = httpStatus }
    fun reset() {
        firstPlaying = null; recent = null; lastPlaying = null
        audioClockStarts = 0; loadErrors = 0; lastHttpStatus = null
    }
    fun summary(compatibility: Boolean, audioTest: Boolean): String {
        val s = lastPlaying ?: recent
        val first = firstPlaying
        val mode = if (compatibility) "TB PCM stereo" else "normal"
        if (s == null) return "Local probe: $mode; no samples"
        val advance = if (first != null) (s.position - first.position) else 0
        val buffer = (s.buffered - s.position).coerceAtLeast(0)
        val audio = if (s.audioSelected) s.audioFrames.toString() else "off"
        val video = if (s.videoSelected) s.videoFrames.toString() else "off"
        return "Local probe: $mode; audio test=$audioTest; state=${s.state} playing=${s.playing} intent=${s.wantsPlay} suppress=${s.suppression}\n" +
            "pos=${s.position}ms delta=${advance}ms buffer=${buffer}ms · A=$audio V=$video clock=$audioClockStarts · load errors=$loadErrors" +
            (lastHttpStatus?.let { " HTTP $it" } ?: "")
    }
}
