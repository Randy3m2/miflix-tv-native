package com.nuvio.app.features.brunio

import com.nuvio.app.features.party.PartyMedia
import com.nuvio.app.features.party.PartyPlayback
import com.nuvio.app.features.profiles.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.random.Random
import kotlin.time.Clock

internal data class BrunioPartyRequest(val roomCode: String, val userId: String, val nickname: String)
internal data class BrunioPartyMessage(val id: Long, val sender: String, val kind: String, val body: String)
internal data class BrunioPartyMemberControls(val allowPlayback: Boolean, val muteChat: Boolean)
internal data class BrunioPartyView(
    val roomCode: String = "",
    val pendingCode: String = "",
    val host: Boolean = false,
    val busy: Boolean = false,
    val members: List<String> = emptyList(),
    val requests: List<BrunioPartyRequest> = emptyList(),
    val messages: List<BrunioPartyMessage> = emptyList(),
    val media: PartyMedia? = null,
    val playback: PartyPlayback? = null,
    val error: String? = null,
    val followId: Long = 0,
    val selfMemberId: String? = null,
    val hostMemberId: String? = null,
    val memberNames: Map<String, String> = emptyMap(),
    val memberControls: Map<String, BrunioPartyMemberControls> = emptyMap(),
    val moderationAvailable: Boolean = false,
) {
    fun displayName(id: String): String = memberNames[id] ?: when (id) {
        selfMemberId -> "Tú"
        hostMemberId -> "Anfitrión"
        else -> "Invitado"
    }
}

/**
 * Actual BruniO RP1 join/approval/chat/read service.
 * The upstream Nuvio watch_party_* service is never called by this class.
 * The playback transport remains per-user: only title/state go into RP1.
 */
internal object BrunioPartyService {
    private val _state = MutableStateFlow(BrunioPartyView())
    val state: StateFlow<BrunioPartyView> = _state.asStateFlow()
    private var gateway: BrunioRp1Gateway? = null
    private var gatewayProfile: String? = null
    private var selfActor: String? = null
    private var roomHostId: String? = null
    private val refreshLock = Mutex()
    private val publishLock = Mutex()
    private var roomGeneration = 0L
    private var roomSnapshot: JsonObject = JsonObject(emptyMap())

    private fun service(): BrunioRp1Gateway {
        val id = BrunioCloud.profileId(ProfileRepository.activeProfileId)
            ?: error("Select a BruniO profile first")
        if (id != gatewayProfile || gateway == null) {
            reset()
            gatewayProfile = id
            gateway = BrunioRp1Gateway(id, brunioPartyTransport())
        }
        return requireNotNull(gateway)
    }

    suspend fun createRoom(): String {
        val client = service()
        val (now, expires) = brunioPartyClock()
        val actor = client.actor()
        selfActor = actor
        // Generate 6-digit room code; retry if a room code is occupied.
        var lastError: Throwable? = null
        repeat(4) {
            val code = Random.nextInt(100000, 1000000).toString()
            try {
                client.createRoom(code, expires, now)
                roomHostId = actor
                _state.value = BrunioPartyView(roomCode = code, host = true)
                refresh()
                return code
            } catch (error: Throwable) {
                lastError = error
            }
        }
        error("BruniO Party could not create a free room")
    }

    suspend fun joinRoom(code: String): String {
        require(code.length == 6 && code.all(Char::isDigit))
        val client = service()
        val decision = client.requestToJoin(code)
        if (decision == "approved") {
            selfActor = client.actor()
            _state.value = BrunioPartyView(roomCode = code)
            refresh()
        } else {
            _state.value = BrunioPartyView(pendingCode = if (decision == "pending") code else "")
        }
        return decision
    }

    suspend fun refresh() {
        if (!refreshLock.tryLock()) return
        try {
            refreshRoom()
        } finally {
            refreshLock.unlock()
        }
    }

    private suspend fun refreshRoom() {
        val generation = roomGeneration
        val current = _state.value
        val code = current.roomCode
        if (code.isEmpty()) return
        val client = service()
        val rooms = client.readRoom(code) as? JsonArray ?: JsonArray(emptyList())
        if (generation != roomGeneration || _state.value.roomCode != code) return
        val room = rooms.firstOrNull() as? JsonObject ?: run {
            reset()
            return
        }
        val host = field(room, "host_user_id")
        val members = (client.members(code) as? JsonArray).orEmpty()
            .mapNotNull { (it as? JsonObject)?.let { row -> field(row, "user_id") } }
            .filter { it.isNotBlank() }.distinct()
        val visibleMemberIds = (listOf(host) + members).filter { it.isNotBlank() }.distinct()
        val missingNames = visibleMemberIds.filterNot(current.memberNames::containsKey)
        val fetchedNames = try {
            client.memberNames(missingNames)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            emptyMap()
        }
        val rawControls = try {
            client.roomMemberControls(code) as? JsonArray
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null  // Old server: leave the room usable, without moderation buttons.
        }
        val controls = rawControls.orEmpty().mapNotNull { entry ->
            val row = entry as? JsonObject ?: return@mapNotNull null
            val id = field(row, "user_id")
            val allowed = (row["allow_playback"] as? JsonPrimitive)?.booleanOrNull ?: return@mapNotNull null
            val muted = (row["mute_chat"] as? JsonPrimitive)?.booleanOrNull ?: return@mapNotNull null
            if (id in visibleMemberIds) id to BrunioPartyMemberControls(allowed, muted) else null
        }.toMap()
        val requests = if (selfActor == host) {
            (client.accessRequests() as? JsonArray).orEmpty()
                .mapNotNull { it as? JsonObject }
                .filter { field(it, "room_code") == code }
                .mapNotNull {
                    val id = field(it, "user_id")
                    if (id.isBlank()) null else BrunioPartyRequest(code, id, field(it, "nickname"))
                }
        } else emptyList()
        val after = current.messages.maxOfOrNull { it.id }
        val updates = (client.events(code, after) as? JsonArray).orEmpty()
            .mapNotNull { it as? JsonObject }.mapNotNull { row ->
                val id = (row["id"] as? JsonPrimitive)?.longOrNull ?: return@mapNotNull null
                BrunioPartyMessage(id, field(row, "user_id"), field(row, "kind"), field(row, "body"))
            }
        val mediaState = room["state"] as? JsonObject
        if (generation != roomGeneration || _state.value.roomCode != code) return
        roomHostId = host
        val latest = _state.value
        val roomPlayback = mediaState?.let { BrunioPartyWire.readBrunioState(it) }
        val acceptPlayback = (roomPlayback?.playback?.at ?: 0L) >= (latest.playback?.at ?: 0L)
        if (acceptPlayback) roomSnapshot = mediaState ?: JsonObject(emptyMap())
        _state.value = latest.copy(
            host = selfActor != null && host == selfActor,
            members = visibleMemberIds,
            selfMemberId = selfActor,
            hostMemberId = host,
            memberNames = (latest.memberNames + fetchedNames).filterKeys { it in visibleMemberIds },
            requests = requests,
            memberControls = controls,
            moderationAvailable = rawControls != null,
            messages = (latest.messages + updates).distinctBy { it.id }.takeLast(100),
            media = if (acceptPlayback) roomPlayback?.media else latest.media,
            playback = if (acceptPlayback) roomPlayback?.playback else latest.playback,
            followId = if (acceptPlayback) (mediaState?.get("desktopFollowId") as? JsonPrimitive)
                ?.longOrNull ?: 0L else latest.followId,
            error = null,
        )
    }

    /**
     * Host-authoritative playback bridge. No stream URL or credentials leave the
     * desktop. Other BruniO clients resolve their own source for the same TMDB ID.
     */
    suspend fun publishPlayerState(
        media: PartyMedia, paused: Boolean, positionMs: Long, bringGuests: Boolean = false,
    ) = publishLock.withLock {
        val generation = roomGeneration
        val snapshot = _state.value
        if (snapshot.roomCode.isEmpty() || !snapshot.host) return@withLock
        val kind = if (media.metaType == "series" || media.type == "series") "series" else "movie"
        val numeric = Regex("tmdb:(?:movie|series):([0-9]+)")
            .find(media.metaId)?.groupValues?.getOrNull(1)
            ?: media.metaId.toLongOrNull()?.toString()
            ?: return@withLock
        val cloudMedia = media.copy(metaId = "tmdb:$kind:$numeric", metaType = kind, type = kind)
        val previous = snapshot.media
        val changed = previous != null && (previous.metaId != cloudMedia.metaId ||
            previous.season != cloudMedia.season || previous.episode != cloudMedia.episode)
        if (changed && !bringGuests) return@withLock
        val now = maxOf(Clock.System.now().toEpochMilliseconds(), (snapshot.playback?.at ?: 0L) + 1L)
        val followId = if (bringGuests) now else snapshot.followId
        val playback = PartyPlayback(
            seq = now, paused = paused, positionMs = positionMs.coerceAtLeast(0L),
            at = now, mediaKey = cloudMedia.key,
        )
        val state = JsonObject(
            BrunioPartyWire.writeBrunioState(roomSnapshot, cloudMedia, playback, now) +
                mapOf("title" to JsonPrimitive(cloudMedia.title.take(256)), "desktopFollowId" to JsonPrimitive(followId))
        )
        val (time, expiry) = brunioPartyClock()
        service().hostUpdate(snapshot.roomCode, state, time, expiry)
        if (generation != roomGeneration || _state.value.roomCode != snapshot.roomCode) return@withLock
        roomSnapshot = state
        _state.value = _state.value.copy(media = cloudMedia, playback = playback, followId = followId)
    }

    /** Guest requests a change through RP1 rather than editing the room. */
    suspend fun requestPlayerControl(media: PartyMedia, playing: Boolean) {
        val snapshot = _state.value
        if (snapshot.roomCode.isBlank() || snapshot.host) return
        val cloud = Regex("tmdb:(?:movie|series):[0-9]+").find(media.metaId)?.value ?: return
        service().requestPlayback(
            snapshot.roomCode, cloud, media.season ?: 0, media.episode ?: 0, playing,
        )
    }

    suspend fun moderateMember(userId: String, action: String, enabled: Boolean? = null) {
        val room = state.value
        check(room.host && room.roomCode.isNotEmpty() && room.moderationAvailable)
        check(userId in room.members && userId != room.hostMemberId && userId != room.selfMemberId)
        service().moderateMember(room.roomCode, userId, action, enabled)
        refreshLock.withLock { refreshRoom() }
    }

    suspend fun consumeGuestPlayback(media: PartyMedia): Boolean? {
        val room = state.value
        val remote = room.media ?: return null
        if (!room.host || !room.moderationAvailable || room.roomCode.isBlank()) return null
        val cloud = Regex("tmdb:(?:movie|series):[0-9]+").find(media.metaId)?.value ?: return null
        if (remote.metaId != cloud || (remote.season ?: 0) != (media.season ?: 0) ||
            (remote.episode ?: 0) != (media.episode ?: 0)) return null
        val playing = service().takePlayback(room.roomCode)
        val latest = state.value
        return playing.takeIf { latest.host && latest.roomCode == room.roomCode && latest.media == remote }
    }

    suspend fun approve(userId: String, approve: Boolean) {
        val code = state.value.roomCode
        check(code.isNotEmpty() && state.value.host)
        service().approveAccess(code, userId, approve)
        refresh()
    }

    suspend fun message(kind: String, body: String) {
        val code = state.value.roomCode
        check(code.isNotEmpty())
        service().sendEvent(code, kind, body)
        refresh()
    }

    suspend fun leave() {
        val current = state.value
        if (current.roomCode.isNotBlank()) {
            service().leave(current.roomCode, current.host)
        }
        reset()
    }

    fun reset() {
        roomGeneration++
        gateway = null
        gatewayProfile = null
        selfActor = null
        roomHostId = null
        roomSnapshot = JsonObject(emptyMap())
        _state.value = BrunioPartyView()
    }

    private fun field(row: JsonObject, key: String): String =
        (row[key] as? JsonPrimitive)?.contentOrNull.orEmpty()
}
