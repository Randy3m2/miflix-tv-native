package com.miflix.native2.ui

import com.sun.net.httpserver.HttpServer
import java.net.*
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class LanCastRP267Test {
    @Test fun requireSameLocalResponder() {
        val source=InetAddress.getByName("192.168.1.12")
        assertTrue(endpoint267(URL("http://192.168.1.12:1400/description.xml"),source))
        for(host in listOf("10.0.0.1","example.org","127.0.0.1","name@192.168.1.12"))
            assertFalse(endpoint267(URL("http://$host/"),source))
    }
    @Test fun sendUrlAndPositionToSelectedReceiver() {
        val http=HttpServer.create(InetSocketAddress("127.0.0.1",0),0)
        val sent=CopyOnWriteArrayList<String>()
        http.createContext("/") { exchange->
            sent.add(exchange.requestBody.bufferedReader().use {it.readText()})
            exchange.sendResponseHeaders(200,-1)
            exchange.close()
        }
        http.start()
        try {
            val endpoint=URL("http://127.0.0.1:${http.address.port}/play")
            val url="https://example.test/movie.mp4?a=1&b=2"
            runBlocking {
                Receiver267("DLNA","Mock",endpoint,"urn:schemas-upnp-org:service:AVTransport:1").play(url,61000,122000)
                Receiver267("AirPlay","Mock",endpoint).play(url,61000,122000)
            }
            assertEquals(4,sent.size)
            assertTrue(sent[0].contains("SetAVTransportURI") && sent[0].contains("a=1&amp;b=2"))
            assertTrue(sent[1].contains("u:Play"))
            assertTrue(sent[2].contains("00:01:01"))
            assertTrue(sent[3].contains("Content-Location: $url") && sent[3].contains("Start-Position: 0.5"))
        } finally {http.stop(0)}
    }
}
