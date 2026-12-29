package com.miflix.native2.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import androidx.media3.exoplayer.ExoPlayer
import com.miflix.native2.data.PlaybackBadgePolicyRP26
import kotlinx.coroutines.delay
import java.util.Locale

/** Small, passive pills: they never take focus away from playback controls. */
@Composable
internal fun PlaybackBadgesRP26(player:ExoPlayer?,request:PlayerRequest) {
    var input by remember(player,request.playbackId) {mutableStateOf(PlaybackBadgePolicyRP26.Input())}
    LaunchedEffect(player,request.playbackId) {
        if(player!=null) while(true) {
            val v=player.videoFormat
            val a=player.audioFormat
            input=PlaybackBadgePolicyRP26.Input(
                // The selected link only: never infer a codec from the movie title or URL.
                reported=listOf(request.stream.name,request.stream.title,request.stream.filename).joinToString(" "),
                videoKnown=v!=null,height=v?.height ?: -1,width=v?.width ?: -1,
                videoMime=v?.sampleMimeType.orEmpty(),videoCodecs=v?.codecs.orEmpty(),
                transfer=v?.colorInfo?.colorTransfer ?: -1,
                audioKnown=a!=null,audioMime=a?.sampleMimeType.orEmpty(),audioCodecs=a?.codecs.orEmpty(),
                channels=a?.channelCount ?: -1,language=a?.language.orEmpty())
            delay(750)
        }
    }
    val badges=remember(input) {PlaybackBadgePolicyRP26.read(input)}
    val locale=Locale.forLanguageTag(tr("es-419","en"))
    val language=badges.language.takeIf {it.isNotBlank()}?.let {
        Locale.forLanguageTag(it).getDisplayLanguage(locale).replaceFirstChar {c->c.titlecase(locale)}
    }.orEmpty()
    // The sound format matters only when it is a special one; AAC or plain Dolby says nothing the channels do not.
    val sound=badges.audio.takeIf {it in setOf("Atmos","TrueHD","DTS-HD","DTS","Dolby Digital+","Dolby Digital")}.orEmpty()
    val channels=if(badges.channels=="Stereo") tr("Estéreo","Stereo") else badges.channels
    val source=sourceNameRP298(request.stream)
    Row(Modifier.fillMaxWidth().padding(vertical=1.dp),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically) {
        val tags=listOf(badges.resolution,badges.hdr,sound,channels,language).filter {it.isNotBlank()}
        tags.forEachIndexed {i,text->PlaybackTagRP298(text,i==0 && text==badges.resolution)}
        Text(source,Modifier.padding(start=if(tags.isEmpty()) 0.dp else 7.dp).weight(1f,false),color=Color.White.copy(alpha=.74f),fontSize=13.5.sp,lineHeight=18.sp,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
}

/** Solid white for the picture quality, quiet grey for the rest. */
@Composable
private fun PlaybackTagRP298(text:String,strong:Boolean) {
    Box(Modifier.height(22.dp).background(if(strong) Color.White else Color.White.copy(alpha=.16f),RoundedCornerShape(5.dp)).padding(horizontal=7.dp),contentAlignment=Alignment.Center) {
        Text(text,color=if(strong) TvSkinRP287.dark else Color.White,fontSize=12.sp,lineHeight=15.sp,fontWeight=androidx.compose.ui.text.font.FontWeight.SemiBold,maxLines=1)
    }
}

/** One short line: the service for TorBox, otherwise the add-on that found the link. */
internal fun sourceNameRP298(stream:com.miflix.native2.model.StreamChoice):String =
    if(stream.nativeSource!=null || com.miflix.native2.data.MobileNativeSourcePresentation.native(stream)) "BruniO + TorBox"
    else com.miflix.native2.data.sourceLabelRP298(stream.addonName).ifBlank {stream.name}.lineSequence().map {it.trim()}.firstOrNull {it.isNotBlank()}.orEmpty()
