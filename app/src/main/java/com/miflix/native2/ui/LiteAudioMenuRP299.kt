package com.miflix.native2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.TrackSelectionOverride
import androidx.tv.material3.Text
import com.miflix.native2.data.MandanguitaLanguage

/** Lite-only presentation. Manual selection lasts for this playback, never the family profile. */
@Composable
internal fun LiteAudioMenuRP299(player:Player,tracks:Tracks,manual:TrackSelectionOverride?,
    onSelect:(TrackSelectionOverride?)->Unit,onClose:()->Unit) {
    val first=remember {FocusRequester()}
    val rows=remember(tracks) {
        tracks.groups.filter {it.type==C.TRACK_TYPE_AUDIO}.flatMap {group ->
            (0 until group.length).filter {group.isTrackSupported(it)}.map {group to it}
        }
    }
    LaunchedEffect(Unit) {withFrameNanos {};runCatching {first.requestFocus()}}
    PlayerMenuDialog(onDismissRequest=onClose,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Column(Modifier.width(480.dp).heightIn(max=430.dp).background(Color(0xFF17171B),RoundedCornerShape(18.dp)).padding(20.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Idioma de audio",color=Color.White,fontSize=24.sp,fontWeight=FontWeight.SemiBold)
            LazyColumn(Modifier.weight(1f,false),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                item {
                    FocusButton((if(manual==null) "✓  " else "")+"Español automático",Modifier.fillMaxWidth().focusRequester(first)) {onSelect(null)}
                }
                itemsIndexed(rows) {i,(group,index) ->
                    val f=group.getTrackFormat(index)
                    val language=MandanguitaLanguage.canonical(f.language).ifBlank {MandanguitaLanguage.canonical(f.label)}
                    val name=when(language.lowercase()) {
                        "es-419" -> "Español latino"
                        "es-es" -> "Español de España"
                        "es" -> "Español"
                        "en","eng","english" -> "Inglés"
                        "","und","unknown","mul" -> f.label?.takeIf {it.isNotBlank()} ?: "Idioma sin identificar"
                        else -> java.util.Locale.forLanguageTag(language).getDisplayLanguage(java.util.Locale.forLanguageTag("es")).ifBlank {language}
                    }
                    val selected=group.isTrackSelected(index)
                    val channels=if(f.channelCount>0) " · ${f.channelCount} canales" else ""
                    FocusButton((if(selected) "✓  " else "")+"${i+1}. $name$channels",Modifier.fillMaxWidth()) {
                        val current=player.currentTracks.groups.firstOrNull {it.mediaTrackGroup==group.mediaTrackGroup}
                        if(current!=null && index in 0 until current.length && current.isTrackSupported(index)) {
                            onSelect(TrackSelectionOverride(current.mediaTrackGroup,index))
                        } else onClose()
                    }
                }
            }
            FocusButton("Volver",Modifier.fillMaxWidth()) {onClose()}
        }
    }
}
