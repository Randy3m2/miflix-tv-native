package com.miflix.native2.data

import com.miflix.native2.model.WatchParty
import kotlin.math.abs

/** A seek briefly puts Media3 in BUFFERING. Only an actual pause should pause the room immediately. */
internal class PartyHostClockRP265 {
    private var bufferingSince=-1L
    fun publish(now:Long,wantsPlay:Boolean,playing:Boolean,buffering:Boolean):Boolean? {
        if(wantsPlay && buffering) {
            if(bufferingSince<0L) bufferingSince=now
            if(now-bufferingSince<2_500L) return null
        } else bufferingSince=-1L
        return playing
    }
}

internal data class PartyAdjustmentRP265(val seekMs:Long?=null,val speed:Float=1f)

/** One instance per guest, room and playback. Host timestamps order snapshots.
 * Local deadlines use elapsed time, independent of the other device's clock. */
internal class PartyGuestClockRP265 {
    private var latestStamp=Long.MIN_VALUE
    private var pending:WatchParty?=null
    private var receivedAt=0L
    private var previous:WatchParty?=null
    private var lastAlignedPause:Long?=null
    private var lastCorrectionStamp=Long.MIN_VALUE
    private var lastSeek=-10_000L
    private var correcting=false
    private var alignedSince=-1L
    private var offset=Long.MAX_VALUE
    private var projectedStamp=Long.MIN_VALUE

    // Windows publishes roughly every 2.25 s. Progress between publications
    // must not depend on the guest wall clock or reset on duplicate reads.
    fun project(remote:WatchParty,now:Long,wall:Long):Long {
        if(!remote.playing) return remote.positionMs
        if(remote.updatedAt>projectedStamp) {
            val observed=now-remote.updatedAt
            val age=(wall-remote.updatedAt).takeIf {it in 0L..1_200L} ?: 0L
            if(offset==Long.MAX_VALUE || observed-offset>5_000L) offset=observed-age
            else offset=minOf(offset,observed)
            projectedStamp=remote.updatedAt
        }
        return remote.positionMs+(now-remote.updatedAt-offset).coerceIn(0L,5_000L)
    }

    fun seekStarted(now:Long) {
        lastSeek=now
        correcting=true
        alignedSince=-1L
    }

    fun adjust(remote:WatchParty,target:Long,local:Long,now:Long,ready:Boolean):PartyAdjustmentRP265? {
        if(remote.updatedAt<latestStamp) return null
        if(remote.updatedAt!=latestStamp) receivedAt=now
        latestStamp=remote.updatedAt
        // A PC can stop publishing while replacing its player. Once extrapolation
        // caps out, following that same snapshot would rewind a healthy guest.
        if(remote.playing && now-receivedAt>=5_000L) return PartyAdjustmentRP265()
        val prior=previous
        // Measure host movement against its last accepted position, not the
        // local decoder, which can still report a pre-seek position while paused.
        val expected=if(prior==null) local else prior.positionMs+
            (if(prior.playing) (remote.updatedAt-prior.updatedAt).coerceAtLeast(0L) else 0L)
        val reset=remote.positionMs<3_000L && expected>=8_000L
        val leap=abs(remote.positionMs-expected)>=15_000L
        if((reset || leap) && abs(target-local)>900L) {
            // Same title, independent links. Hold BOTH pause and seek until a
            // distinct publication confirms the new timeline, even during buffering.
            val candidate=pending
            val elapsed=if(candidate==null) 0L else remote.updatedAt-candidate.updatedAt
            if(candidate==null || candidate.playing!=remote.playing || abs(remote.positionMs-candidate.positionMs-
                    (if(candidate.playing) elapsed else 0L))>1_500L) {
                pending=remote
                return null
            }
            if(elapsed<500L) return null
        }
        if(ready) pending=null
        if(!ready) {
            alignedSince=-1L
            return PartyAdjustmentRP265()
        }
        val old=previous
        previous=remote
        val drift=target-local
        val distance=abs(drift)
        if(!remote.playing) {
            alignedSince=-1L
            // Also handle a new rewind made while already paused, exactly once per target.
            if(lastAlignedPause==target) return PartyAdjustmentRP265()
            lastAlignedPause=target
            if(distance<=120L) return PartyAdjustmentRP265()
            seekStarted(now)
            return PartyAdjustmentRP265(target)
        }
        lastAlignedPause=null
        // STATE_READY immediately after a slow seek does not mean that the
        // guest caught up. Another seek here can starve both renderers forever.
        // Re-arm drift correction only after sustained aligned playback.
        if(distance<=750L && now-lastSeek>=1_200L) {
            if(alignedSince<0L) alignedSince=now
            if(now-alignedSince>=3_000L) correcting=false
        } else alignedSince=-1L
        val elapsed=if(old?.playing==true) (remote.updatedAt-old.updatedAt).coerceAtLeast(0L) else 0L
        val movement=if(old==null) 0L else remote.positionMs-old.positionMs
        // A stalled PC snapshot is not a rewind. Explicit timeline changes
        // remain actionable even while recovering from a previous correction.
        val jumped=old!=null && (movement < -900L || movement-elapsed>1_200L)
        val fresh=remote.updatedAt!=lastCorrectionStamp
        val seekForDrift=!correcting && distance>=3_000L && now-lastSeek>=4_000L
        if(distance>900L && fresh && (seekForDrift || (jumped && now-lastSeek>=750L))) {
            lastCorrectionStamp=remote.updatedAt
            seekStarted(now)
            return PartyAdjustmentRP265(target)
        }
        val speed=when {
            now-lastSeek<1_200L || distance<120L -> 1f
            distance>=900L && drift>0L -> 1.05f
            distance>=900L -> .95f
            drift>0L -> 1.02f
            else -> .98f
        }
        return PartyAdjustmentRP265(speed=speed)
    }
}
