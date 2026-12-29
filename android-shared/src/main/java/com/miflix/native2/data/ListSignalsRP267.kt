package com.miflix.native2.data

import com.miflix.native2.BuildConfig
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import okhttp3.*
import org.json.JSONObject

internal object ListSignalsRP267 {
    private val client by lazy { OkHttpClient.Builder().pingInterval(20,TimeUnit.SECONDS).build() }
    private val base get()=BuildConfig.SUPABASE_URL.trimEnd('/')+"/realtime/v1"
    fun topic(owner:String)="list267-"+MessageDigest.getInstance("SHA-256")
        .digest(owner.toByteArray()).joinToString("") { "%02x".format(it) }

    // Only a wake-up hint. No titles, membership or session credentials on this channel.
    suspend fun notifySaved(owner:String) {
        val body="""{"messages":[{"topic":"${topic(owner)}","event":"changed","payload":{}}]}"""
        try { Http.text("$base/api/broadcast","POST",mapOf("apikey" to BuildConfig.SUPABASE_KEY),body,5000) }
        catch(e:CancellationException) {throw e}
        catch(_:Exception) { /* reconciliation covers missed hints */ }
    }

    internal suspend fun collectChanges(changes:Channel<Unit>,periodic:Boolean,refresh:suspend ()->Unit) {
        while(currentCoroutineContext().isActive) {
            if(periodic) withTimeoutOrNull(60_000L) { changes.receive() }
            else {
                changes.receive()
                // First send resumes the waiter directly. Fold the queued burst into this read.
                delay(150)
                changes.tryReceive()
            }
            refresh()
            delay(750)
        }
    }

    suspend fun watch(owner:String,onSignal:()->Unit={},entrySignals:Channel<Unit>?=null,refresh:suspend ()->Unit):Unit=coroutineScope {
        val room="realtime:"+topic(owner)
        // TV supplies entry events and reconciles on join, reconnect and broadcast.
        // Keep the default behavior for mobile.
        val changes=entrySignals ?: Channel<Unit>(Channel.CONFLATED)
        if(entrySignals==null) changes.trySend(Unit)
        launch { collectChanges(changes,entrySignals==null,refresh) }
        var retry=1000L
        while(isActive) {
            val ack=Channel<Boolean>(Channel.CONFLATED)
            val request=Request.Builder().url(base.replaceFirst("https://","wss://")+
                "/websocket?apikey=${BuildConfig.SUPABASE_KEY}&vsn=1.0.0").build()
            val socket=client.newWebSocket(request,object:WebSocketListener(){
                override fun onOpen(webSocket:WebSocket,response:Response) {
                    webSocket.send("""{"topic":"$room","event":"phx_join","payload":{"config":{"broadcast":{"self":false,"ack":false},"presence":{"enabled":false},"postgres_changes":[],"private":false}},"ref":"1"}""")
                }
                override fun onMessage(webSocket:WebSocket,text:String) {
                    if(text.length>16384) return
                    val msg=runCatching { JSONObject(text) }.getOrNull() ?: return
                    val payload=msg.optJSONObject("payload")
                    val here=msg.optString("topic")==room
                    when(msg.optString("event")) {
                        "broadcast" -> if(here && payload?.optString("event")=="changed") {onSignal();changes.trySend(Unit)}
                        "phx_reply" -> {
                            val ok=payload?.optString("status")=="ok"
                            if(ok && here) changes.trySend(Unit)
                            ack.trySend(ok)
                        }
                        "phx_close","phx_error" -> ack.trySend(false)
                    }
                }
                override fun onFailure(webSocket:WebSocket,t:Throwable,response:Response?) { ack.trySend(false) }
                override fun onClosing(webSocket:WebSocket,code:Int,reason:String) { ack.trySend(false) }
            })
            try {
                var ref=1
                while(withTimeoutOrNull(10000L) {ack.receive()}==true) {
                    retry=1000L
                    if(withTimeoutOrNull(20000L) {ack.receive()}==false) break
                    if(!socket.send("""{"topic":"phoenix","event":"heartbeat","payload":{},"ref":"${++ref}"}""")) break
                }
            } finally { socket.cancel() }
            delay(retry)
            retry=(retry*2).coerceAtMost(30_000L)
        }
    }
}
