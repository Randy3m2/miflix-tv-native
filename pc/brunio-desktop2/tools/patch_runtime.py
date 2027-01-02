#!/usr/bin/env python3
"""BruniO-only repository wiring for pinned Nuvio visual upstream.

Only copies Nuvio UI. Remote account data, profile IDs and TMDB settings are
loaded from BruniO. Incompatible Nuvio sync RPCs are disabled, not redirected.
All changes are exact-anchored so an upstream change aborts the build.
"""
from pathlib import Path


def once(path: Path, before: str, after: str) -> None:
    source = path.read_text(encoding="utf-8")
    count = source.count(before)
    if count != 1:
        raise RuntimeError(f"Cannot safely patch {path}: {before[:100]!r} found {count} times")
    path.write_text(source.replace(before, after, 1), encoding="utf-8")


def install(destination: Path) -> None:
    root = destination / "composeApp/src/commonMain/kotlin/com/nuvio/app"

    profile = root / "features/profiles/ProfileRepository.kt"
    once(profile, "import com.nuvio.app.core.auth.AuthRepository",
        "import com.nuvio.app.features.brunio.BrunioCloud\nimport com.nuvio.app.core.auth.AuthRepository")
    once(profile,
        '        try {\n            val result = SupabaseProvider.client.postgrest.rpc("sync_pull_profiles")',
        '''        if (BrunioCloud.enabled) {
            val user = AuthRepository.state.value as? AuthState.Authenticated ?: return
            try {
                val profiles = BrunioCloud.pullProfiles(user.userId).nuvioProfiles.sortedBy { it.profileIndex }
                val current = profiles.firstOrNull { it.profileIndex == activeProfileIndex }
                    ?: profiles.firstOrNull()
                _state.value = _state.value.copy(
                    profiles = profiles, isLoaded = true, activeProfile = current,
                )
                if (current != null) activeProfileIndex = current.profileIndex
                persist()
            } catch (error: Throwable) {
                if (AuthRepository.signOutIfSessionInvalid(error, "BruniO profile pull")) return
                log.e(error) { "BruniO profile pull failed" }
                _state.value = _state.value.copy(isLoaded = true)
            }
            return
        }
        try {
            val result = SupabaseProvider.client.postgrest.rpc("sync_pull_profiles")''')
    # A BruniO profile mutation must NEVER call Nuvio's sync_push_profiles or
    # sync_delete_profile_data. Remote edits require a separate BruniO-safe writer.
    once(profile,
        '''    suspend fun pushProfiles(profiles: List<ProfilePushPayload>) {
        if (AuthRepository.state.value.isAnonymous) {''',
        '''    suspend fun pushProfiles(profiles: List<ProfilePushPayload>) {
        if (BrunioCloud.enabled) return // Remote profile editing disabled until BruniO-safe writer
        if (AuthRepository.state.value.isAnonymous) {''')
    once(profile,
        '''    suspend fun deleteProfile(profileIndex: Int) {
        if (AuthRepository.state.value.isAnonymous) {''',
        '''    suspend fun deleteProfile(profileIndex: Int) {
        if (BrunioCloud.enabled) return // Never delete BruniO profile via Nuvio RPC
        if (AuthRepository.state.value.isAnonymous) {''')
    once(profile,
        '''    suspend fun verifyPin(profileIndex: Int, pin: String): PinVerifyResult {
        if (AuthRepository.state.value !is AuthState.Authenticated) {''',
        '''    suspend fun verifyPin(profileIndex: Int, pin: String): PinVerifyResult {
        if (BrunioCloud.enabled) return PinVerifyResult(
            unlocked = false, message = "BruniO PIN verification needs an RP1-compatible adapter",
        )
        if (AuthRepository.state.value !is AuthState.Authenticated) {''')
    for signature in [
        "suspend fun setPin(profileIndex: Int, pin: String, currentPin: String? = null): PinVerifyResult",
        "suspend fun clearPin(profileIndex: Int, currentPin: String? = null): PinVerifyResult",
    ]:
        once(profile, f"    {signature} {{",
            f'''    {signature} {{
        if (BrunioCloud.enabled) return PinVerifyResult(
            unlocked = false, message = "Use BruniO TV to manage profile PINs",
        )''')
    once(profile,
        '''    suspend fun clearPinWithPassword(profileIndex: Int, accountPassword: String) {
        runCatching {''',
        '''    suspend fun clearPinWithPassword(profileIndex: Int, accountPassword: String) {
        if (BrunioCloud.enabled) return
        runCatching {''')
    once(profile,
        '''    suspend fun pullProfileLocks(): List<ProfileLockState> {
        return runCatching {''',
        '''    suspend fun pullProfileLocks(): List<ProfileLockState> {
        if (BrunioCloud.enabled) return emptyList()
        return runCatching {''')

    tmdb = root / "features/tmdb/TmdbSettingsRepository.kt"
    once(tmdb, "    fun effectiveApiKey(): String = snapshot().apiKey.ifBlank { TmdbConfig.API_KEY }",
        '''    fun effectiveApiKey(): String = snapshot().apiKey.ifBlank { TmdbConfig.API_KEY }

    /** In-memory BruniO TMDB setting: never copied to Nuvio profile-sync. */
    fun applyBrunioAccountSettings(token: String, accountLanguage: String) {
        ensureLoaded()
        val newToken = token.trim()
        val changed = apiKey != newToken
        apiKey = newToken
        enabled = newToken.isNotEmpty()
        language = normalizeLanguage(accountLanguage).ifBlank { "es-ES" }
        publish()
        if (changed) invalidateMetadata()
    }''')

    addon = root / "features/addons/AddonRepository.kt"
    once(addon, "import com.nuvio.app.core.network.SupabaseProvider",
        "import com.nuvio.app.features.brunio.BrunioCloud\n"
        "import com.nuvio.app.features.brunio.isBrunioMandanguitaManifest\n"
        "import com.nuvio.app.core.network.SupabaseProvider")
    once(addon,
        '''    suspend fun pullFromServer(profileId: Int) {
        currentProfileId = resolveEffectiveProfileId(profileId)''',
        '''    suspend fun pullFromServer(profileId: Int) {
        if (BrunioCloud.enabled) {
            currentProfileId = resolveEffectiveProfileId(profileId)
            val urls = BrunioCloud.manifestUrls().map(::ensureManifestSuffix).distinct()
            val existing = _uiState.value.addons.associateBy(ManagedAddon::manifestUrl)
            _uiState.value = AddonsUiState(addons = urls.map { url ->
                val isBundled = isBrunioMandanguitaManifest(url)
                existing[url].toPendingAddon(
                    manifestUrl = url,
                    userSetName = if (isBundled) "Mandanguita TV" else null,
                    enabled = !isBundled || !BrunioCloud.mandanguitaDisabled(currentProfileId),
                )
            })
            initialized = true
            persist()
            _uiState.value.addons.filter { it.enabled }.forEach { refreshAddon(it.manifestUrl) }
            // Avoid capturing a source list before the default Spanish manifest is ready.
            kotlinx.coroutines.withTimeoutOrNull(6_000L) {
                uiState.first { state ->
                    state.addons.none { isBrunioMandanguitaManifest(it.manifestUrl) &&
                        it.enabled && it.isRefreshing && it.manifest == null }
                }
            }
            return
        }
        currentProfileId = resolveEffectiveProfileId(profileId)''')
    once(addon,
        '''    private fun pushToServer() {
        if (isUsingPrimaryAddonsFromSecondaryProfile()) return''',
        '''    private fun pushToServer() {
        if (BrunioCloud.enabled) return // Never call Nuvio sync_push_addons on BruniO
        if (isUsingPrimaryAddonsFromSecondaryProfile()) return''')
    # The local bundled default can be switched off, including via Remove.
    # Do not write this local preference or automatically installed URL to the account.
    once(addon,
        '    fun removeAddon(manifestUrl: String) {\n        if (isUsingPrimaryAddonsFromSecondaryProfile()) return',
        """    fun removeAddon(manifestUrl: String) {
        if (isUsingPrimaryAddonsFromSecondaryProfile()) return
        if (BrunioCloud.enabled && isBrunioMandanguitaManifest(manifestUrl)) {
            setAddonEnabled(manifestUrl, false)
            return
        }""")
    once(addon,
        '    fun setAddonEnabled(manifestUrl: String, enabled: Boolean) {\n        if (isUsingPrimaryAddonsFromSecondaryProfile()) return',
        """    fun setAddonEnabled(manifestUrl: String, enabled: Boolean) {
        if (isUsingPrimaryAddonsFromSecondaryProfile()) return
        if (BrunioCloud.enabled && isBrunioMandanguitaManifest(manifestUrl)) {
            BrunioCloud.setMandanguitaDisabled(currentProfileId, !enabled)
        }""")
    once(addon,
        '        persist()\n        pushToServer()\n        if (shouldRefresh) {',
        '        persist()\n        if (!BrunioCloud.enabled || !isBrunioMandanguitaManifest(manifestUrl)) pushToServer()\n        if (shouldRefresh) {')
    # Some upstream logging includes full configured add-on URLs containing
    # private API tokens; never emit them from BruniO builds.
    once(addon, 'log.i { "addAddon() — rawUrl=$rawUrl" }',
        'log.d { "BruniO add-on manual add requested" }')
    once(addon, 'log.i { "removeAddon() — $manifestUrl" }',
        'log.d { "BruniO add-on removal requested" }')

    sync = root / "core/sync/SyncManager.kt"
    once(sync, "import com.nuvio.app.core.auth.AuthRepository",
        "import com.nuvio.app.features.brunio.BrunioCloud\nimport com.nuvio.app.core.auth.AuthRepository")
    once(sync,
        '''    fun pullAllForProfile(profileId: Int) {
        startFullProfilePull(profileId = profileId, reason = "requested")''',
        '''    fun pullAllForProfile(profileId: Int) {
        if (BrunioCloud.enabled) return // No Nuvio sync_* queries on BruniO backend
        startFullProfilePull(profileId = profileId, reason = "requested")''')
    once(sync,
        '''    fun requestForegroundPull(profileId: Int, force: Boolean = false) {
        val authState = AuthRepository.state.value''',
        '''    fun requestForegroundPull(profileId: Int, force: Boolean = false) {
        if (BrunioCloud.enabled) return // BruniO state reads on profile/account open only
        val authState = AuthRepository.state.value''')
    once(sync,
        '''    fun startPeriodicNuvioSyncPull(profileId: Int) {
        val authState = AuthRepository.state.value''',
        '''    fun startPeriodicNuvioSyncPull(profileId: Int) {
        if (BrunioCloud.enabled) return // No recurring Supabase Home polling
        val authState = AuthRepository.state.value''')

    gate = root / "AppGate.kt"
    once(gate, "import com.nuvio.app.core.auth.AuthRepository",
        "import com.nuvio.app.features.brunio.BrunioCloud\nimport com.nuvio.app.core.auth.AuthRepository")
    once(gate, "        DeviceSessionRegistration.registerIfAuthenticated(force = true)",
        "        // BruniO: Nuvio-specific device registration RPC disabled")
    once(gate,
        '''                    SyncManager.pullAllForProfile(profile.profileIndex)''',
        '''                    if (BrunioCloud.enabled) {
                        BrunioCloud.activateProfile(profile.profileIndex)
                        AddonRepository.pullFromServer(profile.profileIndex)
                    } else {
                        SyncManager.pullAllForProfile(profile.profileIndex)
                    }''')
    # Native updater and incompatible Nuvio deletion functions are unsafe.
    auth = root / "core/auth/AuthRepository.kt"
    once(auth, "import co.touchlab.kermit.Logger",
        "import com.nuvio.app.features.brunio.BrunioCloud\nimport co.touchlab.kermit.Logger")
    once(auth,
        '''    suspend fun deleteAccount(): Result<Unit> = runCatching {
        _error.value = null''',
        '''    suspend fun deleteAccount(): Result<Unit> = runCatching {
        check(!BrunioCloud.enabled) { "Delete your account through BruniO account settings" }
        _error.value = null''')
    once(auth,
        '''    suspend fun signOut(): Result<Unit> {
        _error.value = null''',
        '''    suspend fun signOut(): Result<Unit> {
        if (BrunioCloud.enabled) BrunioCloud.clear()
        _error.value = null''')

    party = root / "features/party/PartyRepository.kt"
    once(party, "import co.touchlab.kermit.Logger",
        "import com.nuvio.app.features.brunio.BrunioCloud\nimport co.touchlab.kermit.Logger")
    once(party,
        '''    val isSupported: Boolean
        get() = available.value''',
        '''    val isSupported: Boolean
        get() = !BrunioCloud.enabled && available.value
        // RP1 adapter is being connected separately; never create incompatible
        // Nuvio watch_party_* records on the user's BruniO backend.''')


    library = root / "features/library/LibraryRepository.kt"
    once(library, "import co.touchlab.kermit.Logger",
        "import com.nuvio.app.features.brunio.BrunioCloud\n"
        "import com.nuvio.app.features.brunio.BrunioMediaStateWire\n"
        "import co.touchlab.kermit.Logger")
    once(library,
        '''    suspend fun pullFromServer(
        profileId: Int,
        refreshIntent: TrackingRefreshIntent = TrackingRefreshIntent.AUTOMATIC,
    ) {
        val operationToken''',
        '''    suspend fun pullFromServer(
        profileId: Int,
        refreshIntent: TrackingRefreshIntent = TrackingRefreshIntent.AUTOMATIC,
    ) {
        if (BrunioCloud.enabled) {
            try {
                syncBrunioFavorites(profileId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                log.e(error) { "Unable to refresh BruniO favorites" }
            }
            return
        }
        val operationToken''')
    once(library, '''    fun ensureLoaded() {
        ensureTrackingProvidersRegistered()''',
        '''    internal suspend fun syncBrunioFavorites(
        profileId: Int,
        pendingOnly: Boolean = false,
    ): kotlinx.serialization.json.JsonObject? {
        val user = (AuthRepository.state.value as? AuthState.Authenticated)
            ?.takeUnless { it.isAnonymous }?.userId ?: return null
        val profile = BrunioCloud.profileId(profileId) ?: return null
        val token = activeOperationToken(profileId) ?: return null
        fun current() = isActiveOperation(token) && BrunioCloud.ownsProfiles(user) &&
            (AuthRepository.state.value as? AuthState.Authenticated)?.userId == user &&
            BrunioCloud.profileId(profileId) == profile

        return nuvioSyncMutex.withLock {
            if (!current()) return@withLock null
            val pull = localState.markPullStarted(token) ?: return@withLock null
            if (pendingOnly && !pull.hasPendingPush) return@withLock null
            val state = if (pull.hasPendingPush) {
                BrunioStateWriter.saveFavorites(
                    profileId, user, profile,
                    pull.pendingUpsertKeys.asReversed().map { it.contentId },
                    pull.pendingDeleteKeys.map { it.contentId },
                )
            } else BrunioCloud.loadProfileState(profileId)
            if (!current()) return@withLock null

            // A toggle during the request must still be pending after this response.
            val latest = localState.markPullStarted(token) ?: return@withLock null
            if (pull.hasPendingPush && latest.pendingUpsertKeys == pull.pendingUpsertKeys &&
                latest.pendingDeleteKeys == pull.pendingDeleteKeys
            ) {
                localState.markPushCompleted(latest)?.let(::persist)
            }
            val items = BrunioMediaStateWire.libraryItems(state, latest.items)
            val result = localState.applyServerItems(pull, items) ?: return@withLock null
            if (!current()) return@withLock null
            persist(result.snapshot)
            publish()
            com.nuvio.app.features.brunio.BrunioLibraryHydrator.refresh(profileId, result.snapshot.items)
            state
        }
    }

    fun ensureLoaded() {
        ensureTrackingProvidersRegistered()''')
    once(library,
        '''    private fun pushToServer(
        snapshot: LibraryLocalSnapshot,
        delayMs: Long = pushDebounceMs,
    ) {
        if (!snapshot.hasPendingPush) return''',
        '''    private fun pushToServer(
        snapshot: LibraryLocalSnapshot,
        delayMs: Long = pushDebounceMs,
    ) {
        if (BrunioCloud.enabled) return // Nuvio library RPCs are not BruniO-compatible
        if (!snapshot.hasPendingPush) return''')

    progress = root / "features/watchprogress/WatchProgressRepository.kt"
    once(progress, "import co.touchlab.kermit.Logger",
        "import com.nuvio.app.features.brunio.BrunioCloud\n"
        "import com.nuvio.app.features.brunio.BrunioMediaStateWire\n"
        "import co.touchlab.kermit.Logger")
    once(progress,
        '''    fun ensureLoaded() {''',
        '''    fun applyBrunioSnapshot(entries: List<WatchProgressEntry>) {
        ensureLoaded()
        if (currentProfileId != ProfileRepository.activeProfileId) return
        replaceLocalEntries(entries)
        replaceDirtyProgressKeys(emptySet())
        hasLoadedNuvioRemoteProgress = true
        publish()
        persist()
    }

    fun ensureLoaded() {''')
    once(progress,
        '''    private suspend fun refreshNuvioSource(
        profileId: Int,
        operationGeneration: Long,
        force: Boolean,
    ): Boolean {
        val authState''',
        '''    private suspend fun refreshNuvioSource(
        profileId: Int,
        operationGeneration: Long,
        force: Boolean,
    ): Boolean {
        if (BrunioCloud.enabled) {
            applyBrunioSnapshot(BrunioMediaStateWire.progressEntries(BrunioCloud.loadProfileState(profileId)))
            return true
        }
        val authState''')
    once(progress,
        '''    private fun pushScrobbleToServer(entry: WatchProgressEntry, profileId: Int) {
        if (ServerItemRef.isServerId(entry.parentMetaId)) return''',
        '''    private fun pushScrobbleToServer(entry: WatchProgressEntry, profileId: Int) {
        if (BrunioCloud.enabled) return // Keep local until safe RP1 profile-state merge is tested
        if (ServerItemRef.isServerId(entry.parentMetaId)) return''')
    once(progress,
        '''    private fun pushDeleteToServer(entries: Collection<WatchProgressEntry>) {
        if (activeSource.providerId != null) return''',
        '''    private fun pushDeleteToServer(entries: Collection<WatchProgressEntry>) {
        if (BrunioCloud.enabled) return // Never delete via incompatible Nuvio sync
        if (activeSource.providerId != null) return''')
