package com.nuvio.app.features.brunio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.auth.AuthRepository
import com.nuvio.app.core.auth.AuthState
import com.nuvio.app.features.party.PartyMedia
import com.nuvio.app.features.player.PlayerDialogButton
import com.nuvio.app.features.player.PlayerPanelHeader
import com.nuvio.app.features.player.PlayerSidePanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Native in-player BruniO RP1 controls. Nuvio watch_party_* tables are never
 * used. Sources are selected locally: the room only synchronizes TMDB identity,
 * play/pause and position. No stream URL or add-on token is shared.
 */
@Composable
internal fun BrunioPlayerPartyPanel(
    visible: Boolean,
    width: Dp,
    modal: Boolean,
    media: PartyMedia,
    positionMs: Long,
    playing: Boolean,
    onOpenSources: () -> Unit,
    onTogglePlayback: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val session by AuthRepository.state.collectAsStateWithLifecycle()
    val party by BrunioPartyService.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var message by remember(party.roomCode) { mutableStateOf("") }
    var showChat by remember(party.roomCode) { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun action(block: suspend () -> Unit) {
        if (busy) return
        scope.launch {
            busy = true
            error = ""
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = "No se pudo completar la operación de Party. Revisa tu conexión."
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(visible, party.roomCode, party.pendingCode) {
        if (!visible) return@LaunchedEffect
        while (isActive && (party.roomCode.isNotEmpty() || party.pendingCode.isNotEmpty())) {
            delay(3500)
            try {
                if (party.roomCode.isNotEmpty()) BrunioPartyService.refresh()
                else BrunioPartyService.joinRoom(party.pendingCode)
            } catch (e: CancellationException) { throw e } catch (_: Exception) { }
        }
    }

    PlayerSidePanel(
        visible = visible,
        onDismiss = onDismiss,
        width = width,
        modal = modal,
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(22.dp)) {
            PlayerPanelHeader(title = "Watch Party · BruniO") {
                PlayerDialogButton(label = "Close", onClick = onDismiss)
            }
            if (party.roomCode.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = showChat, onClick = { showChat = true }, label = { Text("Chat") })
                    FilterChip(selected = !showChat, onClick = { showChat = false }, label = { Text("Controles") })
                }
            }
            if (party.roomCode.isNotEmpty() && showChat) {
                BrunioPlayerPartyChat(
                    party, message, { message = it.take(400) }, busy, error,
                    modifier = Modifier.weight(1f),
                    send = { action {
                        BrunioPartyService.message("chat", message)
                        message = ""
                    } },
                )
            } else Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                    .padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                when {
                    session !is AuthState.Authenticated ||
                        (session as? AuthState.Authenticated)?.isAnonymous != false -> {
                        Text("Inicia sesión en BruniO para usar Watch Party.")
                    }
                    party.roomCode.isEmpty() && party.pendingCode.isNotEmpty() -> {
                        Text("Esperando aprobación de la sala: " + party.pendingCode)
                        OutlinedButton(onClick = { BrunioPartyService.reset() }) {
                            Text("Cancelar solicitud")
                        }
                    }
                    party.roomCode.isEmpty() -> {
                        Text("Mira con tus amigos. Cada persona elige su propia fuente.",
                            style = MaterialTheme.typography.bodyMedium)
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it.filter(Char::isDigit).take(6) },
                            label = { Text("Código de Party") },
                            singleLine = true,
                        )
                        Button(
                            onClick = { action { BrunioPartyService.joinRoom(code) } },
                            enabled = !busy && code.length == 6,
                        ) { Text("Unirse") }
                        OutlinedButton(
                            onClick = { action {
                                BrunioPartyService.createRoom()
                                BrunioPartyService.publishPlayerState(media, !playing, positionMs)
                            } },
                            enabled = !busy,
                        ) { Text("Crear sala con este contenido") }
                    }
                    else -> {
                        Text("Sala " + party.roomCode,
                            style = MaterialTheme.typography.headlineSmall)
                        Text(if (party.host) "Anfitrión" else "Invitado")
                        Text("Participantes: " + party.members.size)
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenSources()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Cambiar mi fuente / Source picker") }
                        Text("Tu cambio de fuente no cambia la fuente de los demás.",
                            style = MaterialTheme.typography.bodySmall)
                        Text("Control de reproducción",
                            style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (party.host) {
                                OutlinedButton(onClick = { onSeekBy(-10_000L) }) {
                                    Text("−10 s")
                                }
                            }
                            Button(onClick = {
                                if (party.host) onTogglePlayback()
                                else action {
                                    BrunioPartyService.requestPlayerControl(
                                        media, !playing,
                                    )
                                }
                            }, enabled = !busy) {
                                Text(if (party.host) {
                                    if (playing) "Pausar" else "Reproducir"
                                } else {
                                    if (playing) "Solicitar pausa" else "Solicitar reproducción"
                                })
                            }
                            if (party.host) {
                                OutlinedButton(onClick = { onSeekBy(10_000L) }) {
                                    Text("+10 s")
                                }
                            }
                        }
                        if (party.host && party.requests.isNotEmpty()) {
                            Text("Solicitudes de acceso")
                            party.requests.forEach { request ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(request.nickname.ifBlank { "Invitado" },
                                        modifier = Modifier.weight(1f))
                                    OutlinedButton(
                                        onClick = { action {
                                            BrunioPartyService.approve(request.userId, true)
                                        } },
                                        enabled = !busy,
                                    ) { Text("Aceptar") }
                                    OutlinedButton(
                                        onClick = { action {
                                            BrunioPartyService.approve(request.userId, false)
                                        } },
                                        enabled = !busy,
                                    ) { Text("Rechazar") }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { action { BrunioPartyService.leave() } },
                            enabled = !busy,
                        ) { Text("Salir de la sala") }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrunioPlayerPartyChat(
    party: BrunioPartyView,
    draft: String,
    onDraft: (String) -> Unit,
    busy: Boolean,
    error: String,
    modifier: Modifier = Modifier,
    send: () -> Unit,
) {
    val events = party.messages
    val listState = rememberLazyListState()
    LaunchedEffect(events.lastOrNull()?.id) {
        if (events.isNotEmpty()) listState.scrollToItem(events.lastIndex)
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items((listOf(party.hostActor) + party.members).filter(String::isNotBlank).distinct(), key = { it }) { id ->
                val name = party.people[id]?.nickname?.takeIf(String::isNotBlank) ?: "Invitado"
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PartyAvatar(party.people[id], name)
                        Text(if (id == party.hostActor) "$name · Host" else name,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        if (events.isEmpty()) Text("Aún no hay mensajes.", style = MaterialTheme.typography.bodyMedium)
        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(events, key = { it.id }) { event ->
                val own = event.sender == party.ownActor
                val name = if (own) "Tú" else party.people[event.sender]?.nickname?.takeIf(String::isNotBlank) ?: "Invitado"
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PartyAvatar(party.people[event.sender], name)
                    Surface(shape = RoundedCornerShape(14.dp),
                        color = if (own) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(name, style = MaterialTheme.typography.labelMedium)
                            Text(event.body, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(draft, onDraft, label = { Text("Mensaje") }, singleLine = true,
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), enabled = !busy)
            Button(onClick = send, enabled = !busy && draft.isNotBlank()) { Text("Enviar") }
        }
    }
}

@Composable
private fun PartyAvatar(person: BrunioPartyPerson?, name: String) {
    val avatar = person?.avatar.orEmpty()
    val image = remember(avatar) {
        when {
            avatar.startsWith("https://") -> avatar
            avatar.startsWith("ai:") -> brunioAvatarLocalUrl(avatar)
            else -> null
        }
    }
    Box(Modifier.size(32.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), color = MaterialTheme.colorScheme.onPrimaryContainer)
        if (image != null) AsyncImage(image, null, Modifier.size(32.dp), contentScale = ContentScale.Crop)
    }
}
