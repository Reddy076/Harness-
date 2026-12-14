package com.jarves.mh.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SeparateIdentityTest {
    @Test
    fun `only Antigravity agent remains enabled and legacy IDs map to Antigravity`() {
        assertEquals(listOf(AgentKind.ANTIGRAVITY), AgentKind.entries.toList())
        assertEquals(AgentKind.ANTIGRAVITY, AgentKind.fromStored("CLAUDE_CODE"))
        assertEquals(AgentKind.ANTIGRAVITY, AgentKind.fromStored("DEEPSEEK_HARNESS"))
        assertEquals(AgentKind.ANTIGRAVITY, AgentKind.fromStored("ANTIGRAVITY"))
    }
}
