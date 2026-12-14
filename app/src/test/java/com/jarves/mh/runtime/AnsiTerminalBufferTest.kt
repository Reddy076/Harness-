package com.jarves.mh.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnsiTerminalBufferTest {
    @Test
    fun `renders carriage return overwrites and CSI line erases`() {
        val buffer = AnsiTerminalBuffer(rows = 8, cols = 40)
        assertFalse(buffer.append("Loading 10%\rLoading 100%\u001B[K\nDone"))
        val lines = buffer.snapshotLines()
        assertEquals(listOf("Loading 100%", "Done"), lines)
    }

    @Test
    fun `strips SGR colors OSC titles and detects device capability queries`() {
        val buffer = AnsiTerminalBuffer(rows = 8, cols = 50)
        val queried = buffer.append("\u001B]0;Antigravity CLI\u0007\u001B[32mReady\u001B[0m\u001B[?u")
        assertTrue(queried)
        assertEquals(listOf("Ready"), buffer.snapshotLines())
    }

    @Test
    fun `handles cursor positioning and alternate screen switches cleanly`() {
        val buffer = AnsiTerminalBuffer(rows = 6, cols = 30)
        buffer.append("Primary line 1\nPrimary line 2")
        assertEquals(listOf("Primary line 1", "Primary line 2"), buffer.snapshotLines())

        buffer.append("\u001B[?1049h\u001B[2;1HMenu Item\u001B[1;1HHeader")
        assertEquals(listOf("Header", "Menu Item"), buffer.snapshotLines())

        buffer.append("\u001B[?1049l")
        assertEquals(listOf("Primary line 1", "Primary line 2"), buffer.snapshotLines())
    }
}
