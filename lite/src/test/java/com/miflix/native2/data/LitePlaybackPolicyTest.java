package com.miflix.native2.data;

import org.junit.Test;
import static org.junit.Assert.*;

public class LitePlaybackPolicyTest {
    @Test public void trustsMissingTrackMetadataButNotExplicitForeignAudio() {
        assertEquals(0, LitePlaybackPolicy.audioRank("es-419","",false));
        assertEquals(1, LitePlaybackPolicy.audioRank("es-ES","",false));
        assertEquals(2, LitePlaybackPolicy.audioRank("spa","",false));
        assertEquals(3, LitePlaybackPolicy.audioRank("und","",true));
        assertEquals(4, LitePlaybackPolicy.audioRank(null,null,false));
        assertEquals(-1, LitePlaybackPolicy.audioRank("en","Latino",true));
        assertEquals(-1, LitePlaybackPolicy.audioRank("und","English",true));
        assertEquals(-1, LitePlaybackPolicy.audioRank("fr","",true));
    }
    @Test public void mandanguitaAliasesAndEnglishFirst() {
        for(String alias:new String[]{"LA","lat","Latino","LATAM","es_LA","es-MX","es-419","Español Latino","Latin American Spanish","Español Latinoamericano"}) {
            assertEquals(alias,0,LitePlaybackPolicy.audioRank(alias,"",false));
            assertTrue(LitePlaybackPolicy.audioRank(alias,"",false)<LitePlaybackPolicy.audioRank("und","",true));
        }
        assertEquals(2,LitePlaybackPolicy.audioRank("ES","",false));
        assertEquals(0,LitePlaybackPolicy.audioRank("und","LA",false));
        assertEquals(0,LitePlaybackPolicy.audioRank("unknown","Español Latino",false));
        assertEquals(-1,LitePlaybackPolicy.audioRank("en","Español Latino",true));
        assertEquals(-1,LitePlaybackPolicy.audioRank("und","English",true));
        assertEquals(-1,LitePlaybackPolicy.audioRank("und","Latin language",true));
        assertEquals(-1,SpanishAudioRP83.rank("la",null));
        assertTrue(LitePlaybackPolicy.acceptUnknownTrack(1));
        assertFalse(LitePlaybackPolicy.acceptUnknownTrack(2));
        com.miflix.native2.player.SourceFallbackBudget mirror=new com.miflix.native2.player.SourceFallbackBudget(2);
        assertEquals(1,mirror.nextIndex());
        assertEquals(-1,mirror.nextIndex());
    }
    @Test public void captionsAndResolutionPolicy() {
        assertEquals("es",LitePlaybackPolicy.subtitle("en"));
        assertEquals("es",LitePlaybackPolicy.subtitle(null));
        assertEquals("off",LitePlaybackPolicy.subtitle("off"));
        assertTrue(LitePlaybackPolicy.qualityRank(1080)<LitePlaybackPolicy.qualityRank(2160));
        assertTrue(LitePlaybackPolicy.MAX_SOURCES<=5);
    }
}
