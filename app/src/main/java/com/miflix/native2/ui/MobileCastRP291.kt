@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package com.miflix.native2.ui

import android.content.pm.ActivityInfo
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import com.miflix.native2.R
import kotlinx.coroutines.flow.StateFlow

internal enum class CastKindRP291 {BRUNIO,GOOGLE,DLNA}
/** Every value comes from the engine. These screens never move to CONNECTED on their own. */
internal enum class CastLinkRP291 {IDLE,SCANNING,CONNECTING,CONNECTED,UNAVAILABLE,DISCONNECTED}

@Immutable internal data class CastDeviceRP291(val id:String,val name:String,val kind:CastKindRP291,val available:Boolean=true)
/** [device]: the one being connected, connected, or just lost. [message]: extra words from the engine, already translated. */
@Immutable internal data class CastUiRP291(val link:CastLinkRP291=CastLinkRP291.IDLE,val devices:List<CastDeviceRP291> = emptyList(),val device:CastDeviceRP291?=null,val message:String="",val pairing:Boolean=false)
@Immutable internal data class CastTrackRP291(val id:String,val label:String,val detail:String="",val selected:Boolean=false)
/** What the receiver reports. Anything it does not report stays empty or null and is not drawn. */
@Immutable internal data class CastMediaRP291(
    val title:String,val poster:String?=null,val year:String="",val runtimeMinutes:Int=0,val genre:String="",
    val season:Int=0,val episode:Int=0,val episodeTitle:String="",val quality:List<String> = emptyList(),
    val positionMs:Long=0,val durationMs:Long=0,val seekable:Boolean=true,val paused:Boolean=false,val buffering:Boolean=false,
    val volume:Float?=null,val audio:List<CastTrackRP291> = emptyList(),val subtitles:List<CastTrackRP291> = emptyList(),val hasNext:Boolean=false)

internal interface CastActionsRP291 {
    fun scan()
    fun stopScan()
    fun connect(device:CastDeviceRP291)
    fun pair(code:String) {}
    fun disconnect()
    fun playPause()
    fun seek(positionMs:Long)
    fun volume(value:Float)
    fun audio(id:String)
    /** Null turns subtitles off. */
    fun subtitles(id:String?)
    fun next()
    /** Ends casting and continues at the same point on this phone or tablet. */
    fun transfer()
}

/** What the playback side implements to bring these screens to life. */
internal interface CastEngineRP291:CastActionsRP291 {
    val ui:StateFlow<CastUiRP291>
    /** Null while nothing is loaded on the receiver. */
    val media:StateFlow<CastMediaRP291?>
    fun intercept(request:PlayerRequest):Boolean = false
    fun offerLocal(request:PlayerRequest,position:()->Long) {}
}

/** Empty until the casting engine exists: `CastBridgeRP291.engine = …` is the only connection these screens need. */
internal object CastBridgeRP291 {
    var engine by mutableStateOf<CastEngineRP291?>(null)
    var sheetOpen by mutableStateOf(false)
}

internal object CastFormatRP291 {
    fun runtime(minutes:Int)=when {minutes<=0->"";minutes<60->"$minutes min";minutes%60==0->"${minutes/60} h";else->"${minutes/60} h ${minutes%60} min"}
    fun meta(media:CastMediaRP291)=listOf(media.year,runtime(media.runtimeMinutes),media.genre).filter {it.isNotBlank()}.joinToString("  ·  ")
    fun episode(media:CastMediaRP291)=if(media.season<=0 || media.episode<=0) "" else listOf(tr("T","S")+media.season+" E"+media.episode,media.episodeTitle).filter {it.isNotBlank()}.joinToString("  ·  ")
    fun remaining(media:CastMediaRP291,position:Long=media.positionMs)="−"+MobilePlayerFormatRP279.time((media.durationMs-position).coerceAtLeast(0))
    fun kind(kind:CastKindRP291)=when(kind) {CastKindRP291.BRUNIO->"BruniO TV";CastKindRP291.GOOGLE->tr("Chromecast y Google TV","Chromecast and Google TV");CastKindRP291.DLNA->tr("Televisor compatible con DLNA","DLNA-compatible TV")}
    /** BruniO TV first, then Google, then the rest; names keep a steady order while devices appear. */
    fun ordered(devices:List<CastDeviceRP291>)=devices.distinctBy {it.id}.sortedWith(compareBy({it.kind.ordinal},{it.name.lowercase()}))
    fun status(ui:CastUiRP291):String=when(ui.link) {
        CastLinkRP291.IDLE->""
        CastLinkRP291.SCANNING->tr("Buscando dispositivos…","Looking for devices…")
        CastLinkRP291.CONNECTING->tr("Conectando…","Connecting…")
        CastLinkRP291.CONNECTED->tr("Conectado","Connected")
        CastLinkRP291.UNAVAILABLE->tr("No disponible","Unavailable")
        CastLinkRP291.DISCONNECTED->tr("Desconectado","Disconnected")
    }
    fun live(link:CastLinkRP291)=link==CastLinkRP291.CONNECTED
}

/** Keeps the Cast sheet and the controller above every page, the player included. */
@Composable
internal fun MobileCastHostRP291(open:Boolean,show:()->Unit,close:()->Unit) {
    val engine=CastBridgeRP291.engine
    if(engine==null) {
        if(open) MobileCastSheetRP291(null,null,false,{},close)
        return
    }
    key(engine) {
        val ui by engine.ui.collectAsState()
        val media by engine.media.collectAsState()
        var controller by remember {mutableStateOf(false)}
        val loaded=media!=null
        // The controller takes the place of the local video as soon as the receiver has something loaded.
        LaunchedEffect(ui.link,loaded) {if(ui.link==CastLinkRP291.CONNECTED && loaded) {controller=true;close()} else if(!loaded) controller=false}
        DisposableEffect(open) {if(open) engine.scan();onDispose {if(open) engine.stopScan()}}
        if(controller) media?.let {MobileCastControllerRP291(ui,it,engine,show) {controller=false}}
        if(open) MobileCastSheetRP291(ui,engine,loaded,{close();controller=true},close)
    }
}

@Composable
private fun CastKindIconRP291(kind:CastKindRP291,on:Boolean=false) {
    Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(if(on) Color.White else Color.White.copy(alpha=.08f)),contentAlignment=Alignment.Center) {
        if(kind==CastKindRP291.BRUNIO) Image(painterResource(R.drawable.brunio_icon),null,Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)))
        else MobileGlyphRP274(if(kind==CastKindRP291.GOOGLE) "cast" else "tv",tint=if(on) MobileLookRP274.dark else Color.White)
    }
}

@Composable
private fun CastDeviceRowRP291(device:CastDeviceRP291,note:String,on:Boolean=false,busy:Boolean=false,enabled:Boolean=true,click:(()->Unit)?) {
    Row(Modifier.fillMaxWidth().alpha(if(enabled) 1f else .45f).then(if(click!=null) Modifier.clickable(enabled=enabled,role=Role.Button,onClick=click) else Modifier).semantics(mergeDescendants=true) {selected=on}
        .heightIn(min=64.dp).padding(horizontal=20.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        Box(if(busy) Modifier.pulseRP285() else Modifier) {CastKindIconRP291(device.kind,on)}
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(1.dp)) {
            Text(device.name,color=Color.White,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,maxLines=2,overflow=TextOverflow.Ellipsis)
            Text(note,color=if(on) castGreenRP291 else MobileLookRP274.soft,fontSize=13.sp,lineHeight=18.sp,maxLines=2,overflow=TextOverflow.Ellipsis)
        }
        if(on) MobileGlyphRP274("check",size=20.dp)
    }
}

private val castGreenRP291=Color(0xFF3ECF8E)

/** Notice inside the sheet: what is happening, in one line and one sentence. */
@Composable
private fun CastNoticeRP291(icon:String,title:String,text:String,beat:Boolean=false) {
    Row(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=8.dp).semantics(mergeDescendants=true) {liveRegion=LiveRegionMode.Polite},verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(44.dp).then(if(beat) Modifier.pulseRP285() else Modifier).clip(CircleShape).background(Color.White.copy(alpha=.08f)),contentAlignment=Alignment.Center) {MobileGlyphRP274(icon)}
        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(2.dp)) {
            Text(title,color=Color.White,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold)
            if(text.isNotBlank()) Text(text,color=MobileLookRP274.soft,fontSize=14.sp,lineHeight=19.sp)
        }
    }
}

/** Device selection. [ui] is null while the app has no casting engine to ask. */
@Composable
internal fun MobileCastSheetRP291(ui:CastUiRP291?,actions:CastActionsRP291?,loaded:Boolean,controls:()->Unit,close:()->Unit) {
    val context=LocalContext.current
    MobileSheetRP274(tr("Transmitir","Cast"),close) {
        if(ui==null || actions==null) {
            CastNoticeRP291("cast",tr("Todavía no disponible aquí","Not available here yet"),tr("Para enviar un video ahora, ponlo a reproducir y toca Transmitir en el reproductor.","To cast a video now, start playing it and tap Cast in the player."))
            MobileDividerRP278()
            Text(tr("Pronto podrás elegir desde aquí","Soon you can choose from here"),color=MobileLookRP274.soft,fontSize=13.sp,modifier=Modifier.padding(horizontal=20.dp,vertical=6.dp))
            CastKindRP291.entries.forEach {kind->Row(Modifier.fillMaxWidth().alpha(.6f).padding(horizontal=20.dp,vertical=7.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
                CastKindIconRP291(kind);Text(CastFormatRP291.kind(kind),color=Color.White,fontSize=15.sp,lineHeight=20.sp,fontWeight=FontWeight.Medium,modifier=Modifier.weight(1f))
            }}
            MobileDividerRP278()
            MobileSheetRowRP274(tr("Duplicar la pantalla","Mirror the screen"),"tv",tr("Android","Android")) {close();openMobileCastRP140(context)}
            return@MobileSheetRP274
        }
        val device=ui.device
        val wifi=if(mobileTabletRP280()) tr("Comprueba que la TV esté encendida y en la misma red Wi-Fi que tu tableta.","Check that the TV is on and on the same Wi-Fi as your tablet.") else tr("Comprueba que la TV esté encendida y en la misma red Wi-Fi que tu celular.","Check that the TV is on and on the same Wi-Fi as your phone.")
        when(ui.link) {
            CastLinkRP291.SCANNING->CastNoticeRP291("cast",CastFormatRP291.status(ui),ui.message.ifBlank {tr("En tu red Wi-Fi","On your Wi-Fi")},beat=true)
            CastLinkRP291.UNAVAILABLE->CastNoticeRP291("offline",tr("No se puede transmitir ahora","Casting is unavailable right now"),ui.message.ifBlank {wifi})
            CastLinkRP291.DISCONNECTED->CastNoticeRP291("offline",if(device!=null) tr("Se desconectó ","Disconnected from ")+device.name else CastFormatRP291.status(ui),ui.message)
            CastLinkRP291.IDLE->if(ui.devices.isEmpty()) CastNoticeRP291("tv",tr("No encontramos dispositivos","No devices found"),ui.message.ifBlank {wifi})
            else->if(ui.message.isNotBlank()) MobileNoteRP276(ui.message,Modifier.padding(horizontal=20.dp))
        }
        val current=if(ui.link==CastLinkRP291.CONNECTED || ui.link==CastLinkRP291.CONNECTING) device else null
        if(current!=null) {
            CastDeviceRowRP291(current,if(ui.link==CastLinkRP291.CONNECTED) CastFormatRP291.status(ui) else CastFormatRP291.status(ui)+"  ·  "+CastFormatRP291.kind(current.kind),on=ui.link==CastLinkRP291.CONNECTED,busy=ui.link==CastLinkRP291.CONNECTING,click=null)
            Column(Modifier.padding(horizontal=20.dp,vertical=8.dp)) {MobilePairRP278 {
                if(ui.link==CastLinkRP291.CONNECTED && loaded) MobilePillRP274(tr("Controles","Controls"),icon="tune",click=controls)
                MobilePillRP274(if(ui.link==CastLinkRP291.CONNECTED) tr("Desconectar","Disconnect") else tr("Cancelar","Cancel"),primary=false) {actions.disconnect()}
            }}
        }
        if(ui.pairing && device!=null) {
            var code by remember(device.id) {mutableStateOf("")}
            Column(Modifier.fillMaxWidth().padding(horizontal=20.dp,vertical=8.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Text(tr("Abre Conectar teléfono / PC en BruniO TV e introduce el código de seis dígitos.","Open Connect phone / PC on BruniO TV and enter its six-digit code."),color=MobileLookRP274.soft,fontSize=14.sp)
                androidx.compose.foundation.text.BasicTextField(value=code,onValueChange={code=it.filter {ch->ch in '0'..'9'}.take(6)},
                    singleLine=true,keyboardOptions=androidx.compose.foundation.text.KeyboardOptions(keyboardType=androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                    textStyle=androidx.compose.ui.text.TextStyle(color=Color.White,fontSize=24.sp),cursorBrush=androidx.compose.ui.graphics.SolidColor(Color.White),
                    modifier=Modifier.fillMaxWidth().background(Color.White.copy(alpha=.08f),RoundedCornerShape(12.dp)).padding(14.dp))
                MobilePillRP274(tr("Conectar","Connect"),enabled=code.length==6) {actions.pair(code);code=""}
            }
        }
        val others=CastFormatRP291.ordered(ui.devices).filter {it.id!=current?.id}
        if(others.isNotEmpty()) {
            if(current!=null) {MobileDividerRP278();Text(tr("Otros dispositivos","Other devices"),color=MobileLookRP274.soft,fontSize=13.sp,modifier=Modifier.padding(horizontal=20.dp,vertical=4.dp))}
            others.forEach {other->
                val ready=other.available && ui.link!=CastLinkRP291.CONNECTING && ui.link!=CastLinkRP291.UNAVAILABLE
                CastDeviceRowRP291(other,if(other.available) CastFormatRP291.kind(other.kind) else tr("No disponible","Unavailable")+"  ·  "+CastFormatRP291.kind(other.kind),enabled=ready) {actions.connect(other)}
            }
        }
        if(ui.link!=CastLinkRP291.SCANNING && ui.link!=CastLinkRP291.CONNECTING) MobileSheetRowRP274(tr("Buscar de nuevo","Scan again"),"refresh") {actions.scan()}
        MobileDividerRP278()
        MobileSheetRowRP274(tr("Duplicar la pantalla","Mirror the screen"),"tv",tr("Android","Android")) {close();openMobileCastRP140(context)}
    }
}

/** Remote for what plays on the TV. No video surface here: the receiver has the picture. */
@Composable
internal fun MobileCastControllerRP291(ui:CastUiRP291,media:CastMediaRP291,actions:CastActionsRP291,devices:()->Unit,close:()->Unit) {
    val tablet=mobileTabletRP280()
    val font=LocalTextStyle.current.copy(fontFamily=rememberMobileFontRP274())
    if(!tablet) MobilePortraitRP291()
    Dialog(close,properties=DialogProperties(usePlatformDefaultWidth=false,decorFitsSystemWindows=false)) {
        CompositionLocalProvider(LocalTextStyle provides font) {MobileCastControllerPageRP291(ui,media,actions,tablet,devices,close)}
    }
}

/** Phones hold the controller upright and give the orientation back when it closes. */
@Composable
private fun MobilePortraitRP291() {
    val activity=LocalContext.current.playbackActivity()
    DisposableEffect(activity) {
        val previous=activity?.requestedOrientation
        activity?.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose {if(previous!=null) activity.requestedOrientation=previous}
    }
}

@Composable
internal fun MobileCastControllerPageRP291(ui:CastUiRP291,media:CastMediaRP291,actions:CastActionsRP291,tablet:Boolean,devices:()->Unit,close:()->Unit) {
    var menu by remember {mutableStateOf("")}
    val live=CastFormatRP291.live(ui.link)
    if(menu=="audio") MobileSheetRP274("Audio",{menu=""}) {media.audio.forEach {track->MobileChoiceRP279(track.label,track.detail,track.selected) {menu="";actions.audio(track.id)}}}
    if(menu=="subtitles") MobileSheetRP274(tr("Subtítulos","Subtitles"),{menu=""}) {
        MobileChoiceRP279(tr("Desactivados","Off"),selected=media.subtitles.none {it.selected}) {menu="";actions.subtitles(null)}
        media.subtitles.forEach {track->MobileChoiceRP279(track.label,track.detail,track.selected) {menu="";actions.subtitles(track.id)}}
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(MobileLookRP274.ground).pointerInput(Unit) {detectTapGestures {}}) {
        MobileAmbientRP274(media.poster)
        val room=maxHeight
        val scale=LocalDensity.current.fontScale.coerceAtLeast(1f)
        val across=tablet && maxWidth>maxHeight
        val words:@Composable (TextAlign)->Unit={align->CastWordsRP291(media,align,tablet)}
        val controls:@Composable ()->Unit={CastControlsRP291(ui,media,actions,live,tablet) {menu=it}}
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal=if(tablet) 28.dp else 8.dp,vertical=if(tablet) 16.dp else 6.dp),verticalAlignment=Alignment.CenterVertically) {
                MobileGlyphButtonRP274("caret",tr("Minimizar controles","Minimize controls"),click=close)
                Column(Modifier.weight(1f).padding(horizontal=8.dp).semantics(mergeDescendants=true) {liveRegion=LiveRegionMode.Polite},horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(if(live) tr("Transmitiendo en","Casting to") else CastFormatRP291.status(ui),color=MobileLookRP274.soft,fontSize=13.sp,lineHeight=17.sp,maxLines=1)
                    ui.device?.let {device->Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                        Box(Modifier.size(7.dp).background(if(live) castGreenRP291 else Color.White.copy(alpha=.4f),CircleShape))
                        Text(device.name,color=Color.White,fontSize=16.sp,lineHeight=21.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.01).em,maxLines=1,overflow=TextOverflow.Ellipsis)
                    }}
                }
                MobileGlyphButtonRP274("cast",tr("Elegir otro dispositivo","Choose another device"),click=devices)
            }
            if(across) Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal=60.dp).padding(bottom=28.dp),horizontalArrangement=Arrangement.spacedBy(64.dp,Alignment.CenterHorizontally),verticalAlignment=Alignment.CenterVertically) {
                CastPosterRP291(media,Modifier.heightIn(max=620.dp).fillMaxHeight(.94f))
                Column(Modifier.widthIn(max=560.dp).weight(1f,fill=false).verticalScroll(rememberScrollState())) {words(TextAlign.Start);controls()}
            } else Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).wrapContentWidth().widthIn(max=560.dp).padding(horizontal=24.dp).padding(bottom=16.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                // The poster takes what the controls leave, so nothing scrolls on a normal phone.
                val left=room-(if(tablet) 500.dp else 470.dp)*scale-(if(media.season>0) 24.dp else 0.dp)-(if(media.quality.isNotEmpty()) 34.dp else 0.dp)-(if(media.volume!=null) 48.dp else 0.dp)
                CastPosterRP291(media,Modifier.padding(top=8.dp).height(left.coerceIn(150.dp,if(tablet) 620.dp else 430.dp)))
                Spacer(Modifier.height(20.dp))
                words(TextAlign.Center);controls()
            }
        }
    }
}

@Composable
private fun CastPosterRP291(media:CastMediaRP291,modifier:Modifier) {
    val shape=RoundedCornerShape(24.dp)
    Box(modifier.aspectRatio(2f/3f,matchHeightConstraintsFirst=true).shadow(26.dp,shape).clip(shape).background(Color(0xFF1B1B20)).border(1.dp,Color.White.copy(alpha=.1f),shape),contentAlignment=Alignment.Center) {
        if(media.poster==null) MobileGlyphRP274("tv",tint=MobileLookRP274.soft,size=48.dp)
        else AsyncImage(MobileHomeFormatRP274.largePoster(media.poster),media.title,Modifier.fillMaxSize(),contentScale=ContentScale.Crop)
    }
}

@Composable
private fun CastWordsRP291(media:CastMediaRP291,align:TextAlign,tablet:Boolean) {
    val side=if(align==TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start
    Column(Modifier.fillMaxWidth(),horizontalAlignment=side,verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(media.title,color=Color.White,fontSize=if(tablet) 38.sp else 25.sp,lineHeight=if(tablet) 43.sp else 30.sp,fontWeight=FontWeight.SemiBold,letterSpacing=(-.03).em,textAlign=align,maxLines=2,overflow=TextOverflow.Ellipsis,modifier=Modifier.semantics {heading()})
        CastFormatRP291.episode(media).takeIf {it.isNotBlank()}?.let {Text(it,color=MobileLookRP274.ink,fontSize=if(tablet) 17.sp else 15.sp,lineHeight=20.sp,textAlign=align,maxLines=1,overflow=TextOverflow.Ellipsis)}
        CastFormatRP291.meta(media).takeIf {it.isNotBlank()}?.let {Text(it,color=MobileLookRP274.soft,fontSize=if(tablet) 16.sp else 14.sp,lineHeight=19.sp,textAlign=align,maxLines=1,overflow=TextOverflow.Ellipsis)}
        if(media.quality.isNotEmpty()) FlowRow(Modifier.padding(top=6.dp),horizontalArrangement=Arrangement.spacedBy(6.dp,side),verticalArrangement=Arrangement.spacedBy(6.dp)) {
            media.quality.forEach {Text(it,color=MobileLookRP274.ink,fontSize=12.sp,lineHeight=16.sp,fontWeight=FontWeight.Medium,maxLines=1,modifier=Modifier.border(1.dp,Color.White.copy(alpha=.28f),RoundedCornerShape(6.dp)).padding(horizontal=8.dp,vertical=3.dp))}
        }
    }
}

@Composable
private fun CastControlsRP291(ui:CastUiRP291,media:CastMediaRP291,actions:CastActionsRP291,live:Boolean,tablet:Boolean,menu:(String)->Unit) {
    val dim=if(live) Modifier else Modifier.alpha(.4f)
    Column(Modifier.fillMaxWidth(),horizontalAlignment=Alignment.CenterHorizontally) {
        if(media.durationMs>0) {
            var drag by remember {mutableStateOf<Long?>(null)}
            // After letting go, the finger's place stays until the receiver reports the new one.
            LaunchedEffect(media.positionMs/1000) {drag=null}
            var dragging by remember {mutableStateOf<Float?>(null)}
            val shown=dragging?.let {(it*media.durationMs).toLong()} ?: drag ?: media.positionMs
            MobileSlideRP291(shown.toFloat()/media.durationMs,tr("Posición","Position"),MobilePlayerFormatRP279.time(shown)+" / "+MobilePlayerFormatRP279.time(media.durationMs),live && media.seekable,dim.padding(top=12.dp),{dragging=it}) {
                val at=(it*media.durationMs).toLong();dragging=null;drag=at;actions.seek(at)
            }
            Row(Modifier.fillMaxWidth()) {
                Text(MobilePlayerFormatRP279.time(shown),color=Color.White,fontSize=13.sp,fontWeight=FontWeight.Medium)
                Spacer(Modifier.weight(1f))
                Text(CastFormatRP291.remaining(media,shown),color=MobileLookRP274.soft,fontSize=13.sp,fontWeight=FontWeight.Medium,modifier=Modifier.semantics {contentDescription=tr("Quedan ","Remaining ")+MobilePlayerFormatRP279.time(media.durationMs-shown)})
            }
        }
        Row(dim.padding(top=10.dp,bottom=6.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(if(tablet) 40.dp else 26.dp)) {
            fun act(block:()->Unit) {if(live) block()}
            if(media.seekable) MobileTransportRP279("rewind",tr("Retroceder 10 segundos","Back 10 seconds"),38.dp,60.dp,"10") {act {actions.seek((media.positionMs-10_000).coerceAtLeast(0))}}
            val label=if(media.buffering) tr("Cargando","Loading") else if(media.paused) tr("Reproducir","Play") else tr("Pausar","Pause")
            Box(Modifier.size(if(tablet) 84.dp else 74.dp).clip(CircleShape).background(Color.White).clickable(enabled=live,onClickLabel=label,role=Role.Button) {actions.playPause()}.semantics {contentDescription=label},contentAlignment=Alignment.Center) {
                MobileGlyphRP274(if(media.paused) "play" else "pause",if(media.buffering) Modifier.pulseRP285() else Modifier,tint=MobileLookRP274.dark,filled=true,size=if(tablet) 34.dp else 30.dp)
            }
            if(media.seekable) MobileTransportRP279("forward",tr("Adelantar 10 segundos","Forward 10 seconds"),38.dp,60.dp,"10") {act {actions.seek((media.positionMs+10_000).coerceAtMost(media.durationMs))}}
        }
        media.volume?.let {volume->Row(dim.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(14.dp)) {
            var drag by remember(volume) {mutableStateOf<Float?>(null)}
            val value=drag ?: volume
            MobileGlyphRP274("volume",tint=MobileLookRP274.soft,size=20.dp)
            MobileSlideRP291(value,tr("Volumen","Volume"),"${(value*100).toInt()}%",live,Modifier.weight(1f),{drag=it}) {drag=it;actions.volume(it)}
        }}
        Row(dim.fillMaxWidth().padding(top=6.dp)) {
            if(media.audio.isNotEmpty()) CastActionRP291("audio","Audio",media.audio.firstOrNull {it.selected}?.label,live) {menu("audio")}
            if(media.subtitles.isNotEmpty()) CastActionRP291("cc",tr("Subtítulos","Subtitles"),media.subtitles.firstOrNull {it.selected}?.label ?: tr("Desactivados","Off"),live) {menu("subtitles")}
            if(media.hasNext) CastActionRP291("skip",tr("Siguiente","Next"),tr("Episodio","Episode"),live) {actions.next()}
        }
        Box(Modifier.padding(top=10.dp)) {MobilePairRP278 {
            if(live) MobilePillRP274(tr("Ver aquí","Watch here"),Modifier.semantics {contentDescription=if(tablet) tr("Continuar en esta tableta","Continue on this tablet") else tr("Continuar en este celular","Continue on this phone")},if(tablet) "tablet" else "phone",primary=false) {actions.transfer()}
            else ui.device?.let {device->MobilePillRP274(tr("Reconectar","Reconnect"),icon="refresh",enabled=ui.link!=CastLinkRP291.CONNECTING) {actions.connect(device)}}
            MobilePillRP274(tr("Desconectar","Disconnect"),primary=false) {actions.disconnect()}
        }}
    }
}

@Composable
private fun RowScope.CastActionRP291(icon:String,label:String,value:String?,enabled:Boolean,click:()->Unit) {
    Column(Modifier.weight(1f).heightIn(min=64.dp).clip(RoundedCornerShape(14.dp)).clickable(enabled=enabled,role=Role.Button,onClick=click).semantics(mergeDescendants=true) {}.padding(horizontal=4.dp,vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
        MobileGlyphRP274(icon)
        Text(label,color=Color.White,fontSize=13.sp,lineHeight=17.sp,fontWeight=FontWeight.Medium,maxLines=1)
        if(!value.isNullOrBlank()) Text(value,color=MobileLookRP274.soft,fontSize=12.sp,lineHeight=15.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    }
}

/** Line with a round handle; tap or drag. */
@Composable
internal fun MobileSlideRP291(value:Float,label:String,spoken:String,enabled:Boolean,modifier:Modifier=Modifier,moving:(Float)->Unit,done:(Float)->Unit) {
    var width by remember {mutableIntStateOf(1)}
    var held by remember {mutableStateOf(false)}
    val move by rememberUpdatedState(moving)
    val finish by rememberUpdatedState(done)
    val tint=MobileLookRP274.progress
    val share=value.coerceIn(0f,1f)
    fun at(x:Float)=(x/width.coerceAtLeast(1)).coerceIn(0f,1f)
    Canvas(modifier.fillMaxWidth().height(40.dp).onSizeChanged {width=it.width}
        .semantics {
            contentDescription=label;stateDescription=spoken;progressBarRangeInfo=ProgressBarRangeInfo(share,0f..1f)
            if(enabled) setProgress {finish(it.coerceIn(0f,1f));true} else disabled()
        }
        .then(if(!enabled) Modifier else Modifier.pointerInput(Unit) {detectTapGestures {finish(at(it.x))}}
            .pointerInput(Unit) {
                var last=0f
                detectHorizontalDragGestures(onDragStart={held=true;last=at(it.x);move(last)},onDragEnd={held=false;finish(last)},onDragCancel={held=false;finish(last)}) {change,_->change.consume();last=at(change.position.x);move(last)}
            })) {
        val y=size.height/2;val stroke=(if(held) 6.dp else 4.dp).toPx()
        drawLine(Color.White.copy(alpha=.26f),Offset(0f,y),Offset(size.width,y),stroke,StrokeCap.Round)
        if(share>0f) drawLine(tint,Offset(0f,y),Offset(size.width*share,y),stroke,StrokeCap.Round)
        if(enabled) drawCircle(Color.White,(if(held) 9.dp else 6.5.dp).toPx(),Offset(size.width*share,y))
    }
}
