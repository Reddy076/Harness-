package com.jarves.mh.runtime

import android.content.Context
import java.io.File

internal enum class SlashCommandCategory(val label: String) {
    WORKFLOW("Workflows & Prompts"),
    SESSION("Session & Workspace"),
    TOOLS("Antigravity Tools & Info"),
    LIVE_CLI("Live CLI TUI"),
    SKILL("Skills"),
}

internal enum class SlashExecutionKind {
    SEND_PROMPT,
    NATIVE_ACTION,
    INTERACTIVE_PTY,
    SKILL,
}

internal enum class NativeSlashAction {
    HELP,
    USAGE,
    MODEL,
    MODE,
    MCP,
    SKILLS,
    CONFIG,
    CLEAR,
    RESUME,
    FORK,
    DIFF,
    REWIND,
    ADD_DIR,
    EXPORT,
    CONTEXT,
    LOGOUT,
    CHANGELOG,
}

internal data class SlashCommandSpec(
    val command: String,
    val aliases: List<String> = emptyList(),
    val title: String,
    val description: String,
    val argHint: String? = null,
    val category: SlashCommandCategory,
    val executionKind: SlashExecutionKind,
    val nativeAction: NativeSlashAction? = null,
    val ptyInitialCommand: String? = null,
    val autoExecuteOnTap: Boolean = false,
) {
    val allTriggers: List<String> get() = listOf(command) + aliases
}

internal data class DiscoveredSlashSkill(
    val name: String,
    val description: String,
    val sourceLabel: String,
)

internal sealed interface SlashInvocation {
    data class SendPrompt(val prompt: String) : SlashInvocation
    data class NativeAction(val action: NativeSlashAction, val args: String) : SlashInvocation
    data class InteractivePty(val initialCommand: String?) : SlashInvocation
    data class ActivateSkill(val skillName: String, val args: String) : SlashInvocation
}

internal object SlashCommandRegistry {
    val builtInCommands: List<SlashCommandSpec> = listOf(
        // Workflows & Agent Prompt Commands (sent directly to agy with leading `/` preserved)
        SlashCommandSpec(
            command = "/plan",
            title = "Plan Mode",
            description = "Design a step-by-step plan before modifying files.",
            argHint = "<task>",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),
        SlashCommandSpec(
            command = "/goal",
            title = "Goal Mode",
            description = "Run autonomously until the full goal is completed and verified.",
            argHint = "<goal>",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),
        SlashCommandSpec(
            command = "/grill-me",
            title = "Grill Me (Interview)",
            description = "Align on design decisions via one-at-a-time questions.",
            argHint = "[topic]",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),
        SlashCommandSpec(
            command = "/boost",
            title = "Boost Reasoning",
            description = "Deep multi-perspective thinking and rigorous verification.",
            argHint = "<problem>",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),
        SlashCommandSpec(
            command = "/teamwork",
            aliases = listOf("/teamwork-preview"),
            title = "Teamwork",
            description = "Coordinated multi-agent decomposition for larger tasks.",
            argHint = "<project task>",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),
        SlashCommandSpec(
            command = "/swarm",
            title = "Swarm",
            description = "Coordinate specialized worker subagents on a shared task board.",
            argHint = "<task>",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),
        SlashCommandSpec(
            command = "/fast",
            title = "Fast Mode",
            description = "Toggle or run in fast-execution mode for quicker responses.",
            argHint = "[on | off | task]",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),
        SlashCommandSpec(
            command = "/compact",
            title = "Compact Context",
            description = "Summarize conversation history to free context window space.",
            argHint = "[focus instructions]",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/btw",
            title = "Side Question (BTW)",
            description = "Ask a quick side question without derailing the main thread.",
            argHint = "<question>",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),
        SlashCommandSpec(
            command = "/learn",
            title = "Learn & Save Pattern",
            description = "Persist corrections or project setup into reusable rules or skills.",
            argHint = "[what to save]",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),
        SlashCommandSpec(
            command = "/schedule",
            title = "Schedule Task",
            description = "Create a delayed timer or recurring prompt job inside agy.",
            argHint = "<schedule & task>",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),
        SlashCommandSpec(
            command = "/browser",
            title = "Browser Agent",
            description = "Run a web browsing, search, or UI verification workflow.",
            argHint = "<url or task>",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),
        SlashCommandSpec(
            command = "/init",
            title = "Initialize Workspace",
            description = "Generate project rules / AGENTS.md context for this codebase.",
            argHint = "[notes]",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/doctor",
            title = "Diagnostics",
            description = "Ask Antigravity to check environment, tools, and project health.",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/review",
            title = "Review Changes",
            description = "Inspect recent workspace edits for bugs, style, and regressions.",
            argHint = "[scope]",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/pr",
            title = "Prepare PR",
            description = "Draft pull request summary, verification checklist, and notes.",
            argHint = "[base branch]",
            category = SlashCommandCategory.WORKFLOW,
            executionKind = SlashExecutionKind.SEND_PROMPT,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/antigravity-guide",
            title = "Antigravity Guide",
            description = "Built-in Antigravity CLI, IDE, SDK, and workflow reference.",
            argHint = "[question]",
            category = SlashCommandCategory.TOOLS,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),
        SlashCommandSpec(
            command = "/agy-customizations",
            title = "Customizations Guide",
            description = "Built-in guide for skills, rules, hooks, and MCP configuration.",
            argHint = "[question]",
            category = SlashCommandCategory.TOOLS,
            executionKind = SlashExecutionKind.SEND_PROMPT,
        ),

        // Native Mobile Sheets & Actions
        SlashCommandSpec(
            command = "/usage",
            aliases = listOf("/quota", "/cost"),
            title = "Usage & Quotas",
            description = "Check Antigravity generation quotas, limits, and reset windows.",
            category = SlashCommandCategory.TOOLS,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.USAGE,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/model",
            title = "Switch Model",
            description = "Choose the active Antigravity model and thinking effort.",
            argHint = "[model-id]",
            category = SlashCommandCategory.TOOLS,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.MODEL,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/mode",
            title = "Execution Mode",
            description = "Switch CLI mode: default, accept-edits, plan, or auto.",
            argHint = "[default | accept-edits | plan | auto]",
            category = SlashCommandCategory.TOOLS,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.MODE,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/mcp",
            title = "MCP Servers",
            description = "Inspect, configure, and test MCP server connections.",
            category = SlashCommandCategory.TOOLS,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.MCP,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/skills",
            title = "Skills Manager",
            description = "Manage installed personal and project skills.",
            category = SlashCommandCategory.TOOLS,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.SKILLS,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/config",
            aliases = listOf("/settings"),
            title = "Settings & Config",
            description = "Open Antigravity Agent configuration and app settings.",
            category = SlashCommandCategory.TOOLS,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.CONFIG,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/clear",
            aliases = listOf("/new"),
            title = "Clear / New Chat",
            description = "Start a fresh Antigravity conversation in this project.",
            category = SlashCommandCategory.SESSION,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.CLEAR,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/resume",
            aliases = listOf("/switch", "/conversation"),
            title = "Resume Chat",
            description = "Switch to an earlier project conversation.",
            category = SlashCommandCategory.SESSION,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.RESUME,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/fork",
            title = "Fork Conversation",
            description = "Branch current chat into a new independent thread.",
            category = SlashCommandCategory.SESSION,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.FORK,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/diff",
            title = "Inspect Diff",
            description = "View workspace Git changes and pending AI file diffs.",
            category = SlashCommandCategory.SESSION,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.DIFF,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/rewind",
            aliases = listOf("/undo"),
            title = "Rewind / Undo",
            description = "Roll back conversation turn and restore workspace checkpoints.",
            category = SlashCommandCategory.SESSION,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.REWIND,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/add-dir",
            title = "Workspace Files / Import",
            description = "Browse or import files and folders into the workspace.",
            argHint = "[path]",
            category = SlashCommandCategory.SESSION,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.ADD_DIR,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/export",
            title = "Export Transcript",
            description = "Copy, share, or save this chat transcript as Markdown.",
            category = SlashCommandCategory.SESSION,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.EXPORT,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/context",
            title = "Context Breakdown",
            description = "View active model, mode, message stats, skills, and MCP tools.",
            category = SlashCommandCategory.SESSION,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.CONTEXT,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/changelog",
            title = "CLI Changelog",
            description = "View `agy changelog` release notes (or open in Live CLI).",
            category = SlashCommandCategory.TOOLS,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.CHANGELOG,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/help",
            aliases = listOf("/?"),
            title = "Slash Command Help",
            description = "Browse every supported Antigravity slash command.",
            category = SlashCommandCategory.TOOLS,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.HELP,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/logout",
            title = "Sign Out",
            description = "Sign out of the active Google Antigravity CLI account.",
            category = SlashCommandCategory.TOOLS,
            executionKind = SlashExecutionKind.NATIVE_ACTION,
            nativeAction = NativeSlashAction.LOGOUT,
            autoExecuteOnTap = true,
        ),

        // Interactive PTY CLI TUI Commands
        SlashCommandSpec(
            command = "/terminal",
            aliases = listOf("/cli", "/tui"),
            title = "Interactive `agy` TUI",
            description = "Open the full interactive Antigravity CLI terminal session.",
            category = SlashCommandCategory.LIVE_CLI,
            executionKind = SlashExecutionKind.INTERACTIVE_PTY,
            ptyInitialCommand = null,
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/keybindings",
            title = "Keybindings (Live CLI)",
            description = "Inspect or customize keyboard shortcuts in interactive `agy`.",
            category = SlashCommandCategory.LIVE_CLI,
            executionKind = SlashExecutionKind.INTERACTIVE_PTY,
            ptyInitialCommand = "/keybindings",
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/agents",
            title = "Agents Manager (Live CLI)",
            description = "Manage subagents and active workers in interactive `agy`.",
            category = SlashCommandCategory.LIVE_CLI,
            executionKind = SlashExecutionKind.INTERACTIVE_PTY,
            ptyInitialCommand = "/agents",
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/permissions",
            title = "Permissions (Live CLI)",
            description = "Review tool and sandbox permissions inside interactive `agy`.",
            category = SlashCommandCategory.LIVE_CLI,
            executionKind = SlashExecutionKind.INTERACTIVE_PTY,
            ptyInitialCommand = "/permissions",
            autoExecuteOnTap = true,
        ),
        SlashCommandSpec(
            command = "/artifact",
            title = "Artifacts Panel (Live CLI)",
            description = "Open generated artifact inspection inside interactive `agy`.",
            category = SlashCommandCategory.LIVE_CLI,
            executionKind = SlashExecutionKind.INTERACTIVE_PTY,
            ptyInitialCommand = "/artifact",
            autoExecuteOnTap = true,
        ),
    )

    private val byTrigger: Map<String, SlashCommandSpec> = buildMap {
        builtInCommands.forEach { spec ->
            spec.allTriggers.forEach { trigger -> put(trigger.lowercase(), spec) }
        }
    }

    fun find(commandToken: String): SlashCommandSpec? = byTrigger[commandToken.trim().lowercase()]

    fun filterBuiltIns(query: String): List<SlashCommandSpec> {
        val q = query.trim().removePrefix("/").lowercase()
        if (q.isEmpty()) return builtInCommands
        return builtInCommands.filter { spec ->
            spec.allTriggers.any { it.removePrefix("/").contains(q, ignoreCase = true) } ||
                spec.title.contains(q, ignoreCase = true) ||
                spec.description.contains(q, ignoreCase = true)
        }.sortedByDescending { spec ->
            val primary = spec.command.removePrefix("/")
            when {
                primary.equals(q, ignoreCase = true) -> 3
                primary.startsWith(q, ignoreCase = true) -> 2
                spec.aliases.any { it.removePrefix("/").startsWith(q, ignoreCase = true) } -> 1
                else -> 0
            }
        }
    }

    fun paletteQuery(draft: String): String? {
        if (!draft.startsWith("/")) return null
        if (draft.any { it == '\n' || it == ' ' || it == '\t' }) return null
        return draft.substring(1)
    }

    fun parseInvocation(
        rawInput: String,
        installedSkillNames: Set<String> = emptySet(),
    ): SlashInvocation? {
        val trimmed = rawInput.trim()
        if (!trimmed.startsWith("/")) return null
        val splitIndex = trimmed.indexOfFirst { it.isWhitespace() }
        val commandToken = (if (splitIndex < 0) trimmed else trimmed.substring(0, splitIndex)).lowercase()
        val args = if (splitIndex < 0) "" else trimmed.substring(splitIndex + 1).trim()

        val spec = find(commandToken)
        if (spec != null) {
            return when (spec.executionKind) {
                SlashExecutionKind.NATIVE_ACTION ->
                    SlashInvocation.NativeAction(checkNotNull(spec.nativeAction), args)
                SlashExecutionKind.INTERACTIVE_PTY ->
                    SlashInvocation.InteractivePty(spec.ptyInitialCommand)
                SlashExecutionKind.SEND_PROMPT -> {
                    val canonicalCommand = spec.command
                    val fullPrompt = if (args.isBlank()) canonicalCommand else "$canonicalCommand $args"
                    SlashInvocation.SendPrompt(fullPrompt)
                }
                SlashExecutionKind.SKILL ->
                    SlashInvocation.ActivateSkill(commandToken.removePrefix("/"), args)
            }
        }

        val bareName = commandToken.removePrefix("/")
        val matchedSkill = installedSkillNames.firstOrNull { it.equals(bareName, ignoreCase = true) }
        if (matchedSkill != null) {
            return SlashInvocation.ActivateSkill(matchedSkill, args)
        }

        // Unknown `/command` fallback: send directly to Antigravity CLI with leading `/` preserved
        // so custom workspace workflows or newer upstream `agy` commands still work.
        return SlashInvocation.SendPrompt(trimmed)
    }
}

internal fun discoverSlashSkills(
    context: Context,
    projectId: String?,
    workspaceRoot: File?,
): List<DiscoveredSlashSkill> {
    val result = linkedMapOf<String, DiscoveredSlashSkill>()
    val installed = runCatching {
        if (projectId != null) SkillLibrary(context).enabled(projectId)
        else SkillLibrary(context).installed().filter { it.enabled }
    }.getOrDefault(emptyList())
    installed.forEach { skill ->
        result[skill.name.lowercase()] = DiscoveredSlashSkill(
            name = skill.name,
            description = skill.description,
            sourceLabel = featuredSkills.firstOrNull { it.name == skill.name }?.publisher ?: "Installed skill",
        )
    }

    if (workspaceRoot != null && workspaceRoot.isDirectory) {
        val workspaceSkillRoots = listOf(
            File(workspaceRoot, ".agents/skills") to "Project skill",
            File(workspaceRoot, ".gemini/skills") to "Gemini skill",
        )
        workspaceSkillRoots.forEach { (dir, sourceLabel) ->
            if (!dir.isDirectory) return@forEach
            dir.listFiles().orEmpty().filter { it.isDirectory }.forEach { skillDir ->
                runCatching { readSkill(skillDir) }.getOrNull()?.let { (name, description) ->
                    result.putIfAbsent(
                        name.lowercase(),
                        DiscoveredSlashSkill(name = name, description = description, sourceLabel = sourceLabel),
                    )
                }
            }
        }
    }
    return result.values.sortedBy { it.name.lowercase() }
}
