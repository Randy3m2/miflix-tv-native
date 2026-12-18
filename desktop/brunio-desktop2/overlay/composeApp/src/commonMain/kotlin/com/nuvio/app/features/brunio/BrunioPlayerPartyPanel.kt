package com.nuvio.app.features.brunio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.auth.AuthRepository
import com.nuvio.app.core.auth.AuthState
import com.nuvio.app.features.party.PartyMedia
import com.nuvio.app.features.player.PlayerDialogButton
import com.nuvio.app.features.player.PlayerPanelHeader
import com.nuvio.app.features.player.PlayerSidePanel
import kotlinx.coroutines.CancellationException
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
    val clipboard = LocalClipboardManager.current
    var codeCopied by remember(party.roomCode) { mutableStateOf(false) }
    var removeGuest by remember(party.roomCode) { mutableStateOf<String?>(null) }
    val ownControls = party.selfMemberId?.let { party.memberControls[it] }
    var code by remember { mutableStateOf("") }
    var message by remember(party.roomCode) { mutableStateOf("") }
    var showChat by remember(visible,party.roomCode) { mutableStateOf(party.roomCode.isNotEmpty()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun action(block: suspend () -> Unit) {
        if (busy) return
        scope.launch {
            busy = true
            error = ""
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = "No se pudo completar la operación de Party. Revisa tu conexión."
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(visible, party.roomCode, party.pendingCode) {
        if (!visible) return@LaunchedEffect
        while (isActive && (party.roomCode.isNotEmpty() || party.pendingCode.isNotEmpty())) {
            try {
                if (party.roomCode.isNotEmpty()) BrunioPartyService.refresh()
                else BrunioPartyService.joinRoom(party.pendingCode)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // A temporary refresh failure does not discard the active room.
            }
            delay(3500)
        }
    }

    PlayerSidePanel(
        visible = visible,
        onDismiss = onDismiss,
        width = width,
        modal = modal,
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(22.dp)) {
            PlayerPanelHeader(title = if (showChat) "Live Chat · BruniO" else "Watch Party · BruniO") {
                PlayerDialogButton(label = "Close", onClick = onDismiss)
            }
            if (party.roomCode.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Sala " + party.roomCode, style = MaterialTheme.typography.titleLarge)
                        Text("${party.members.size} participantes", style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = {
                        clipboard.setText(AnnotatedString(party.roomCode))
                        codeCopied = true
                    }) { Text(if (codeCopied) "Copiado" else "Copiar") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showChat = true }, enabled = !showChat) { Text("Live Chat") }
                    OutlinedButton(onClick = { showChat = false }, enabled = showChat) { Text("Controles") }
                }
            }
            if (showChat && party.roomCode.isNotEmpty()) {
                val messages = party.messages.filter { it.kind == "chat" }
                val scroll = rememberLazyListState()
                if (messages.isEmpty()) Text("Todavía no hay mensajes.")
                if (ownControls?.muteChat == true) Text("El anfitrión silenció tu chat en esta sala.")
                LaunchedEffect(messages.lastOrNull()?.id) {
                    if (messages.isNotEmpty()) scroll.scrollToItem(messages.lastIndex)
                }
                LazyColumn(state = scroll, modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(messages, key = { it.id }) { event ->
                        Text(party.displayName(event.sender) + ": " + event.body)
                    }
                }
                if (error.isNotEmpty()) Text(error, color = MaterialTheme.colorScheme.error)
                OutlinedTextField(value = message, onValueChange = { message = it.take(400) },
                    label = { Text("Mensaje") }, modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && ownControls?.muteChat != true, singleLine = true)
                Button(onClick = { action {
                    BrunioPartyService.message("chat", message.trim())
                    message = ""
                } }, enabled = !busy && message.isNotBlank() && ownControls?.muteChat != true) { Text("Enviar") }
            } else
            Column(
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
                        Text("Integrantes", style = MaterialTheme.typography.titleMedium)
                        party.members.forEach { id ->
                            val role = if (id == party.hostMemberId) "Anfitrión" else "Invitado"
                            val self = if (id == party.selfMemberId && party.displayName(id) != "Tú") " (Tú)" else ""
                            Column(Modifier.fillMaxWidth()) {
                                Text(party.displayName(id) + self, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(role, style = MaterialTheme.typography.bodySmall)
                                val controls = party.memberControls[id]
                                if (party.host && id != party.hostMemberId && id != party.selfMemberId && controls != null) {
                                    OutlinedButton(onClick = { action {
                                        BrunioPartyService.moderateMember(id, "playback", !controls.allowPlayback)
                                    } }, enabled = !busy) {
                                        Text(if (controls.allowPlayback) "Quitar control de reproducción" else "Dar control de reproducción")
                                    }
                                    OutlinedButton(onClick = { action {
                                        BrunioPartyService.moderateMember(id, "chat", !controls.muteChat)
                                    } }, enabled = !busy) {
                                        Text(if (controls.muteChat) "Reactivar chat" else "Silenciar chat")
                                    }
                                    if (removeGuest == id) {
                                        Text("¿Sacar de la sala a " + party.displayName(id) + "?")
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { action {
                                                BrunioPartyService.moderateMember(id, "remove")
                                                removeGuest = null
                                            } }, enabled = !busy) { Text("Confirmar") }
                                            OutlinedButton(onClick = { removeGuest = null }) { Text("Cancelar") }
                                        }
                                    } else {
                                        OutlinedButton(onClick = { removeGuest = id }, enabled = !busy) { Text("Sacar de la sala") }
                                    }
                                }
                            }
                        }
                        if (party.host && !party.moderationAvailable) {
                            Text("Controles de invitados no disponibles en el servidor.", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenSources()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Cambiar mi fuente / Source picker") }
                        Text("Tu cambio de fuente no cambia la fuente de los demás.",
                            style = MaterialTheme.typography.bodySmall)
                        if (party.host) {
                            Button(onClick = { action {
                                BrunioPartyService.publishPlayerState(media, !playing, positionMs, bringGuests = true)
                            } }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                                Text("Traer al grupo a este título")
                            }
                        }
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
                            }, enabled = !busy && (party.host || ownControls?.allowPlayback != false)) {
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
