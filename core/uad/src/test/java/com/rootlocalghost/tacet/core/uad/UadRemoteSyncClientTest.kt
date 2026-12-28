package com.rootlocalghost.tacet.core.uad

import okhttp3.OkHttpClient
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UadRemoteSyncClientTest {

    private val client = UadRemoteSyncClient(OkHttpClient())

    @Test
    fun isBlockedLocalHost_blocksLoopbackAndPrivateHosts() {
        assertTrue(client.isBlockedLocalHost("localhost"))
        assertTrue(client.isBlockedLocalHost("127.0.0.1"))
        assertTrue(client.isBlockedLocalHost("192.168.1.1"))
        assertTrue(client.isBlockedLocalHost("10.0.0.5"))
        assertTrue(client.isBlockedLocalHost("printer.local"))
    }

    @Test
    fun isBlockedLocalHost_allowsPublicHostnames() {
        assertFalse(client.isBlockedLocalHost("raw.githubusercontent.com"))
    }
}
