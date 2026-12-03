package com.openmausbot.client.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PairingAndFailoverTest {

    @Test
    fun `parses openmausbot deep link into PairingPayload`() {
        val uri = "openmausbot://pair?hostId=mac-1&hostName=Tetsuya%20Mac&lan=http://192.168.1.10:3120&tailscale=https://mac.tailnet.ts.net&relay=https://relay.openmausbot.com&token=secret-123"
        val result = PairingParser.parse(uri)
        assertTrue(result.isSuccess)
        val payload = result.getOrThrow()
        assertEquals("mac-1", payload.hostId)
        assertEquals("Tetsuya Mac", payload.hostName)
        assertEquals("http://192.168.1.10:3120", payload.lanUrl)
        assertEquals("https://mac.tailnet.ts.net", payload.tailscaleUrl)
        assertEquals("https://relay.openmausbot.com", payload.relayUrl)
        assertEquals("secret-123", payload.token)
    }

    @Test
    fun `orders endpoints with lastConnectedKind first then LAN Tailscale Relay`() {
        val conn = SavedConnection(
            id = "mac-1",
            hostName = "Mac",
            lanUrl = "http://192.168.1.10:3120",
            tailscaleUrl = "https://mac.ts.net",
            relayUrl = "https://relay.example.com",
            lastConnectedKind = TransportKind.TAILSCALE
        )
        val ordered = conn.orderedEndpoints().map { it.kind }
        assertEquals(listOf(TransportKind.TAILSCALE, TransportKind.LAN, TransportKind.RELAY), ordered)
    }
}
