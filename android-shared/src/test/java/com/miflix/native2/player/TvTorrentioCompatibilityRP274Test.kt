package com.miflix.native2.player

import org.junit.Assert.*
import org.junit.Test

class TvTorrentioCompatibilityRP274Test {
    @Test fun affectedTorrentioTorboxSourcesUseCompatibilityOnlyOnTvVod() {
        assertTrue(TvTorrentioCompatibilityRP274.enabled(true, "[TB+] Torrentio", "Torrentio", ""))
        assertTrue(TvTorrentioCompatibilityRP274.enabled(true, "[TB+] 1080p", "Torrentio", ""))
        assertTrue(TvTorrentioCompatibilityRP274.enabled(true, "1080p", "Torrentio TB", ""))
        assertTrue(TvTorrentioCompatibilityRP274.enabled(true, "TorBox cached", "Torrentio", ""))
        assertFalse(TvTorrentioCompatibilityRP274.enabled(false, "[TB+] Torrentio", "Torrentio", ""))
    }
    @Test fun unrelatedAndNonTbSourcesRemainUnchanged() {
        assertFalse(TvTorrentioCompatibilityRP274.enabled(true, "1080p", "Torrentio", "torrentio.strem.fun"))
        assertFalse(TvTorrentioCompatibilityRP274.enabled(true, "Mandanguita TV", "Mandanguita TV", ""))
        assertFalse(TvTorrentioCompatibilityRP274.enabled(true, "[TB+] Comet", "Comet", ""))
        assertFalse(TvTorrentioCompatibilityRP274.enabled(true, "native TorBox", "BruniO Native", ""))
    }
}
