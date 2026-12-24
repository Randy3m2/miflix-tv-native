package com.nuvio.app.features.brunio

import com.nuvio.app.core.auth.AuthRepository
import com.nuvio.app.core.auth.AuthState
import com.nuvio.app.core.network.ServerConfigurationRepository
import com.nuvio.app.features.library.LibraryRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.serialization.json.*
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.net.http.WebSocket
import java.time.Duration
import java.util.concurrent.CompletionStage
import java.security.MessageDigest

private val events = CoroutineScope(SupervisorJob() + Dispatchers.IO)
private val http by lazy { HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build() }
private var watcher: Job? = null
internal fun listSignalTopic267(user: String, profile: String) = "list267-" + MessageDigest.getInstance("SHA-256")
    .digest("$user:$profile".toByteArray()).joinToString("") { "%02x".format(it) }

// Public invalidations contain no user, title, session token or membership data.
// Every read still uses the signed-in account and LibraryRepository's operation token.
internal actual fun signalBrunioList(user: String, profile: String) {
    events.launch {
        runCatching {
            val cfg = ServerConfigurationRepository.active.value
            val body = """{"messages":[{"topic":"${listSignalTopic267(user,profile)}","event":"changed","payload":{}}]}"""
            val req = HttpRequest.newBuilder(URI.create(cfg.backendUrl.trimEnd('/') + "/realtime/v1/api/broadcast"))
                .timeout(Duration.ofSeconds(6)).header("apikey", cfg.publishableKey)
                .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build()
            http.send(req,HttpResponse.BodyHandlers.discarding())
        }
    }
}

@Synchronized
internal actual fun watchBrunioList(index: Int, user: String, profile: String) {
    watcher?.cancel()
    watcher = events.launch {
        fun current() = (AuthRepository.state.value as? AuthState.Authenticated)?.userId == user &&
            BrunioCloud.ownsProfiles(user) && BrunioCloud.profileId(index) == profile
        val channel = "realtime:" + listSignalTopic267(user,profile)
        val changes = Channel<Unit>(Channel.CONFLATED)
        val reader = launch {
            while (isActive && current()) {
                withTimeoutOrNull(60_000L) { changes.receive() }
                if (!current()) break
                try { LibraryRepository.syncBrunioFavorites(index) }
                catch (e: CancellationException) { throw e }
                catch (_: Exception) { /* retry on next signal or reconciliation */ }
                delay(750)
            }
        }
        try {
            var backoff = 1000L
            while (isActive && current()) {
                var socket: WebSocket? = null
                try {
                    val cfg = ServerConfigurationRepository.active.value
                    val url = cfg.backendUrl.trimEnd('/').replaceFirst("https://","wss://") +
                        "/realtime/v1/websocket?apikey=${cfg.publishableKey}&vsn=1.0.0"
                    val ack = Channel<Unit>(Channel.CONFLATED)
                    val listener = object : WebSocket.Listener {
                        val buf = StringBuilder()
                        override fun onText(ws: WebSocket, data: CharSequence, last: Boolean): CompletionStage<*>? {
                            if (buf.length + data.length > 16384) { ws.abort(); return null }
                            buf.append(data)
                            if (last) {
                                val msg = runCatching { Json.parseToJsonElement(buf.toString()).jsonObject }.getOrNull()
                                buf.clear()
                                if (msg != null) {
                                    val event = msg["event"]?.jsonPrimitive?.content
                                    val room = msg["topic"]?.jsonPrimitive?.content
                                    val payload = msg["payload"] as? JsonObject
                                    if (room == channel && event == "broadcast" && payload?.get("event")?.jsonPrimitive?.content == "changed") changes.trySend(Unit)
                                    if (event == "phx_reply" && payload?.get("status")?.jsonPrimitive?.content == "ok") {
                                        if (room == channel) changes.trySend(Unit)
                                        ack.trySend(Unit)
                                    }
                                    if (event == "phx_error" || event == "phx_close") ws.abort()
                                }
                            }
                            ws.request(1)
                            return null
                        }
                    }
                    val ws = http.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(10))
                        .buildAsync(URI.create(url), listener).join()
                    socket = ws
                    ws.sendText("""{"topic":"$channel","event":"phx_join","payload":{"config":{"broadcast":{"self":false,"ack":false},"presence":{"enabled":false},"postgres_changes":[],"private":false}},"ref":"1"}""",true)
                    var ref = 1
                    while (isActive && current() && !ws.isInputClosed) {
                        if (withTimeoutOrNull(10000L) { ack.receive() } == null) break
                        backoff = 1000L
                        repeat(20) { if (!ws.isInputClosed && current()) delay(1000) }
                        if (!ws.isInputClosed && current()) ws.sendText("""{"topic":"phoenix","event":"heartbeat","payload":{},"ref":"${++ref}"}""", true)
                    }
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { /* reconnect */ }
                finally { socket?.abort() }
                delay(backoff)
                backoff = (backoff * 2).coerceAtMost(30000L)
            }
        } finally { reader.cancel(); changes.close() }
    }
}
