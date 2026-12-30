package com.miflix.native2.ui

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.tv.material3.Text
import com.miflix.native2.data.LocalCastServer
import java.net.Inet4Address
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay

/** Receiver exists only after explicitly opening pairing, while BruniO is foregrounded. */
@Composable
internal fun LocalCastHost(state: AppState) {
    val dismissRemoteRP167=LocalAssistantDismissNavigationRP160.current
    val activityRP167=LocalContext.current.playbackActivity()
    val context=LocalContext.current.applicationContext
    val manager=remember {context.getSystemService(ConnectivityManager::class.java)}
    val main=remember {Handler(Looper.getMainLooper())}
    var enabled by remember {mutableStateOf(false)}
    var revision by remember {mutableIntStateOf(0)}
    var receiver by remember {mutableStateOf<LocalCastServer?>(null)}
    var message by remember {mutableStateOf("")}
    var command by remember {mutableStateOf<Job?>(null)}
    var networkRevision by remember {mutableIntStateOf(0)}
    fun lanSignature(): String = manager.allNetworks.mapNotNull {network ->
        val caps=manager.getNetworkCapabilities(network)
        if((caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)!=true && caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)!=true) || caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==true) null
        else manager.getLinkProperties(network)?.linkAddresses?.filter {it.address is Inet4Address && LocalCastServer.isPrivate(it.address.address)}?.joinToString {"${network}:${it.address.hostAddress}/${it.prefixLength}"}
    }.sorted().joinToString("|")
    var lastNetwork by remember {mutableStateOf(lanSignature())}
    fun networkChanged() {main.post {val signature=lanSignature();if(lastNetwork!=signature) {lastNetwork=signature;networkRevision++}}}
    LaunchedEffect(state.localCastPairing) {if(state.localCastPairing) enabled=true}
    DisposableEffect(enabled,state.appForeground) {
        val callback=object: ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {networkChanged()}
            override fun onLost(network: Network) {networkChanged()}
            override fun onLinkPropertiesChanged(network: Network,properties: android.net.LinkProperties) {networkChanged()}
        }
        lastNetwork=lanSignature()
        if(enabled && state.appForeground) runCatching {manager.registerNetworkCallback(NetworkRequest.Builder().addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN).build(),callback)}
        onDispose {runCatching {manager.unregisterNetworkCallback(callback)}}
    }
    DisposableEffect(enabled,state.appForeground,state.activeProfile.id,state.session?.userId,revision,networkRevision,state.kidsMode) {
        var server: LocalCastServer?=null
        val owner=state.activeProfile.id
        val account=state.session?.userId
        if(enabled && state.appForeground && !state.kidsMode) {
            try {
                val endpoint=manager.allNetworks.sortedBy {it!=manager.activeNetwork}.mapNotNull {network ->
                    val caps=manager.getNetworkCapabilities(network)
                    if((caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)!=true && caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)!=true) || caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN)==true) null
                    else manager.getLinkProperties(network)?.linkAddresses?.firstOrNull {it.address is Inet4Address && LocalCastServer.isPrivate(it.address.address)}
                }.firstOrNull()
                if(endpoint==null) message=tr("Conecta la TV por Wi-Fi o Ethernet a tu red de casa.","Connect the TV to your home network over Wi-Fi or Ethernet.")
                else {
                    val page=context.assets.open("brunio-local-cast.html").use {it.readBytes()}
                    server=LocalCastServer(endpoint.address as Inet4Address,endpoint.prefixLength,page) {cloud,action,season,episode ->
                        main.post {
                            if(state.appForeground && state.activeProfile.id==owner && state.session?.userId==account && !state.kidsMode && state.watchParty==null && command?.isActive!=true) {
                                command=state.launch {state.socialAction {
                                    val title=state.tmdb.byCloudId(cloud) ?: error(tr("Título no disponible","Title unavailable"))
                                    state.localCastPairing=false;state.contextTitle=null;state.sourceSelection=null;state.miniPlayer=false
                                    state.open(title)
                                    if(action=="play" && !state.selectedUpcoming) {
                                        if(title.type=="movie") state.playMovie() else {
                                            val ep=state.tmdb.episodeInfo(title,season,episode) ?: error(tr("Episodio no disponible","Episode unavailable"))
                                            state.playEpisode(ep)
                                        }
                                    }
                                } }
                            }
                        }
                    }
                    server.setOnConnected {main.post {if(state.appForeground && state.activeProfile.id==owner && state.session?.userId==account)state.localCastPairing=false}}
                    server.setRemoteCommands {action,value -> main.post {
                        if(state.appForeground && state.activeProfile.id==owner && state.session?.userId==account && !state.kidsMode && state.watchParty==null) {
                            when(action) {
                                "home" -> {dismissRemoteRP167();state.localCastPairing=false;state.sourceSelection=null;state.contextTitle=null;state.miniPlayer=false;state.screen=Screen.HOME}
                                "text" -> {dismissRemoteRP167();state.localCastPairing=false;state.sourceSelection=null;state.contextTitle=null;state.searchQuery=value;state.remoteSearchRP167=java.util.UUID.randomUUID().toString() to value;state.screen=Screen.SEARCH}
                                "type" -> {val connection=RemoteWindowsRP167.focus(activityRP167)?.onCreateInputConnection(android.view.inputmethod.EditorInfo());if(connection?.commitText(value,1)!=true)android.widget.Toast.makeText(context,tr("Primero selecciona un campo de texto en la TV.","First select a text field on TV."),android.widget.Toast.LENGTH_SHORT).show()}
                                "volume_up","volume_down","mute" -> {
                                    val audio=context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
                                    audio.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC,when(action) {"volume_up"->android.media.AudioManager.ADJUST_RAISE;"volume_down"->android.media.AudioManager.ADJUST_LOWER;else->android.media.AudioManager.ADJUST_TOGGLE_MUTE},android.media.AudioManager.FLAG_SHOW_UI)
                                }
                                "up","down","left","right","ok","back" -> {
                                    val code=when(action) {"up"->19;"down"->20;"left"->21;"right"->22;"ok"->23;else->4}
                                    RemoteWindowsRP167.dispatch(activityRP167,android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,code))
                                    RemoteWindowsRP167.dispatch(activityRP167,android.view.KeyEvent(android.view.KeyEvent.ACTION_UP,code))
                                }
                                else -> if(state.screen==Screen.PLAYER) state.remotePlayerActionRP167=java.util.UUID.randomUUID().toString() to (if(action in setOf("seek_to","cast_audio","cast_subtitle")) "$action|$value" else action)
                            }
                        }
                    }}
                    message=""
                }
            } catch(e: Exception) {message=e.message ?: tr("No se pudo iniciar el receptor local","Unable to start local receiver")}
        }
        receiver=server;state.localCastReceiverActiveRP303=server!=null
        onDispose {server?.close();receiver=null;state.localCastReceiverActiveRP303=false;command?.cancel()}
    }
    // Advertise only while the owner explicitly opened the authenticated LAN receiver.
    DisposableEffect(receiver) {
        val local=receiver
        val nsd=context.getSystemService(android.net.nsd.NsdManager::class.java)
        var registered=false
        val listener=object:android.net.nsd.NsdManager.RegistrationListener {
            override fun onServiceRegistered(info:android.net.nsd.NsdServiceInfo) {}
            override fun onRegistrationFailed(info:android.net.nsd.NsdServiceInfo,code:Int) {}
            override fun onServiceUnregistered(info:android.net.nsd.NsdServiceInfo) {}
            override fun onUnregistrationFailed(info:android.net.nsd.NsdServiceInfo,code:Int) {}
        }
        if(local!=null && nsd!=null) runCatching {
            val info=android.net.nsd.NsdServiceInfo().apply {serviceName="BruniO TV";serviceType="_brunio-cast._tcp.";port=8765}
            nsd.registerService(info,android.net.nsd.NsdManager.PROTOCOL_DNS_SD,listener)
            registered=true
        }
        onDispose {if(registered) runCatching {nsd?.unregisterService(listener)}}
    }
    LaunchedEffect(receiver) {
        val server=receiver ?: return@LaunchedEffect
        while(true) {
            server.setStatusJson(if(state.screen==Screen.PLAYER || state.miniPlayer) state.localNowPlaying else "{\"active\":false}")
            delay(500)
        }
    }
    if(state.localCastPairing) {
        var now by remember {mutableLongStateOf(System.currentTimeMillis())}
        LaunchedEffect(Unit) {while(true) {delay(1000);now=System.currentTimeMillis()} }
        Dialog(onDismissRequest={state.localCastPairing=false}) {
            val first=remember {FocusRequester()}
            LaunchedEffect(Unit) {withFrameNanos {};runCatching {first.requestFocus()} }
            Column(Modifier.widthIn(max=620.dp).heightIn(max=510.dp).background(Panel,RoundedCornerShape(24.dp)).padding(24.dp).verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Text(tr("Conectar teléfono / PC","Connect phone / PC"),color=Color.White,fontSize=24.sp,fontWeight=tvHeadRP287)
                Text(tr("Solo en la misma red local (Wi-Fi o Ethernet). BruniO debe permanecer abierto. No disponible durante una sala ni en Infantil.","Same local network only (Wi-Fi or Ethernet). Keep BruniO open. Unavailable during a Party or in Kids."),color=Muted,fontSize=14.sp)
                receiver?.let {server ->
                    Text(tr("Control remoto móvil","Mobile remote control"),color=Color.White,fontSize=19.sp)
                    Text("IP: "+server.url.removePrefix("http://").substringBefore(":"),color=Color.White,fontSize=18.sp)
                    Text(tr("Código: ","Code: ")+server.code,color=Accent,fontSize=28.sp,fontWeight=tvHeadRP287)
                    val expired=now>server.pairUntil
                    if(!expired) {
                        QrCode(server.catalogUrl,190.dp)
                        Text(server.catalogUrl,color=Color.White,fontSize=12.sp)
                        Text(tr("Enlace válido: ","Link valid: ")+((server.pairUntil-now)/1000).coerceAtLeast(0)+"s",color=Accent,fontSize=16.sp)
                    } else Text(tr("Enlace caducado. Genera uno nuevo.","Link expired. Generate a new one."),color=Muted)
                    Text(tr("Escanea el QR o abre el enlace completo. El catálogo se conecta automáticamente: elige contenido y pulsa Reproducir en TV. No necesitas código.","Scan the QR or open the complete link. The catalog connects automatically: choose a title and press Play on TV. No code needed."),color=Muted,fontSize=13.sp)
                }
                if(message.isNotBlank()) Text(message,color=Color.White)
                Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
                    FocusButton(tr("Nuevo enlace","New link"),modifier=Modifier.focusRequester(first)) {revision++}
                    FocusButton(tr("Desconectar","Disconnect")) {enabled=false;state.localCastPairing=false}
                    FocusButton(tr("Cerrar","Close")) {state.localCastPairing=false}
                }
            }
        }
    }
}
