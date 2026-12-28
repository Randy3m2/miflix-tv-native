package com.nuvio.app.features.brunio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class BrunioListSignalTest {
    @Test fun sameChannelAsAndroidAndIsolatedByProfile() {
        val room = listSignalTopic267("demo","main")
        assertEquals("list267-0e5456857ba43631cc1ca10ae84ceed8b8ba9c6d4b6f2a501789accfd8a223a2",room)
        assertNotEquals(room,listSignalTopic267("other","main"))
        assertNotEquals(room,listSignalTopic267("demo","second"))
    }
}
