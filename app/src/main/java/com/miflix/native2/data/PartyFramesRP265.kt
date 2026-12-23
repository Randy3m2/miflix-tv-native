package com.miflix.native2.data

/** The playback clock may follow audio while the video decoder or its output has stopped. */
internal class PartyFramesRP265 {
    enum class Action { NONE, REBIND, REPREPARE, EXHAUSTED }
    private var lastTime=-1L
    private var lastPosition=0L
    private var lastFrames=-1
    private var pauseSince=-1L
    private var stalledSince=-1L
    private var stalledPosition=0L
    private var healthySince=-1L
    private var stage=0
    private var settlingUntil=-1L
    private var afterSeekUntil=-1L

    fun canCorrect(now:Long)=now>=settlingUntil && stalledSince<0L

    fun discontinuity(now:Long) {
        resetSamples()
        afterSeekUntil=now+10_000L
    }

    private fun resetSamples() {
        lastTime=-1L
        stalledSince=-1L
        healthySince=-1L
    }

    private fun repair(now:Long):Action {
        resetSamples()
        if(stage>=3) return Action.NONE
        stage++
        settlingUntil=now+3_500L
        return when(stage) {
            1 -> Action.REBIND
            2 -> Action.REPREPARE
            else -> Action.EXHAUSTED
        }
    }

    fun sample(now:Long,position:Long,frames:Int,surfaceValid:Boolean,
               playing:Boolean,paused:Boolean,videoSelected:Boolean):Action {
        if(!videoSelected) {
            resetSamples()
            pauseSince=-1L
            return Action.NONE
        }
        if(paused) {
            if(pauseSince<0L) pauseSince=now
            lastFrames=frames
            resetSamples()
            return Action.NONE
        }
        // Buffering and playback suppression are not evidence of a video-only freeze.
        if(!playing) {
            resetSamples()
            return Action.NONE
        }
        val longPause=pauseSince>=0L && now-pauseSince>=30_000L
        pauseSince=-1L
        // Leave a healthy TV alone if it already delivered a new frame after resuming.
        if(longPause && stage==0 && (!surfaceValid || frames==lastFrames)) return repair(now)
        val gap=now-lastTime
        val delta=position-lastPosition
        val advancing=lastTime>=0L && gap in 1..2_000L && delta in 1..(gap*4+200)
        val hasFrames=surfaceValid && frames!=lastFrames && frames>=0
        lastTime=now
        lastPosition=position
        lastFrames=frames
        if(!advancing || hasFrames) {
            stalledSince=-1L
            if(!advancing) healthySince=-1L
            else {
                if(healthySince<0L) healthySince=now
                // A single rendered frame after a rebind is not yet a recovery.
                if(now-healthySince>=10_000L) stage=0
            }
            return Action.NONE
        }
        healthySince=-1L
        if(stalledSince<0L) {stalledSince=now;stalledPosition=position}
        val tolerance=when {
            stage==2 -> 6_000L
            stage==1 -> 3_500L
            now<afterSeekUntil || !surfaceValid -> 2_000L
            else -> 4_000L
        }
        if(now-stalledSince<tolerance || position-stalledPosition<1_000L) return Action.NONE
        return repair(now)
    }
}
