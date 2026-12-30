package com.miflix.native2.ui

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.util.Xml
import java.net.*
import java.util.Locale
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import org.xmlpull.v1.XmlPullParser

internal data class Receiver267(val kind:String,val name:String,val endpoint:URL,val service:String="") {
    val id get()="$kind:$endpoint"

    suspend fun play(url:String,at:Long,duration:Long)=withContext(Dispatchers.IO) {
        if(kind=="AirPlay") {
            val fraction=if(duration>0) (at.toDouble()/duration).coerceIn(0.0,1.0) else 0.0
            endpoint.post("text/parameters","Content-Location: $url\r\nStart-Position: $fraction\r\n\r\n")
        } else {
            fun call(action:String,args:String) {
                val xml="""<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/"><s:Body><u:$action xmlns:u="$service"><InstanceID>0</InstanceID>$args</u:$action></s:Body></s:Envelope>"""
                endpoint.post("text/xml; charset=utf-8",xml,"\"$service#$action\"")
            }
            val safe=url.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;")
            call("SetAVTransportURI","<CurrentURI>$safe</CurrentURI><CurrentURIMetaData></CurrentURIMetaData>")
            currentCoroutineContext().ensureActive()
            call("Play","<Speed>1</Speed>")
            if(at>1000) {
                val time=String.format(Locale.US,"%02d:%02d:%02d",at/3600000,at/60000%60,at/1000%60)
                try {call("Seek","<Unit>REL_TIME</Unit><Target>$time</Target>")}
                catch(e:Exception) {runCatching {call("Stop","")};throw e}
            }
        }
        Unit
    }
    // DLNA controls are sent only to a vetted, already-discovered AVTransport endpoint.
    private suspend fun transport(action:String,args:String=""):Map<String,String> = withContext(Dispatchers.IO) {
        require(kind=="DLNA" && service.matches(Regex("urn:schemas-upnp-org:service:AVTransport:[0-9]+")))
        val xml="""<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/"><s:Body><u:$action xmlns:u="$service"><InstanceID>0</InstanceID>$args</u:$action></s:Body></s:Envelope>"""
        val c=endpoint.openConnection(Proxy.NO_PROXY) as HttpURLConnection
        try {
            c.instanceFollowRedirects=false;c.connectTimeout=2500;c.readTimeout=3500;c.requestMethod="POST";c.doOutput=true
            c.setRequestProperty("Content-Type","text/xml; charset=utf-8");c.setRequestProperty("SOAPACTION","\"$service#$action\"")
            c.outputStream.use {it.write(xml.toByteArray(Charsets.UTF_8))}
            check(c.responseCode in 200..299)
            val response=c.inputStream.use {input->
                val bytes=ByteArray(65536);var offset=0
                while(offset<bytes.size) {val count=input.read(bytes,offset,bytes.size-offset);if(count<0) break;offset+=count}
                check(offset<bytes.size);String(bytes,0,offset,Charsets.UTF_8)
            }
            check(!response.contains("<!DOCTYPE",true))
            val parsed=mutableMapOf<String,String>()
            val known=setOf("CurrentTransportState","TrackDuration","RelTime","TrackURI")
            val parser=Xml.newPullParser();parser.setInput(response.reader())
            while(parser.eventType!=XmlPullParser.END_DOCUMENT) {
                if(parser.eventType==XmlPullParser.START_TAG && parser.name.substringAfter(':') in known) {
                    val field=parser.name.substringAfter(':');parsed[field]=parser.nextText()
                }
                parser.next()
            }
            parsed
        } finally {c.disconnect()}
    }
    suspend fun pause303() {transport("Pause")}
    suspend fun resume303() {transport("Play","<Speed>1</Speed>")}
    suspend fun stop303() {transport("Stop")}
    suspend fun seek303(at:Long) {
        val time=String.format(Locale.US,"%02d:%02d:%02d",at/3600000,at/60000%60,at/1000%60)
        transport("Seek","<Unit>REL_TIME</Unit><Target>$time</Target>")
    }
    suspend fun status303():DlnaStatusRP303 {
        val status=transport("GetTransportInfo")["CurrentTransportState"].orEmpty()
        val position=try {transport("GetPositionInfo")} catch(e:CancellationException) {throw e} catch(_:Exception) {emptyMap()}
        return DlnaStatusRP303(status,dlnaMillis303(position["RelTime"]),dlnaMillis303(position["TrackDuration"]),position["TrackURI"])
    }

}

private fun URL.post(type:String,body:String,soap:String?=null) {
    val c=openConnection(Proxy.NO_PROXY) as HttpURLConnection
    try {
        c.instanceFollowRedirects=false
        c.connectTimeout=2500
        c.readTimeout=4500
        c.requestMethod="POST"
        c.doOutput=true
        c.setRequestProperty("Content-Type",type)
        if(soap!=null) c.setRequestProperty("SOAPACTION",soap)
        c.outputStream.use {it.write(body.toByteArray())}
        check(c.responseCode in 200..299)
    } finally {c.disconnect()}
}

private fun local267(ip:InetAddress)=!ip.isLoopbackAddress && (ip.isSiteLocalAddress || ip.isLinkLocalAddress)
internal fun endpoint267(url:URL,source:InetAddress):Boolean =
    local267(source) && url.host==source.hostAddress && url.protocol=="http" && url.userInfo==null &&
        (url.port==-1 || url.port in 1..65535)

private fun renderer267(location:URL,ip:InetAddress):Receiver267? {
    if(!endpoint267(location,ip)) return null
    val c=location.openConnection(Proxy.NO_PROXY) as HttpURLConnection
    try {
        c.instanceFollowRedirects=false
        c.connectTimeout=1500
        c.readTimeout=2000
        if(c.responseCode!=200) return null
        val bytes=c.inputStream.use {input->
            val b=ByteArray(256*1024)
            var n=0
            while(n<b.size) {
                val count=input.read(b,n,b.size-n)
                if(count<0) break
                n+=count
            }
            if(n==b.size) return null
            b.copyOf(n)
        }
        val xml=bytes.toString(Charsets.UTF_8)
        if(xml.contains("<!DOCTYPE",true)) return null
        val parser=Xml.newPullParser()
        parser.setInput(xml.reader())
        var name=ip.hostAddress.orEmpty()
        var service=""
        var path=""
        var base=location
        while(parser.eventType!=XmlPullParser.END_DOCUMENT) {
            if(parser.eventType==XmlPullParser.START_TAG) when(parser.name) {
                "URLBase"->base=URL(location,parser.nextText().trim())
                "friendlyName"->name=parser.nextText().trim().take(96)
                "service"->{service="";path=""}
                "serviceType"->service=parser.nextText().trim()
                "controlURL"->path=parser.nextText().trim()
            } else if(parser.eventType==XmlPullParser.END_TAG && parser.name=="service" &&
                service.matches(Regex("urn:schemas-upnp-org:service:AVTransport:[0-9]+")) && path.isNotEmpty()) {
                val endpoint=URL(base,path)
                if(endpoint267(endpoint,ip)) return Receiver267("DLNA",name,endpoint,service)
            }
            parser.next()
        }
        return null
    } finally {c.disconnect()}
}

@Suppress("DEPRECATION")
internal suspend fun discover267(context:Context,found:(Receiver267)->Unit):Unit=supervisorScope {
    val lock=runCatching {context.getSystemService(WifiManager::class.java)
        .createMulticastLock("BruniO-cast").apply {acquire()}}.getOrNull()
    val nsd=context.getSystemService(NsdManager::class.java)
    val services=Channel<NsdServiceInfo>(32)
    val callback=object:NsdManager.DiscoveryListener {
        override fun onServiceFound(info:NsdServiceInfo) {services.trySend(info)}
        override fun onServiceLost(info:NsdServiceInfo) {}
        override fun onDiscoveryStarted(type:String) {}
        override fun onDiscoveryStopped(type:String) {}
        override fun onStartDiscoveryFailed(type:String,code:Int) {}
        override fun onStopDiscoveryFailed(type:String,code:Int) {}
    }
    try {
        runCatching {nsd.discoverServices("_airplay._tcp.",NsdManager.PROTOCOL_DNS_SD,callback)}
        launch {
            for(info in services) {
                val result=CompletableDeferred<NsdServiceInfo?>()
                runCatching {
                    nsd.resolveService(info,object:NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo:NsdServiceInfo,errorCode:Int) {result.complete(null)}
                        override fun onServiceResolved(serviceInfo:NsdServiceInfo) {result.complete(serviceInfo)}
                    })
                }.onFailure {result.complete(null)}
                val device=withTimeoutOrNull(4000L) {result.await()} ?: continue
                val ip=device.host ?: continue
                if(local267(ip) && device.port in 1..65535) runCatching {
                    found(Receiver267("AirPlay",device.serviceName,URL("http",ip.hostAddress,device.port,"/play")))
                }
            }
        }
        launch(Dispatchers.IO) {
            try {
                DatagramSocket().use {socket->
                    socket.soTimeout=500
                    val seen=mutableSetOf<String>()
                    val group=InetAddress.getByName("239.255.255.250")
                    while(isActive) {
                        for(target in listOf("urn:schemas-upnp-org:device:MediaRenderer:1","urn:schemas-upnp-org:service:AVTransport:1")) {
                            val query="M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\nMAN: \"ssdp:discover\"\r\nMX: 2\r\nST: $target\r\n\r\n"
                            val b=query.toByteArray()
                            socket.send(DatagramPacket(b,b.size,group,1900))
                        }
                        val until=android.os.SystemClock.elapsedRealtime()+3500
                        while(isActive && android.os.SystemClock.elapsedRealtime()<until) {
                            val packet=DatagramPacket(ByteArray(8192),8192)
                            try {socket.receive(packet)} catch(_:SocketTimeoutException) {continue}
                            val text=String(packet.data,0,packet.length,Charsets.US_ASCII)
                            val raw=text.lineSequence().firstOrNull {it.startsWith("location:",true)}
                                ?.substringAfter(':')?.trim() ?: continue
                            val location=runCatching {URL(raw)}.getOrNull() ?: continue
                            if(!endpoint267(location,packet.address) || seen.size>=32 || !seen.add(raw)) continue
                            launch {
                                val device=runCatching {renderer267(location,packet.address)}.getOrNull()
                                if(device!=null) withContext(Dispatchers.Main) {found(device)}
                            }
                        }
                        delay(5000)
                        seen.clear()
                    }
                }
            } catch(e:CancellationException) {throw e} catch(_:Exception) { /* Cast and NSD remain independent */ }
        }
        awaitCancellation()
    } finally {
        runCatching {nsd.stopServiceDiscovery(callback)}
        services.close()
        runCatching {lock?.release()}
    }
}

internal data class DlnaStatusRP303(val state:String,val position:Long?,val duration:Long?,val uri:String?)
internal fun dlnaMillis303(value:String?):Long? {
    val match=Regex("""(\d{1,4}):([0-5]\d):([0-5]\d)(?:\.(\d{1,3}))?""").matchEntire(value.orEmpty()) ?: return null
    return match.groupValues[1].toLong()*3600000+match.groupValues[2].toLong()*60000+match.groupValues[3].toLong()*1000+match.groupValues[4].padEnd(3,'0').toLong()
}
