package com.miflix.native2.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import com.miflix.native2.data.MandanguitaLanguage
import com.miflix.native2.data.SpanishAudioRP83
import com.miflix.native2.model.SubtitleChoice
import java.util.Locale

internal object TrackNamesRP298 {
    /** Language first, then whatever tells two tracks of one language apart. */
    fun read(language:String?,label:String?,codecs:String?,channels:Int,number:Int):Pair<String,String> {
        val locale=Locale.forLanguageTag(tr("es-419","en"))
        val spoken=language?.takeIf {it.isNotBlank() && it!="und"}?.let {code->Locale.forLanguageTag(code).getDisplayName(locale).replaceFirstChar {it.titlecase(locale)}}.orEmpty()
        val given=label?.trim().orEmpty()
        val sound=when(channels) {1->"Mono";2->tr("Estéreo","Stereo");6->"5.1";8->"7.1";in 1..99->"$channels ch";else->""}
        val title=spoken.ifBlank {given}.ifBlank {"${tr("Pista","Track")} $number"}
        return title to listOf(given.takeIf {!it.equals(title,true)}.orEmpty(),codecs.orEmpty().trim(),sound).filter {it.isNotBlank()}.distinct().joinToString(" · ")
    }
}

/** Subtitles, audio and text style in one panel. The video keeps playing beside it. */
@Composable
internal fun TvTracksRP298(state:AppState,menu:String,player:Player,tracks:Tracks,externalSubtitles:List<SubtitleChoice>,subtitleLoading:Boolean,onExternalSubtitle:(SubtitleChoice)->Unit,
        onTiming:()->Unit,onAutoSync:()->Unit,autoSyncBusy:Boolean,autoSyncStatus:String,timingMs:Long,spanishOnly:Boolean,mandanguita:Boolean,onClose:()->Unit) {
    var tab by remember(menu) {mutableStateOf(if(menu=="audio") "audio" else "subtitles")}
    var audioStatus by remember(player) {mutableStateOf("")}
    var pending by remember(player) {mutableStateOf<TrackSelectionOverride?>(null)}
    LaunchedEffect(player,pending) {
        val target=pending ?: return@LaunchedEffect
        var applied=false
        for(attempt in 0 until 80) {
            val current=player.currentTracks.groups.firstOrNull {it.mediaTrackGroup==target.mediaTrackGroup}
            if(current!=null && target.trackIndices.all {it in 0 until current.length && current.isTrackSelected(it)}) {applied=true;break}
            kotlinx.coroutines.delay(100)
        }
        audioStatus=if(applied) tr("Pista de audio seleccionada","Audio track selected") else tr("El reproductor no confirmó el cambio. Prueba otra pista o enlace.","The player did not confirm the change. Try another track or source.")
        pending=null
    }
    val first=remember {FocusRequester()}
    val tabs=if(state.easyModeRP79) listOf("audio" to tr("Audio","Audio")) else listOf("subtitles" to tr("Subtítulos","Subtitles"),"audio" to tr("Audio","Audio"),"style" to tr("Estilo","Style"))
    val check:(Boolean)->(@Composable (Color,Boolean)->Unit) ={on->({ink,_->Box(Modifier.size(18.dp)) {if(on) MobileGlyphRP274("check",tint=ink,size=18.dp)}})}
    Dialog(onClose,DialogProperties(usePlatformDefaultWidth=false)) {
        PlayerWindowClearRP298()
        LaunchedEffect(Unit) {for(attempt in 0 until 10) {withFrameNanos {};if(runCatching {first.requestFocus()}.getOrDefault(false)) break}}
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(16.dp).consumeOpeningPress().width(TvTracksRP298.WIDTH.dp).tvPanelRP287(22.dp).padding(horizontal=12.dp)) {
                TvTitleRP287(tr("Subtítulos y audio","Subtitles and audio"),Modifier.padding(start=14.dp,top=18.dp,bottom=8.dp),size=22)
                TvTabStripRP287(tabs,tab,Modifier.fillMaxWidth()) {tab=it}
                key(tab) {Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top=8.dp,bottom=16.dp),verticalArrangement=Arrangement.spacedBy(2.dp)) {
                    if(tab=="style") TvSubtitleStyleRP298(state)
                    else {
                        val text=tab=="subtitles"
                        val type=if(text) C.TRACK_TYPE_TEXT else C.TRACK_TYPE_AUDIO
                        class Row(val group:Tracks.Group,val index:Int,val number:Int)
                        val rows=buildList {
                            tracks.groups.filter {it.type==type}.forEach {group->for(index in 0 until group.length) {
                                val format=group.getTrackFormat(index)
                                if(!text && spanishOnly && (if(mandanguita) MandanguitaLanguage.trackRank(format.language,format.label) else SpanishAudioRP83.rank(format.language,format.label))<0) continue
                                add(Row(group,index,size+1))
                            }}
                        }
                        // Audio always has a playing track; only a manual choice counts as picked.
                        val manual=player.trackSelectionParameters.overrides.values.any {it.type==type}
                        val chosen=if(text) rows.firstOrNull {it.group.isTrackSelected(it.index)} else rows.firstOrNull {manual && it.group.isTrackSelected(it.index)}
                        TvRowRP287(if(text) tr("Desactivados","Off") else tr("Automático","Automatic"),if(chosen==null) Modifier.focusRequester(first) else Modifier,lead=check(chosen==null)) {
                            val auto=player.trackSelectionParameters.buildUpon().clearOverridesOfType(type).setTrackTypeDisabled(type,text)
                            if(!text && spanishOnly) auto.setPreferredAudioLanguages(*(if(mandanguita) arrayOf("es-419","la","lat","es-LA","es-MX","es-ES","es","spa") else arrayOf("es-419","es-MX","es-ES","es")))
                            player.trackSelectionParameters=auto.build();onClose()
                        }
                        rows.forEach {row->
                            val format:Format=row.group.getTrackFormat(row.index)
                            val (title,detail)=TrackNamesRP298.read(format.language,format.label,format.codecs,format.channelCount,row.number)
                            val supported=row.group.isTrackSupported(row.index,true)
                            val note=if(!supported) tr("No compatible con esta TV","Unsupported on this TV") else if(!row.group.isTrackSupported(row.index)) tr("Compatibilidad limitada","Limited compatibility") else ""
                            TvRowRP287(title,if(row===chosen) Modifier.focusRequester(first) else Modifier,detail=listOf(detail,note).filter {it.isNotBlank()}.joinToString(" · "),
                                lead=check(row===chosen),end={ink,_->
                                if(text) TvValueRP298(tr("En el archivo","In this file"),ink) else if(chosen==null && row.group.isTrackSelected(row.index)) TvValueRP298(tr("Sonando","Playing"),ink)}) {
                                val current=player.currentTracks.groups.firstOrNull {it.mediaTrackGroup==row.group.mediaTrackGroup}
                                if(current==null || row.index !in 0 until current.length) audioStatus=tr("La lista cambió. Cierra y vuelve a abrir este menú.","The track list changed. Close and reopen this menu.")
                                else if(!current.isTrackSupported(row.index,true)) audioStatus=tr("La TV no puede decodificar esta pista. Elige otra pista o un enlace con otro formato de audio.","This TV cannot decode this track. Choose another track or a source with a different audio format.")
                                else {
                                    val override=TrackSelectionOverride(current.mediaTrackGroup,row.index)
                                    val params=player.trackSelectionParameters.buildUpon().clearOverridesOfType(type).setTrackTypeDisabled(type,false)
                                    if(!text) params.setPreferredAudioLanguage(null)
                                    player.trackSelectionParameters=params.setOverrideForType(override).build()
                                    if(text) onClose() else {audioStatus=tr("Cambiando pista de audio…","Switching audio track…");pending=override}
                                }
                            }
                        }
                        if(text) {
                            externalSubtitles.forEach {subtitle->TvRowRP287(subtitle.label,lead=check(false),end={ink,_->TvValueRP298(tr("En línea","Online"),ink)}) {onExternalSubtitle(subtitle);onClose()}}
                            if(subtitleLoading) TvNoteRP287(tr("Buscando subtítulos en línea…","Finding online subtitles…"),Modifier.padding(14.dp))
                        }
                        if(rows.isEmpty() && !(text && externalSubtitles.isNotEmpty())) TvNoteRP287(tr("Este enlace todavía no ofrece pistas.","This link has no tracks yet."),Modifier.padding(14.dp))
                        if(audioStatus.isNotBlank()) TvNoteRP287(audioStatus,Modifier.padding(14.dp))
                        if(text) {
                            TvHeadingRP287(tr("Sincronización","Timing"),Modifier.padding(start=14.dp,top=12.dp,bottom=4.dp))
                            TvRowRP287(tr("Ajustar tiempo","Adjust timing"),end={ink,_->TvValueRP298(String.format(Locale.US,"%+.1f s",timingMs/1000.0).replace("+0.0","0.0"),ink)}) {onTiming()}
                            TvRowRP287(if(autoSyncBusy) tr("Analizando voz…","Analyzing dialogue…") else tr("Sincronizar automáticamente","Sync automatically"),enabled=!autoSyncBusy) {if(!autoSyncBusy) onAutoSync()}
                            if(autoSyncStatus.isNotBlank()) TvNoteRP287(autoSyncStatus,Modifier.padding(horizontal=14.dp,vertical=6.dp))
                        }
                    }
                }}
            }
        }
    }
}

/** Width the panel takes from the picture, so subtitles can be centered in what is left. */
internal object TvTracksRP298 {const val WIDTH=372}

/** The same choices as in Ajustes; the video behind shows them at once. */
@Composable
private fun TvSubtitleStyleRP298(state:AppState) {
    TvHeadingRP287(tr("Color","Color"),Modifier.padding(start=14.dp,bottom=2.dp))
    listOf(android.graphics.Color.WHITE to tr("Blanco","White"),android.graphics.Color.YELLOW to tr("Amarillo","Yellow"),android.graphics.Color.CYAN to tr("Cian","Cyan"),0xFFFFDAB9.toInt() to tr("Crema","Cream"),0xFF90EE90.toInt() to tr("Verde","Green")).forEach {(color,name)->
        TvRowRP287(name,lead={ink,_->Box(Modifier.size(18.dp),contentAlignment=Alignment.Center) {androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {drawCircle(Color(color));drawCircle(ink.copy(alpha=.35f),style=androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))}}},
            end={ink,_->if(state.subtitleColor==color) MobileGlyphRP274("check",tint=ink,size=18.dp)}) {state.saveSubtitleStyle(color,state.subtitleScale)}
    }
    TvHeadingRP287(tr("Tamaño","Size"),Modifier.padding(start=14.dp,top=12.dp,bottom=2.dp))
    listOf(.8f to tr("Pequeño","Small"),1f to tr("Normal","Normal"),1.2f to tr("Grande","Large"),1.4f to tr("Muy grande","Extra large")).forEach {(scale,name)->
        TvRowRP287(name,end={ink,_->if(state.subtitleScale==scale) MobileGlyphRP274("check",tint=ink,size=18.dp)}) {state.saveSubtitleStyle(state.subtitleColor,scale)}
    }
}
