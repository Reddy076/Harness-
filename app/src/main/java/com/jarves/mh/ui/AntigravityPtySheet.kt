package com.jarves.mh.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jarves.mh.R
import com.jarves.mh.ui.theme.PocketGreen
import com.jarves.mh.ui.theme.PocketOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AntigravityInteractivePtyModal(
    pty: AntigravityPtyState,
    projectSlug: String,
    onSendBytes: (String, Boolean) -> Unit,
    onInterrupt: () -> Unit,
    onRestart: (String?) -> Unit,
    onClose: () -> Unit,
) {
    if (!pty.open) return
    var lineDraft by remember { mutableStateOf("") }
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()

    LaunchedEffect(Unit) {
        snapshotFlow { verticalScroll.maxValue }.collect { verticalScroll.scrollTo(it) }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true),
    ) {
        BackHandler(onBack = onClose)
        Scaffold(
            modifier = Modifier.fillMaxSize().imePadding(),
            containerColor = Color(0xFF0A0E14),
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Terminal, null, tint = PocketOrange, modifier = Modifier.size(18.dp))
                            Column(Modifier.weight(1f, fill = false)) {
                                Text("Live `agy` CLI", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFFF0F6FC))
                                Text("/workspace/$projectSlug", fontSize = 11.sp, color = Color(0xFF8B949E), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (pty.running) PocketGreen.copy(alpha = 0.16f) else Color(0xFF30363D),
                            ) {
                                Row(Modifier.padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(6.dp).background(if (pty.running) PocketGreen else Color(0xFF8B949E), CircleShape))
                                    Spacer(Modifier.width(5.dp))
                                    Text(if (pty.running) "LIVE" else "ENDED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (pty.running) PocketGreen else Color(0xFF8B949E))
                                }
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { onRestart(pty.stagedSlashCommand) }) {
                            Icon(Icons.Default.Refresh, "Restart PTY", tint = Color(0xFFC9D1D9))
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, stringResource(R.string.action_close), tint = Color(0xFFC9D1D9))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF111722)),
                )
            },
        ) { padding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                val quickSlashChips = remember(pty.stagedSlashCommand) {
                    buildList {
                        pty.stagedSlashCommand?.let { add(it) }
                        listOf("/help", "/usage", "/keybindings", "/agents", "/permissions", "/artifact", "/diff", "/rewind", "/changelog")
                            .forEach { if (it !in this) add(it) }
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    quickSlashChips.forEach { cmd ->
                        AssistChip(
                            onClick = { onSendBytes(cmd, true) },
                            enabled = pty.running,
                            label = { Text(cmd, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color(0xFFE6EDF3)) },
                        )
                    }
                }
                HorizontalDivider(color = Color(0xFF21262D))

                pty.error?.let { err ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(err, color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 12.sp, modifier = Modifier.padding(10.dp))
                    }
                }

                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(8.dp)
                        .background(Color(0xFF070A0F), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                ) {
                    SelectionContainer {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(verticalScroll)
                                .horizontalScroll(horizontalScroll),
                        ) {
                            val rendered = remember(pty.screenLines) {
                                if (pty.screenLines.isEmpty()) "" else pty.screenLines.joinToString("\n")
                            }
                            Text(
                                text = rendered.ifBlank { "Waiting for `agy` output…" },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = Color(0xFFE6EDF3),
                                softWrap = false,
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF21262D))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PtyKeyChip("Tab") { onSendBytes("\t", false) }
                    PtyKeyChip("Shift+Tab") { onSendBytes("\u001B[Z", false) }
                    PtyKeyChip("Esc") { onSendBytes("\u001B", false) }
                    PtyKeyChip("Esc×2") { onSendBytes("\u001B\u001B", false) }
                    PtyKeyChip("↑") { onSendBytes("\u001B[A", false) }
                    PtyKeyChip("↓") { onSendBytes("\u001B[B", false) }
                    PtyKeyChip("←") { onSendBytes("\u001B[D", false) }
                    PtyKeyChip("→") { onSendBytes("\u001B[C", false) }
                    PtyKeyChip("Enter") { onSendBytes("\r", false) }
                    PtyKeyChip("Ctrl+O") { onSendBytes("\u000F", false) }
                    PtyKeyChip("Ctrl+R") { onSendBytes("\u0012", false) }
                    PtyKeyChip("Ctrl+C", tint = PocketOrange) { onInterrupt() }
                    PtyKeyChip("Ctrl+D") { onSendBytes("\u0004", false) }
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF111722))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0A0E14),
                        border = BorderStroke(1.dp, Color(0xFF30363D)),
                        modifier = Modifier.weight(1f),
                    ) {
                        BasicTextField(
                            value = lineDraft,
                            onValueChange = { lineDraft = it },
                            enabled = pty.running,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                color = Color(0xFFF0F6FC),
                            ),
                            cursorBrush = SolidColor(PocketOrange),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    onSendBytes(lineDraft, true)
                                    lineDraft = ""
                                },
                            ),
                            decorationBox = { inner ->
                                Box(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    if (lineDraft.isEmpty()) {
                                        Text("Type /command or input for agy…", color = Color(0xFF6E7681), fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                    Surface(
                        onClick = {
                            onSendBytes(lineDraft, true)
                            lineDraft = ""
                        },
                        enabled = pty.running,
                        shape = CircleShape,
                        color = PocketOrange,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, "Send", tint = Color.Black, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PtyKeyChip(
    label: String,
    tint: Color = Color(0xFFE6EDF3),
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        border = BorderStroke(1.dp, Color(0xFF30363D)),
        modifier = Modifier.height(32.dp),
    ) {
        Text(label, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = tint, maxLines = 1)
    }
}
