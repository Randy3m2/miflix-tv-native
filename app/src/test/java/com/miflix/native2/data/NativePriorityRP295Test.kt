package com.miflix.native2.data

import com.miflix.native2.model.StreamChoice
import org.junit.Assert.*
import org.junit.Test

class NativePriorityRP295Test {
    private val hash="c".repeat(40)
    private val native=StreamChoice("BruniO Native","brunio-native://$hash/file","1080p ES",
        nativeSource=NativeSource(hash,"file",100),audioLanguages=listOf("es"))
    private val fallback=StreamChoice("RenTV","https://example.invalid/ren","2160p ES",
        audioLanguages=listOf("es"),sourceAddonId=AddonPriorityRP2.id(BundledAddonsRP12.mandanguita))
    private val other=fallback.copy(url="https://example.invalid/other",sourceAddonId="other")
    private val order=listOf(NativePriorityRP295.MARKER)

    @Test fun nativeSuspendsOtherManifestsWithoutDeletingTheirConfiguration() {
        val saved=listOf("https://example.invalid/configured/manifest.json")
        assertEquals(listOf(BundledAddonsRP12.mandanguita),NativePriorityRP295.manifests(saved,true))
        assertEquals(saved,NativePriorityRP295.manifests(saved,false))
    }
    @Test fun nativeIsFirstEvenWhenFallbackHasHigherResolutionAndOtherProviderIsRejected() {
        val ranked=StreamOrdering.sorted(listOf(other,fallback,native),"es",providerOrder=order)
        assertEquals(listOf(native,fallback),ranked)
        assertTrue(StreamOrdering.sorted(listOf(other,fallback,native),"es").contains(other))
    }
    @Test fun earlyPlaybackNeverStartsFallbackWhileNativePending() {
        assertTrue(NativePriorityRP295.earlyRows(listOf(fallback,other),"es",true).isEmpty())
        assertEquals(listOf(native),NativePriorityRP295.earlyRows(listOf(fallback,native),"es",true))
        assertTrue(NativePriorityRP295.earlyRows(listOf(native.copy(title="1080p EN",audioLanguages=listOf("en"))),"es",true).isEmpty())
    }
    @Test fun automaticFallbackReservesRenTvAfterBoundedNativeAttempts() {
        val many=(0..6).map {native.copy(url="brunio-native://$hash/file$it")}
        val ranked=StreamOrdering.fallbackCandidates(many+fallback+other,"es",providerOrder=order)
        assertEquals(4,ranked.size)
        assertEquals(fallback,ranked.last())
        assertTrue(ranked.take(3).all(StreamOrdering::nativeRP77))
    }
    @Test fun profileBackupAllowsOnlyNonSecretTorboxOptions() {
        assertTrue(SettingsKeysRP83.allows("playback","native_rp77:spanish_only:ratings_user_profile","user","profile"))
        assertTrue(SettingsKeysRP83.allows("playback","native_rp77:size_ascending:ratings_user_profile","user","profile"))
        assertFalse(SettingsKeysRP83.allows("playback","key_user","user","profile"))
        assertFalse(SettingsKeysRP83.allows("playback","native_rp77:token:ratings_user_profile","user","profile"))
    }
}
