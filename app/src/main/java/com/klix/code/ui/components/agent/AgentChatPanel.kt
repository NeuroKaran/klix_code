package com.klix.code.ui.components.agent

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import com.klix.code.ui.theme.LocalIsDarkTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Difference
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import com.klix.code.R
import com.klix.code.ui.theme.HeroCardBgColor
import com.klix.code.ui.theme.LilacCardBgColor
import com.klix.code.ui.theme.SoftCardBgColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.klix.code.data.agent.command.SlashCommand
import com.klix.code.data.agent.harness.HarnessStatus
import com.klix.code.data.agent.harness.PendingApproval
import com.klix.code.data.agent.model.DiscoveredModel
import com.klix.code.data.agent.model.ModelDiscoveryRepository
import com.klix.code.data.agent.model.ModelProvider
import com.klix.code.data.agent.model.ProviderSettings
import com.klix.code.data.agent.provider.AttachmentKind
import com.klix.code.data.agent.provider.ChatAttachment
import com.klix.code.data.agent.provider.ChatAttachmentHelper
import com.klix.code.data.agent.provider.ChatMessage
import com.klix.code.data.agent.provider.MessageRole
import com.klix.code.data.agent.session.ChatSession
import com.klix.code.data.agent.session.TaggedFileItem
import com.klix.code.data.agent.tools.ToolCallRequest
import com.klix.code.data.agent.tools.ToolCallResult
import com.klix.code.data.model.FileDiff
import com.klix.code.ui.theme.AccentError
import com.klix.code.ui.theme.AccentPrimary
import com.klix.code.ui.theme.AccentSecondary
import com.klix.code.ui.theme.AccentWarning
import com.klix.code.ui.theme.DarkBg
import com.klix.code.ui.theme.DarkBorder
import com.klix.code.ui.theme.DarkSurface
import com.klix.code.ui.theme.DarkSurfaceVariant
import com.klix.code.ui.theme.DiffAddedText
import com.klix.code.ui.theme.DiffRemovedText
import com.klix.code.ui.theme.TextMuted
import com.klix.code.ui.theme.TextPrimary
import com.klix.code.ui.theme.TextSecondary
import com.klix.code.ui.components.glass.GlassCard
import com.klix.code.ui.components.glass.GlassButton
import com.klix.code.ui.components.glass.GlassBadge
import com.klix.code.ui.components.glass.glassBorder
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.theme.GlassSurfaceColor
import com.klix.code.ui.theme.GlassSurfaceElevatedColor
import com.klix.code.ui.theme.GlassSurfacePillColor
import com.klix.code.ui.theme.LimeBrandColor
import com.klix.code.ui.theme.LimeGlowColor
import com.klix.code.ui.theme.LimeDimColor
import com.klix.code.ui.theme.LimeBorderColor
import com.klix.code.ui.theme.CyanBrandColor
import com.klix.code.ui.theme.CyanGlowColor
import com.klix.code.ui.theme.CyanDimColor
import com.klix.code.ui.theme.CyanBorderColor
import com.klix.code.ui.theme.OnAccentPrimaryColor
import com.klix.code.ui.theme.KlixBgRootGradient
import com.klix.code.ui.theme.KlixSurfaceSheet
import com.klix.code.ui.theme.KlixSurfaceBentoGroup
import com.klix.code.ui.theme.KlixSurfaceCardItem
import com.klix.code.ui.theme.KlixBorderHairline
import com.klix.code.ui.theme.KlixBorderActiveLime
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixPrimaryCtaBg
import com.klix.code.ui.theme.KlixPrimaryCtaText
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.components.KlixPrimaryPillButton
import androidx.compose.material.icons.filled.Bolt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentChatPanel(
    messages: List<ChatMessage>,
    status: HarnessStatus,
    statusMessage: String?,
    pendingApproval: PendingApproval?,
    settings: ProviderSettings,
    totalTokens: Int,
    sessions: List<ChatSession> = emptyList(),
    activeSessionId: String = "",
    availableFiles: List<TaggedFileItem> = emptyList(),
    availableSlashCommands: List<SlashCommand> = emptyList(),
    availableModels: List<DiscoveredModel> = emptyList(),
    pendingAttachments: List<ChatAttachment> = emptyList(),
    isImportingAttachments: Boolean = false,
    attachmentWarning: String? = null,
    onPickPhotosAndVideos: () -> Unit = {},
    onPickFiles: () -> Unit = {},
    onRemoveAttachment: (String) -> Unit = {},
    onDismissAttachmentWarning: () -> Unit = {},
    onSelectModel: (String) -> Unit = {},
    onOpenSlashCommandManager: () -> Unit = {},
    onCreateSession: () -> Unit = {},
    onSwitchSession: (String) -> Unit = {},
    onDeleteSession: (String) -> Unit = {},
    onRenameSession: (String, String) -> Unit = { _, _ -> },
    onSendPrompt: (String) -> Unit,
    onApproveTool: () -> Unit,
    onRejectTool: () -> Unit,
    onAnswerQuestion: (List<String>) -> Unit = {},
    onCancelTask: () -> Unit,
    onRetryLastMessage: () -> Unit = {},
    onClearChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onReviewDiff: (FileDiff) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var promptInput by remember { mutableStateOf(TextFieldValue("")) }
    val listState = rememberLazyListState()

    var showSessionSheet by remember { mutableStateOf(false) }
    var showModelMenu by remember { mutableStateOf(false) }
    var showComposerMenu by remember { mutableStateOf(false) }
    var sessionToRename by remember { mutableStateOf<ChatSession?>(null) }
    var sessionToDelete by remember { mutableStateOf<ChatSession?>(null) }
    var showClearChatDialog by remember { mutableStateOf(false) }
    var renameTitleInput by remember { mutableStateOf("") }
    var previewAttachment by remember { mutableStateOf<ChatAttachment?>(null) }

    val modelsForActiveProvider = remember(availableModels, settings.activeProvider, settings.activeModel) {
        val matching = availableModels.filter { it.provider == settings.activeProvider }
        val base = if (matching.isNotEmpty()) {
            matching
        } else {
            ModelDiscoveryRepository().getDefaultModels(settings.activeProvider)
        }
        if (base.any { it.id == settings.activeModel }) {
            base
        } else {
            listOf(
                DiscoveredModel(
                    id = settings.activeModel,
                    name = settings.activeModel.substringAfterLast('/'),
                    provider = settings.activeProvider
                )
            ) + base
        }
    }

    val activeSession = sessions.find { it.id == activeSessionId } ?: sessions.firstOrNull()
    val isDark = LocalIsDarkTheme.current
    val feedback = rememberKlixFeedback()

    // Auto-scroll on new messages or status changes
    LaunchedEffect(messages.size, status) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Inspect "@" tag autocomplete from cursor position
    val cursor = promptInput.selection.end
    val textBeforeCursor = promptInput.text.take(cursor)
    val lastAtIndex = textBeforeCursor.lastIndexOf('@')
    val isTaggingActive = if (lastAtIndex >= 0) {
        val queryCandidate = textBeforeCursor.substring(lastAtIndex + 1)
        !queryCandidate.contains(' ') && !queryCandidate.contains('\n')
    } else false

    val tagQuery = if (isTaggingActive) textBeforeCursor.substring(lastAtIndex + 1) else ""
    val matchingTaggedItems = if (isTaggingActive) {
        availableFiles.filter {
            it.path.contains(tagQuery, ignoreCase = true) || it.fileName.contains(tagQuery, ignoreCase = true)
        }.take(8)
    } else emptyList()

    // Inspect "/" slash command autocomplete from cursor position
    val lastSlashIndex = textBeforeCursor.lastIndexOf('/')
    val isSlashCommandActive = if (lastSlashIndex >= 0 && !isTaggingActive) {
        val isAtStart = lastSlashIndex == 0 || textBeforeCursor[lastSlashIndex - 1].isWhitespace()
        if (isAtStart) {
            val queryCandidate = textBeforeCursor.substring(lastSlashIndex + 1)
            !queryCandidate.contains(' ') && !queryCandidate.contains('\n')
        } else false
    } else false

    val slashQuery = if (isSlashCommandActive) textBeforeCursor.substring(lastSlashIndex + 1) else ""
    val matchingSlashCommands = if (isSlashCommandActive) {
        availableSlashCommands.filter {
            it.trigger.contains(slashQuery, ignoreCase = true) ||
            it.description.contains(slashQuery, ignoreCase = true)
        }
    } else emptyList()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KlixBgRootGradient)
            .imePadding()
    ) {
        // Auto-close "+" composer menu if typing triggers @ or / autocomplete
        LaunchedEffect(isTaggingActive, isSlashCommandActive) {
            if (isTaggingActive || isSlashCommandActive) {
                showComposerMenu = false
            }
        }

        // Top Header Bar with Gemini-inspired inline model selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Left: Brand Title + Inline Borderless Model Selector ("Klix AI  Model ▾")
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Klix AI",
                    style = KlixTypography.screenTitle.copy(
                        fontSize = 20.sp,
                        lineHeight = 26.sp
                    ),
                    color = KlixInkPrimary,
                    maxLines = 1,
                    softWrap = false
                )

                Box(modifier = Modifier.weight(1f, fill = false)) {
                    val activeModelDisplayName = modelsForActiveProvider
                        .find { it.id == settings.activeModel }
                        ?.displayName
                        ?: settings.activeModel.substringAfterLast('/')

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .pressEffect(0.96f)
                            .clickable {
                                feedback.softTap()
                                showModelMenu = true
                            }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = activeModelDisplayName,
                            style = KlixTypography.bodyPrimary.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = KlixInkSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Choose Model",
                            tint = KlixInkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showModelMenu,
                        onDismissRequest = { showModelMenu = false },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = KlixSurfaceCardItem,
                        tonalElevation = 0.dp,
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .widthIn(min = 230.dp, max = 300.dp)
                            .heightIn(max = 360.dp)
                            .border(1.dp, KlixBorderHairline, RoundedCornerShape(18.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = settings.activeProvider.displayName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (totalTokens > 0) {
                                Text(
                                    text = "$totalTokens tok",
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = TextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        HorizontalDivider(color = KlixBorderHairline)

                        modelsForActiveProvider.forEach { model ->
                            val isSelected = model.id == settings.activeModel
                            val shortId = model.id.substringAfterLast('/')
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = model.displayName,
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) CyanBrandColor else KlixInkPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (!model.displayName.equals(shortId, ignoreCase = true)) {
                                                Text(
                                                    text = shortId,
                                                    fontSize = 10.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = TextMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = CyanBrandColor,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    feedback.navTab()
                                    showModelMenu = false
                                    onSelectModel(model.id)
                                }
                            )
                        }

                        HorizontalDivider(color = KlixBorderHairline)
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = null,
                                        tint = KlixInkSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Provider & API Settings",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = KlixInkSecondary
                                    )
                                }
                            },
                            onClick = {
                                showModelMenu = false
                                onOpenSettings()
                            }
                        )
                    }
                }
            }

            // Right: Session Selector Capsule Pill "Chat 1 ▾" + Quick Actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Session Selector Capsule Pill "Chat 1 ▾"
                Box(
                    modifier = Modifier
                        .widthIn(max = 112.dp)
                        .clip(CircleShape)
                        .background(KlixSurfaceCardItem)
                        .border(1.dp, KlixBorderHairline, CircleShape)
                        .pressEffect(0.95f)
                        .clickable {
                            feedback.sheetOpen()
                            showSessionSheet = true
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = activeSession?.title ?: "Chat 1",
                            style = KlixTypography.bodySecondary,
                            fontWeight = FontWeight.Bold,
                            color = KlixInkPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Switch Chat",
                            tint = KlixInkSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearChatDialog = true },
                        modifier = Modifier.size(30.dp).pressEffect(0.9f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Clear Conversation",
                            tint = AccentError,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                IconButton(onClick = onClose, modifier = Modifier.size(30.dp).pressEffect(0.9f)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = KlixInkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Messages Stream Container
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty()) {
                EmptyAgentState(
                    onSelectSuggestion = { suggestion ->
                        feedback.softTap()
                        promptInput = TextFieldValue(
                            text = suggestion,
                            selection = TextRange(suggestion.length)
                        )
                    }
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        ChatMessageItem(
                            message = msg,
                            activeModel = settings.activeModel,
                            onReviewDiff = onReviewDiff,
                            onPreviewAttachment = { previewAttachment = it }
                        )
                    }

                    // Pending Approval Card
                    if (pendingApproval != null) {
                        item {
                            PendingApprovalCard(
                                pending = pendingApproval,
                                onApprove = onApproveTool,
                                onReject = onRejectTool,
                                onReviewDiff = onReviewDiff,
                                onAnswerQuestion = onAnswerQuestion
                            )
                        }
                    }

                    // Status Indicator
                    if (status == HarnessStatus.THINKING || status == HarnessStatus.EXECUTING_TOOL) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(DarkSurfaceVariant)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.2.dp,
                                    color = AccentPrimary
                                )
                                Text(
                                    text = statusMessage ?: "Processing...",
                                    fontSize = 12.5.sp,
                                    color = TextSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Error Status with Retry Button
                    if (status == HarnessStatus.ERROR) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(AccentError.copy(alpha = 0.1f))
                                    .border(0.5.dp, AccentError.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f, fill = false),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = AccentError,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = statusMessage ?: "Error",
                                        fontSize = 12.5.sp,
                                        color = AccentError,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                TextButton(
                                    onClick = onRetryLastMessage,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        tint = AccentError,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Retry",
                                        fontSize = 12.sp,
                                        color = AccentError,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tag Autocomplete Popup (Displays above text input when typing "@")
        AnimatedVisibility(
            visible = isTaggingActive && matchingTaggedItems.isNotEmpty(),
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                color = DarkSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AlternateEmail,
                                contentDescription = null,
                                tint = AccentPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "PROJECT FILES & FOLDERS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMuted,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Text(
                            text = "${matchingTaggedItems.size} match${if (matchingTaggedItems.size > 1) "es" else ""}",
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }

                    HorizontalDivider(color = DarkBorder, modifier = Modifier.padding(vertical = 4.dp))

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 200.dp)
                    ) {
                        items(matchingTaggedItems) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        feedback.keyTick()
                                        // Replace the current @query with @item.path
                                        val before = textBeforeCursor.substring(0, lastAtIndex)
                                        val after = promptInput.text.substring(cursor)
                                        val insertion = "@${item.path} "
                                        val newText = before + insertion + after
                                        val newCursor = before.length + insertion.length
                                        promptInput = TextFieldValue(
                                            text = newText,
                                            selection = TextRange(newCursor)
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (item.isDirectory) Icons.Default.Folder else Icons.AutoMirrored.Filled.InsertDriveFile,
                                    contentDescription = null,
                                    tint = if (item.isDirectory) AccentWarning else AccentPrimary,
                                    modifier = Modifier.size(16.dp)
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.fileName,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary
                                    )
                                    if (item.parentPath.isNotBlank()) {
                                        Text(
                                            text = item.parentPath,
                                            fontSize = 10.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (item.isDirectory) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(DarkSurfaceVariant)
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "DIR",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AccentWarning
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Slash Command Autocomplete Popup (Displays above text input when typing "/")
        AnimatedVisibility(
            visible = isSlashCommandActive && matchingSlashCommands.isNotEmpty(),
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                color = DarkSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, DarkBorder),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_icon_terminal_prompt),
                                contentDescription = null,
                                tint = AccentPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "SLASH COMMANDS",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMuted,
                                letterSpacing = 0.8.sp
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${matchingSlashCommands.size} match${if (matchingSlashCommands.size > 1) "es" else ""}",
                                fontSize = 10.sp,
                                color = TextMuted
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(DarkSurfaceVariant)
                                    .clickable { onOpenSlashCommandManager() }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "+ Custom",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AccentPrimary
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = DarkBorder, modifier = Modifier.padding(vertical = 4.dp))

                    LazyColumn(
                        modifier = Modifier.heightIn(max = 220.dp)
                    ) {
                        items(matchingSlashCommands) { cmd ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        feedback.keyTick()
                                        // Replace current /query with /command
                                        val before = textBeforeCursor.substring(0, lastSlashIndex)
                                        val after = promptInput.text.substring(cursor)
                                        val insertion = "/${cmd.trigger} "
                                        val newText = before + insertion + after
                                        val newCursor = before.length + insertion.length
                                        promptInput = TextFieldValue(
                                            text = newText,
                                            selection = TextRange(newCursor)
                                        )
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (cmd.isBuiltIn) DarkSurfaceVariant else Color(0xFF2A2040))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "/${cmd.trigger}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (cmd.isBuiltIn) AccentPrimary else Color(0xFFA78BFA)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cmd.description,
                                        fontSize = 12.sp,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (!cmd.isBuiltIn) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color(0xFF2A2040))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "CUSTOM",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFA78BFA)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!attachmentWarning.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AccentError.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = null,
                    tint = AccentError,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = attachmentWarning,
                    style = KlixTypography.caption,
                    color = AccentError,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismissAttachmentWarning,
                    modifier = Modifier.size(22.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss warning",
                        tint = AccentError,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Bottom Floating Pill Composer Dock
        var isComposerExpanded by remember { mutableStateOf(false) }
        var composerWidthPx by remember { mutableIntStateOf(0) }
        val density = LocalDensity.current

        LaunchedEffect(promptInput.text) {
            if (promptInput.text.isEmpty()) {
                isComposerExpanded = false
            } else if (promptInput.text.contains('\n')) {
                isComposerExpanded = true
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .animateContentSize(animationSpec = tween(durationMillis = 180))
                    .clip(RoundedCornerShape(28.dp))
                    .background(KlixSurfaceCardItem)
                    .border(1.dp, KlixBorderHairline, RoundedCornerShape(28.dp))
                    .padding(horizontal = 8.dp, vertical = 9.dp)
            ) {
                if (pendingAttachments.isNotEmpty() || isImportingAttachments) {
                    PendingAttachmentsStrip(
                        attachments = pendingAttachments,
                        isImporting = isImportingAttachments,
                        onRemove = onRemoveAttachment,
                        onPreview = { previewAttachment = it }
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .onSizeChanged { composerWidthPx = it.width }
                ) {
                BasicTextField(
                    value = promptInput,
                    onValueChange = {
                        feedback.typeDiff(promptInput.text, it.text)
                        promptInput = it
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(if (isComposerExpanded) Alignment.TopStart else Alignment.CenterStart)
                        .padding(
                            start = if (isComposerExpanded) 10.dp else 44.dp,
                            end = if (isComposerExpanded) 10.dp else 46.dp,
                            top = if (isComposerExpanded) 6.dp else 0.dp,
                            bottom = if (isComposerExpanded) 48.dp else 0.dp
                        ),
                    singleLine = false,
                    maxLines = 6,
                    textStyle = KlixTypography.bodyPrimary.copy(color = KlixInkPrimary),
                    cursorBrush = SolidColor(if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14)),
                    onTextLayout = { result ->
                        if (!isComposerExpanded && (result.lineCount > 1 || promptInput.text.contains('\n'))) {
                            isComposerExpanded = true
                        } else if (isComposerExpanded && result.lineCount == 1 && !promptInput.text.contains('\n')) {
                            val singleLineMaxWidth = (composerWidthPx - with(density) { (44.dp + 46.dp).toPx() }).coerceAtLeast(0f)
                            if (result.getLineRight(0) <= singleLineMaxWidth - with(density) { 12.dp.toPx() }) {
                                isComposerExpanded = false
                            }
                        }
                    },
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (promptInput.text.isEmpty()) {
                                Text(
                                    text = if (pendingAttachments.isNotEmpty()) {
                                        "Add a message or send..."
                                    } else {
                                        "Ask Klix or type / ..."
                                    },
                                    style = KlixTypography.bodyPrimary,
                                    color = KlixInkSecondary,
                                    maxLines = 1
                                )
                            }
                            innerTextField()
                        }
                    }
                )

                // "+" Toggle Button (rotates 45° into "×" when Slash/Tag/Upload menu is visible)
                val plusIconRotation by animateFloatAsState(
                    targetValue = if (showComposerMenu) 45f else 0f,
                    animationSpec = tween(durationMillis = 180),
                    label = "composerPlusRotation"
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 1.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (showComposerMenu) {
                                if (isDark) Color(0xFF22293D) else Color(0xFFE2EDF7)
                            } else {
                                Color.Transparent
                            }
                        )
                        .pressEffect(0.92f)
                        .clickable {
                            feedback.softTap()
                            showComposerMenu = !showComposerMenu
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = if (showComposerMenu) "Close options" else "Open upload, command and file options",
                        tint = if (showComposerMenu) KlixInkPrimary else KlixInkSecondary,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { rotationZ = plusIconRotation }
                    )
                }

                val isRunning = status == HarnessStatus.THINKING || status == HarnessStatus.EXECUTING_TOOL
                if (isRunning) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AccentError)
                            .pressEffect(0.92f)
                            .clickable(onClick = onCancelTask),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Stop",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    val hasInput = promptInput.text.isNotBlank() || pendingAttachments.isNotEmpty()
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (hasInput) {
                                    if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14)
                                } else {
                                    if (isDark) Color(0xFF2C344E) else Color(0xFFDCE4EE)
                                }
                            )
                            .pressEffect(0.92f)
                            .clickable(enabled = hasInput) {
                                if (hasInput) {
                                    feedback.agentSend()
                                    onSendPrompt(promptInput.text.trim())
                                    promptInput = TextFieldValue("")
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = if (hasInput) {
                                if (isDark) Color(0xFF0C0D14) else Color(0xFFFFFFFF)
                            } else {
                                KlixInkSecondary.copy(alpha = 0.55f)
                            },
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                }
            }
        }
    }

    previewAttachment?.let { attachment ->
        AttachmentPreviewDialog(
            attachment = attachment,
            onDismiss = { previewAttachment = null }
        )
    }

    // "+" Composer Action Sheet (Photos, Files, Slash, Tag)
    if (showComposerMenu) {
        val composerSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showComposerMenu = false },
            sheetState = composerSheetState,
            containerColor = KlixSurfaceSheet,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 12.dp, bottom = 16.dp)
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(KlixInkSecondary.copy(alpha = 0.35f))
                )
            }
        ) {
            val tileBg = if (isDark) KlixSurfaceCardItem else KlixSurfaceBentoGroup
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ComposerActionTile(
                    label = "Photos",
                    tileBg = tileBg,
                    onClick = {
                        feedback.keyTick()
                        showComposerMenu = false
                        onPickPhotosAndVideos()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = "Photos & Videos",
                        tint = KlixInkPrimary,
                        modifier = Modifier.size(23.dp)
                    )
                }

                ComposerActionTile(
                    label = "Files",
                    tileBg = tileBg,
                    onClick = {
                        feedback.keyTick()
                        showComposerMenu = false
                        onPickFiles()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.UploadFile,
                        contentDescription = "Upload Files",
                        tint = KlixInkPrimary,
                        modifier = Modifier.size(23.dp)
                    )
                }

                ComposerActionTile(
                    label = "Slash",
                    tileBg = tileBg,
                    onClick = {
                        feedback.keyTick()
                        val currentText = promptInput.text
                        val sel = promptInput.selection.end
                        val before = currentText.take(sel)
                        val after = currentText.drop(sel)
                        val needSpace = before.isNotEmpty() && !before.endsWith(" ")
                        val insert = if (needSpace) " /" else "/"
                        val newText = before + insert + after
                        val newSel = sel + insert.length
                        promptInput = TextFieldValue(text = newText, selection = TextRange(newSel))
                        showComposerMenu = false
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "/",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = KlixInkPrimary
                    )
                }

                ComposerActionTile(
                    label = "Tag",
                    tileBg = tileBg,
                    onClick = {
                        feedback.keyTick()
                        val currentText = promptInput.text
                        val sel = promptInput.selection.end
                        val before = currentText.take(sel)
                        val after = currentText.drop(sel)
                        val needSpace = before.isNotEmpty() && !before.endsWith(" ")
                        val insert = if (needSpace) " @" else "@"
                        val newText = before + insert + after
                        val newSel = sel + insert.length
                        promptInput = TextFieldValue(text = newText, selection = TextRange(newSel))
                        showComposerMenu = false
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.AlternateEmail,
                        contentDescription = "Tag files & folders",
                        tint = KlixInkPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }

    // Chat History / Sessions Modal Bottom Sheet
    // Chat History / Sessions Modal Bottom Sheet (Screen 9: Chat History & Klix AI Sessions)
    if (showSessionSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSessionSheet = false },
            sheetState = sheetState,
            containerColor = Color.Transparent,
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.88f)
                    .background(KlixBgRootGradient)
            ) {
                // Top Header Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.mascot_waving),
                        contentDescription = "Klix Bot Waving",
                        modifier = Modifier.size(68.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Klix AI Sessions",
                            style = KlixTypography.sheetHeader,
                            fontWeight = FontWeight.ExtraBold,
                            color = KlixInkPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Pill chip [Chat Bubble] 3 Chats
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isDark) Color(0xFF22293D) else Color(0xFFE2EDF7))
                                    .border(1.dp, KlixBorderHairline, CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChatBubbleOutline,
                                        contentDescription = null,
                                        tint = if (isDark) Color(0xFFD5FB66) else Color(0xFF4D7C0F),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "${sessions.size} Chat${if (sessions.size == 1) "" else "s"}",
                                        style = KlixTypography.codePill,
                                        color = KlixInkPrimary
                                    )
                                }
                            }
                            // Pill chip [Bolt] 50K Auto-Compacted
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (isDark) Color(0xFF22293D) else Color(0xFFE2EDF7))
                                    .border(1.dp, KlixBorderHairline, CircleShape)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = Color(0xFFFF9800),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "50K Auto-Compacted",
                                        style = KlixTypography.codePill,
                                        color = KlixInkPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Elevated Sheet (RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = KlixSurfaceSheet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .border(1.dp, KlixBorderHairline, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Centered drag handle
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 4.dp)
                                    .clip(CircleShape)
                                    .background(if (isDark) Color(0xFF333D55) else Color(0xFFCBD5E1))
                            )
                        }

                        // Sheet Header Row: "Chat History" on left, "ACTIVE" on right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Chat History",
                                style = KlixTypography.sheetHeader,
                                color = KlixInkPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color(0xFFD5FB66))
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "ACTIVE",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp,
                                    color = Color(0xFF0C0D14),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Stacked Session Cards
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (sessions.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No previous chats found",
                                        style = KlixTypography.bodySecondary,
                                        color = KlixInkSecondary
                                    )
                                }
                            } else {
                                sessions.forEachIndexed { index, s ->
                                    val langLogoRes = when {
                                        s.title.contains("python", ignoreCase = true) || s.title.endsWith(".py") -> R.drawable.ic_logo_python
                                        s.title.contains("kotlin", ignoreCase = true) || s.title.endsWith(".kt") -> R.drawable.ic_logo_kotlin
                                        s.title.contains("node", ignoreCase = true) || s.title.endsWith(".js") || s.title.endsWith(".ts") -> R.drawable.ic_logo_nodejs
                                        index % 3 == 0 -> R.drawable.ic_logo_python
                                        index % 3 == 1 -> R.drawable.ic_logo_kotlin
                                        else -> R.drawable.ic_logo_nodejs
                                    }
                                    val modelLogoRes = when {
                                        index % 3 == 0 -> R.drawable.ic_logo_gemini
                                        index % 3 == 1 -> R.drawable.ic_logo_claude
                                        else -> R.drawable.ic_logo_openai
                                    }
                                    val subtitle = if (s.previewText.isNotBlank()) s.previewText else "Chat Session"
                                    val isHighlighted = (s.id == activeSessionId)

                                    SessionHistoryCard(
                                        title = s.title,
                                        subtitle = subtitle,
                                        langLogoRes = langLogoRes,
                                        modelLogoRes = modelLogoRes,
                                        isHighlighted = isHighlighted,
                                        isActive = (s.id == activeSessionId),
                                        onClick = {
                                            feedback.navTab()
                                            onSwitchSession(s.id)
                                            showSessionSheet = false
                                        },
                                        onRename = {
                                            sessionToRename = s
                                            renameTitleInput = s.title
                                        },
                                        onDelete = {
                                            sessionToDelete = s
                                        }
                                    )
                                }
                            }
                        }

                        // Bottom CTA: + Start New Chat
                        KlixPrimaryPillButton(
                            text = "+ Start New Chat",
                            onClick = {
                                onCreateSession()
                                showSessionSheet = false
                            }
                        )
                    }
                }
            }
        }
    }

    // Rename Session Dialog
    sessionToRename?.let { session ->
        AlertDialog(
            onDismissRequest = { sessionToRename = null },
            title = { Text("Rename Chat", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = renameTitleInput,
                    onValueChange = {
                        feedback.typeDiff(renameTitleInput, it)
                        renameTitleInput = it
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedBorderColor = AccentPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (renameTitleInput.isNotBlank()) {
                            onRenameSession(session.id, renameTitleInput.trim())
                        }
                        sessionToRename = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
                ) {
                    Text("Rename")
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToRename = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = DarkSurface
        )
    }

    // Delete Session Confirmation Dialog
    sessionToDelete?.let { session ->
        AlertDialog(
            onDismissRequest = { sessionToDelete = null },
            title = {
                Text(
                    text = "Delete Chat?",
                    style = KlixTypography.sectionHeader,
                    color = AccentError,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete \"${session.title}\"? This will permanently remove its message history and cannot be undone.",
                    style = KlixTypography.bodySecondary,
                    color = KlixInkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSession(session.id)
                        sessionToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentError),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToDelete = null }) {
                    Text("Cancel", color = KlixInkSecondary)
                }
            },
            containerColor = KlixSurfaceSheet,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // Clear Chat Confirmation Dialog
    if (showClearChatDialog) {
        AlertDialog(
            onDismissRequest = { showClearChatDialog = false },
            title = {
                Text(
                    text = "Clear Conversation?",
                    style = KlixTypography.sectionHeader,
                    color = AccentError,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to clear all messages in this conversation? This action cannot be undone.",
                    style = KlixTypography.bodySecondary,
                    color = KlixInkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearChat()
                        showClearChatDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentError),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Clear", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatDialog = false }) {
                    Text("Cancel", color = KlixInkSecondary)
                }
            },
            containerColor = KlixSurfaceSheet,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

@Composable
private fun EmptyAgentState(
    onSelectSuggestion: (String) -> Unit
) {
    val actionItems = listOf(
        Triple(R.drawable.ic_icon_layers, "Summarize workspace architecture", "Summarize workspace architecture"),
        Triple(R.drawable.ic_icon_search_code, "Find all TODOs & unfinished items", "Find all TODOs & unfinished items"),
        Triple(R.drawable.ic_icon_test_tube, "Write unit tests for this project", "Write unit tests for this project"),
        Triple(R.drawable.ic_icon_shield_check, "Check for crashes or edge cases", "Check for crashes or edge cases")
    )

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = viewportHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(0.85f))

            // Centered Gemini-inspired Hero Greeting
            Image(
                painter = painterResource(id = R.drawable.klix_logo),
                contentDescription = "Klix AI",
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "What shall we do?",
                style = KlixTypography.sheetHeader.copy(
                    fontSize = 26.sp,
                    lineHeight = 32.sp,
                    letterSpacing = (-0.4).sp
                ),
                fontWeight = FontWeight.Bold,
                color = KlixInkPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(28.dp))
            Spacer(modifier = Modifier.weight(0.45f))

            // Clean borderless icon + prompt rows inspired by Gemini's starter prompts
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                actionItems.forEach { (iconRes, label, prompt) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .pressEffect(0.97f)
                            .clickable { onSelectSuggestion(prompt) }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = null,
                            tint = KlixInkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = label,
                            style = KlixTypography.bodyPrimary.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = KlixInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ChatMessageItem(
    message: ChatMessage,
    activeModel: String,
    onReviewDiff: (FileDiff) -> Unit,
    onPreviewAttachment: (ChatAttachment) -> Unit = {}
) {
    val isUser = message.role == MessageRole.USER
    val clipboardManager = LocalClipboardManager.current
    var isMessageCopied by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        // Assistant Message Header
        if (!isUser) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.klix_logo),
                        contentDescription = "Klix Mascot",
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                    )

                    Text(
                        text = "Klix AI",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(DarkSurfaceVariant)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = activeModel.substringAfterLast('/'),
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextMuted,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Copy Response Button
                if (message.content.isNotBlank()) {
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(message.content))
                            isMessageCopied = true
                            scope.launch {
                                delay(2000)
                                isMessageCopied = false
                            }
                        },
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(
                            imageVector = if (isMessageCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                            contentDescription = "Copy Response",
                            tint = if (isMessageCopied) Color(0xFF10B981) else TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }

        // Reasoning / Thinking card (Expandable)
        if (!isUser && !message.thought.isNullOrBlank()) {
            ReasoningCard(thought = message.thought)
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Message Content Body
        if (message.content.isNotBlank() || (isUser && message.attachments.isNotEmpty())) {
            if (isUser) {
                // User Message Bubble
                Column(horizontalAlignment = Alignment.End) {
                    if (!message.command.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(bottom = 4.dp, end = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(LimeDimColor)
                                    .border(0.5.dp, LimeBorderColor, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = message.command,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = AccentPrimary
                                )
                            }
                        }
                    }

                    if (message.attachments.isNotEmpty()) {
                        MessageAttachmentsGrid(
                            attachments = message.attachments,
                            onPreview = onPreviewAttachment,
                            modifier = Modifier.padding(bottom = if (message.content.isNotBlank()) 6.dp else 0.dp)
                        )
                    }

                    if (message.content.isNotBlank()) {
                        val userBubbleShape = RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = 18.dp,
                            bottomEnd = 4.dp
                        )
                        Box(
                            modifier = Modifier
                                .clip(userBubbleShape)
                                .background(CyanDimColor)
                                .glassBorder(userBubbleShape, strokeWidth = 1.dp, highlightAlpha = 0.35f, midAlpha = 0.12f)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = buildMarkdownAnnotatedString(message.content, TextPrimary),
                                fontSize = 14.sp,
                                color = TextPrimary,
                                lineHeight = 21.sp
                            )
                        }
                    }
                }
            } else {
                // Assistant Message with rich typography & syntax highlighted code blocks
                val assistantShape = RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp
                )
                Surface(
                    shape = assistantShape,
                    color = GlassSurfaceElevatedColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassBorder(assistantShape, strokeWidth = 1.dp, highlightAlpha = 0.25f, midAlpha = 0.08f)
                ) {
                    MarkdownMessageView(
                        content = message.content,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Tool calls rendered inside assistant messages
        message.toolCalls.forEach { tc ->
            Spacer(modifier = Modifier.height(6.dp))
            ToolCallCard(toolCall = tc, onReviewDiff = onReviewDiff)
        }

        // Tool results returned
        message.toolResults.forEach { res ->
            Spacer(modifier = Modifier.height(6.dp))
            ToolResultCard(result = res, onReviewDiff = onReviewDiff)
        }
    }
}

@Composable
private fun ReasoningCard(thought: String) {
    var isExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = DarkSurface,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, DarkBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SmartToy,
                        contentDescription = null,
                        tint = AccentSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Reasoning Process",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextSecondary
                    )
                    Text(
                        text = "(${thought.length} chars)",
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TextMuted
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        text = thought.trim(),
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TextMuted,
                        lineHeight = 16.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .background(DarkBg)
                            .padding(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolCallCard(
    toolCall: ToolCallRequest,
    onReviewDiff: (FileDiff) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = DarkSurfaceVariant,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, DarkBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val icon = getToolIcon(toolCall.name)
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = AccentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = toolCall.name.removePrefix("default_api:"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = TextPrimary
                    )
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Expand",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = "Arguments:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                    Text(
                        text = toolCall.rawArguments,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TextPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkBg)
                            .padding(6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolResultCard(
    result: ToolCallResult,
    onReviewDiff: (FileDiff) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var isExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = DarkSurface,
        border = androidx.compose.foundation.BorderStroke(
            0.5.dp,
            if (result.isSuccess) CyanBorderColor else (if (isDark) Color(0xFF7F1D1D) else Color(0xFFFCA5A5))
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (result.isSuccess) Icons.Default.Check else Icons.Default.Close,
                        contentDescription = null,
                        tint = if (result.isSuccess) AccentSecondary else AccentError,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${result.name.removePrefix("default_api:")} result",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }

                // If diff is attached, show review button
                if (result.proposedDiff != null) {
                    val diff = result.proposedDiff
                    Button(
                        onClick = { onReviewDiff(diff) },
                        colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary),
                        modifier = Modifier.height(28.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Difference,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "+${diff.additionsCount} / -${diff.deletionsCount}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    IconButton(
                        onClick = { isExpanded = !isExpanded },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (result.proposedDiff == null || isExpanded) {
                AnimatedVisibility(visible = isExpanded) {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Text(
                            text = if (result.isSuccess) result.output else (result.error ?: "Error"),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = if (result.isSuccess) TextPrimary else AccentError,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .background(DarkBg)
                                .padding(6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingApprovalCard(
    pending: PendingApproval,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onReviewDiff: (FileDiff) -> Unit,
    onAnswerQuestion: ((List<String>) -> Unit)? = null
) {
    val isQuestion = !pending.questionOptions.isNullOrEmpty()
    val selectedOptions = remember(pending.toolCall.id) {
        val initial = if (isQuestion && !pending.questionOptions.isNullOrEmpty()) {
            listOf(pending.questionOptions.first())
        } else {
            emptyList()
        }
        androidx.compose.runtime.mutableStateListOf<String>().apply { addAll(initial) }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassSurfaceElevatedColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (isQuestion) CyanBorderColor else LimeBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .glassBorder(RoundedCornerShape(18.dp), strokeWidth = 1.dp, highlightAlpha = 0.35f, midAlpha = 0.12f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isQuestion) Icons.Default.ChatBubbleOutline else Icons.Default.Tune,
                    contentDescription = null,
                    tint = if (isQuestion) CyanBrandColor else LimeBrandColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isQuestion) "REQUIREMENTS CLARIFICATION" else "ACTION APPROVAL REQUIRED",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = if (isQuestion) CyanBrandColor else LimeBrandColor
                )
            }

            Text(
                text = pending.promptMessage,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )

            // If question options available, render interactive options list
            if (isQuestion) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (pending.allowMultiple) "Select one or more options:" else "Select an option:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextMuted
                    )
                    pending.questionOptions.forEachIndexed { idx, opt ->
                        val isSelected = selectedOptions.contains(opt)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) CyanDimColor else DarkBg)
                                .border(
                                    width = if (isSelected) 1.dp else 0.5.dp,
                                    color = if (isSelected) CyanBrandColor else DarkBorder,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    if (pending.allowMultiple) {
                                        if (isSelected) {
                                            selectedOptions.remove(opt)
                                        } else {
                                            selectedOptions.add(opt)
                                        }
                                    } else {
                                        selectedOptions.clear()
                                        selectedOptions.add(opt)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) CyanBrandColor else Color.Transparent)
                                        .border(1.5.dp, if (isSelected) CyanBrandColor else TextMuted, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                             imageVector = Icons.Default.Check,
                                             contentDescription = null,
                                             tint = OnAccentPrimaryColor,
                                             modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${idx + 1}. $opt",
                                    fontSize = 12.sp,
                                    color = if (isSelected) TextPrimary else TextSecondary,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            // If diff available, offer Review button
            if (pending.diff != null) {
                val diff = pending.diff
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(DarkBg)
                        .clickable { onReviewDiff(diff) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Difference,
                            contentDescription = null,
                            tint = CyanBrandColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = diff.filePath,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = TextPrimary
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "+${diff.additionsCount}",
                            fontSize = 11.sp,
                            color = DiffAddedText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "-${diff.deletionsCount}",
                            fontSize = 11.sp,
                            color = DiffRemovedText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    modifier = Modifier.weight(1f).pressEffect(0.95f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentError),
                    shape = CircleShape
                ) {
                    Text(if (isQuestion) "Decline" else "Deny", fontSize = 12.sp)
                }

                Button(
                    onClick = {
                        if (isQuestion) {
                            if (onAnswerQuestion != null) {
                                onAnswerQuestion(selectedOptions.toList())
                            } else {
                                onApprove()
                            }
                        } else {
                            onApprove()
                        }
                    },
                    modifier = Modifier.weight(1f).pressEffect(0.95f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isQuestion) CyanBrandColor else LimeBrandColor,
                        contentColor = OnAccentPrimaryColor
                    ),
                    shape = CircleShape,
                    enabled = !isQuestion || selectedOptions.isNotEmpty()
                ) {
                    Text(
                        text = if (isQuestion) "Confirm Option" else "Approve & Run",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun getToolIcon(name: String): ImageVector {
    val clean = name.removePrefix("default_api:")
    return when (clean) {
        "run_command" -> Icons.Default.Terminal
        "search_files" -> Icons.Default.Search
        "list_dir" -> Icons.Default.Folder
        "write_file", "edit_file", "multi_replace_file_content" -> Icons.Default.Difference
        "ask_question" -> Icons.Default.ChatBubbleOutline
        else -> Icons.Default.Tune
    }
}

private fun formatRelativeTime(timestamp: Long): String {
    val diff = System.currentTimeMillis() - timestamp
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> "${days / 7}w ago"
    }
}

@Composable
private fun SessionHistoryCard(
    title: String,
    subtitle: String,
    langLogoRes: Int,
    modelLogoRes: Int,
    isHighlighted: Boolean,
    isActive: Boolean = false,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isHighlighted) {
        if (isDark) Color(0xFF26233B) else Color(0xFFEBE6F8)
    } else {
        KlixSurfaceCardItem
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(1.dp, if (isHighlighted) Color(0xFFB594EB) else KlixBorderHairline, RoundedCornerShape(20.dp))
            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Main Clickable Area to switch chat
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onClick)
                .padding(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = KlixTypography.cardTitle,
                    color = KlixInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isActive) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFD5FB66))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "ACTIVE",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0C0D14),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Image(
                    painter = painterResource(id = langLogoRes),
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = subtitle,
                    style = KlixTypography.bodySecondary,
                    color = KlixInkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Action Buttons Row (Model Logo, Rename, Delete)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Image(
                painter = painterResource(id = modelLogoRes),
                contentDescription = null,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(20.dp)
            )

            IconButton(
                onClick = onRename,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Rename Chat",
                    tint = KlixInkSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete Chat",
                    tint = AccentError,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}


@Composable
private fun rememberAttachmentThumbnail(
    attachment: ChatAttachment,
    maxSizePx: Int = 384
): ImageBitmap? {
    val thumb by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = attachment.id,
        key2 = attachment.localPath,
        key3 = maxSizePx
    ) {
        value = withContext(Dispatchers.IO) {
            val path = attachment.localPath ?: return@withContext null
            when (attachment.kind) {
                AttachmentKind.IMAGE -> ChatAttachmentHelper.decodeImageThumbnail(path, maxSizePx)?.asImageBitmap()
                AttachmentKind.VIDEO -> ChatAttachmentHelper.decodeVideoThumbnail(path)?.asImageBitmap()
                AttachmentKind.FILE -> null
            }
        }
    }
    return thumb
}

private fun attachmentIconFor(attachment: ChatAttachment): ImageVector {
    return when (attachment.kind) {
        AttachmentKind.IMAGE -> Icons.Default.Image
        AttachmentKind.VIDEO -> Icons.Default.Videocam
        AttachmentKind.FILE -> {
            val ext = attachment.displayName.substringAfterLast('.', "").lowercase()
            when {
                attachment.mimeType.equals("application/pdf", ignoreCase = true) || ext == "pdf" ->
                    Icons.Default.PictureAsPdf
                ext in setOf("kt", "kts", "java", "py", "js", "ts", "tsx", "jsx", "json", "xml", "html", "css", "c", "cpp", "rs", "go", "sh", "sql") ->
                    Icons.Default.Code
                ext in setOf("txt", "md", "log", "csv") ->
                    Icons.Default.Description
                else -> Icons.AutoMirrored.Filled.InsertDriveFile
            }
        }
    }
}

@Composable
private fun PendingAttachmentsStrip(
    attachments: List<ChatAttachment>,
    isImporting: Boolean,
    onRemove: (String) -> Unit,
    onPreview: (ChatAttachment) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(attachments, key = { it.id }) { attachment ->
            PendingAttachmentChip(
                attachment = attachment,
                isDark = isDark,
                onRemove = { onRemove(attachment.id) },
                onClick = { onPreview(attachment) }
            )
        }

        if (isImporting) {
            item(key = "importing_indicator") {
                Row(
                    modifier = Modifier
                        .height(58.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isDark) Color(0xFF1B2030) else Color(0xFFE7EEF5))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = CyanBrandColor
                    )
                    Text(
                        text = "Loading...",
                        style = KlixTypography.caption,
                        color = KlixInkSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun PendingAttachmentChip(
    attachment: ChatAttachment,
    isDark: Boolean,
    onRemove: () -> Unit,
    onClick: () -> Unit
) {
    val thumb = rememberAttachmentThumbnail(attachment)

    Box(
        modifier = Modifier
            .height(62.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        when (attachment.kind) {
            AttachmentKind.IMAGE, AttachmentKind.VIDEO -> {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isDark) Color(0xFF1B2030) else Color(0xFFE7EEF5)),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumb != null) {
                        Image(
                            bitmap = thumb,
                            contentDescription = attachment.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = attachmentIconFor(attachment),
                            contentDescription = attachment.displayName,
                            tint = KlixInkSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    if (attachment.kind == AttachmentKind.VIDEO) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xB30C0D14)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Video",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        attachment.durationMs?.let { dur ->
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xB30C0D14))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = ChatAttachmentHelper.formatDuration(dur),
                                    fontSize = 8.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
            AttachmentKind.FILE -> {
                Row(
                    modifier = Modifier
                        .height(62.dp)
                        .widthIn(min = 128.dp, max = 190.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isDark) Color(0xFF1B2030) else Color(0xFFE7EEF5))
                        .padding(start = 10.dp, end = 26.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF23293D) else Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = attachmentIconFor(attachment),
                            contentDescription = null,
                            tint = if (isDark) Color(0xFFD5FB66) else Color(0xFF4D7C0F),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = attachment.displayName,
                            style = KlixTypography.caption,
                            fontWeight = FontWeight.SemiBold,
                            color = KlixInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = ChatAttachmentHelper.formatFileSize(attachment.sizeBytes),
                            style = KlixTypography.caption,
                            fontSize = 10.sp,
                            color = KlixInkSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Remove badge
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(Color(0xCC0C0D14))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Remove ${attachment.displayName}",
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MessageAttachmentsGrid(
    attachments: List<ChatAttachment>,
    onPreview: (ChatAttachment) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val mediaAttachments = attachments.filter { it.kind == AttachmentKind.IMAGE || it.kind == AttachmentKind.VIDEO }
    val fileAttachments = attachments.filter { it.kind == AttachmentKind.FILE }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (mediaAttachments.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                mediaAttachments.forEach { att ->
                    val thumb = rememberAttachmentThumbnail(att)
                    val tileWidth = if (mediaAttachments.size == 1) 196.dp else 124.dp
                    val tileHeight = if (mediaAttachments.size == 1) 148.dp else 112.dp
                    Box(
                        modifier = Modifier
                            .width(tileWidth)
                            .height(tileHeight)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Color(0xFF1B2030) else Color(0xFFE7EEF5))
                            .clickable { onPreview(att) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (thumb != null) {
                            Image(
                                bitmap = thumb,
                                contentDescription = att.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(8.dp)
                            ) {
                                Icon(
                                    imageVector = attachmentIconFor(att),
                                    contentDescription = att.displayName,
                                    tint = KlixInkSecondary,
                                    modifier = Modifier.size(26.dp)
                                )
                                Text(
                                    text = att.displayName,
                                    style = KlixTypography.caption,
                                    color = KlixInkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (att.kind == AttachmentKind.VIDEO) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xB30C0D14)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Video",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            att.durationMs?.let { dur ->
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xB30C0D14))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = ChatAttachmentHelper.formatDuration(dur),
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (fileAttachments.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                fileAttachments.forEach { att ->
                    Row(
                        modifier = Modifier
                            .widthIn(max = 240.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDark) Color(0xFF1B2030) else Color(0xFFE7EEF5))
                            .clickable { onPreview(att) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF23293D) else Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = attachmentIconFor(att),
                                contentDescription = null,
                                tint = CyanBrandColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = att.displayName,
                                style = KlixTypography.caption,
                                fontWeight = FontWeight.SemiBold,
                                color = KlixInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = ChatAttachmentHelper.formatFileSize(att.sizeBytes),
                                fontSize = 10.sp,
                                color = KlixInkSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentPreviewDialog(
    attachment: ChatAttachment,
    onDismiss: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val previewBitmap = rememberAttachmentThumbnail(attachment, maxSizePx = 1440)
    val textContent by produceState<String?>(initialValue = null, key1 = attachment.id) {
        value = if (attachment.kind == AttachmentKind.FILE) {
            withContext(Dispatchers.IO) {
                ChatAttachmentHelper.readTextContent(attachment, maxChars = 16_000)
            }
        } else null
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = KlixSurfaceSheet,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF1B2030) else Color(0xFFE7EEF5)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = attachmentIconFor(attachment),
                                contentDescription = null,
                                tint = CyanBrandColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = attachment.displayName,
                                style = KlixTypography.cardTitle,
                                color = KlixInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = buildString {
                                append(attachment.mimeType)
                                append(" • ")
                                append(ChatAttachmentHelper.formatFileSize(attachment.sizeBytes))
                                attachment.durationMs?.let {
                                    append(" • ")
                                    append(ChatAttachmentHelper.formatDuration(it))
                                }
                            }
                            Text(
                                text = meta,
                                style = KlixTypography.caption,
                                color = KlixInkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close preview",
                            tint = KlixInkSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                when (attachment.kind) {
                    AttachmentKind.IMAGE, AttachmentKind.VIDEO -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 180.dp, max = 380.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (isDark) Color(0xFF0C0D14) else Color(0xFFE7EEF5)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap,
                                    contentDescription = attachment.displayName,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text(
                                    text = "Preview unavailable",
                                    style = KlixTypography.bodySecondary,
                                    color = KlixInkSecondary
                                )
                            }
                        }
                    }
                    AttachmentKind.FILE -> {
                        if (!textContent.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 360.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isDark) Color(0xFF1B2030) else Color(0xFFE7EEF5))
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = textContent ?: "",
                                    style = KlixTypography.codeEditor,
                                    color = KlixInkPrimary
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isDark) Color(0xFF1B2030) else Color(0xFFE7EEF5))
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Binary or document file ready to send to Klix AI.",
                                    style = KlixTypography.bodySecondary,
                                    color = KlixInkSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComposerActionTile(
    label: String,
    tileBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(tileBg)
            .pressEffect(0.95f)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(26.dp),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = KlixTypography.bodySecondary.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            ),
            color = KlixInkPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
