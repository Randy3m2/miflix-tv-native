package com.nuvio.app.features.brunio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BrunioBundledAddonsTest {
    private val bundled = "https://spanish.example.test/manifest.json"
    private val sports = "https://sports.example.test/manifest.json"
    private val other = "https://other.example.test/manifest.json"

    @Test fun preinstalledForEmptyAccount() {
        assertEquals(listOf(bundled, sports), brunioManifestList(emptyList(), sports, bundled))
    }
    @Test fun preserveExistingAndDedupeDefault() {
        assertEquals(listOf(other, bundled, sports),
            brunioManifestList(listOf(other, bundled, other), sports, bundled))
    }
    @Test fun fullAccountKeepsExistingFortyAndTheBuiltIns() {
        val configured = (1..40).map { "https://addon$it.example.test/manifest.json" }
        assertEquals(configured + listOf(bundled, sports), brunioManifestList(configured, sports, bundled))
    }
    @Test fun rejectInvalidDefaults() {
        assertEquals(listOf(other), brunioManifestList(listOf(other, "http://insecure.example.test"), "", "http://invalid.example.test"))
    }
    @Test fun exactManifestPriorityIsStableAndLangDependent() {
        val urls = listOf(other, sports, bundled)
        assertEquals(listOf(bundled, other, sports), prioritizeBrunioMandanguita(urls, true, { it }, bundled))
        assertEquals(urls, prioritizeBrunioMandanguita(urls, false, { it }, bundled))
        assertTrue(isBrunioMandanguitaManifest(bundled, bundled))
        assertFalse(isBrunioMandanguitaManifest("https://unrelated.example.test/manifest.json", bundled))
    }
}
