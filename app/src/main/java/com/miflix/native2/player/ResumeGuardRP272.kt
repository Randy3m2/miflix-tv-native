package com.miflix.native2.player

/** Only a moving playback clock proves a resume. Never count a seek as playback. */
internal class ResumeGuardRP272(private val saved:Long) {
    private var last=-1L
    private var moving=0L
    private var stuck=-1L
    var attempted=false
        private set
    var confirmed=false
        private set
    private var cancelled=false
    fun manualSeek() {cancelled=true}
    fun bookmark(position:Long)=if(attempted && !cancelled && !confirmed) maxOf(saved,position) else position
    fun sample(now:Long,position:Long,playing:Boolean,eligible:Boolean,error:Boolean):Long? {
        if(confirmed || cancelled) return null
        if(!eligible) {last=-1L;stuck=-1L;return null}
        val delta=position-last
        val advanced=last>=0 && playing && delta in 1L..2500L
        last=position
        if(advanced) {
            moving+=delta
            stuck=-1L
            if(moving>=3000L && position>=saved) confirmed=true
        }
        if(confirmed || attempted || saved<=0 || position>saved+12_000L) return null
        if(stuck<0L) stuck=now
        if(!error && (advanced || now-stuck<5500L)) return null
        attempted=true
        moving=0
        last=-1
        return (saved-12_000L).coerceAtLeast(0)
    }
}
