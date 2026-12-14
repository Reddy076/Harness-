package com.jarves.mh.runtime

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class SlashCommandsTest {
    @Test
    fun `registry exposes core Antigravity workflow native and PTY commands`() {
        val triggers = SlashCommandRegistry.builtInCommands.map { it.command }.toSet()
        assertTrue(
            triggers.containsAll(
                listOf(
                    "/plan", "/goal", "/grill-me", "/boost", "/teamwork", "/swarm",
                    "/fast", "/compact", "/btw", "/learn", "/schedule", "/browser",
                    "/init", "/doctor", "/review", "/pr",
                    "/antigravity-guide", "/agy-customizations",
                    "/usage", "/model", "/mode", "/mcp", "/skills", "/config",
                    "/clear", "/resume", "/fork", "/diff", "/rewind", "/add-dir",
                    "/export", "/context", "/changelog", "/help", "/logout",
                    "/terminal", "/keybindings", "/agents", "/permissions", "/artifact",
                ),
            ),
        )
    }

    @Test
    fun `aliases resolve to canonical commands`() {
        assertEquals(NativeSlashAction.USAGE, SlashCommandRegistry.find("/quota")?.nativeAction)
        assertEquals(NativeSlashAction.USAGE, SlashCommandRegistry.find("/cost")?.nativeAction)
        assertEquals(NativeSlashAction.CLEAR, SlashCommandRegistry.find("/new")?.nativeAction)
        assertEquals(NativeSlashAction.CONFIG, SlashCommandRegistry.find("/settings")?.nativeAction)
        assertEquals(NativeSlashAction.RESUME, SlashCommandRegistry.find("/switch")?.nativeAction)
        assertEquals(NativeSlashAction.RESUME, SlashCommandRegistry.find("/conversation")?.nativeAction)
        assertEquals(NativeSlashAction.REWIND, SlashCommandRegistry.find("/undo")?.nativeAction)
        assertEquals(NativeSlashAction.HELP, SlashCommandRegistry.find("/?")?.nativeAction)
        assertEquals("/teamwork", SlashCommandRegistry.find("/teamwork-preview")?.command)
        assertEquals("/terminal", SlashCommandRegistry.find("/cli")?.command)
        assertEquals("/terminal", SlashCommandRegistry.find("/tui")?.command)
    }

    @Test
    fun `paletteQuery activates only for single slash prefix token`() {
        assertEquals("", SlashCommandRegistry.paletteQuery("/"))
        assertEquals("pl", SlashCommandRegistry.paletteQuery("/pl"))
        assertEquals("keybindings", SlashCommandRegistry.paletteQuery("/keybindings"))
        assertNull(SlashCommandRegistry.paletteQuery("/plan implement auth"))
        assertNull(SlashCommandRegistry.paletteQuery("check /etc/hosts"))
        assertNull(SlashCommandRegistry.paletteQuery("hello"))
    }

    @Test
    fun `parseInvocation dispatches workflow native PTY and skill commands accurately`() {
        assertEquals(
            SlashInvocation.SendPrompt("/plan build auth flow"),
            SlashCommandRegistry.parseInvocation("/plan build auth flow"),
        )
        assertEquals(
            SlashInvocation.SendPrompt("/teamwork refactor ui"),
            SlashCommandRegistry.parseInvocation("/teamwork-preview refactor ui"),
        )
        assertEquals(
            SlashInvocation.NativeAction(NativeSlashAction.MODE, "plan"),
            SlashCommandRegistry.parseInvocation("/mode plan"),
        )
        assertEquals(
            SlashInvocation.NativeAction(NativeSlashAction.USAGE, ""),
            SlashCommandRegistry.parseInvocation("/quota"),
        )
        assertEquals(
            SlashInvocation.InteractivePty("/keybindings"),
            SlashCommandRegistry.parseInvocation("/keybindings"),
        )
        assertEquals(
            SlashInvocation.InteractivePty(null),
            SlashCommandRegistry.parseInvocation("/terminal"),
        )
        assertEquals(
            SlashInvocation.ActivateSkill("systematic-debugging", "investigate OOM"),
            SlashCommandRegistry.parseInvocation("/systematic-debugging investigate OOM", setOf("systematic-debugging")),
        )
        assertEquals(
            SlashInvocation.ActivateSkill("systematic-debugging", ""),
            SlashCommandRegistry.parseInvocation("/systematic-debugging", setOf("systematic-debugging")),
        )
        assertEquals(
            SlashInvocation.SendPrompt("/custom-upstream-cmd arg1"),
            SlashCommandRegistry.parseInvocation("/custom-upstream-cmd arg1"),
        )
    }

    @Test
    fun `workspace skill discovery reads project agents and gemini skills`() {
        val tempDir = Files.createTempDirectory("slash-skills-test").toFile()
        try {
            val deploySkill = File(tempDir, ".agents/skills/deploy-check").apply { mkdirs() }
            File(deploySkill, "SKILL.md").writeText(
                """
                ---
                name: deploy-check
                description: Validate deployment manifests before release.
                ---
                Run checks.
                """.trimIndent(),
            )
            val geminiSkill = File(tempDir, ".gemini/skills/lint-pass").apply { mkdirs() }
            File(geminiSkill, "SKILL.md").writeText(
                """
                ---
                name: lint-pass
                description: Run strict formatting checks.
                ---
                Lint files.
                """.trimIndent(),
            )

            val discovered = discoverWorkspaceSkillsOnlyForTest(tempDir)
            assertEquals(listOf("deploy-check", "lint-pass"), discovered.map { it.name })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private fun discoverWorkspaceSkillsOnlyForTest(workspace: File): List<DiscoveredSlashSkill> {
        val result = linkedMapOf<String, DiscoveredSlashSkill>()
        listOf(
            File(workspace, ".agents/skills") to "Project skill",
            File(workspace, ".gemini/skills") to "Gemini skill",
        ).forEach { (dir, label) ->
            dir.listFiles().orEmpty().filter { it.isDirectory }.forEach { folder ->
                val (name, desc) = readSkill(folder)
                result[name] = DiscoveredSlashSkill(name, desc, label)
            }
        }
        return result.values.sortedBy { it.name }
    }
}
