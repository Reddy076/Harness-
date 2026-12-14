package com.jarves.mh.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarves.mh.R
import com.jarves.mh.model.ChangeItem
import com.jarves.mh.model.ChatMessage
import com.jarves.mh.runtime.ANTIGRAVITY_MODES
import com.jarves.mh.runtime.DiscoveredSlashSkill
import com.jarves.mh.runtime.NativeSlashAction
import com.jarves.mh.runtime.SlashCommandCategory
import com.jarves.mh.runtime.SlashCommandRegistry
import com.jarves.mh.runtime.SlashCommandSpec
import com.jarves.mh.runtime.SlashExecutionKind
import com.jarves.mh.runtime.WorkspaceGitStatus
import com.jarves.mh.ui.theme.PocketBlue
import com.jarves.mh.ui.theme.PocketGreen
import com.jarves.mh.ui.theme.PocketOrange
import org.json.JSONArray
import org.json.JSONObject

internal enum class WorkspaceSlashModal {
    HELP,
    USAGE,
    MODEL,
    MODE,
    DIFF,
    REWIND,
    ADD_DIR,
    EXPORT,
    CONTEXT,
    CHANGELOG,
    LOGOUT_CONFIRM,
}

@Composable
internal fun SlashCommandPalette(
    query: String,
    skills: List<DiscoveredSlashSkill>,
    onPickCommand: (SlashCommandSpec, Boolean) -> Unit,
    onPickSkill: (DiscoveredSlashSkill) -> Unit,
    onOpenAllHelp: () -> Unit,
) {
    val cleanQuery = query.trim().removePrefix("/")
    val matchingCommands = remember(cleanQuery) {
        SlashCommandRegistry.filterBuiltIns(cleanQuery)
    }
    val matchingSkills = remember(cleanQuery, skills) {
        if (cleanQuery.isEmpty()) skills
        else skills.filter {
            it.name.contains(cleanQuery, ignoreCase = true) ||
                it.description.contains(cleanQuery, ignoreCase = true)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 6.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Antigravity Slash Commands",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onOpenAllHelp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text("/help (${SlashCommandRegistry.builtInCommands.size + skills.size})", fontSize = 11.sp)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (matchingCommands.isEmpty() && matchingSkills.isEmpty()) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        "No built-in command or skill matches '/$cleanQuery'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Press Send anyway to forward '/$cleanQuery' directly to `agy`.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                LazyColumn(Modifier.heightIn(max = 260.dp)) {
                    items(matchingCommands, key = { it.command }) { spec ->
                        SlashCommandPaletteRow(
                            spec = spec,
                            onFill = { onPickCommand(spec, false) },
                            onExecuteNow = { onPickCommand(spec, true) },
                        )
                    }
                    if (matchingSkills.isNotEmpty()) {
                        item(key = "skills-divider") {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    "SKILLS",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                )
                            }
                        }
                        items(matchingSkills, key = { "skill:${it.name}" }) { skill ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPickSkill(skill) }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    Icons.Default.Extension,
                                    contentDescription = null,
                                    tint = PocketOrange,
                                    modifier = Modifier.size(16.dp),
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        "/${skill.name}",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        skill.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = PocketOrange.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        skill.sourceLabel,
                                        fontSize = 10.sp,
                                        color = PocketOrange,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SlashCommandPaletteRow(
    spec: SlashCommandSpec,
    onFill: () -> Unit,
    onExecuteNow: () -> Unit,
) {
    val badgeColor = when (spec.executionKind) {
        SlashExecutionKind.SEND_PROMPT -> PocketBlue
        SlashExecutionKind.NATIVE_ACTION -> PocketGreen
        SlashExecutionKind.INTERACTIVE_PTY -> Color(0xFF9C6ADE)
        SlashExecutionKind.SKILL -> PocketOrange
    }
    val badgeText = when (spec.executionKind) {
        SlashExecutionKind.SEND_PROMPT -> "Prompt"
        SlashExecutionKind.NATIVE_ACTION -> "Sheet"
        SlashExecutionKind.INTERACTIVE_PTY -> "Live CLI"
        SlashExecutionKind.SKILL -> "Skill"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (spec.autoExecuteOnTap) onExecuteNow() else onFill()
            }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    spec.command,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                spec.argHint?.let { hint ->
                    Text(
                        hint,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                spec.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = badgeColor.copy(alpha = 0.14f),
        ) {
            Text(
                badgeText,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = badgeColor,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            )
        }
        if (!spec.autoExecuteOnTap && spec.executionKind == SlashExecutionKind.SEND_PROMPT) {
            IconButton(
                onClick = onExecuteNow,
                modifier = Modifier.size(30.dp),
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = "Send ${spec.command}",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SlashHelpSheet(
    skills: List<DiscoveredSlashSkill>,
    onSelectCommand: (SlashCommandSpec) -> Unit,
    onSelectSkill: (DiscoveredSlashSkill) -> Unit,
    onDismiss: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<SlashCommandCategory?>(null) }
    val filtered = remember(search, selectedCategory) {
        SlashCommandRegistry.filterBuiltIns(search).filter { spec ->
            selectedCategory == null || spec.category == selectedCategory
        }
    }
    val filteredSkills = remember(search, selectedCategory, skills) {
        if (selectedCategory != null && selectedCategory != SlashCommandCategory.SKILL) emptyList()
        else skills.filter {
            search.isBlank() || it.name.contains(search, true) || it.description.contains(search, true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(horizontal = 18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("All Antigravity Slash Commands", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Tap any command to run or insert it in chat",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, stringResource(R.string.action_close))
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                placeholder = { Text("Search /plan, /usage, /rewind, /keybindings…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All") },
                )
                SlashCommandCategory.entries.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = if (selectedCategory == category) null else category },
                        label = { Text(category.label) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered, key = { it.command }) { spec ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCommand(spec) },
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    spec.command + (spec.argHint?.let { " $it" }.orEmpty()),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (spec.aliases.isNotEmpty()) {
                                    Text(
                                        spec.aliases.joinToString(", "),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(spec.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                items(filteredSkills, key = { "help-skill:${it.name}" }) { skill ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PocketOrange.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectSkill(skill) },
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("/${skill.name}", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PocketOrange)
                            Spacer(Modifier.height(2.dp))
                            Text(skill.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SlashUsageSheet(
    title: String,
    sheetState: AntigravityCliSheetState,
    model: String,
    effort: String,
    mode: String,
    onRefresh: () -> Unit,
    onOpenLiveTui: () -> Unit,
    onDismiss: () -> Unit,
) {
    val metrics = remember(sheetState.jsonRaw) { parseUsageJsonMetrics(sheetState.jsonRaw) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Model: ${model.ifBlank { "default" }} · Effort: $effort · Mode: $mode",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onRefresh, enabled = !sheetState.loading) {
                    Icon(Icons.Default.Refresh, "Refresh")
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, stringResource(R.string.action_close))
                }
            }

            if (sheetState.loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Querying Antigravity CLI…", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                sheetState.error?.let { err ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(err, fontSize = 12.sp, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
                    }
                }
                if (metrics.isNotEmpty()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        metrics.forEach { (k, v) ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(k, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text(v, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                } else if (sheetState.output.isNotBlank()) {
                    Surface(
                        color = Color(0xFF0D1117),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        SelectionContainer {
                            Text(
                                sheetState.output,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp,
                                color = Color(0xFFE6EDF3),
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenLiveTui,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Terminal, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open Interactive `agy` TUI")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun parseUsageJsonMetrics(raw: String?): List<Pair<String, String>> {
    if (raw.isNullOrBlank()) return emptyList()
    return runCatching {
        val out = mutableListOf<Pair<String, String>>()
        val trimmed = raw.trim()
        fun flatten(prefix: String, value: Any?) {
            when (value) {
                is JSONObject -> value.keys().forEach { key ->
                    val nextKey = if (prefix.isEmpty()) key else "$prefix · $key"
                    flatten(nextKey, value.opt(key))
                }
                is JSONArray -> for (i in 0 until value.length()) {
                    val elem = value.opt(i)
                    val itemLabel = (elem as? JSONObject)?.optString("model")?.takeIf(String::isNotBlank)
                        ?: (elem as? JSONObject)?.optString("name")?.takeIf(String::isNotBlank)
                        ?: "#${i + 1}"
                    val nextKey = if (prefix.isEmpty()) itemLabel else "$prefix ($itemLabel)"
                    flatten(nextKey, elem)
                }
                null, JSONObject.NULL -> Unit
                else -> if (prefix.isNotBlank()) out += prefix to value.toString()
            }
        }
        if (trimmed.startsWith("{")) flatten("", JSONObject(trimmed))
        else if (trimmed.startsWith("[")) flatten("Quota", JSONArray(trimmed))
        out.take(40)
    }.getOrDefault(emptyList())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SlashModelPickerSheet(
    state: AppUiState,
    onSelectModel: (String) -> Unit,
    onSelectEffort: (String) -> Unit,
    onRefreshModels: () -> Unit,
    onDismiss: () -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    val allModels = remember(state.antigravityModels) {
        if (state.antigravityModels.isNotEmpty()) state.antigravityModels
        else listOf(
            "gemini-3.8-flash-high",
            "gemini-3.8-flash-medium",
            "gemini-3.6-flash-high",
            "gemini-3.6-flash-medium",
            "gemini-3.1-pro-high",
            "claude-sonnet-4-6",
            "claude-opus-4-6-thinking",
            "gpt-oss-120b-medium",
        )
    }
    val filtered = remember(allModels, search) {
        val q = search.trim()
        if (q.isBlank()) allModels else allModels.filter {
            it.contains(q, true) || formatAntigravityModelName(it).contains(q, true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("/model & Effort", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Active: ${formatAntigravityModelName(state.antigravityModel)} · Effort: ${state.antigravityEffort}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onRefreshModels, enabled = !state.antigravityModelsLoading) {
                    Icon(Icons.Default.Refresh, "Refresh models")
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, stringResource(R.string.action_close))
                }
            }
            if (state.antigravityModelsLoading) LinearProgressIndicator(Modifier.fillMaxWidth())

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("low", "medium", "high", "xhigh").forEach { eff ->
                    val selected = state.antigravityEffort == eff
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectEffort(eff) },
                        label = { Text(eff.uppercase(), fontSize = 11.sp) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                placeholder = { Text("Search Antigravity models…") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered, key = { it }) { modelId ->
                    val selected = state.antigravityModel == modelId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) PocketOrange.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = if (selected) BorderStroke(1.dp, PocketOrange) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectModel(modelId)
                                onDismiss()
                            },
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(formatAntigravityModelName(modelId), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(modelId, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (selected) Icon(Icons.Default.Check, null, tint = PocketOrange)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SlashModePickerSheet(
    currentMode: String,
    onSelectMode: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val descriptions = mapOf(
        "default" to "Standard CLI mode (`agy` default behavior).",
        "accept-edits" to "Automatically accept file edits during execution (`--mode accept-edits`).",
        "plan" to "Strictly analyze and plan before writing code (`--mode plan`).",
        "auto" to "Autonomous end-to-end tool execution (`--mode auto`).",
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("/mode — Execution Mode", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Controls how `agy` is invoked on subsequent prompts.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ANTIGRAVITY_MODES.forEach { mode ->
                val selected = currentMode == mode
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectMode(mode)
                            onDismiss()
                        },
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(mode, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(descriptions[mode].orEmpty(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (selected) Icon(Icons.Default.Check, null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SlashContextSheet(
    state: AppUiState,
    conversationId: String?,
    skillCount: Int,
    mcpCount: Int,
    onRunCompact: () -> Unit,
    onRunClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val totalChars = remember(state.messages) { state.messages.sumOf { it.text.length } }
    val estimatedTokens = (totalChars / 4).coerceAtLeast(if (state.messages.isEmpty()) 0 else 1)

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("/context — Session Context", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            ContextInfoCard("Workspace", "/workspace/${state.activeProject?.slug.orEmpty()}")
            ContextInfoCard("Model · Effort · Mode", "${state.antigravityModel.ifBlank { "default" }} · ${state.antigravityEffort} · ${state.antigravityMode}")
            ContextInfoCard("Messages & Est. Tokens", "${state.messages.size} messages (~$estimatedTokens tokens, $totalChars chars)")
            ContextInfoCard("Tools & Extensions", "$skillCount skills · $mcpCount configured MCP servers · ${state.pendingAttachments.size} attachments")
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Conversation ID", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(conversationId ?: "New thread (created on next turn)", fontFamily = FontFamily.Monospace, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!conversationId.isNullOrBlank()) {
                        IconButton(onClick = { clipboard.setText(AnnotatedString(conversationId)) }) {
                            Icon(Icons.Default.ContentCopy, "Copy ID", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onRunCompact()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.AutoAwesome, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("/compact")
                }
                Button(
                    onClick = {
                        onDismiss()
                        onRunClear()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("/clear Chat")
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun ContextInfoCard(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SlashDiffSheet(
    gitStatus: Map<String, WorkspaceGitStatus>,
    pendingChanges: List<ChangeItem>,
    onReviewGitDiff: (String) -> Unit,
    onUndoAll: () -> Unit,
    onKeepAll: () -> Unit,
    onOpenLiveDiffTui: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 540.dp).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("/diff — Workspace Changes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, stringResource(R.string.action_close)) }
            }
            if (gitStatus.isEmpty() && pendingChanges.isEmpty()) {
                Text("Working tree is clean — no uncommitted Git modifications or pending AI checkpoints.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (gitStatus.isNotEmpty()) {
                        items(gitStatus.entries.toList(), key = { "git:${it.key}" }) { (path, status) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onDismiss()
                                        onReviewGitDiff(path)
                                    },
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(path, fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    WorkspaceGitBadge(status)
                                }
                            }
                        }
                    }
                    if (pendingChanges.isNotEmpty()) {
                        items(pendingChanges, key = { "ckpt:${it.path}" }) { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PocketOrange.copy(alpha = 0.08f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.path, fontFamily = FontFamily.Monospace, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    Text("+${item.additions} / -${item.deletions}", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = PocketOrange)
                                }
                            }
                        }
                    }
                }
            }
            if (pendingChanges.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onUndoAll(); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text("Undo Checkpoint")
                    }
                    Button(onClick = { onKeepAll(); onDismiss() }, modifier = Modifier.weight(1f)) {
                        Text("Keep Changes")
                    }
                }
            }
            OutlinedButton(onClick = { onDismiss(); onOpenLiveDiffTui() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Terminal, null, Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open `/diff` in Live CLI")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SlashRewindSheet(
    messages: List<ChatMessage>,
    hasCheckpoint: Boolean,
    onRewindChat: (String, Boolean) -> Unit,
    onUndoCheckpointOnly: () -> Unit,
    onOpenLiveRewindTui: () -> Unit,
    onDismiss: () -> Unit,
) {
    var restoreFiles by rememberSaveable { mutableStateOf(hasCheckpoint) }
    val userTurns = remember(messages) { messages.filter { it.fromUser }.asReversed() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 560.dp).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("/rewind — Roll Back Turn", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, stringResource(R.string.action_close)) }
            }
            if (hasCheckpoint) {
                OutlinedButton(
                    onClick = {
                        onUndoCheckpointOnly()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Undo Last AI File Edits (Keep Chat)")
                }
                Row(
                    Modifier.fillMaxWidth().clickable { restoreFiles = !restoreFiles },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = restoreFiles, onCheckedChange = { restoreFiles = it })
                    Text("Also undo latest file checkpoint when rewinding a turn", fontSize = 12.sp)
                }
            }
            Text("Rewind conversation up to a turn:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (userTurns.isEmpty()) {
                Text("No user turns in this conversation yet.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(userTurns, key = { it.id }) { turn ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onRewindChat(turn.id, restoreFiles)
                                    onDismiss()
                                },
                        ) {
                            Text(
                                turn.text.replace('\n', ' ').take(160),
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
            OutlinedButton(onClick = { onDismiss(); onOpenLiveRewindTui() }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Terminal, null, Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Open `/rewind` in Live CLI")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SlashExportSheet(
    markdown: String,
    onSaveToWorkspace: () -> Unit,
    onShareMarkdown: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("/export — Chat Transcript", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(markdown, fontFamily = FontFamily.Monospace, fontSize = 11.sp, modifier = Modifier.padding(12.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(markdown))
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
                OutlinedButton(
                    onClick = {
                        onShareMarkdown(markdown)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }
            Button(
                onClick = {
                    onSaveToWorkspace()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save `.antigravity/exports/...md` in Workspace")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SlashAddDirSheet(
    projectSlug: String,
    initialPath: String,
    onOpenFilesTab: () -> Unit,
    onSendAddDirPrompt: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var path by rememberSaveable { mutableStateOf(initialPath) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("/add-dir — Workspace Scope", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Active PRoot workspace: /workspace/$projectSlug. Specify a relative path inside the workspace or import files from Android storage.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = path,
                onValueChange = { path = it },
                label = { Text("Subdirectory or guest path") },
                placeholder = { Text("e.g. packages/shared or src/utils") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenFilesTab()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.FolderOpen, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Files")
                }
                Button(
                    onClick = {
                        val cmd = if (path.isBlank()) "/add-dir" else "/add-dir ${path.trim()}"
                        onDismiss()
                        onSendAddDirPrompt(cmd)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Send /add-dir")
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
internal fun SlashLogoutConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sign out of Antigravity?") },
        text = { Text("This clears the active Google Antigravity OAuth session (`agy logout`). You can sign back in anytime from the Agent tab.") },
        confirmButton = {
            Button(onClick = {
                onConfirm()
                onDismiss()
            }) {
                Text("Sign out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
