package com.miflix.native2.player

/** Local to a single playback ID. A ready decoder can stall without reporting buffering. */
internal class VodClockRP271 {
    private val timer=SourceStallWatchdog()
    private var previous=-1L
    private var stalledAt=-1L
    private var recovered=false
    fun retryResume(now:Long,resume:Long,position:Long,eligible:Boolean):Boolean {
        if(recovered || resume<=0L) return false
        if(position>resume+10_000L) recovered=true
        if(!eligible || recovered || position !in resume..(resume+10_000L)) {
            stalledAt=-1L
            return false
        }
        if(stalledAt<0L) stalledAt=now
        if(now-stalledAt<8_000L) return false
        recovered=true
        return true
    }
    fun tick(now:Long,position:Long,firstFrame:Boolean,waiting:Boolean,eligible:Boolean):Boolean {
        val stopped=previous>=0L && previous==position
        previous=if(eligible) position else -1L
        return timer.shouldAdvance(now,firstFrame,waiting || stopped,eligible)
    }
    fun reset() {tick(0L,0L,false,false,false)}
}
