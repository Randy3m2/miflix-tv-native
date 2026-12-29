package com.miflix.native2.data

import org.junit.Assert.*
import org.junit.Test

class MobileTorBoxLinkCacheTest {
    private val source=NativeSource("a".repeat(40),"video.mp4",100)
    @Test fun cacheIsScopedByCredentialAndExactFileAndExpires() {
        var now=100L
        val cache=MobileTorBoxLinkCache {now}
        val key=cache.key("account-1",source)
        cache.put(key,"https://example.test/video",cache.generation())
        assertEquals("https://example.test/video",cache.get(key))
        assertNull(cache.get(cache.key("account-2",source)))
        assertNull(cache.get(cache.key("account-1",source.copy(fileName="other.mp4"))))
        now+=120_000
        assertNull(cache.get(key))
    }
    @Test fun invalidationBlocksLateWritesAndFailedLinksAreRemoved() {
        val cache=MobileTorBoxLinkCache {100L};val key=cache.key("token",source)
        val old=cache.generation()
        cache.clear();cache.put(key,"https://example.test/video",old)
        assertNull(cache.get(key))
        cache.put(key,"https://example.test/video",cache.generation())
        cache.forget("https://example.test/video")
        assertNull(cache.get(key))
    }
}
