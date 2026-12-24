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
    private var driftSince=-1L
    private var direction=0

    fun seekStarted(now:Long) {
        lastSeek=now
        driftSince=-1L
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
            driftSince=-1L
            return PartyAdjustmentRP265()
        }
        val old=previous
        previous=remote
        val drift=target-local
        val distance=abs(drift)
        if(!remote.playing) {
            driftSince=-1L
            // Also handle a new rewind made while already paused, exactly once per target.
            if(lastAlignedPause==target) return PartyAdjustmentRP265()
            lastAlignedPause=target
            if(distance<=120L) return PartyAdjustmentRP265()
            seekStarted(now)
            return PartyAdjustmentRP265(target)
        }
        lastAlignedPause=null
        val nextDirection=drift.compareTo(0L)
        if(distance<=900L || direction!=nextDirection) driftSince=-1L
        direction=nextDirection
        if(distance>900L && driftSince<0L) driftSince=now
        val elapsed=if(old?.playing==true) (remote.updatedAt-old.updatedAt).coerceAtLeast(0L) else 0L
        val jumped=old!=null && abs(remote.positionMs-old.positionMs-elapsed)>1_200L
        val fresh=remote.updatedAt!=lastCorrectionStamp
        val stable=driftSince>=0L && now-driftSince>=600L
        val due=now-lastSeek>=4_000L || (jumped && now-lastSeek>=750L)
        if(distance>900L && fresh && due && (jumped || distance>=3_000L || stable)) {
            lastCorrectionStamp=remote.updatedAt
            seekStarted(now)
            return PartyAdjustmentRP265(target)
        }
        val speed=when {
            now-lastSeek<1_200L || distance<120L -> 1f
            drift>0L -> 1.02f
            else -> .98f
        }
        return PartyAdjustmentRP265(speed=speed)
    }
}
