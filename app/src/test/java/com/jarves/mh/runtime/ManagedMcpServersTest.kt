package com.jarves.mh.runtime

import com.jarves.mh.model.AgentKind
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ManagedMcpServersTest {
    @Test fun convertsSharedHttpToAntigravityFormatAndKeepsHeaders() {
        val source = JSONObject("""{"serverUrl":"https://example.invalid/mcp","headers":{"Authorization":"Bearer fixture"}}""")
        val agy = checkNotNull(nativeMcpConfig(AgentKind.ANTIGRAVITY, source))
        assertEquals("https://example.invalid/mcp", agy.getString("serverUrl"))
        assertFalse(agy.has("type"))
        assertEquals("Bearer fixture", agy.getJSONObject("headers").getString("Authorization"))
    }

    @Test fun roundTripsAntigravityServersAndRejectsUnsupportedSseTransport() {
        val old = """{"mcpServers":{"legacy":{"url":"https://example.invalid/sse","type":"sse"},
            "paused":{"command":"node","disabled":true}}}"""
        val restored = decodeMcpServers(encodeMcpServers(migrateLegacyMcpServers(old, emptyList())))
            .associateBy { it.name }
        val legacy = restored.getValue("legacy")
        assertEquals(setOf(AgentKind.ANTIGRAVITY), legacy.agents)
        assertNull(nativeMcpConfig(AgentKind.ANTIGRAVITY, legacy.config))
        assertFalse(restored.getValue("paused").enabled)
        assertNotNull(nativeMcpConfig(AgentKind.ANTIGRAVITY, restored.getValue("paused").config))
    }

    @Test fun importKeepsAntigravitySelectionAndRejectsUnexpectedTransports() {
        val agents = setOf(AgentKind.ANTIGRAVITY)
        val entries = importMcpServers("""{"remote":{"url":"http://127.0.0.1:18791/mcp"}}""", agents)
        assertEquals(agents, entries.single().agents)
        assertTrue(entries.single().enabled)
        assertThrows(IllegalArgumentException::class.java) {
            importMcpServers("""{"remote":{"url":"http://example.invalid/mcp"}}""", agents)
        }
        assertThrows(IllegalArgumentException::class.java) {
            importMcpServers("""{"mobile_harness_rea":{"command":"node"}}""", agents)
        }
    }
}
