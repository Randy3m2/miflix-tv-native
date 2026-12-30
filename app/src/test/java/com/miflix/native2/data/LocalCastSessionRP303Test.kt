package com.miflix.native2.data
import org.junit.Assert.*
import org.junit.Test
class LocalCastSessionRP303Test {
    @Test fun nativeReceiverRenewsWithinIdleWindowAndIsBoundToAddress() {
        var now=0L
        val access=LocalCastAccess("123456"){now}
        val token=access.connectNative("123456","","192.168.1.10")
        assertNotNull(token)
        assertFalse(access.authenticated(token,"","192.168.1.11"))
        now=1_700_000L
        assertTrue(access.authenticated(token,"","192.168.1.10"))
        now=3_400_000L
        assertTrue(access.authenticated(token,"","192.168.1.10"))
        now=5_200_001L
        assertFalse(access.authenticated(token,"","192.168.1.10"))
    }
}
