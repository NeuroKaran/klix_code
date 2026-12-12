package com.klix.code.ui.components.terminal

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.klix.code.R
import com.klix.code.data.sandbox.SandboxStatus
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.terminal.TerminalColors
import com.klix.code.ui.terminal.TerminalLine
import com.klix.code.ui.terminal.TerminalTab
import com.klix.code.ui.terminal.TerminalViewModel
import com.klix.code.ui.theme.KlixBgRootGradient
import com.klix.code.ui.theme.KlixBorderHairline
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixSurfaceCardItem
import com.klix.code.ui.theme.KlixSurfaceSheet
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.theme.LocalIsDarkTheme

/**
 * Screen 5: Linux Terminal
 * Matches design specification:
 * - Top Header: "Linux Terminal" (screenTitle).
 * - Tab Strip: Horizontal scrollable row of pill tabs (height = 38.dp, RoundedCornerShape(19.dp)):
 *   - [Official Alpine Linux Logo] Alpine v1 (active)
 *   - + Terminal / [Official Python Logo] palindrome.py
 *   - [Official Node.js Logo]
 * - Terminal Viewport Card (RoundedCornerShape(24.dp), height = 290.dp):
 *   - Monospace output (JetBrains Mono 13.sp):
 *     klix@mobile:/workspace$
 *     python3 palindrome.py
 *     ✓ Server & checks passed in 0.4s
 * - Shortcuts Section:
 *   - Label "Shortcuts".
 *   - Row of pill keycaps: + TERM (filled with #D5FB66 lime), ESC, TAB, CTRL-C, ↑, ↓.
 * - Bottom Command Input Bar:
 *   - Pill input field "$ Run a command..." with circular send button.
 */
@Composable
fun TerminalView(
    viewModel: TerminalViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val feedback = rememberKlixFeedback()
    val tabs by viewModel.tabs.collectAsState()
    val activeTabId by viewModel.activeTerminalId.collectAsState()
    val lines by viewModel.terminalLines.collectAsState()
    val isExecuting by viewModel.isExecuting.collectAsState()
    val sandboxStatus by viewModel.sandboxManager.status.collectAsState()

    var inputCommand by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val inputFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val submitCurrentInput: () -> Unit = {
        if (isExecuting) {
            feedback.agentSend()
            viewModel.sendInput(inputCommand)
            inputCommand = ""
            viewModel.setInputDraft("", activeTabId)
        } else if (inputCommand.isNotBlank()) {
            feedback.agentSend()
            viewModel.executeCommand(inputCommand)
            inputCommand = ""
            viewModel.setInputDraft("", activeTabId)
        }
    }

    var showRenameDialog by remember { mutableStateOf(false) }
    var tabToRename by remember { mutableStateOf<TerminalTab?>(null) }

    // Synchronize input draft when switching active terminal tab
    LaunchedEffect(activeTabId) {
        inputCommand = viewModel.getInputDraft(activeTabId)
        if (lines.isNotEmpty()) {
            listState.scrollToItem(lines.size - 1)
        }
    }

    // Auto scroll to bottom on new output lines, partial prompt updates, or execution state
    LaunchedEffect(lines.size, lines.lastOrNull()?.id, lines.lastOrNull()?.text, isExecuting) {
        if (lines.isNotEmpty()) {
            val targetIndex = if (isExecuting) lines.size else lines.size - 1
            listState.animateScrollToItem(targetIndex)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(KlixBgRootGradient)
            .displayCutoutPadding()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    event.isCtrlPressed &&
                    event.key == Key.C &&
                    isExecuting
                ) {
                    viewModel.cancelExecution()
                    true
                } else {
                    false
                }
            }
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompactHeight = maxHeight < 480.dp
        val isWide = maxWidth >= 600.dp

    Column(
        modifier = Modifier
            .widthIn(max = if (isWide) 960.dp else androidx.compose.ui.unit.Dp.Unspecified)
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 6.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 12.dp)
    ) {
        // 1. Top Header Row: "Linux Terminal" + Close Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Linux Terminal",
                style = if (isCompactHeight) {
                    KlixTypography.screenTitle.copy(fontSize = 19.sp, lineHeight = 24.sp)
                } else {
                    KlixTypography.screenTitle
                },
                color = KlixInkPrimary
            )

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(if (isCompactHeight) 32.dp else 36.dp)
                    .clip(CircleShape)
                    .background(KlixSurfaceCardItem)
                    .border(1.dp, KlixBorderHairline, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = KlixInkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // 2. Tab Strip (Horizontal scrollable row of pill tabs)
        val tabHeight = if (isCompactHeight) 32.dp else 38.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { index, tab ->
                val isActive = tab.id == activeTabId
                val isCloseable = TerminalTabUiHelper.isCloseable(index, tabs.size)
                val logoRes = when {
                    tab.title.contains("python", ignoreCase = true) || tab.title.contains("py", ignoreCase = true) -> R.drawable.ic_logo_python
                    tab.title.contains("node", ignoreCase = true) || tab.title.contains("js", ignoreCase = true) -> R.drawable.ic_logo_nodejs
                    else -> R.drawable.ic_logo_alpine
                }

                Box(
                    modifier = Modifier
                        .height(tabHeight)
                        .clip(RoundedCornerShape(19.dp))
                        .background(if (isActive) (if (isDark) Color(0xFF1E2638) else Color(0xFFFFFFFF)) else (if (isDark) Color(0xFF121521) else Color(0xFFE2EDF7)))
                        .border(
                            width = 1.dp,
                            color = if (isActive) (if (isDark) Color(0xFFD5FB66) else Color(0xFF84CC16)) else KlixBorderHairline,
                            shape = RoundedCornerShape(19.dp)
                        )
                        .clickable {
                            if (tab.id != activeTabId) feedback.tabSwitch() else feedback.softTap()
                            viewModel.selectTerminal(tab.id)
                        }
                        .pressEffect(0.95f)
                        .padding(start = 12.dp, end = if (isCloseable) 8.dp else 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = painterResource(id = logoRes),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tab.title,
                            style = KlixTypography.codePill,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            color = KlixInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isCloseable) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        feedback.sheetClose()
                                        viewModel.closeTerminal(tab.id)
                                    }
                                    .pressEffect(0.85f),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close ${tab.title}",
                                    tint = if (isActive) KlixInkPrimary else KlixInkSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Add Tab Button
            Box(
                modifier = Modifier
                    .height(tabHeight)
                    .clip(RoundedCornerShape(19.dp))
                    .background(if (isDark) Color(0xFF121521) else Color(0xFFE2EDF7))
                    .border(1.dp, KlixBorderHairline, RoundedCornerShape(19.dp))
                    .clickable {
                        feedback.softTap()
                        viewModel.addNewTerminal()
                    }
                    .pressEffect(0.95f)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = KlixInkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = TerminalTabUiHelper.NEW_TERMINAL_BUTTON_LABEL,
                        style = KlixTypography.codePill,
                        color = KlixInkSecondary
                    )
                }
            }
        }

        // 3. Terminal Viewport Card (RoundedCornerShape(24.dp), flexible weight)
        val density = LocalDensity.current
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(if (isDark) Color(0xFF0C0F1A) else Color(0xFF121622))
                .border(1.dp, if (isDark) Color(0xFF2E364F) else Color(0xFF475569), RoundedCornerShape(24.dp))
                .padding(16.dp)
                .onSizeChanged { size ->
                    val charWidthPx = with(density) { 8.dp.toPx() }.coerceAtLeast(1f)
                    val lineHeightPx = with(density) { 18.dp.toPx() }.coerceAtLeast(1f)
                    val cols = (size.width / charWidthPx).toInt().coerceIn(20, 240)
                    val rows = (size.height / lineHeightPx).toInt().coerceIn(8, 120)
                    viewModel.resizeTerminal(rows, cols)
                }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize()
            ) {
                // If lines are empty, provide standard welcome output matching mockup
                if (lines.isEmpty()) {
                    item {
                        Text(
                            text = "klix@mobile:/workspace$",
                            style = KlixTypography.codeEditor,
                            color = Color(0xFF86EFAC)
                        )
                    }
                    item {
                        Text(
                            text = "python3 palindrome.py",
                            style = KlixTypography.codeEditor,
                            color = Color(0xFFF8FAFC)
                        )
                    }
                    item {
                        Text(
                            text = "✓ Server & checks passed in 0.4s",
                            style = KlixTypography.codeEditor,
                            color = Color(0xFF86EFAC)
                        )
                    }
                } else {
                    items(lines, key = { it.id }) { line ->
                        val textColor = when (line.color) {
                            TerminalColors.Primary -> Color(0xFF86EFAC)
                            TerminalColors.Secondary -> Color(0xFF38BDF8)
                            TerminalColors.Warning -> Color(0xFFFBBF24)
                            TerminalColors.Error -> Color(0xFFF87171)
                            TerminalColors.TextSecondary -> Color(0xFF94A3B8)
                            TerminalColors.TextMuted -> Color(0xFF64748B)
                            Color.Unspecified -> Color(0xFFF8FAFC)
                            else -> line.color
                        }
                        Text(
                            text = line.text,
                            style = KlixTypography.codeEditor,
                            color = textColor,
                            modifier = Modifier.padding(vertical = 1.dp)
                        )
                    }
                }

                if (isExecuting) {
                    item(key = "terminal_running_indicator") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    inputFocusRequester.requestFocus()
                                    keyboardController?.show()
                                }
                                .padding(top = 4.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.5.dp,
                                color = Color(0xFFD5FB66)
                            )
                            Text(
                                text = "Running...",
                                style = KlixTypography.codeEditor,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            }
        }

        // 4. Shortcuts Section
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 4.dp else 8.dp)
        ) {
            if (!isCompactHeight) {
                Text(
                    text = "Shortcuts",
                    style = KlixTypography.bodyPrimary,
                    fontWeight = FontWeight.Bold,
                    color = KlixInkPrimary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Key 1: + TERM (Filled with #D5FB66 lime)
                ShortcutKeycap(
                    label = "+ TERM",
                    isHighlight = true,
                    onClick = {
                        feedback.softTap()
                        viewModel.addNewTerminal()
                    }
                )

                // Key 2: ESC
                ShortcutKeycap(
                    label = "ESC",
                    isHighlight = false,
                    onClick = {
                        feedback.keyTick()
                        if (isExecuting) {
                            viewModel.sendRawBytes(byteArrayOf(0x1B))
                        }
                    }
                )

                // Key 3: TAB
                ShortcutKeycap(
                    label = "TAB",
                    isHighlight = false,
                    onClick = {
                        feedback.keyTick()
                        inputCommand += "    "
                        viewModel.setInputDraft(inputCommand, activeTabId)
                    }
                )

                // Key 4: CTRL-C
                ShortcutKeycap(
                    label = "CTRL-C",
                    isHighlight = false,
                    onClick = {
                        feedback.toggle(false)
                        viewModel.cancelExecution()
                    }
                )

                // Key 5: ↑
                ShortcutKeycap(
                    label = "↑",
                    isHighlight = false,
                    onClick = {
                        feedback.keyTick(pitchScale = 1.04f)
                        viewModel.getPreviousHistory()?.let {
                            inputCommand = it
                            viewModel.setInputDraft(it, activeTabId)
                        }
                    }
                )

                // Key 6: ↓
                ShortcutKeycap(
                    label = "↓",
                    isHighlight = false,
                    onClick = {
                        feedback.keyTick(pitchScale = 0.96f)
                        viewModel.getNextHistory()?.let {
                            inputCommand = it
                            viewModel.setInputDraft(it, activeTabId)
                        }
                    }
                )
            }
        }

        // 5. Bottom Command / Stdin Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompactHeight) 44.dp else 52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(KlixSurfaceCardItem)
                .border(
                    width = 1.dp,
                    color = if (isExecuting) {
                        if (isDark) Color(0xFF38BDF8).copy(alpha = 0.6f) else Color(0xFF0284C7).copy(alpha = 0.5f)
                    } else {
                        KlixBorderHairline
                    },
                    shape = RoundedCornerShape(26.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    inputFocusRequester.requestFocus()
                    keyboardController?.show()
                }
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isExecuting) ">" else "$",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = if (isExecuting) {
                    if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                } else {
                    if (isDark) Color(0xFFD5FB66) else Color(0xFF4D7C0F)
                }
            )

            BasicTextField(
                value = inputCommand,
                onValueChange = { updated ->
                    if (updated.endsWith("\n") && updated.length == inputCommand.length + 1) {
                        feedback.mechEnter()
                        submitCurrentInput()
                    } else {
                        val cleaned = updated.replace("\r", "").replace("\n", "")
                        feedback.typeDiff(inputCommand, cleaned)
                        inputCommand = cleaned
                        viewModel.setInputDraft(cleaned, activeTabId)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .focusRequester(inputFocusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown &&
                            (event.key == Key.Enter || event.key == Key.NumPadEnter) &&
                            !event.isShiftPressed
                        ) {
                            feedback.mechEnter()
                            submitCurrentInput()
                            true
                        } else {
                            false
                        }
                    }
                    .padding(horizontal = 4.dp),
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = KlixInkPrimary
                ),
                cursorBrush = SolidColor(if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14)),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    submitCurrentInput()
                }),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (inputCommand.isEmpty()) {
                            Text(
                                text = if (isExecuting) "Enter input..." else "Run a command...",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.5.sp,
                                color = KlixInkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )

            if (isExecuting) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14))
                            .pressEffect(0.92f)
                            .clickable { submitCurrentInput() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send Input",
                            tint = if (isDark) Color(0xFF0C0D14) else Color(0xFFFFFFFF),
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                            .pressEffect(0.92f)
                            .clickable {
                                feedback.toggle(false)
                                viewModel.cancelExecution()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Stop",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                val hasInput = inputCommand.isNotBlank()
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14))
                        .pressEffect(0.92f)
                        .clickable(enabled = hasInput) {
                            if (hasInput) {
                                submitCurrentInput()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Execute",
                        tint = if (isDark) Color(0xFF0C0D14) else Color(0xFFFFFFFF),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
    }

    // Rename Terminal Dialog
    if (showRenameDialog && tabToRename != null) {
        val currentTab = tabToRename!!
        TerminalRenameDialog(
            initialName = currentTab.title,
            onRename = { newName ->
                viewModel.renameTerminal(currentTab.id, newName)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false }
        )
    }
}

@Composable
private fun ShortcutKeycap(
    label: String,
    isHighlight: Boolean,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val bg = if (isHighlight) Color(0xFFD5FB66) else KlixSurfaceCardItem
    val textCol = if (isHighlight) Color(0xFF0C0D14) else KlixInkPrimary

    Box(
        modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(bg)
            .border(1.dp, if (isHighlight) Color(0xFFD5FB66) else KlixBorderHairline, RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .pressEffect(0.92f)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = KlixTypography.codePill,
            fontWeight = FontWeight.Bold,
            color = textCol
        )
    }
}

@Composable
private fun TerminalRenameDialog(
    initialName: String,
    onRename: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var renameInput by remember { mutableStateOf(initialName) }
    val feedback = rememberKlixFeedback()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Rename Terminal",
                style = KlixTypography.sectionHeader,
                color = KlixInkPrimary
            )
        },
        text = {
            OutlinedTextField(
                value = renameInput,
                onValueChange = {
                    feedback.typeDiff(renameInput, it)
                    renameInput = it
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onRename(renameInput.trim().ifEmpty { initialName }) }) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

internal object TerminalTabUiHelper {
    const val NEW_TERMINAL_BUTTON_LABEL = "Terminal"

    fun isCloseable(tabIndex: Int, totalTabs: Int): Boolean =
        totalTabs > 1 && tabIndex in 1 until totalTabs
}
