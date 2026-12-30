package com.miflix.native2.ui
import org.junit.Assert.*
import org.junit.Test
class CastEngineRP303Test {
    @Test fun directReceiverSources() {
        assertTrue(castDirectRP303("https://example.org/movie.mp4?key=abc",false))
        assertFalse(castDirectRP303("https://example.org/movie.mp4",true))
        assertFalse(castDirectRP303("file:///storage/movie.mp4",false))
        assertFalse(castDirectRP303("https://user:password@example.org/movie.mp4",false))
        assertFalse(castDirectRP303("http:///movie.mp4",false))
    }
    @Test fun dlnaClock() {
        assertEquals(3723000L,dlnaMillis303("01:02:03"))
        assertNull(dlnaMillis303("NOT_IMPLEMENTED"))
    }
}
