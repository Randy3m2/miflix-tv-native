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
    @Test public void captionsAndResolutionPolicy() {
        assertEquals("es",LitePlaybackPolicy.subtitle("en"));
        assertEquals("es",LitePlaybackPolicy.subtitle(null));
        assertEquals("off",LitePlaybackPolicy.subtitle("off"));
        assertTrue(LitePlaybackPolicy.qualityRank(1080)<LitePlaybackPolicy.qualityRank(2160));
        assertTrue(LitePlaybackPolicy.MAX_SOURCES<=5);
    }
}
