package com.miflix.native2.data

import org.junit.Assert.*
import org.junit.Test

class ListSignalsRP267Test {
    @Test fun stableAndProfileSpecific() {
        val topic=ListSignalsRP267.topic("demo:main")
        assertEquals("list267-0e5456857ba43631cc1ca10ae84ceed8b8ba9c6d4b6f2a501789accfd8a223a2",topic)
        assertNotEquals(topic,ListSignalsRP267.topic("demo:other"))
        assertNotEquals(topic,ListSignalsRP267.topic("other:main"))
    }
}
