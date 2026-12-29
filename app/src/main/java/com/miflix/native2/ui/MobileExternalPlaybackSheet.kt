package com.miflix.native2.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.miflix.native2.data.MobileExternalPlayback
import com.miflix.native2.model.MediaSummary
import com.miflix.native2.model.StreamChoice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout

internal data class MobileExternalRequest(val externalPlayer:Boolean,val target:MobileExternalPlayback.Target)

@Composable
internal fun MobileExternalPlaybackSheet(state:AppState,item:MediaSummary,request:MobileExternalRequest,close:()->Unit) {
    val context=LocalContext.current
    val owner=state.localExtrasScope()
    val target=request.target
    var confirmed by remember(request) {mutableStateOf(!request.externalPlayer)}
    var loading by remember(request) {mutableStateOf(false)}
    var failed by remember(request) {mutableStateOf(false)}
    var rows by remember(request) {mutableStateOf<List<StreamChoice>>(emptyList())}
    var chosen by remember(request) {mutableStateOf<StreamChoice?>(null)}
    var retry by remember(request) {mutableIntStateOf(0)}
    val valid={owner==state.localExtrasScope() && !state.kidsMode && !state.selectedUpcoming && state.screen==Screen.DETAILS && state.selected?.cloudId==item.cloudId}
    LaunchedEffect(confirmed,retry,request,owner) {
        if(!confirmed || !valid()) return@LaunchedEffect
        loading=true;failed=false;rows=emptyList();chosen=null
        try {
            rows=withTimeout(45_000L) {state.mobileExternalSources(item,target.season,target.episode)}
        } catch(e:kotlinx.coroutines.TimeoutCancellationException) {failed=true}
        catch(e:CancellationException) {throw e}
        catch(_:Exception) {failed=true}
        finally {loading=false}
    }
    fun openExternalPlayer(stream:StreamChoice) {
        if(!valid() || !MobileExternalPlayback.exportable(stream)) return
        // Explicit video MIME type routes the direct URL to compatible media players
        // (including DiLu Audio), rather than to the default web browser.
        val intent=Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(stream.url),"video/*")
            putExtra(Intent.EXTRA_TITLE,item.title)
        }
        runCatching {context.startActivity(Intent.createChooser(intent,tr("Elige un reproductor","Choose a player")))}
            .onSuccess {close()}
            .onFailure {Toast.makeText(context,tr("No se encontró un reproductor externo compatible.","No compatible external player was found."),Toast.LENGTH_LONG).show()}
    }
    MobileSheetRP133(if(request.externalPlayer) tr("Reproducir en reproductor externo","Play on an external player") else tr("Compartir enlace de reproducción","Share streaming link"),close) {
        Text(item.title,color=Color.White,fontSize=18.sp,fontWeight=FontWeight.Bold)
        if(target.episodeLabel.isNotBlank()) Text(listOf(target.episodeLabel,target.title).filter {it.isNotBlank()}.joinToString(" · "),color=Muted,fontSize=13.sp)
        when {
            !confirmed -> {
                Text(tr("¿Quieres reproducir este contenido en otro reproductor?","Do you want to play this content in an external player?"),color=Color.White)
                MobileButtonRP133(tr("Continuar","Continue"),"play",Modifier.fillMaxWidth(),selected=true) {confirmed=true}
                MobileButtonRP133(tr("Cancelar","Cancel"),"close",Modifier.fillMaxWidth(),click=close)
            }
            loading -> Text(tr("Buscando enlaces de reproducción…","Finding streaming links…"),color=Muted)
            failed || rows.isEmpty() -> {
                Text(if(failed) tr("No se pudieron buscar los enlaces.","Unable to find streaming links.") else tr("No hay enlaces directos compatibles. Las fuentes privadas o que requieren cabeceras no se pueden exportar.","No compatible direct links. Private or header-dependent sources cannot be exported."),color=Muted)
                MobileButtonRP133(tr("Reintentar","Retry"),"refresh",Modifier.fillMaxWidth()) {retry++}
            }
            chosen!=null -> {
                val stream=chosen!!
                Text(stream.name,color=Color.White,fontWeight=FontWeight.Bold)
                Text(tr("El enlace puede caducar o no funcionar en otros dispositivos. Compártelo solo con personas autorizadas.","The link may expire or not work on other devices. Share it only with authorized recipients."),color=Muted,fontSize=13.sp)
                MobileButtonRP133(tr("Compartir con portada","Share with cover art"),"share",Modifier.fillMaxWidth(),selected=true) {
                    if(valid()) {close();sendMobileShareRP140(context,item,stream.url,MobileExternalPlayback.caption(item,target,stream.url,tr("Enlace de reproducción","Streaming link")),subject=item.title)}
                }
                MobileButtonRP133(tr("Compartir solo enlace","Share link only"),"link",Modifier.fillMaxWidth()) {
                    if(valid()) {close();sendMobileShareRP140(context,item,stream.url,caption=stream.url,withCover=false)}
                }
                MobileButtonRP133(tr("Copiar enlace","Copy link"),"link",Modifier.fillMaxWidth()) {
                    if(valid()) {
                        val clipboard=context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Streaming link",stream.url))
                        Toast.makeText(context,tr("Enlace copiado","Link copied"),Toast.LENGTH_SHORT).show();close()
                    }
                }
                MobileButtonRP133(tr("Elegir otra fuente","Choose another source"),"back",Modifier.fillMaxWidth()) {chosen=null}
            }
            else -> {
                Text(tr("Selecciona una fuente de reproducción.","Choose a playback source."),color=Muted,fontSize=13.sp)
                LazyColumn(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    items(rows,key={it.url}) {stream->
                        Column(Modifier.fillMaxWidth().mobileGlassRP133().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text(stream.name,color=Color.White,fontWeight=FontWeight.Bold,maxLines=3)
                            Text(stream.title,color=Muted,fontSize=12.sp,maxLines=4)
                            MobileButtonRP133(if(request.externalPlayer) tr("Abrir reproductor","Open player") else tr("Seleccionar","Select"),"link",Modifier.fillMaxWidth()) {
                                if(valid()) {if(request.externalPlayer) openExternalPlayer(stream) else chosen=stream}
                            }
                        }
                    }
                }
            }
        }
    }
}
