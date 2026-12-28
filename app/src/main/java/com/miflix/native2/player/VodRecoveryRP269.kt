package com.miflix.native2.player

/** One instance per playback ID. A proven stream is never an automatic fallback candidate. */
internal class VodRecoveryRP269 {
    var started=false
        private set
    private var attempts=0
    private var healthySince=-1L
    private var stalledSince=-1L
    private var continuousSince=-1L
    private var waitingSince=-1L
    private var windowStartBuffer=0L
    private var buffered=-1L
    private var due=-1L
    private var offered=false
    enum class Action { WAIT, PREPARE, REBUFFER, ASK }
    fun confirm() { started=true }
    fun reset() {
        attempts=0
        offered=false
        clearTimers()
    }
    private fun clearTimers() {
        healthySince=-1L
        stalledSince=-1L
        continuousSince=-1L;waitingSince=-1L
        buffered=-1L
        due=-1L
    }
    fun tick(now:Long,eligible:Boolean,playing:Boolean,buffering:Boolean,bufferEnd:Long,
             code:Int?,http:Int?):Action {
        if(!started || !eligible) {clearTimers();return Action.WAIT}
        if(playing && code==null) {
            offered=false
            continuousSince=-1L;waitingSince=-1L
            stalledSince=-1L
            due=-1L
            if(healthySince<0) healthySince=now
            if(now-healthySince>=30_000L) attempts=0
            return Action.WAIT
        }
        healthySince=-1L
        if(offered) return Action.WAIT
        if(code==null) {
            due=-1L
            if(!buffering) {continuousSince=-1L;waitingSince=-1L;stalledSince=-1L;return Action.WAIT}
            if(continuousSince<0) continuousSince=now
            // Meaningful downloads may continue. A trickle must not defer recovery forever.
            if(waitingSince<0 || bufferEnd-windowStartBuffer>=10_000L) {
                waitingSince=now
                windowStartBuffer=bufferEnd
            }
            if(stalledSince<0 || bufferEnd>buffered+500L) {
                stalledSince=now
                buffered=bufferEnd
            }
            if(now-stalledSince<45_000L && now-waitingSince<55_000L && now-continuousSince<210_000L) return Action.WAIT
            continuousSince=-1L;waitingSince=-1L
            stalledSince=-1L
            if(attempts<2) {attempts++;return Action.REBUFFER}
        } else {
            stalledSince=-1L
            continuousSince=-1L;waitingSince=-1L
            val transient=if(http!=null) http==408 || http==429 || http in 500..599
                else code==1003 || code in 2000..2002
            if(transient && attempts<2) {
                if(due<0L) due=now+if(attempts==0) 1_000L else 3_000L
                if(now<due) return Action.WAIT
                due=-1L
                attempts++
                return Action.PREPARE
            }
        }
        offered=true
        return Action.ASK
    }
}
