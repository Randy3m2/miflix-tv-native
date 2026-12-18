"""Bind the native Windows WebView player controls to BruniO's RP1 room."""
from patch_runtime import once


def apply(root):
    src = root / "composeApp/src"
    app = src / "commonMain/kotlin/com/nuvio/app"
    controls = app / "features/player/PlayerScreenRuntimePartyControls.kt"
    model = app / "features/player/PlayerControlParty.kt"
    js = src / "desktopMain/resources/player-ui/party.js"

    once(model, "    val available: Boolean = false,", """    val available: Boolean = false,
    val brunio: Boolean = false,
    val pendingRoomCode: String = "",
    val accessRequests: List<PlayerControlPartyMember> = emptyList(),
    val chatMuted: Boolean = false,
    val playbackAllowed: Boolean = true,""")
    once(model, '    val removeTitle: String = "",', '''    val removeTitle: String = "",
    val canModerate: Boolean = false,
    val allowPlayback: Boolean = true,
    val muteChat: Boolean = false,''')
    once(controls, "import androidx.compose.runtime.DisposableEffect",
         "import androidx.compose.runtime.DisposableEffect\nimport androidx.compose.runtime.LaunchedEffect\n"
         "import kotlinx.coroutines.CancellationException\nimport kotlinx.coroutines.delay\n"
         "import kotlinx.coroutines.launch")
    once(controls, """internal fun PlayerScreenRuntime.rememberPartyControlsState(): PlayerControlPartyState {
    val partyState""", """internal fun PlayerScreenRuntime.rememberPartyControlsState(): PlayerControlPartyState {
    if (BrunioCloud.enabled) return rememberBrunioPartyControls()
    val partyState""")
    once(controls, """@OptIn(ExperimentalEncodingApi::class)
internal fun PlayerScreenRuntime.handlePartyControlsEvent""", """@Composable
private fun PlayerScreenRuntime.rememberBrunioPartyControls(): PlayerControlPartyState {
    val room by BrunioPartyService.state.collectAsStateWithLifecycle()
    val session by AuthRepository.state.collectAsStateWithLifecycle()
    val signedIn = (session as? AuthState.Authenticated)?.isAnonymous == false
    val avatar = rememberProfileAvatar()
    val clipboard = LocalClipboardManager.current
    val copiedLabel = stringResource(Res.string.party_invite_copied)
    SideEffect {
        copyPartyInvite = {
            val code = BrunioPartyService.state.value.roomCode
            if (code.matches(Regex("[0-9]{6}"))) {
                clipboard.setText(AnnotatedString(code))
                showPartyMessage(copiedLabel)
            }
        }
    }
    LaunchedEffect(showPartyPanel, room.roomCode, room.pendingCode) {
        if (!showPartyPanel) return@LaunchedEffect
        while (room.roomCode.isNotBlank() || room.pendingCode.isNotBlank()) {
            try {
                val snapshot = BrunioPartyService.state.value
                if (snapshot.roomCode.isNotBlank()) BrunioPartyService.refresh()
                else if (snapshot.pendingCode.isNotBlank()) BrunioPartyService.joinRoom(snapshot.pendingCode)
                else break
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Keep the last room snapshot during a transient reconnect.
            }
            delay(3500)
        }
    }
    val selfControls = room.selfMemberId?.let { room.memberControls[it] }
    val active = room.roomCode.isNotBlank()
    val labels = partyControlLabels() + mapOf(
        "title" to "Watch Party · BruniO",
        "startDescription" to "Cada persona reproduce desde su propia fuente.",
        "tabParty" to "Sala",
        "tabChat" to "Live Chat",
        "copyInvite" to "Copiar código",
    )
    return PlayerControlPartyState(
        available = true,
        brunio = true,
        active = active,
        pendingRoomCode = room.pendingCode,
        accessRequests = if (room.host) room.requests.map { request ->
            PlayerControlPartyMember(id = request.userId, name = request.nickname.ifBlank { "Invitado" })
        } else emptyList(),
        canStart = signedIn && room.pendingCode.isBlank(),
        startNote = if (signedIn) "" else "Inicia sesión en BruniO para usar Watch Party.",
        code = room.roomCode,
        connected = active,
        isHost = room.host,
        canEnd = room.host,
        panelToken = partyPanelToken,
        busy = room.busy,
        profile = PlayerControlPartyMember(
            name = avatar.name,
            initial = avatar.name.initial(),
            imageUrl = avatar.imageUrl.orEmpty(),
            color = avatar.color.orEmpty(),
        ),
        seatsLabel = "${room.members.size} participantes",
        members = room.members.map { id ->
            val rules = room.memberControls[id]
            val host = id == room.hostMemberId
            val name = room.displayName(id)
            val moderate = room.host && !host && id != room.selfMemberId &&
                room.moderationAvailable && rules != null
            PlayerControlPartyMember(
                id = id,
                name = if (id == room.selfMemberId && name != "Tú") "$name (Tú)" else name,
                initial = name.initial(),
                isHost = host,
                status = if (host) "Anfitrión" else "Invitado",
                presence = "online",
                canRemove = moderate,
                canModerate = moderate,
                allowPlayback = rules?.allowPlayback != false,
                muteChat = rules?.muteChat == true,
                removeTitle = "¿Sacar a $name de esta sala?",
            )
        },
        chatMuted = selfControls?.muteChat == true,
        playbackAllowed = selfControls?.allowPlayback != false,
        message = partyMessage,
        messageToken = partyMessageToken,
        labels = labels,
        chat = PlayerControlChatState(
            ready = active,
            messages = room.messages.filter { it.kind == "chat" }.map { event ->
                val name = room.displayName(event.sender)
                PlayerControlChatMessage(
                    key = event.id.toString(),
                    memberId = event.sender,
                    name = name,
                    initial = name.initial(),
                    body = event.body,
                    mine = event.sender == room.selfMemberId,
                    startsGroup = true,
                    endsGroup = true,
                )
            },
        ),
    )
}

@OptIn(ExperimentalEncodingApi::class)
private fun PlayerScreenRuntime.handleBrunioPartyEvent(type: String, value: Double): Boolean {
    fun action(block: suspend () -> Unit) {
        scope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                showPartyMessage("No se pudo completar la acción de Watch Party. Intenta de nuevo.")
            }
        }
    }
    when {
        type == "brunioPartyPanelOpen" -> showPartyPanel = true
        type == "brunioPartyPanelClose" -> showPartyPanel = false
        type == "partyChatVisible" -> partyChatVisible = value >= 0.5
        type == "partyStart" -> startParty()
        type == "partyCopyInvite" -> copyPartyInvite()
        type.startsWith("brunioPartyJoin:") -> {
            val code = type.substringAfter(':')
            if (code.matches(Regex("[0-9]{6}"))) action {
                val decision = BrunioPartyService.joinRoom(code)
                if (decision == "rejected") showPartyMessage("El anfitrión rechazó la solicitud.")
            }
        }
        type == "brunioPartyCancel" -> {
            if (BrunioPartyService.state.value.roomCode.isBlank()) BrunioPartyService.reset()
        }
        type.startsWith(CHAT_SEND_EVENT) -> {
            val encoded = type.removePrefix(CHAT_SEND_EVENT)
            val text = if (encoded.length <= 2800) runCatching {
                Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL).decode(encoded).decodeToString()
            }.getOrNull()?.trim()?.take(400) else null
            if (!text.isNullOrBlank()) action { BrunioPartyService.message("chat", text) }
        }
        type.startsWith("brunioPartyApprove:") -> action {
            val id = type.substringAfter(':')
            val room = BrunioPartyService.state.value
            if (room.host && room.requests.any { it.userId == id }) BrunioPartyService.approve(id, value >= 0.5)
        }
        type.startsWith(REMOVE_MEMBER_EVENT) -> action {
            BrunioPartyService.moderateMember(type.removePrefix(REMOVE_MEMBER_EVENT), "remove")
        }
        type.startsWith("brunioPartyMute:") -> action {
            BrunioPartyService.moderateMember(type.substringAfter(':'), "chat", value >= 0.5)
        }
        type.startsWith("brunioPartyPlayback:") -> action {
            BrunioPartyService.moderateMember(type.substringAfter(':'), "playback", value >= 0.5)
        }
        type == "brunioPartyRequestPlayback" -> action {
            BrunioPartyService.requestPlayerControl(currentPartyMedia(), !shouldPlay)
        }
        type == "brunioPartyBring" -> action {
            BrunioPartyService.publishPlayerState(currentPartyMedia(), !shouldPlay, playbackSnapshot.positionMs, bringGuests = true)
        }
        type == "partyLeave" || type == "partyEnd" -> action { BrunioPartyService.leave() }
        else -> return type.startsWith("party") || type.startsWith("brunioParty")
    }
    return true
}

@OptIn(ExperimentalEncodingApi::class)
internal fun PlayerScreenRuntime.handlePartyControlsEvent""")
    once(controls, """    if (type.startsWith(CHAT_SEND_EVENT)) {""",
         """    if (BrunioCloud.enabled) return handleBrunioPartyEvent(type, value)
    if (type.startsWith(CHAT_SEND_EVENT)) {""")

    once(js, """  const note = String(party.startNote || "").trim();""", """  if (party.brunio && party.pendingRoomCode) {
    content.appendChild(partyElement("p", "party-note", "Esperando aprobación: " + party.pendingRoomCode));
    content.appendChild(partyButtonElement("Cancelar solicitud", "", "cancelJoin", () => send("brunioPartyCancel", 0)));
    return content;
  }
  const note = String(party.startNote || "").trim();""")
    once(js, """    content.appendChild(start);
  }
  content.appendChild(partyElement("p", "party-experimental", partyLabel("experimental")));""",
         """    content.appendChild(start);
    if (party.brunio && party.canStart) {
      const code = partyElement("input");
      code.type = "text";
      code.inputMode = "numeric";
      code.maxLength = 6;
      code.dataset.partyFocus = "joinCode";
      code.placeholder = "Código (6 dígitos)";
      code.setAttribute("aria-label", "Código de Watch Party");
      code.addEventListener("input", () => { code.value = code.value.replace(/[^0-9]/g, "").slice(0, 6); });
      const join = () => { if (/^[0-9]{6}$/.test(code.value)) send("brunioPartyJoin:" + code.value, 0); };
      code.addEventListener("keydown", event => {
        event.stopPropagation();
        if (event.key === "Enter") { event.preventDefault(); join(); }
      });
      content.appendChild(code);
      content.appendChild(partyButtonElement("Unirse", "", "join", join));
    }
  }
  if (!party.brunio) content.appendChild(partyElement("p", "party-experimental", partyLabel("experimental")));""")
    once(js, """    row.appendChild(copy);
    if (member.canRemove) {""",
         """    if (party.brunio && member.canModerate) {
      copy.appendChild(partyButtonElement(
        member.allowPlayback ? "Quitar control" : "Dar control", "", "playback:" + member.id,
        () => send("brunioPartyPlayback:" + member.id, member.allowPlayback ? 0 : 1),
      ));
      copy.appendChild(partyButtonElement(
        member.muteChat ? "Reactivar chat" : "Silenciar chat", "", "mute:" + member.id,
        () => send("brunioPartyMute:" + member.id, member.muteChat ? 0 : 1),
      ));
    }
    row.appendChild(copy);
    if (member.canRemove) {""")
    once(js, """  if (party.isHost) content.appendChild(buildPartyHostSettings(party));""",
         """  if (party.brunio) {
    const section = partyElement("div", "party-section");
    if (party.isHost) {
      for (const request of normalizeItems(party.accessRequests)) {
        section.appendChild(partyElement("p", "party-label", "Solicitud: " + request.name));
        section.appendChild(partyButtonElement("Aceptar", "primary", "approve:" + request.id,
          () => send("brunioPartyApprove:" + request.id, 1)));
        section.appendChild(partyButtonElement("Rechazar", "", "deny:" + request.id,
          () => send("brunioPartyApprove:" + request.id, 0)));
      }
      section.appendChild(partyButtonElement("Traer al grupo a este título", "", "bring", () => send("brunioPartyBring", 0)));
    } else if (party.playbackAllowed) {
      section.appendChild(partyButtonElement("Solicitar pausa o reproducción", "", "requestPlayback", () => send("brunioPartyRequestPlayback", 0)));
    }
    content.appendChild(section);
  } else if (party.isHost) content.appendChild(buildPartyHostSettings(party));""")
    once(js, """  const text = partyChatInput.value.trim().slice(0, partyChatMaxLength);""",
         """  if (currentParty().brunio && currentParty().chatMuted) return;
  const text = partyChatInput.value.trim().slice(0, currentParty().brunio ? 400 : partyChatMaxLength);""")
    once(js, """const renderPartyChat = visible => {
  partyChatInput.placeholder = partyLabel("chatPlaceholder", "Message");""",
         """const renderPartyChat = visible => {
  const muted = Boolean(currentParty().brunio && currentParty().chatMuted);
  partyChatInput.disabled = muted;
  partyChatInput.placeholder = muted ? "El anfitrión silenció tu chat" : partyLabel("chatPlaceholder", "Message");""")
    once(js, """  if (partyUnreadCount() > 0) partyTab = "chat";""",
         """  if (currentParty().brunio) {
    partyTab = currentParty().active ? "chat" : "party";
    send("brunioPartyPanelOpen", 0);
  } else if (partyUnreadCount() > 0) partyTab = "chat";""")
    once(js, """  partyPanelTitle.textContent = partyLabel("title", "Watch party");""",
         """  const code = currentParty().brunio && currentParty().active ? currentParty().code : "";
  partyPanelTitle.textContent = partyLabel("title", "Watch party") + (code ? " · " + code : "");""")
    once(js, """const onPartyModalClosed = () => {
  if (partyChatSentVisible) {""",
         """const onPartyModalClosed = () => {
  if (currentParty().brunio) send("brunioPartyPanelClose", 0);
  if (partyChatSentVisible) {""")
