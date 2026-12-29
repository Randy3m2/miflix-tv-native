package com.miflix.native2.ui

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.PixelCopy
import android.view.SurfaceView
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.miflix.native2.data.PartyFramesRP265
import com.miflix.native2.data.PartyGuestClockRP265
import com.miflix.native2.model.WatchParty
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Two actual players, independent surfaces, synthetic room snapshots. No credentials or network.
 * The test-only H.264/AAC fixture is a 60s varying gray field with a 440 Hz test tone. */
@RunWith(AndroidJUnit4::class)
class TvPartyPlaybackRP265Test {
    @Test fun guestRewindPauseAndLocalVideoRepairOnBothSides() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val clip=instrumentation.targetContext.cacheDir.resolve("party-rp265.mp4")
        instrumentation.context.assets.open(clip.name).use {source -> clip.outputStream().use {source.copyTo(it)}}
        val replacement=clip.resolveSibling("pc-replacement.mp4")
        clip.copyTo(replacement,overwrite=true)
        val scenario=ActivityScenario.launch(ComponentActivity::class.java)
        val players=mutableListOf<ExoPlayer>()
        val views=mutableListOf<PlayerView>()
        val frames=List(2) {PartyFramesRP265()}
        val guestClock=PartyGuestClockRP265()
        lateinit var parent:LinearLayout
        fun main(block:()->Unit) {scenario.onActivity {block()}}
        fun waitFor(label:String,limit:Long=15_000L,check:()->Boolean) {
            val start=SystemClock.elapsedRealtime()
            while(SystemClock.elapsedRealtime()-start<limit) {
                var ok=false
                main {
                    players.forEach {it.playerError?.let {error -> throw AssertionError(label,error)}}
                    ok=check()
                }
                if(ok) return
                SystemClock.sleep(125)
            }
            var details=""
            main {details=players.map {listOf(it.playbackState,it.playWhenReady,it.currentPosition)}.toString()}
            fail("Timed out during $label $details")
        }
        fun attach(index:Int) {
            if(views.size>index) {
                views[index].player=null
                parent.removeViewAt(index)
                views.removeAt(index)
            }
            val view=PlayerView(parent.context).apply {
                useController=false
                player=players[index]
            }
            parent.addView(view,index,LinearLayout.LayoutParams(0,-1,1f))
            views.add(index,view)
        }
        fun sync() {
            val host=players[0]
            val now=System.currentTimeMillis()
            val remote=WatchParty("local","h","tmdb:movie:1",0,0,host.currentPosition,host.playWhenReady,now)
            players[1].applyPartyGuestRP265(remote,guestClock,frames[1],SystemClock.elapsedRealtime(),now)
        }
        fun checkFrames(index:Int):PartyFramesRP265.Action {
            val player=players[index]
            val action=player.checkPartyVideoRP265(frames[index],views[index],SystemClock.elapsedRealtime())
            player.repairPartyVideoRP265(action,{attach(index)},{fail("Exhausted repairs")})
            return action
        }
        // Sample only the synthetic fixture. Decoder counters alone cannot verify the visible surface.
        fun assertMoving(index:Int) {
            val values=mutableListOf<Int>()
            repeat(12) {
                val latch=CountDownLatch(1)
                val bitmap=Bitmap.createBitmap(4,4,Bitmap.Config.ARGB_8888)
                main {
                    val surface=views[index].videoSurfaceView as SurfaceView
                    if(!surface.holder.surface.isValid) latch.countDown()
                    else PixelCopy.request(surface,bitmap,{code->
                        if(code==PixelCopy.SUCCESS) values.add(Color.red(bitmap.getPixel(2,2)))
                        latch.countDown()
                    },Handler(Looper.getMainLooper()))
                }
                assertTrue(latch.await(3,TimeUnit.SECONDS))
                bitmap.recycle()
                if(values.size>=3 && values.maxOrNull()!!-values.minOrNull()!!>15) return
                SystemClock.sleep(190)
            }
            fail("No visual change for player $index $values")
        }
        try {
            scenario.onActivity {activity ->
                parent=LinearLayout(activity)
                activity.setContentView(parent)
                repeat(2) {index ->
                    val p=ExoPlayer.Builder(activity).build()
                    players.add(p)
                    attach(index)
                    p.volume=0f
                    p.setMediaItem(MediaItem.fromUri(Uri.fromFile(clip)),22_000L)
                    p.prepare()
                    p.play()
                }
            }
            waitFor("first frames") {players.all {it.isPlaying && it.currentPosition>22_500L}}
            assertMoving(1)
            main {
                sync()
                val host=players[0]
                val guest=players[1]
                val original=guest.currentMediaItem
                val at=guest.currentPosition
                host.setMediaItem(MediaItem.fromUri(Uri.fromFile(replacement)),0L)
                host.pause()
                host.prepare()
                repeat(3) {sync()}
                assertTrue(guest.playWhenReady && abs(guest.currentPosition-at)<500L)
                host.seekTo(at)
                host.play()
                sync()
                assertEquals(original,guest.currentMediaItem)
            }
            waitFor("host link replacement") {players.all {it.isPlaying && it.currentPosition>22_000L}}
            assertMoving(1)
            main {
                val guest=players[1]
                val original=guest.currentMediaItem
                val at=guest.currentPosition
                val wall=System.currentTimeMillis()
                guest.applyPartyGuestRP265(WatchParty("local","h","tmdb:movie:1",0,0,90_000L,true,wall),
                    guestClock,frames[1],SystemClock.elapsedRealtime(),wall)
                assertTrue(abs(guest.currentPosition-at)<500L)
                guest.restorePartyPictureRP266 {attach(1)}
                assertEquals(original,guest.currentMediaItem)
                assertTrue(guest.playWhenReady && abs(guest.currentPosition-at)<1000L)
                assertTrue(players[0].isPlaying)
            }
            waitFor("guest picture restore") {players.all {it.isPlaying}}
            assertMoving(1)
            main {
                sync()
                players[0].seekTo(12_000L)
                repeat(4) {sync()}
            }
            waitFor("rewind") {sync();players.all {it.isPlaying && it.currentPosition in 12_200L..19_000L}}
            assertMoving(1)
            main {
                players[0].pause()
                sync()
                assertTrue(players.none {it.playWhenReady})
                repeat(2) {assertEquals(PartyFramesRP265.Action.NONE,checkFrames(it))}
            }
            SystemClock.sleep(31_000L)
            main {
                assertTrue(players.none {it.playWhenReady})
                players[0].play()
                sync()
            }
            waitFor("resume") {players.all {it.isPlaying}}
            main {repeat(2) {checkFrames(it)}}
            assertMoving(1)
            assertMoving(0)
            // Start a clean monitoring window per side. Drop only that player's output.
            for(index in listOf(1,0)) {
                val guard=PartyFramesRP265()
                var audioAt=0
                var start=0L
                var otherStart=0L
                main {
                    views[index].player=null
                    players[index].audioDecoderCounters!!.let {it.ensureUpdated();audioAt=it.renderedOutputBufferCount}
                    start=players[index].currentPosition
                    otherStart=players[1-index].currentPosition
                }
                waitFor("surface loss on $index",10_000L) {
                    val p=players[index]
                    val action=p.checkPartyVideoRP265(guard,views[index],SystemClock.elapsedRealtime())
                    if(action==PartyFramesRP265.Action.NONE) false else {
                        assertEquals(PartyFramesRP265.Action.REBIND,action)
                        p.audioDecoderCounters!!.let {it.ensureUpdated();assertTrue(it.renderedOutputBufferCount>audioAt)}
                        assertTrue(p.currentPosition>start+1_000)
                        assertTrue(players[1-index].currentPosition>otherStart+1_000)
                        p.repairPartyVideoRP265(action,{attach(index)},{fail("Repair failed")})
                        true
                    }
                }
                waitFor("rebind") {players.all {it.isPlaying}}
                assertMoving(index)
                main {
                    val p=players[index]
                    val at=p.currentPosition
                    val original=p.currentMediaItem
                    p.repairPartyVideoRP265(PartyFramesRP265.Action.REPREPARE,{fail()},{fail()})
                    assertEquals(original,p.currentMediaItem)
                    assertTrue(p.playWhenReady && abs(p.currentPosition-at)<1000L)
                }
                waitFor("decoder restart") {players.all {it.isPlaying}}
                assertMoving(index)
            }
            waitFor("room convergence") {
                sync()
                players.all {it.isPlaying} && abs(players[0].currentPosition-players[1].currentPosition)<1_000
            }

            // Windows cadence, delayed guest startup, and a PC clock one minute ahead.
            val pcClock=PartyGuestClockRP265()
            val guard=PartyFramesRP265()
            var seeks=0
            val listener=object:Player.Listener {
                override fun onPositionDiscontinuity(oldPosition:Player.PositionInfo,newPosition:Player.PositionInfo,reason:Int) {
                    if(reason==Player.DISCONTINUITY_REASON_SEEK) seeks++
                }
            }
            main {players[1].seekTo(16_000L)}
            waitFor("PC guest ready") {players[1].isPlaying && players[1].currentPosition in 16_000L..19_000L}
            val start=SystemClock.elapsedRealtime()
            fun pcPoll() {
                val now=SystemClock.elapsedRealtime()
                val publication=(now-start)/2250L*2250L
                val remote=WatchParty("pc","h","tmdb:movie:1",0,0,8000L+publication,true,60_000L+publication)
                players[1].applyPartyGuestRP265(remote,pcClock,guard,now,now-start)
            }
            main {
                val guest=players[1]
                guest.addListener(listener)
                pcPoll()
                guest.pause()
            }
            // Simulate waiting for an independent stream to become playable.
            SystemClock.sleep(4250)
            var audioStart=0
            main {
                pcPoll()
                players[1].audioDecoderCounters!!.let {it.ensureUpdated();audioStart=it.renderedOutputBufferCount}
            }
            waitFor("PC guest playing") {players[1].isPlaying}
            repeat(12) {
                SystemClock.sleep(500)
                main {pcPoll()}
            }
            assertMoving(1)
            main {
                val guest=players[1]
                guest.removeListener(listener)
                assertEquals("PC updates must not keep flushing the guest",1,seeks)
                assertTrue(guest.isPlaying)
                guest.audioDecoderCounters!!.let {it.ensureUpdated();assertTrue(it.renderedOutputBufferCount>audioStart)}
            }

            // No more room commands. Switch local source, then recreate a lost output.
            main {
                players[0].pause()
                players[1].setMediaItem(MediaItem.fromUri(Uri.fromFile(replacement)),12_000L)
                players[1].prepare()
                players[1].play()
                frames[1].discontinuity(SystemClock.elapsedRealtime())
            }
            waitFor("local source switch") {players[1].isPlaying && players[1].currentPosition>12_250L}
            assertMoving(1)
            main {views[1].player=null}
            waitFor("restore after switch") {checkFrames(1)==PartyFramesRP265.Action.REBIND}
            assertMoving(1)
            main {assertEquals(Uri.fromFile(replacement),players[1].currentMediaItem?.localConfiguration?.uri)}

            // Frozen bookmark after the first picture. Reopen the local source before that range.
            main {
                val p=players[1]
                p.stop()
                val guard=com.miflix.native2.player.ResumeGuardRP272(32_000)
                assertNull(guard.sample(0,32_000,false,true,false))
                val at=requireNotNull(guard.sample(5500,32_000,false,true,false))
                assertEquals(20_000L,at)
                p.reopenResumeRP272(at)
                assertTrue(p.playWhenReady)
                assertEquals(Uri.fromFile(replacement),p.currentMediaItem?.localConfiguration?.uri)
            }
            waitFor("resume with moving clock") {players[1].isPlaying && players[1].currentPosition in 20_250L..30_000L}
            assertMoving(1)
        } finally {
            main {views.forEach {it.player=null};players.forEach {it.release()}}
            scenario.close()
            replacement.delete()
            clip.delete()
        }
    }
}
