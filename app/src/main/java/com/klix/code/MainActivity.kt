package com.klix.code

import com.klix.code.R
import com.klix.code.ui.theme.LocalIsDarkTheme
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.PlayArrow
import com.klix.code.ui.adaptive.KlixAdaptiveRoot
import com.klix.code.ui.components.HomeDashboard
import com.klix.code.ui.components.NavTab
import com.klix.code.ui.components.agent.KlixBuddyCompanionCard
import com.klix.code.data.workspace.SandboxWorkspace
import com.klix.code.ui.components.workspace.WorkspaceDropdownSelector

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import com.klix.code.notifications.KlixNotificationManager
import com.klix.code.notifications.KlixNotificationPreferences
import com.klix.code.notifications.KlixNotificationScheduler
import com.klix.code.notifications.NotificationPermissionBentoCard
import com.klix.code.notifications.NotificationPermissionPromptPolicy
import androidx.core.app.ActivityCompat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.Difference

import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WrapText
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.sandbox.LanguageRunner
import com.klix.code.data.sandbox.SandboxStatus
import com.klix.code.data.stats.StreakActivityType
import com.klix.code.data.stats.StreakManager
import com.klix.code.data.stats.StreakMissionKind
import com.klix.code.data.stats.StreakMissionPlanner
import com.klix.code.data.stats.StreakUnlockedEvent
import com.klix.code.data.agent.session.flattenFileTree
import com.klix.code.ui.components.agent.AgentChatPanel
import com.klix.code.ui.components.agent.AgentSettingsDialog
import com.klix.code.ui.components.agent.CustomSlashCommandsDialog
import com.klix.code.ui.components.sandbox.ActiveDownloadBentoCard
import com.klix.code.ui.components.sandbox.SandboxSetupDialog
import com.klix.code.ui.components.sandbox.SandboxWarningDialog
import com.klix.code.ui.components.sandbox.ToolchainDownloadDialog
import com.klix.code.ui.components.terminal.TerminalView
import com.klix.code.ui.terminal.TerminalViewModel
import com.klix.code.ui.viewmodel.AgentViewModel
import com.klix.code.widget.KlixWidgets
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.res.painterResource
import com.klix.code.ui.theme.KlixBorderHairline
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixPrimaryCtaBg
import com.klix.code.ui.theme.KlixPrimaryCtaText
import com.klix.code.ui.theme.KlixSurfaceBentoGroup
import com.klix.code.ui.theme.KlixSurfaceCardItem
import com.klix.code.ui.theme.KlixSurfaceSheet
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.data.model.EditorTab
import com.klix.code.ui.components.DiffViewerDialog
import com.klix.code.ui.components.EditorAccessoryBar
import com.klix.code.ui.components.EditorTabBar
import com.klix.code.ui.components.FileTreeView
import com.klix.code.ui.components.FindReplaceBar
import com.klix.code.ui.components.RecentProjectsDialog
import com.klix.code.ui.components.SoraEditorView
import com.klix.code.ui.components.UnsavedChangesDialog
import com.klix.code.ui.components.rememberEditorController
import com.klix.code.ui.theme.AccentPrimary
import com.klix.code.ui.theme.AccentSecondary
import com.klix.code.ui.theme.DarkBg
import com.klix.code.ui.theme.DarkBorder
import com.klix.code.ui.theme.DarkSurface
import com.klix.code.ui.theme.DarkSurfaceVariant
import com.klix.code.ui.theme.KlixTheme
import com.klix.code.ui.theme.ThemeManager
import com.klix.code.ui.theme.TextMuted
import com.klix.code.ui.theme.TextPrimary
import com.klix.code.ui.theme.TextSecondary
import com.klix.code.data.model.FileNode
import com.klix.code.ui.components.challenges.ArenaScreen
import com.klix.code.ui.components.challenges.ChallengeSolvedDialog
import com.klix.code.ui.components.challenges.ChallengeTrackerEditorCard
import com.klix.code.ui.components.challenges.DailyChallengesCarouselScreen
import com.klix.code.ui.viewmodel.ArenaViewModel
import com.klix.code.ui.viewmodel.ChallengeViewModel
import com.klix.code.ui.viewmodel.EditorViewModel
import com.klix.code.ui.viewmodel.UpdateViewModel
import java.io.File
import com.klix.code.ui.viewmodel.UpdateUIState
import com.klix.code.ui.components.update.UpdateDialog
import com.klix.code.ui.components.streak.DailyStreakDialog
import com.klix.code.ui.components.streak.StreakPillButton
import com.klix.code.ui.components.streak.StreakUnlockedToastBanner
import androidx.compose.material.icons.filled.History
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import androidx.compose.ui.text.style.TextAlign
import com.klix.code.ui.components.glass.GlassCard
import com.klix.code.ui.components.glass.GlassButton
import com.klix.code.ui.components.glass.GlassBadge
import com.klix.code.ui.components.glass.blockBackgroundTouches
import com.klix.code.ui.components.glass.glassBorder
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.theme.GlassSurfaceColor
import com.klix.code.ui.theme.GlassSurfaceElevatedColor
import com.klix.code.ui.theme.LimeBrandColor
import com.klix.code.ui.theme.LimeGlowColor
import com.klix.code.ui.theme.CyanBrandColor
import com.klix.code.ui.theme.CyanDimColor
import com.klix.code.ui.theme.OnAccentPrimaryColor
import io.sentry.Sentry
import com.klix.code.data.telemetry.KlixTelemetry
import com.klix.code.data.agent.harness.HarnessStatus
import com.klix.code.data.agent.provider.AttachmentKind
import com.klix.code.ui.auth.KlixAuthScreen
import com.klix.code.ui.auth.KlixAuthViewModel
import com.klix.code.ui.feedback.KlixFeedbackManager
import com.klix.code.ui.feedback.rememberKlixFeedback

private enum class RootFlowDestination {
    AUTH,
    ONBOARDING,
    MAIN
}

class MainActivity : ComponentActivity() {

    override fun onResume() {
        super.onResume()
        StreakManager.refresh(applicationContext)
        challengeViewModel.refreshIfNewDay()
    }

    private val viewModel: EditorViewModel by viewModels()
    private val agentViewModel: AgentViewModel by viewModels()
    private val terminalViewModel: TerminalViewModel by viewModels()
    private val updateViewModel: UpdateViewModel by viewModels()
    private val challengeViewModel: ChallengeViewModel by viewModels()
    private val arenaViewModel: ArenaViewModel by viewModels()
    private val authViewModel: KlixAuthViewModel by viewModels()

    private var pendingWidgetAction by mutableStateOf<String?>(null)
    private var pendingProjectToOpen by mutableStateOf<Pair<Uri, String>?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        authViewModel.handleDeepLink(intent.data)
        parseWidgetIntent(intent)
    }

    private fun parseWidgetIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(KlixNotificationManager.EXTRA_FROM_NOTIFICATION, false)) {
            KlixNotificationPreferences.recordNotificationTapped(applicationContext)
            KlixTelemetry.recordBreadcrumb(
                category = "notification",
                message = "Opened app from notification: ${intent.getStringExtra(KlixNotificationManager.EXTRA_NOTIFICATION_COPY_ID) ?: "unknown"}"
            )
        }
        KlixTelemetry.recordBreadcrumb(
            category = "widget",
            message = "Widget intent action: ${intent.action}"
        )
        when (intent.action) {
            KlixWidgets.ACTION_OPEN_PROJECT -> {
                val uriStr = intent.getStringExtra(KlixWidgets.EXTRA_PROJECT_URI)
                val name = intent.getStringExtra(KlixWidgets.EXTRA_PROJECT_NAME) ?: "Project"
                if (!uriStr.isNullOrEmpty() && uriStr != "null") {
                    val uri = Uri.parse(uriStr)
                    if (uri != Uri.EMPTY) {
                        pendingProjectToOpen = Pair(uri, name)
                    }
                }
            }
            KlixWidgets.ACTION_NEW_PROJECT,
            KlixWidgets.ACTION_OPEN_FOLDER,
            KlixWidgets.ACTION_SEE_ALL_PROJECTS,
            KlixWidgets.ACTION_ASK_AGENT,
            KlixWidgets.ACTION_OPEN_STREAK,
            KlixWidgets.ACTION_OPEN_DAILY_CHALLENGES,
            KlixWidgets.ACTION_OPEN_DUEL_ARENA -> {
                pendingWidgetAction = intent.action
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_KlixCode)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        ThemeManager.init(applicationContext)
        KlixFeedbackManager.init(applicationContext)
        KlixNotificationPreferences.init(applicationContext)
        KlixNotificationManager.ensureChannels(applicationContext)
        lifecycleScope.launch(Dispatchers.IO) {
            StreakManager.refresh(applicationContext)
            KlixNotificationPreferences.recordAppOpened(applicationContext)
            KlixNotificationScheduler.reschedule(applicationContext)
        }
        parseWidgetIntent(intent)
        authViewModel.handleDeepLink(intent?.data)
        KlixTelemetry.recordBreadcrumb(
            category = "ui.lifecycle",
            message = "MainActivity created",
            data = mapOf("intent_action" to (intent?.action ?: "default"))
        )

        setContent {
            KlixTheme {
                KlixAdaptiveRoot { windowSpec ->
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val scope = rememberCoroutineScope()
                val feedback = rememberKlixFeedback()

                val activeWorkspace by viewModel.activeWorkspace.collectAsState()
                val allWorkspaces by viewModel.workspaces.collectAsState()
                val currentProject by viewModel.currentProject.collectAsState()
                val recentProjects by viewModel.recentProjects.collectAsState()

                // Auto-detect and switch terminal & AI chat when active workspace changes
                LaunchedEffect(activeWorkspace) {
                    activeWorkspace?.let { ws ->
                        terminalViewModel.onActiveWorkspaceChanged(ws)
                        agentViewModel.onActiveWorkspaceChanged(ws)
                    }
                }
                val fileTree by viewModel.fileTree.collectAsState()
                val openTabs by viewModel.openTabs.collectAsState()
                val activeTabUri by viewModel.activeTabUri.collectAsState()
                val isWordWrap by viewModel.isWordWrap.collectAsState()
                val fontSizeSp by viewModel.fontSizeSp.collectAsState()
                val isSearchOpen by viewModel.isSearchOpen.collectAsState()
                val searchQuery by viewModel.searchQuery.collectAsState()
                val replaceQuery by viewModel.replaceQuery.collectAsState()
                val activeDiff by viewModel.activeDiff.collectAsState()
                val statusMessage by viewModel.statusMessage.collectAsState()
                val cursorPosition by viewModel.cursorPosition.collectAsState()
                val isLoading by viewModel.isLoading.collectAsState()

                var showRecentProjectsDialog by remember { mutableStateOf(false) }
                var isAgentPanelOpen by remember { mutableStateOf(false) }
                var isTerminalOpen by remember { mutableStateOf(false) }
                var isSideTreeOpen by rememberSaveable { mutableStateOf(true) }
                var isDailyChallengesOpen by rememberSaveable { mutableStateOf(false) }
                var isArenaOpen by rememberSaveable { mutableStateOf(false) }
                var isOverflowMenuExpanded by rememberSaveable { mutableStateOf(false) }
                var pendingUnsavedTabToClose by remember { mutableStateOf<EditorTab?>(null) }

                val challengeProfile by challengeViewModel.profileState.collectAsState()
                val isChallengeVerifying by challengeViewModel.isVerifying.collectAsState()
                val challengeRewardEvent by challengeViewModel.rewardEvent.collectAsState()
                val challengeRuntimeMissing by challengeViewModel.runtimeMissingPrompt.collectAsState()

                val activeWorkspaceDir = remember(activeWorkspace, currentProject) {
                    activeWorkspace?.let { viewModel.workspaceManager.getWorkspaceDirectory(it) }
                        ?: currentProject?.uri?.path?.let { File(it) }
                        ?: File(applicationContext.filesDir, "sandbox/rootfs/workspaces/default")
                }

                LaunchedEffect(terminalViewModel, activeWorkspaceDir) {
                    terminalViewModel.completedCommands.collect { completion ->
                        if (isTerminalOpen && completion.executionTimeMs >= 800L) {
                            if (completion.exitCode == 0) {
                                feedback.success()
                            } else {
                                feedback.error()
                            }
                        }
                        challengeViewModel.onTerminalCommandCompleted(
                            command = completion.command,
                            workingDir = completion.workingDir,
                            stdout = completion.stdout,
                            stderr = completion.stderr,
                            exitCode = completion.exitCode,
                            executionTimeMs = completion.executionTimeMs,
                            workspaceDir = activeWorkspaceDir
                        )
                    }
                }

                val agentMessages by agentViewModel.messages.collectAsState()
                val agentStatus by agentViewModel.status.collectAsState()
                var previousAgentStatus by remember { mutableStateOf(agentStatus) }
                LaunchedEffect(agentStatus, isAgentPanelOpen) {
                    val wasBusy = previousAgentStatus == HarnessStatus.THINKING ||
                        previousAgentStatus == HarnessStatus.EXECUTING_TOOL
                    if (wasBusy && isAgentPanelOpen) {
                        when (agentStatus) {
                            HarnessStatus.AWAITING_APPROVAL,
                            HarnessStatus.COMPLETED -> feedback.agentReply()
                            HarnessStatus.ERROR -> feedback.error()
                            else -> Unit
                        }
                    }
                    previousAgentStatus = agentStatus
                }
                LaunchedEffect(challengeRewardEvent) {
                    if (challengeRewardEvent != null) {
                        feedback.celebration()
                    }
                }
                val agentStatusMessage by agentViewModel.statusMessage.collectAsState()
                val agentPendingApproval by agentViewModel.pendingApproval.collectAsState()
                val agentPromptTokens by agentViewModel.totalPromptTokens.collectAsState()
                val agentCompletionTokens by agentViewModel.totalCompletionTokens.collectAsState()
                val agentSettings by agentViewModel.settings.collectAsState()
                val agentDiffToReview by agentViewModel.activeDiffToReview.collectAsState()
                val isAgentSettingsOpen by agentViewModel.isSettingsOpen.collectAsState()
                val agentSessions by agentViewModel.sessions.collectAsState()
                val agentActiveSessionId by agentViewModel.activeSessionId.collectAsState()
                val agentAvailableFiles by agentViewModel.availableWorkspaceFiles.collectAsState()
                val agentSlashCommands by agentViewModel.slashCommands.collectAsState()
                val isSlashCommandManagerOpen by agentViewModel.isSlashCommandManagerOpen.collectAsState()
                val agentPendingAttachments by agentViewModel.pendingAttachments.collectAsState()
                val isImportingAttachments by agentViewModel.isImportingAttachments.collectAsState()
                val attachmentWarning by agentViewModel.attachmentWarning.collectAsState()

                val mediaPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
                ) { uris ->
                    if (uris.isNotEmpty()) {
                        agentViewModel.addAttachmentsFromUris(uris)
                    }
                }

                val filePickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenMultipleDocuments()
                ) { uris ->
                    if (uris.isNotEmpty()) {
                        agentViewModel.addAttachmentsFromUris(uris, fallbackKind = AttachmentKind.FILE)
                    }
                }
                val showSandboxSetup by terminalViewModel.showSetupDialog.collectAsState()

                val sandboxStatus by terminalViewModel.sandboxManager.status.collectAsState()
                val activeDownload by terminalViewModel.sandboxManager.activeDownload.collectAsState()
                val isSandboxInstalled = sandboxStatus == SandboxStatus.READY && terminalViewModel.sandboxManager.isInstalled()
                var showSandboxWarningDialog by rememberSaveable { mutableStateOf(false) }
                var pendingToolchainPromptId by remember { mutableStateOf<String?>(null) }
                var pendingRunTabAfterDownload by remember { mutableStateOf<com.klix.code.data.model.EditorTab?>(null) }

                val prefs = remember { getSharedPreferences("klix_prefs", Context.MODE_PRIVATE) }
                var isOnboardingCompleted by rememberSaveable {
                    mutableStateOf(prefs.getBoolean("onboarding_completed", false))
                }
                var userName by remember { mutableStateOf(prefs.getString("user_name", "") ?: "") }
                var userBio by remember { mutableStateOf(prefs.getString("user_bio", "") ?: "") }
                var preferredLanguage by remember { mutableStateOf(prefs.getString("preferred_language", "Python") ?: "Python") }
                val arenaUiState by arenaViewModel.uiState.collectAsState()
                val authUiState by authViewModel.uiState.collectAsState()

                LaunchedEffect(authUiState.user?.userId) {
                    val clerkUser = authUiState.user ?: return@LaunchedEffect
                    if (userName.isBlank()) {
                        userName = clerkUser.displayName
                        prefs.edit().putString("user_name", clerkUser.displayName).apply()
                        arenaViewModel.syncUserNameFromPrefs(clerkUser.displayName)
                    }
                }

                val streakState by StreakManager.streakState.collectAsState()
                val notifRuntimeState by KlixNotificationPreferences.runtimeState.collectAsState()
                val installedTools by terminalViewModel.sandboxManager.installedTools.collectAsState()
                var showDailyStreakDialog by rememberSaveable { mutableStateOf(false) }
                var hasAutoPromptedStreakThisSession by rememberSaveable { mutableStateOf(false) }
                var activeStreakUnlockedBanner by remember { mutableStateOf<StreakUnlockedEvent?>(null) }
                var showNotificationPermissionCard by rememberSaveable { mutableStateOf(false) }
                var appOpenEpoch by rememberSaveable { mutableStateOf(1) }
                var dismissedInEpoch by rememberSaveable { mutableStateOf(0) }
                var wasBackgrounded by rememberSaveable { mutableStateOf(false) }
                var returningFromNativeSettings by rememberSaveable { mutableStateOf(false) }
                var hasSystemNotificationPermission by remember {
                    mutableStateOf(KlixNotificationManager.hasSystemPermission(applicationContext))
                }
                var lastNativePromptLaunchAtMs by remember { mutableStateOf(0L) }
                var runnableWorkspaceFile by remember { mutableStateOf<File?>(null) }

                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    val elapsedSinceLaunch = System.currentTimeMillis() - lastNativePromptLaunchAtMs
                    val showRationale = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ActivityCompat.shouldShowRequestPermissionRationale(
                            this@MainActivity,
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                    val permanentlyDenied = !granted && !showRationale
                    KlixNotificationPreferences.recordNativePermissionOutcome(
                        context = applicationContext,
                        granted = granted,
                        permanentlyDenied = permanentlyDenied
                    )
                    val enabledNow = granted || KlixNotificationManager.hasSystemPermission(applicationContext)
                    hasSystemNotificationPermission = enabledNow
                    showNotificationPermissionCard = false
                    if (enabledNow) {
                        KlixNotificationPreferences.setEnabled(applicationContext, true)
                        KlixNotificationScheduler.reschedule(applicationContext)
                    } else {
                        dismissedInEpoch = appOpenEpoch
                        if (permanentlyDenied && elapsedSinceLaunch in 0L..450L) {
                            returningFromNativeSettings = true
                            KlixNotificationManager.openNativeNotificationSettings(this@MainActivity)
                        }
                    }
                }

                val executeRunForTab: (EditorTab) -> Unit = { tab ->
                    val matchedChallenge = challengeViewModel.getChallengeForUri(tab.uri)
                    if (matchedChallenge != null) {
                        val challengeFile = File(activeWorkspaceDir, matchedChallenge.relativeWorkspacePath)
                        val sandboxCwd = activeWorkspace?.relativePath ?: "/workspaces/default"
                        challengeViewModel.verifyAndRunChallenge(
                            challengeId = matchedChallenge.id,
                            currentCode = tab.content,
                            challengeFile = challengeFile,
                            sandboxWorkingDir = sandboxCwd,
                            onComplete = { outcome ->
                                val cmd = "${matchedChallenge.language.runCommandPrefix} ${matchedChallenge.relativeWorkspacePath}"
                                terminalViewModel.logExternalExecution(
                                    command = cmd,
                                    stdout = outcome.stdout,
                                    stderr = outcome.stderr,
                                    exitCode = outcome.exitCode
                                )
                                val summary = if (outcome.allPassed) {
                                    "All ${outcome.passedCount}/${outcome.totalCount} tests passed!"
                                } else if (outcome.runtimeMissing) {
                                    "Python 3 runtime not installed in sandbox"
                                } else {
                                    "${outcome.passedCount}/${outcome.totalCount} tests passed"
                                }
                                Toast.makeText(applicationContext, summary, Toast.LENGTH_SHORT).show()
                            }
                        )
                    } else {
                        val resolution = LanguageRunner.resolveRunCommand(
                            tab = tab,
                            workspace = activeWorkspace,
                            sandboxManager = terminalViewModel.sandboxManager
                        )
                        when {
                            resolution.requiresSetup -> {
                                val neededTool = resolution.missingToolId ?: "python3"
                                pendingRunTabAfterDownload = tab
                                pendingToolchainPromptId = terminalViewModel.sandboxManager.normalizeToolId(neededTool)
                            }
                            resolution.command == null -> {
                                Toast.makeText(
                                    applicationContext,
                                    resolution.errorMessage ?: "Cannot run '${tab.name}'.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                            else -> {
                                StreakManager.recordActivityRun(
                                    context = applicationContext,
                                    activityType = StreakActivityType.CODE_RUN
                                )
                                terminalViewModel.executeCommand(resolution.command)
                                isTerminalOpen = true
                            }
                        }
                    }
                }

                val saveIfNeededAndRun: (EditorTab) -> Unit = { tab ->
                    if (tab.isModified) {
                        viewModel.saveTab(tab.uri) {
                            val savedTab = viewModel.openTabs.value.find { it.uri == tab.uri }
                                ?: tab.copy(isModified = false)
                            executeRunForTab(savedTab)
                        }
                    } else {
                        executeRunForTab(tab)
                    }
                }

                // Refresh runnable workspace file candidate off main thread
                LaunchedEffect(activeWorkspaceDir, fileTree, installedTools, showDailyStreakDialog) {
                    runnableWorkspaceFile = withContext(Dispatchers.IO) {
                        StreakMissionPlanner.findRunnableWorkspaceFile(activeWorkspaceDir) { toolId ->
                            terminalViewModel.sandboxManager.isToolInstalled(toolId)
                        }
                    }
                }

                // Celebrate automatically claimed streaks
                LaunchedEffect(Unit) {
                    StreakManager.streakUnlockedEvents.collect { event ->
                        if (event.activityType != StreakActivityType.CHALLENGE_COMPLETED &&
                            challengeViewModel.rewardEvent.value == null
                        ) {
                            feedback.celebration()
                            activeStreakUnlockedBanner = event
                        }
                    }
                }

                LaunchedEffect(activeStreakUnlockedBanner) {
                    if (activeStreakUnlockedBanner != null) {
                        delay(3400L)
                        activeStreakUnlockedBanner = null
                    }
                }

                val currentOpenTab = openTabs.find { it.uri == activeTabUri }
                val openTabChallenge = currentOpenTab?.let { challengeViewModel.getChallengeForUri(it.uri) }
                val isOpenTabRunnable = remember(currentOpenTab, activeWorkspace, installedTools, isSandboxInstalled) {
                    currentOpenTab != null &&
                        LanguageRunner.resolveRunCommand(
                            tab = currentOpenTab,
                            workspace = activeWorkspace,
                            sandboxManager = terminalViewModel.sandboxManager
                        ).command != null
                }
                val unsolvedChallenges = remember(challengeProfile) {
                    challengeProfile.challenges.filter { ch ->
                        challengeProfile.progressById[ch.id]?.isSolved != true
                    }
                }
                val currentStreakMission = remember(
                    streakState.streakCount,
                    isSandboxInstalled,
                    installedTools,
                    currentOpenTab,
                    openTabChallenge,
                    isOpenTabRunnable,
                    runnableWorkspaceFile,
                    unsolvedChallenges
                ) {
                    StreakMissionPlanner.selectMission(
                        streakCount = streakState.streakCount,
                        isSandboxInstalled = isSandboxInstalled,
                        isPythonInstalled = terminalViewModel.sandboxManager.isToolInstalled("python3"),
                        openFileName = currentOpenTab?.name,
                        openFilePath = currentOpenTab?.uri?.path,
                        openFileChallenge = openTabChallenge,
                        isOpenFileRunnable = isOpenTabRunnable,
                        workspaceRunnableFile = runnableWorkspaceFile,
                        unsolvedChallenges = unsolvedChallenges
                    )
                }

                // Auto-refresh streak state at 12 midnight
                LaunchedEffect(Unit) {
                    while (isActive) {
                        val delayMs = StreakManager.getMillisUntilNextMidnight()
                        delay(delayMs + 500L)
                        StreakManager.refresh(applicationContext)
                        challengeViewModel.refreshIfNewDay()
                        KlixWidgets.updateAll(applicationContext)
                    }
                }

                val updateState by updateViewModel.uiState.collectAsState()
                val isUpdateDialogVisible by updateViewModel.isDialogVisible.collectAsState()
                val snackMessage by updateViewModel.snackMessage.collectAsState()

                // Prompt user once on app entry with a single low-friction action to auto-claim today's streak
                LaunchedEffect(
                    authUiState.shouldShowAuthGate,
                    isOnboardingCompleted,
                    pendingWidgetAction,
                    showSandboxWarningDialog,
                    isUpdateDialogVisible
                ) {
                    if (authUiState.shouldShowAuthGate || !isOnboardingCompleted || hasAutoPromptedStreakThisSession) return@LaunchedEffect
                    if (pendingWidgetAction != null || showSandboxWarningDialog || isUpdateDialogVisible) return@LaunchedEffect
                    if (openTabs.isNotEmpty() || isTerminalOpen || isAgentPanelOpen || isArenaOpen || isDailyChallengesOpen || showRecentProjectsDialog) {
                        return@LaunchedEffect
                    }

                    val claimedToday = withContext(Dispatchers.IO) {
                        StreakManager.refresh(applicationContext)
                        StreakManager.isClaimedToday(applicationContext)
                    }
                    if (claimedToday) {
                        hasAutoPromptedStreakThisSession = true
                        return@LaunchedEffect
                    }

                    delay(380L)
                    if (authUiState.shouldShowAuthGate || !isOnboardingCompleted || hasAutoPromptedStreakThisSession) return@LaunchedEffect
                    if (pendingWidgetAction != null || showSandboxWarningDialog || isUpdateDialogVisible) return@LaunchedEffect
                    if (openTabs.isNotEmpty() || isTerminalOpen || isAgentPanelOpen || isArenaOpen || isDailyChallengesOpen || showRecentProjectsDialog) {
                        return@LaunchedEffect
                    }
                    if (!StreakManager.isClaimedToday(applicationContext)) {
                        hasAutoPromptedStreakThisSession = true
                        showDailyStreakDialog = true
                    }
                }

                // Check for updates every time the app is opened or brought to the foreground
                DisposableEffect(Unit) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_START -> {
                                if (wasBackgrounded) {
                                    wasBackgrounded = false
                                    if (returningFromNativeSettings) {
                                        returningFromNativeSettings = false
                                    } else {
                                        appOpenEpoch += 1
                                    }
                                }
                                updateViewModel.checkForUpdates(applicationContext, isManual = false)
                                StreakManager.refresh(applicationContext)
                                KlixWidgets.updateAll(applicationContext)
                                KlixNotificationPreferences.recordAppOpened(applicationContext)
                                KlixNotificationScheduler.reschedule(applicationContext)
                            }
                            Lifecycle.Event.ON_RESUME -> {
                                val enabledNow = KlixNotificationManager.hasSystemPermission(applicationContext)
                                hasSystemNotificationPermission = enabledNow
                                if (enabledNow) {
                                    showNotificationPermissionCard = false
                                    KlixNotificationPreferences.setEnabled(applicationContext, true)
                                    KlixNotificationScheduler.reschedule(applicationContext)
                                }
                            }
                            Lifecycle.Event.ON_STOP -> {
                                if (!this@MainActivity.isChangingConfigurations) {
                                    wasBackgrounded = true
                                }
                            }
                            else -> Unit
                        }
                    }
                    this@MainActivity.lifecycle.addObserver(observer)
                    onDispose {
                        this@MainActivity.lifecycle.removeObserver(observer)
                    }
                }

                // Prompt the user via Bento card whenever they open the app without native notification
                // permission; stops permanently once enabled natively, and re-prompts on the next app open if ignored.
                LaunchedEffect(
                    authUiState.shouldShowAuthGate,
                    isOnboardingCompleted,
                    hasSystemNotificationPermission,
                    appOpenEpoch,
                    dismissedInEpoch,
                    isUpdateDialogVisible,
                    showDailyStreakDialog,
                    showSandboxWarningDialog,
                    showSandboxSetup,
                    pendingToolchainPromptId,
                    isAgentSettingsOpen
                ) {
                    if (authUiState.shouldShowAuthGate || !isOnboardingCompleted) return@LaunchedEffect
                    if (hasSystemNotificationPermission || KlixNotificationManager.hasSystemPermission(applicationContext)) {
                        hasSystemNotificationPermission = true
                        showNotificationPermissionCard = false
                        return@LaunchedEffect
                    }
                    if (isUpdateDialogVisible || showDailyStreakDialog || showSandboxWarningDialog ||
                        showSandboxSetup || pendingToolchainPromptId != null || isAgentSettingsOpen
                    ) {
                        return@LaunchedEffect
                    }
                    if (!NotificationPermissionPromptPolicy.shouldShowPrompt(
                            hasSystemPermission = false,
                            appOpenEpoch = appOpenEpoch,
                            dismissedInEpoch = dismissedInEpoch
                        )
                    ) {
                        return@LaunchedEffect
                    }

                    delay(1_100L)

                    val stillEligible = !authUiState.shouldShowAuthGate &&
                        isOnboardingCompleted &&
                        !KlixNotificationManager.hasSystemPermission(applicationContext) &&
                        !isUpdateDialogVisible &&
                        !showDailyStreakDialog &&
                        !showSandboxWarningDialog &&
                        !showSandboxSetup &&
                        pendingToolchainPromptId == null &&
                        !isAgentSettingsOpen

                    if (stillEligible && NotificationPermissionPromptPolicy.shouldShowPrompt(
                            hasSystemPermission = false,
                            appOpenEpoch = appOpenEpoch,
                            dismissedInEpoch = dismissedInEpoch
                        )
                    ) {
                        showNotificationPermissionCard = true
                    }
                }

                // Show toast when update status changes or manual check runs
                LaunchedEffect(snackMessage) {
                    snackMessage?.let { msg ->
                        Toast.makeText(applicationContext, msg, Toast.LENGTH_SHORT).show()
                        updateViewModel.clearSnackMessage()
                    }
                }

                val editorController = rememberEditorController()

                // Sync workspace context and tagged project files with Agent
                LaunchedEffect(currentProject, activeTabUri, openTabs, fileTree) {
                    val activeTab = openTabs.find { it.uri == activeTabUri }
                    agentViewModel.updateWorkspaceContext(
                        workspaceUri = currentProject?.uri,
                        workspaceName = currentProject?.name ?: "Workspace",
                        activeFileName = activeTab?.name,
                        activeFileContent = activeTab?.content
                    )
                    if (fileTree != null) {
                        agentViewModel.updateWorkspaceFiles(flattenFileTree(fileTree))
                    }
                }

                // Sync terminal file changes to GUI when terminal closes
                LaunchedEffect(isTerminalOpen) {
                    if (!isTerminalOpen) {
                        viewModel.refreshTree()
                    }
                }

                // Onboarding: Prompt sandbox setup warning card on launch if not configured
                LaunchedEffect(isSandboxInstalled, isOnboardingCompleted, authUiState.shouldShowAuthGate) {
                    if (authUiState.shouldShowAuthGate || !isOnboardingCompleted) return@LaunchedEffect
                    val hasShownSandboxOnboarding = prefs.getBoolean("has_shown_sandbox_onboarding", false)
                    if (!hasShownSandboxOnboarding && !isSandboxInstalled) {
                        prefs.edit().putBoolean("has_shown_sandbox_onboarding", true).apply()
                        showSandboxWarningDialog = true
                    }
                }

                var showAgentPromptDialog by remember { mutableStateOf(false) }
                var agentPromptText by remember { mutableStateOf("") }

                // Handle Widget Actions
                LaunchedEffect(pendingWidgetAction) {
                    val action = pendingWidgetAction ?: return@LaunchedEffect
                    hasAutoPromptedStreakThisSession = true
                    when (action) {
                        KlixWidgets.ACTION_NEW_PROJECT, KlixWidgets.ACTION_OPEN_FOLDER -> {
                            viewModel.openSandboxWorkspace()
                        }
                        KlixWidgets.ACTION_SEE_ALL_PROJECTS -> {
                            showRecentProjectsDialog = true
                        }
                        KlixWidgets.ACTION_ASK_AGENT -> {
                            isAgentPanelOpen = true
                        }
                        KlixWidgets.ACTION_OPEN_STREAK -> {
                            showDailyStreakDialog = true
                        }
                        KlixWidgets.ACTION_OPEN_DAILY_CHALLENGES -> {
                            challengeViewModel.refreshIfNewDay()
                            isDailyChallengesOpen = true
                        }
                        KlixWidgets.ACTION_OPEN_DUEL_ARENA -> {
                            isArenaOpen = true
                        }
                    }
                    pendingWidgetAction = null
                }

                LaunchedEffect(pendingProjectToOpen) {
                    pendingProjectToOpen?.let { (uri, name) ->
                        viewModel.openProject(uri, name)
                        pendingProjectToOpen = null
                    }
                }

                // Central System Back & Edge Gesture Navigation Handler
                val hasActiveOverlay = pendingUnsavedTabToClose != null ||
                    showAgentPromptDialog ||
                    showRecentProjectsDialog ||
                    showDailyStreakDialog ||
                    isDailyChallengesOpen ||
                    isArenaOpen ||
                    showSandboxWarningDialog ||
                    showSandboxSetup ||
                    isSlashCommandManagerOpen ||
                    isAgentSettingsOpen ||
                    activeDiff != null ||
                    agentDiffToReview != null ||
                    isTerminalOpen ||
                    isAgentPanelOpen ||
                    isSearchOpen ||
                    drawerState.isOpen

                val isInsideFile = openTabs.isNotEmpty()
                val shouldHandleBack = (hasActiveOverlay || isInsideFile) && isOnboardingCompleted && !authUiState.shouldShowAuthGate

                BackHandler(enabled = shouldHandleBack) {
                    feedback.sheetClose()
                    when {
                        pendingUnsavedTabToClose != null -> {
                            pendingUnsavedTabToClose = null
                        }
                        showAgentPromptDialog -> {
                            showAgentPromptDialog = false
                        }
                        showRecentProjectsDialog -> {
                            showRecentProjectsDialog = false
                        }
                        showDailyStreakDialog -> {
                            showDailyStreakDialog = false
                        }
                        isDailyChallengesOpen -> {
                            isDailyChallengesOpen = false
                        }
                        isArenaOpen -> {
                            isArenaOpen = false
                        }
                        showSandboxWarningDialog -> {
                            showSandboxWarningDialog = false
                        }
                        showSandboxSetup -> {
                            terminalViewModel.closeSetupDialog()
                        }
                        isSlashCommandManagerOpen -> {
                            agentViewModel.toggleSlashCommandManager(false)
                        }
                        isAgentSettingsOpen -> {
                            agentViewModel.toggleSettings()
                        }
                        activeDiff != null -> {
                            viewModel.discardActiveDiff()
                        }
                        agentDiffToReview != null -> {
                            agentViewModel.closeReviewDiff()
                        }
                        isTerminalOpen -> {
                            KlixTelemetry.recordBreadcrumb(
                                category = "ui.navigation",
                                message = "Back pressed: closed terminal page"
                            )
                            isTerminalOpen = false
                        }
                        isAgentPanelOpen -> {
                            KlixTelemetry.recordBreadcrumb(
                                category = "ui.navigation",
                                message = "Back pressed: closed agent page"
                            )
                            isAgentPanelOpen = false
                        }
                        isSearchOpen -> {
                            editorController.stopSearch()
                            viewModel.toggleSearch()
                        }
                        drawerState.isOpen -> {
                            scope.launch { drawerState.close() }
                        }
                        isInsideFile -> {
                            val activeTab = openTabs.find { it.uri == activeTabUri } ?: openTabs.lastOrNull()
                            if (activeTab != null) {
                                if (activeTab.isModified) {
                                    KlixTelemetry.recordBreadcrumb(
                                        category = "ui.navigation",
                                        message = "Back pressed: prompted unsaved changes",
                                        data = mapOf("file" to activeTab.name)
                                    )
                                    pendingUnsavedTabToClose = activeTab
                                } else {
                                    KlixTelemetry.recordBreadcrumb(
                                        category = "ui.navigation",
                                        message = "Back pressed: closed active tab",
                                        data = mapOf("file" to activeTab.name)
                                    )
                                    viewModel.closeTab(activeTab.uri)
                                }
                            }
                        }
                    }
                }

                val isDark = LocalIsDarkTheme.current
                val rootDestination = when {
                    !isOnboardingCompleted -> RootFlowDestination.ONBOARDING
                    authUiState.shouldShowAuthGate -> RootFlowDestination.AUTH
                    else -> RootFlowDestination.MAIN
                }
                AnimatedContent(
                    targetState = rootDestination,
                    transitionSpec = {
                        fadeIn(
                            animationSpec = tween(
                                durationMillis = 420,
                                delayMillis = 80,
                                easing = FastOutSlowInEasing
                            )
                        ) togetherWith fadeOut(
                            animationSpec = tween(
                                durationMillis = 280,
                                easing = FastOutSlowInEasing
                            )
                        )
                    },
                    label = "rootFlowTransition"
                ) { destination ->
                    when (destination) {
                        RootFlowDestination.ONBOARDING -> {
                            com.klix.code.ui.onboarding.KlixOnboardingScreen(
                                isDark = isDark,
                                sandboxManager = terminalViewModel.sandboxManager,
                                onComplete = {
                                    isOnboardingCompleted = true
                                    agentViewModel.syncHarnessConfig()
                                    terminalViewModel.sandboxManager.refreshInstalledTools()
                                }
                            )
                        }
                        RootFlowDestination.AUTH -> {
                            KlixAuthScreen(
                                isDark = isDark,
                                uiState = authUiState,
                                onContinueWithGoogle = { authViewModel.signInWithGoogle() },
                                onContinueWithGithub = { authViewModel.signInWithGithub() },
                                onSubmitMissingFields = { first, last, username, legal ->
                                    authViewModel.submitMissingFields(first, last, username, legal)
                                },
                                onBackToWelcome = { authViewModel.returnToWelcomeStep() },
                                onDismissError = { authViewModel.dismissError() }
                            )
                        }
                        RootFlowDestination.MAIN -> {
                            val useDockedSidePanels = windowSpec.useSplitWorkspace && openTabs.isNotEmpty()
                            val isCompactHeight = windowSpec.isCompactHeight

                            val renderFileTree: @Composable (Modifier, Boolean) -> Unit = { treeModifier, isDocked ->
                                FileTreeView(
                                    modifier = treeModifier,
                                    rootNode = fileTree,
                                    activeFileUri = activeTabUri,
                                    currentProjectName = activeWorkspace?.name ?: currentProject?.name,
                                    activeWorkspace = activeWorkspace,
                                    workspaces = allWorkspaces,
                                    onSelectWorkspace = { id -> viewModel.switchWorkspace(id) },
                                    onCreateWorkspace = { name -> viewModel.createWorkspace(name) },
                                    onDeleteWorkspace = { id ->
                                        terminalViewModel.onWorkspaceDeleted(id)
                                        agentViewModel.onWorkspaceDeleted(id)
                                        viewModel.deleteWorkspace(id)
                                    },
                                    isSandboxInstalled = isSandboxInstalled,
                                    isUpdateAvailable = updateState is UpdateUIState.Available,
                                    onShowSandboxWarning = {
                                        showSandboxWarningDialog = true
                                    },
                                    onConfigureSandbox = {
                                        if (!isDocked) scope.launch { drawerState.close() }
                                        terminalViewModel.openSetupDialog()
                                    },
                                    onOpenSandboxWorkspace = {
                                        if (!isSandboxInstalled) {
                                            showSandboxWarningDialog = true
                                        } else {
                                            viewModel.openSandboxWorkspace()
                                        }
                                    },
                                    onCheckForUpdates = {
                                        updateViewModel.checkForUpdates(applicationContext, isManual = true)
                                    },
                                    onOpenStreak = {
                                        showDailyStreakDialog = true
                                    },
                                    onOpenSettings = {
                                        if (!isDocked) scope.launch { drawerState.close() }
                                        agentViewModel.toggleSettings()
                                    },
                                    onFileClick = { fileNode ->
                                        viewModel.openFile(fileNode)
                                        if (!isDocked) scope.launch { drawerState.close() }
                                    },
                                    onCreateFile = { parentUri, name ->
                                        if (!isSandboxInstalled) {
                                            showSandboxWarningDialog = true
                                        } else {
                                            viewModel.createFile(parentUri, name)
                                        }
                                    },
                                    onCreateDirectory = { parentUri, name ->
                                        if (!isSandboxInstalled) {
                                            showSandboxWarningDialog = true
                                        } else {
                                            viewModel.createDirectory(parentUri, name)
                                        }
                                    },
                                    onDeleteNode = { node ->
                                        viewModel.deleteNode(node)
                                    },
                                    onRenameNode = { node, newName ->
                                        viewModel.renameNode(node, newName)
                                    },
                                    onRefresh = {
                                        viewModel.refreshTree()
                                    },
                                    isDockedSidebar = isDocked
                                )
                            }

                            val availableModels by agentViewModel.availableModels.collectAsState()
                            LaunchedEffect(agentSettings.activeProvider, isAgentPanelOpen) {
                                if (isAgentPanelOpen) {
                                    agentViewModel.fetchModelsForProvider(agentSettings.activeProvider, forceRefresh = false)
                                }
                            }

                            val renderAgentPanel: @Composable (Modifier) -> Unit = { panelModifier ->
                                AgentChatPanel(
                                    messages = agentMessages,
                                    status = agentStatus,
                                    statusMessage = agentStatusMessage,
                                    pendingApproval = agentPendingApproval,
                                    settings = agentSettings,
                                    totalTokens = agentPromptTokens + agentCompletionTokens,
                                    sessions = agentSessions,
                                    activeSessionId = agentActiveSessionId,
                                    availableFiles = agentAvailableFiles,
                                    availableSlashCommands = agentSlashCommands,
                                    availableModels = availableModels,
                                    pendingAttachments = agentPendingAttachments,
                                    isImportingAttachments = isImportingAttachments,
                                    attachmentWarning = attachmentWarning,
                                    onPickPhotosAndVideos = {
                                        mediaPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                    onPickFiles = {
                                        filePickerLauncher.launch(arrayOf("*/*"))
                                    },
                                    onRemoveAttachment = { id ->
                                        agentViewModel.removePendingAttachment(id)
                                    },
                                    onDismissAttachmentWarning = {
                                        agentViewModel.dismissAttachmentWarning()
                                    },
                                    onSelectModel = { modelId ->
                                        agentViewModel.updateSettings(agentSettings.copy(activeModel = modelId))
                                    },
                                    onOpenSlashCommandManager = { agentViewModel.toggleSlashCommandManager(true) },
                                    onCreateSession = { agentViewModel.createNewSession() },
                                    onSwitchSession = { id -> agentViewModel.switchSession(id) },
                                    onDeleteSession = { id -> agentViewModel.deleteSession(id) },
                                    onRenameSession = { id, title -> agentViewModel.renameSession(id, title) },
                                    onSendPrompt = { prompt -> agentViewModel.sendPrompt(prompt) },
                                    onApproveTool = {
                                        feedback.success()
                                        agentViewModel.approvePendingTool()
                                        viewModel.refreshTree()
                                    },
                                    onRejectTool = {
                                        feedback.toggle(false)
                                        agentViewModel.rejectPendingTool()
                                    },
                                    onAnswerQuestion = { answers ->
                                        feedback.softTap()
                                        agentViewModel.answerQuestion(answers)
                                    },
                                    onCancelTask = {
                                        feedback.toggle(false)
                                        agentViewModel.cancelTask()
                                    },
                                    onRetryLastMessage = {
                                        feedback.agentSend()
                                        agentViewModel.retryLastMessage()
                                    },
                                    onClearChat = {
                                        feedback.toggle(false)
                                        agentViewModel.clearChat()
                                    },
                                    onOpenSettings = {
                                        feedback.sheetOpen()
                                        agentViewModel.toggleSettings()
                                    },
                                    onReviewDiff = { diff ->
                                        feedback.softTap()
                                        agentViewModel.openReviewDiff(diff)
                                    },
                                    onClose = {
                                        feedback.sheetClose()
                                        isAgentPanelOpen = false
                                    },
                                    modifier = panelModifier
                                )
                            }

                            Box(modifier = Modifier.fillMaxSize()) {
                    ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = !useDockedSidePanels && ((openTabs.isEmpty() && !hasActiveOverlay && !isUpdateDialogVisible) || drawerState.isOpen),
                    drawerContent = {
                        val drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
                        ModalDrawerSheet(
                            modifier = Modifier
                                .widthIn(max = 340.dp)
                                .fillMaxWidth(0.84f)
                                .fillMaxHeight(),
                            drawerShape = drawerShape,
                            drawerContainerColor = Color.Transparent,
                            drawerTonalElevation = 0.dp,
                            windowInsets = WindowInsets(0, 0, 0, 0)
                        ) {
                            renderFileTree(
                                Modifier
                                    .fillMaxSize()
                                    .clip(drawerShape),
                                false
                            )
                        }
                    }
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useDockedSidePanels && isSideTreeOpen) {
                            renderFileTree(
                                Modifier
                                    .width(268.dp)
                                    .fillMaxHeight(),
                                true
                            )
                        }

                        Scaffold(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            topBar = {
                                if (openTabs.isNotEmpty()) {
                                    val activeTab = openTabs.find { it.uri == activeTabUri }
                                    val logoRes = when (activeTab?.extension?.lowercase()) {
                                        "py" -> R.drawable.ic_logo_python
                                        "kt", "kts", "java" -> R.drawable.ic_logo_kotlin
                                        "js", "ts", "html", "css" -> R.drawable.ic_logo_nodejs
                                        "cpp", "c", "h", "hpp" -> R.drawable.ic_logo_cpp
                                        "sh", "bash" -> R.drawable.ic_logo_alpine
                                        else -> null
                                    }

                                    TopAppBar(
                                        expandedHeight = if (isCompactHeight) 52.dp else TopAppBarDefaults.TopAppBarExpandedHeight,
                                        title = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                WorkspaceDropdownSelector(
                                                    activeWorkspace = activeWorkspace,
                                                    workspaces = allWorkspaces,
                                                    onSelectWorkspace = { id -> viewModel.switchWorkspace(id) },
                                                    onCreateWorkspace = { name -> viewModel.createWorkspace(name) },
                                                    onDeleteWorkspace = { id ->
                                                        terminalViewModel.onWorkspaceDeleted(id)
                                                        agentViewModel.onWorkspaceDeleted(id)
                                                        viewModel.deleteWorkspace(id)
                                                    }
                                                )
                                                activeTab?.let { tab ->
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                        modifier = Modifier
                                                            .weight(1f, fill = false)
                                                            .height(34.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(KlixSurfaceCardItem)
                                                            .border(1.dp, KlixBorderHairline, RoundedCornerShape(10.dp))
                                                            .padding(horizontal = 10.dp)
                                                    ) {
                                                        if (logoRes != null) {
                                                            Image(
                                                                painter = painterResource(id = logoRes),
                                                                contentDescription = tab.name,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = tab.name,
                                                            style = KlixTypography.codePill,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            color = KlixInkPrimary
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        navigationIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .padding(start = 12.dp, end = 6.dp)
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(KlixSurfaceCardItem)
                                                    .border(1.dp, KlixBorderHairline, RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        if (useDockedSidePanels) {
                                                            feedback.softTap()
                                                            isSideTreeOpen = !isSideTreeOpen
                                                        } else {
                                                            scope.launch {
                                                                if (drawerState.isClosed) {
                                                                    feedback.sheetOpen()
                                                                    drawerState.open()
                                                                } else {
                                                                    feedback.sheetClose()
                                                                    drawerState.close()
                                                                }
                                                            }
                                                        }
                                                    }
                                                    .pressEffect(0.92f),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.ic_icon_menu),
                                                    contentDescription = "Menu",
                                                    tint = KlixInkPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        },
                                        actions = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(end = 12.dp)
                                            ) {
                                                // Streak Pill Button
                                                StreakPillButton(
                                                    streakCount = streakState.streakCount,
                                                    isClaimedToday = streakState.isClaimedToday,
                                                    onClick = { showDailyStreakDialog = true }
                                                )

                                                // Quick AI & Terminal buttons on landscape / tablet widths
                                                if (windowSpec.useTwoPane) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(if (isAgentPanelOpen) LimeBrandColor.copy(alpha = 0.22f) else KlixSurfaceCardItem)
                                                            .border(1.dp, if (isAgentPanelOpen) LimeBrandColor else KlixBorderHairline, RoundedCornerShape(10.dp))
                                                            .clickable {
                                                                val next = !isAgentPanelOpen
                                                                if (next) feedback.sheetOpen() else feedback.sheetClose()
                                                                if (useDockedSidePanels && next) isTerminalOpen = false
                                                                isAgentPanelOpen = next
                                                            }
                                                            .pressEffect(0.92f),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(id = R.drawable.ic_icon_agent),
                                                            contentDescription = "AI Assistant",
                                                            tint = if (isAgentPanelOpen) LimeBrandColor else KlixInkPrimary,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }

                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(if (isTerminalOpen) CyanBrandColor.copy(alpha = 0.20f) else KlixSurfaceCardItem)
                                                            .border(1.dp, if (isTerminalOpen) CyanBrandColor else KlixBorderHairline, RoundedCornerShape(10.dp))
                                                            .clickable {
                                                                val next = !isTerminalOpen
                                                                if (next) feedback.sheetOpen() else feedback.sheetClose()
                                                                if (useDockedSidePanels && next) isAgentPanelOpen = false
                                                                isTerminalOpen = next
                                                            }
                                                            .pressEffect(0.92f),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(id = R.drawable.ic_icon_terminal_prompt),
                                                            contentDescription = "Terminal",
                                                            tint = if (isTerminalOpen) CyanBrandColor else KlixInkPrimary,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }
                                                }

                                                // Primary Run Button (runs active file in terminal)
                                                Box(
                                                    modifier = Modifier
                                                        .height(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(LimeBrandColor)
                                                        .clickable {
                                                            activeTab?.let { tab ->
                                                                feedback.agentSend()
                                                                saveIfNeededAndRun(tab)
                                                            }
                                                        }
                                                        .pressEffect(0.92f)
                                                        .padding(horizontal = 12.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(id = R.drawable.ic_icon_play),
                                                            contentDescription = "Run",
                                                            modifier = Modifier.size(13.dp),
                                                            tint = Color(0xFF0C0D14)
                                                        )
                                                        Text(
                                                            text = "Run",
                                                            style = KlixTypography.codePill,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF0C0D14)
                                                        )
                                                    }
                                                }

                                                // Primary Save Button
                                                val isModified = activeTab?.isModified == true
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (isModified) LimeBrandColor else KlixSurfaceCardItem)
                                                        .border(
                                                            width = 1.dp,
                                                            color = if (isModified) Color.Transparent else KlixBorderHairline,
                                                            shape = RoundedCornerShape(10.dp)
                                                        )
                                                        .clickable(enabled = isModified) {
                                                            feedback.success()
                                                            viewModel.saveActiveTab()
                                                        }
                                                        .pressEffect(0.92f),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        painter = painterResource(id = R.drawable.ic_icon_save),
                                                        contentDescription = "Save",
                                                        tint = if (isModified) Color(0xFF0C0D14) else TextMuted,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }

                                                // State-Aware Overflow Menu
                                                Box {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(KlixSurfaceCardItem)
                                                            .border(1.dp, KlixBorderHairline, RoundedCornerShape(10.dp))
                                                            .clickable {
                                                                feedback.softTap()
                                                                isOverflowMenuExpanded = true
                                                            }
                                                            .pressEffect(0.92f),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            painter = painterResource(id = R.drawable.ic_icon_more_vert),
                                                            contentDescription = "More options",
                                                            tint = KlixInkPrimary,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    }

                                                    DropdownMenu(
                                                        expanded = isOverflowMenuExpanded,
                                                        onDismissRequest = { isOverflowMenuExpanded = false },
                                                        modifier = Modifier.background(GlassSurfaceColor)
                                                    ) {
                                                        // AI Assistant
                                                        DropdownMenuItem(
                                                            text = { Text("AI Assistant") },
                                                            leadingIcon = {
                                                                Icon(
                                                                    painter = painterResource(id = R.drawable.ic_icon_agent),
                                                                    contentDescription = null,
                                                                    tint = if (isAgentPanelOpen) LimeBrandColor else TextSecondary,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            },
                                                            onClick = {
                                                                isOverflowMenuExpanded = false
                                                                val next = !isAgentPanelOpen
                                                                if (next) feedback.sheetOpen() else feedback.sheetClose()
                                                                if (useDockedSidePanels && next) isTerminalOpen = false
                                                                isAgentPanelOpen = next
                                                            }
                                                        )

                                                        // Terminal
                                                        DropdownMenuItem(
                                                            text = { Text("Terminal") },
                                                            leadingIcon = {
                                                                Icon(
                                                                    painter = painterResource(id = R.drawable.ic_icon_terminal_prompt),
                                                                    contentDescription = null,
                                                                    tint = if (isTerminalOpen) CyanBrandColor else TextSecondary,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            },
                                                            onClick = {
                                                                isOverflowMenuExpanded = false
                                                                val next = !isTerminalOpen
                                                                if (next) feedback.sheetOpen() else feedback.sheetClose()
                                                                if (useDockedSidePanels && next) isAgentPanelOpen = false
                                                                isTerminalOpen = next
                                                            }
                                                        )

                                                        // Find & Replace
                                                        DropdownMenuItem(
                                                            text = { Text("Find & Replace") },
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = Icons.Default.Search,
                                                                    contentDescription = null,
                                                                    tint = if (isSearchOpen) CyanBrandColor else TextSecondary,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            },
                                                            onClick = {
                                                                isOverflowMenuExpanded = false
                                                                feedback.toggle(!isSearchOpen)
                                                                viewModel.toggleSearch()
                                                            }
                                                        )

                                                        // Word Wrap
                                                        DropdownMenuItem(
                                                            text = { Text("Word Wrap") },
                                                            leadingIcon = {
                                                                Icon(
                                                                    imageVector = Icons.AutoMirrored.Filled.WrapText,
                                                                    contentDescription = null,
                                                                    tint = if (isWordWrap) CyanBrandColor else TextSecondary,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            },
                                                            onClick = {
                                                                isOverflowMenuExpanded = false
                                                                feedback.toggle(!isWordWrap)
                                                                viewModel.toggleWordWrap()
                                                            }
                                                        )

                                                        // Settings
                                                        DropdownMenuItem(
                                                            text = { Text("Settings") },
                                                            leadingIcon = {
                                                                Icon(
                                                                    painter = painterResource(id = R.drawable.ic_icon_settings),
                                                                    contentDescription = null,
                                                                    tint = if (isAgentSettingsOpen) LimeBrandColor else TextSecondary,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            },
                                                            onClick = {
                                                                isOverflowMenuExpanded = false
                                                                feedback.sheetOpen()
                                                                agentViewModel.toggleSettings()
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        colors = TopAppBarDefaults.topAppBarColors(
                                            containerColor = KlixSurfaceSheet
                                        ),
                                        modifier = Modifier.border(0.5.dp, KlixBorderHairline)
                                    )
                                }
                            },
                            bottomBar = {
                                if (openTabs.isNotEmpty()) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (openTabs.isNotEmpty() && activeTabUri != null) {
                                            EditorAccessoryBar(
                                                controller = editorController,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }

                                        // Bottom Status Bar
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(if (isCompactHeight) 26.dp else 32.dp)
                                                .background(GlassSurfaceColor)
                                                .glassBorder(
                                                    RoundedCornerShape(0.dp),
                                                    strokeWidth = 0.5.dp,
                                                    highlightAlpha = 0.18f,
                                                    midAlpha = 0.05f
                                                )
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (isLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(12.dp),
                                                strokeWidth = 1.5.dp,
                                                color = LimeBrandColor
                                            )
                                        }
                                        Text(
                                            text = statusMessage ?: "Ready",
                                            fontSize = 11.sp,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val activeTab = openTabs.find { it.uri == activeTabUri }
                                        if (activeTab != null) {
                                            GlassBadge(
                                                text = activeTab.extension.uppercase().ifEmpty { "TEXT" },
                                                containerColor = CyanDimColor,
                                                textColor = CyanBrandColor
                                            )

                                            Text(
                                                text = "Ln ${cursorPosition.first}, Col ${cursorPosition.second}",
                                                fontSize = 10.5.sp,
                                                color = TextSecondary,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }

                                        // Zoom controls
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    feedback.keyTick(pitchScale = 0.96f)
                                                    viewModel.zoomOut()
                                                },
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .pressEffect(0.9f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ZoomOut,
                                                    contentDescription = "Zoom Out",
                                                    tint = TextMuted,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }

                                            Text(
                                                text = "${fontSizeSp.toInt()}pt",
                                                fontSize = 10.5.sp,
                                                color = TextSecondary,
                                                fontFamily = FontFamily.Monospace
                                            )

                                            IconButton(
                                                onClick = {
                                                    feedback.keyTick(pitchScale = 1.04f)
                                                    viewModel.zoomIn()
                                                },
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .pressEffect(0.9f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ZoomIn,
                                                    contentDescription = "Zoom In",
                                                    tint = TextMuted,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }
                    ) { innerPadding ->
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (openTabs.isNotEmpty()) innerPadding else PaddingValues(0.dp))
                                .background(DarkBg)
                        ) {
                            if (openTabs.isNotEmpty()) {
                                EditorTabBar(
                                    tabs = openTabs,
                                    activeTabUri = activeTabUri,
                                    onSelectTab = { uri -> viewModel.selectTab(uri) },
                                    onCloseTab = { uri ->
                                        val tab = openTabs.find { it.uri == uri }
                                        if (tab?.isModified == true) {
                                            pendingUnsavedTabToClose = tab
                                        } else {
                                            viewModel.closeTab(uri)
                                        }
                                    }
                                )

                                if (isSearchOpen) {
                                    FindReplaceBar(
                                        searchQuery = searchQuery,
                                        replaceQuery = replaceQuery,
                                        onSearchQueryChange = { q ->
                                            viewModel.setSearchQuery(q)
                                            editorController.search(q)
                                        },
                                        onReplaceQueryChange = { q ->
                                            viewModel.setReplaceQuery(q)
                                        },
                                        onFindNext = { editorController.findNext() },
                                        onFindPrevious = { editorController.findPrevious() },
                                        onReplaceCurrent = {
                                            editorController.replaceCurrent(replaceQuery)
                                        },
                                        onReplaceAll = {
                                            editorController.replaceAll(replaceQuery)
                                        },
                                        onClose = {
                                            editorController.stopSearch()
                                            viewModel.toggleSearch()
                                        }
                                    )
                                }

                                val activeTab = openTabs.find { it.uri == activeTabUri }
                                if (activeTab != null) {
                                    val activeChallenge = challengeViewModel.getChallengeForUri(activeTab.uri)
                                    val renderChallengeCard: @Composable (Modifier) -> Unit = { cardModifier ->
                                        if (activeChallenge != null) {
                                            val challengeProgress = challengeProfile.progressById[activeChallenge.id]
                                            ChallengeTrackerEditorCard(
                                                challenge = activeChallenge,
                                                progress = challengeProgress,
                                                currentCode = activeTab.content,
                                                totalPoints = challengeProfile.totalPoints,
                                                isVerifying = isChallengeVerifying,
                                                runtimeMissing = challengeRuntimeMissing,
                                                onRunAndVerify = {
                                                    if (activeTab.isModified) {
                                                        viewModel.saveActiveTab()
                                                    }
                                                    val challengeFile = File(activeWorkspaceDir, activeChallenge.relativeWorkspacePath)
                                                    val sandboxCwd = activeWorkspace?.relativePath ?: "/workspaces/default"
                                                    challengeViewModel.verifyAndRunChallenge(
                                                        challengeId = activeChallenge.id,
                                                        currentCode = activeTab.content,
                                                        challengeFile = challengeFile,
                                                        sandboxWorkingDir = sandboxCwd,
                                                        onComplete = { outcome ->
                                                            val cmd = "${activeChallenge.language.runCommandPrefix} ${activeChallenge.relativeWorkspacePath}"
                                                            terminalViewModel.logExternalExecution(
                                                                command = cmd,
                                                                stdout = outcome.stdout,
                                                                stderr = outcome.stderr,
                                                                exitCode = outcome.exitCode
                                                            )
                                                        }
                                                    )
                                                },
                                                onSetupSandbox = {
                                                    challengeViewModel.dismissRuntimeMissingPrompt()
                                                    terminalViewModel.openSetupDialog()
                                                },
                                                onAskBuddy = {
                                                    agentViewModel.updateWorkspaceContext(
                                                        workspaceUri = currentProject?.uri,
                                                        workspaceName = currentProject?.name ?: "Workspace",
                                                        activeFileName = activeTab.name,
                                                        activeFileContent = activeTab.content
                                                    )
                                                    val lastOut = challengeProgress?.lastOutput.orEmpty()
                                                    val lastErr = challengeProgress?.lastStderr.orEmpty()
                                                    val prompt = buildString {
                                                        append("Help me solve the daily coding challenge '${activeChallenge.title}' (${activeChallenge.difficulty.label}). ")
                                                        append("Problem: ${activeChallenge.description}\n")
                                                        if (lastOut.isNotBlank() || lastErr.isNotBlank()) {
                                                            append("My last tracked output was:\nstdout: $lastOut\nstderr: $lastErr\n")
                                                        }
                                                        append("Please give me a concise hint without rewriting everything unless asked.")
                                                    }
                                                    if (useDockedSidePanels) isTerminalOpen = false
                                                    isAgentPanelOpen = true
                                                    agentViewModel.sendPrompt(prompt)
                                                },
                                                onResetStarter = {
                                                    scope.launch {
                                                        val starter = challengeViewModel.resetChallengeToStarter(activeChallenge.id, activeWorkspaceDir)
                                                        if (starter != null) {
                                                            viewModel.updateActiveTabContent(starter)
                                                        }
                                                    }
                                                },
                                                modifier = cardModifier
                                            )
                                        }
                                    }

                                    val renderEditorPane: @Composable (Modifier) -> Unit = { editorModifier ->
                                        Box(
                                            modifier = editorModifier
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(KlixSurfaceCardItem)
                                                .border(1.dp, KlixBorderHairline, RoundedCornerShape(20.dp))
                                        ) {
                                            androidx.compose.runtime.key(activeTab.uri) {
                                                SoraEditorView(
                                                    content = activeTab.content,
                                                    extension = activeTab.extension,
                                                    isWordWrap = isWordWrap,
                                                    fontSizeSp = fontSizeSp,
                                                    onContentChange = { newContent ->
                                                        viewModel.updateActiveTabContent(newContent)
                                                        challengeViewModel.onCodeChanged(activeTab.uri, newContent)
                                                    },
                                                    onCursorChange = { line, col ->
                                                        viewModel.updateCursor(line, col)
                                                    },
                                                    controller = editorController,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }

                                    if (windowSpec.useTwoPane && activeChallenge != null) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        ) {
                                            renderEditorPane(
                                                Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .width(if (windowSpec.useSplitWorkspace) 310.dp else 248.dp)
                                                    .fillMaxHeight()
                                                    .verticalScroll(rememberScrollState())
                                                    .padding(top = 6.dp, bottom = 6.dp, end = 10.dp)
                                            ) {
                                                renderChallengeCard(Modifier.fillMaxWidth())
                                            }
                                        }
                                    } else {
                                        renderEditorPane(
                                            Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                        )

                                        if (activeChallenge != null) {
                                            renderChallengeCard(Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                                        } else if (!isCompactHeight) {
                                            // Screen 7: Klix Buddy Inline Assistant Card (hidden on short landscape screens to keep editor spacious)
                                            KlixBuddyCompanionCard(
                                                activeFileName = activeTab.name,
                                                onTriggerCommand = { cmd ->
                                                    agentViewModel.updateWorkspaceContext(
                                                        workspaceUri = currentProject?.uri,
                                                        workspaceName = currentProject?.name ?: "Workspace",
                                                        activeFileName = activeTab.name,
                                                        activeFileContent = activeTab.content
                                                    )
                                                    if (useDockedSidePanels) isTerminalOpen = false
                                                    isAgentPanelOpen = true
                                                    agentViewModel.sendPrompt(cmd)
                                                },
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Modern Home Dashboard when no tabs are open (Gemini Mockup 0)
                                HomeDashboard(
                                    userName = userName,
                                    onUpdateUserName = { newName ->
                                        userName = newName
                                        prefs.edit().putString("user_name", newName).apply()
                                        arenaViewModel.syncUserNameFromPrefs(newName)
                                    },
                                    currentWorkspaceName = activeWorkspace?.name ?: currentProject?.name ?: "Default Workspace",
                                    activeWorkspace = activeWorkspace,
                                    workspaces = allWorkspaces,
                                    onSelectWorkspace = { id -> viewModel.switchWorkspace(id) },
                                    onCreateWorkspace = { name -> viewModel.createWorkspace(name) },
                                    onDeleteWorkspace = { id ->
                                        terminalViewModel.onWorkspaceDeleted(id)
                                        agentViewModel.onWorkspaceDeleted(id)
                                        viewModel.deleteWorkspace(id)
                                    },
                                    streakCount = streakState.streakCount,
                                    isStreakClaimedToday = streakState.isClaimedToday,
                                    onOpenStreak = {
                                        feedback.sheetOpen()
                                        showDailyStreakDialog = true
                                    },
                                    onOpenDrawer = {
                                        feedback.sheetOpen()
                                        scope.launch { drawerState.open() }
                                    },
                                    isSandboxInstalled = isSandboxInstalled,
                                    onConfigureSandbox = {
                                        feedback.sheetOpen()
                                        terminalViewModel.openSetupDialog()
                                    },
                                    recentProjects = recentProjects,
                                    onSelectProject = { uri, name ->
                                        val match = allWorkspaces.find { it.rootUri == uri }
                                        if (match != null) {
                                            viewModel.switchWorkspace(match.id)
                                        } else {
                                            viewModel.openProject(uri, name)
                                        }
                                    },
                                    onOpenFolder = { showRecentProjectsDialog = true },
                                    selectedTab = NavTab.HOME,
                                    onSelectTab = { tab ->
                                        when (tab) {
                                            NavTab.HOME -> { /* already on home */ }
                                            NavTab.AGENT -> isAgentPanelOpen = true
                                            NavTab.TERMINAL -> isTerminalOpen = true
                                            NavTab.SETTINGS -> agentViewModel.toggleSettings()
                                        }
                                    },
                                    isNavDockVisible = !isAgentPanelOpen && !isTerminalOpen && !isAgentSettingsOpen && !showSandboxSetup && !showRecentProjectsDialog && !showDailyStreakDialog && !isDailyChallengesOpen && !isArenaOpen && !isSlashCommandManagerOpen && !showAgentPromptDialog && !showSandboxWarningDialog && activeDiff == null && agentDiffToReview == null && !isUpdateDialogVisible,
                                    monthActivities = streakState.monthActivities,
                                    totalMonthRuns = streakState.totalMonthRuns,
                                    challenges = challengeProfile.challenges,
                                    challengeProfile = challengeProfile,
                                    onOpenDailyChallenges = {
                                        feedback.sheetOpen()
                                        challengeViewModel.refreshIfNewDay()
                                        isDailyChallengesOpen = true
                                    },
                                    onOpenDuel = {
                                        feedback.sheetOpen()
                                        isArenaOpen = true
                                    }
                                )
                            }
                        }
                        }

                        if (useDockedSidePanels && (isAgentPanelOpen || isTerminalOpen)) {
                            Box(
                                modifier = Modifier
                                    .width(400.dp)
                                    .fillMaxHeight()
                                    .border(0.5.dp, KlixBorderHairline)
                            ) {
                                if (isTerminalOpen && !isAgentPanelOpen) {
                                    TerminalView(
                                        viewModel = terminalViewModel,
                                        onClose = {
                                            feedback.sheetClose()
                                            isTerminalOpen = false
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    renderAgentPanel(Modifier.fillMaxSize())
                                }
                            }
                        }
                    }
                    }
                }

                // Recent Projects Dialog
                if (showRecentProjectsDialog) {
                    RecentProjectsDialog(
                        projects = recentProjects,
                        onSelectProject = { uri, name ->
                            viewModel.openProject(uri, name)
                            showRecentProjectsDialog = false
                        },
                        onDismiss = { showRecentProjectsDialog = false }
                    )
                }

                // Diff Viewer Dialog (for Agent proposed diff reviews)
                activeDiff?.let { diff ->
                    DiffViewerDialog(
                        diff = diff,
                        onApply = {
                            feedback.success()
                            viewModel.applyActiveDiff()
                        },
                        onDiscard = {
                            feedback.sheetClose()
                            viewModel.discardActiveDiff()
                        }
                    )
                }

                // Ask Agent Dialog (triggered from widget or in-app)
                if (showAgentPromptDialog) {
                    AlertDialog(
                        onDismissRequest = { showAgentPromptDialog = false },
                        containerColor = DarkBg,
                        icon = {
                            Image(
                                painter = painterResource(id = R.drawable.klix_logo),
                                contentDescription = "Klix Robot",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                            )
                        },
                        title = {
                            Text(
                                text = "Hey! What shall we build?",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Describe a feature, bugfix, or command for Klix AI Agent:",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                                OutlinedTextField(
                                    value = agentPromptText,
                                    onValueChange = {
                                        feedback.typeDiff(agentPromptText, it)
                                        agentPromptText = it
                                    },
                                    placeholder = { Text("e.g. Add unit tests for user authentication", color = TextMuted) },
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 4
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    if (agentPromptText.isNotBlank()) {
                                        val prompt = agentPromptText.trim()
                                        showAgentPromptDialog = false
                                        agentPromptText = ""
                                        isAgentPanelOpen = true
                                        agentViewModel.sendPrompt(prompt)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AccentPrimary)
                            ) {
                                Text("Plan & Run")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showAgentPromptDialog = false }) {
                                Text("Cancel", color = TextSecondary)
                            }
                        }
                    )
                }

                // Agent Chat Panel (Full-Screen Overlay when not docked on large screens)
                AnimatedVisibility(
                    visible = isAgentPanelOpen && !useDockedSidePanels,
                    enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180))
                ) {
                    renderAgentPanel(Modifier.blockBackgroundTouches())
                }

                // Agent Diff Review Dialog
                agentDiffToReview?.let { diff ->
                    DiffViewerDialog(
                        diff = diff,
                        onApply = {
                            agentViewModel.approvePendingTool()
                            agentViewModel.closeReviewDiff()
                            viewModel.refreshTree()
                            diff.fileUri?.let { uri ->
                                val tab = openTabs.find { it.uri == uri }
                                if (tab != null) {
                                    viewModel.updateActiveTabContent(diff.modifiedText)
                                }
                            }
                        },
                        onDiscard = {
                            agentViewModel.closeReviewDiff()
                        }
                    )
                }

                // Agent Settings Dialog
                if (isAgentSettingsOpen) {
                    val availableModels by agentViewModel.availableModels.collectAsState()
                    val isFetchingModels by agentViewModel.isFetchingModels.collectAsState()
                    LaunchedEffect(Unit) {
                        arenaViewModel.refreshNetworkStatus()
                    }
                    AgentSettingsDialog(
                        currentSettings = agentSettings,
                        availableModels = availableModels,
                        isFetchingModels = isFetchingModels,
                        onGetApiKey = { provider -> agentViewModel.getApiKey(provider) },
                        onSaveApiKey = { provider, key -> agentViewModel.saveApiKey(provider, key) },
                        onSaveSettings = { updated -> agentViewModel.updateSettings(updated) },
                        onRefreshModels = { provider, key, forceRefresh -> agentViewModel.fetchModelsForProvider(provider, key, forceRefresh = forceRefresh) },
                        sandboxManager = terminalViewModel.sandboxManager,
                        onRunCommandInTerminal = { cmd ->
                            if (isAgentSettingsOpen) {
                                agentViewModel.toggleSettings()
                            }
                            isTerminalOpen = true
                            terminalViewModel.executeCommand(cmd)
                        },
                        onReplayOnboarding = {
                            isOnboardingCompleted = false
                        },
                        userName = userName,
                        userBio = userBio,
                        preferredLanguage = preferredLanguage,
                        arenaUiState = arenaUiState,
                        streakCount = streakState.streakCount,
                        totalMonthRuns = streakState.totalMonthRuns,
                        authUser = authUiState.user,
                        isSigningOut = authUiState.isSigningOut,
                        onSignOut = { authViewModel.signOut() },
                        onSaveProfile = { newName, newBio, newLang ->
                            userName = newName
                            userBio = newBio
                            preferredLanguage = newLang
                            prefs.edit()
                                .putString("user_name", newName)
                                .putString("user_bio", newBio)
                                .putString("preferred_language", newLang)
                                .apply()
                            arenaViewModel.syncUserNameFromPrefs(newName)
                        },
                        onDismiss = { agentViewModel.toggleSettings() }
                    )
                }

                // Custom Slash Commands Dialog
                if (isSlashCommandManagerOpen) {
                    CustomSlashCommandsDialog(
                        commands = agentSlashCommands,
                        onSaveCommand = { command -> agentViewModel.saveCustomCommand(command) },
                        onDeleteCommand = { id -> agentViewModel.deleteCustomCommand(id) },
                        onDismiss = { agentViewModel.toggleSlashCommandManager(false) }
                    )
                }

                // Terminal Page (Full-Screen Overlay when not docked on large screens)
                AnimatedVisibility(
                    visible = isTerminalOpen && !useDockedSidePanels,
                    enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180))
                ) {
                    TerminalView(
                        viewModel = terminalViewModel,
                        onClose = {
                            feedback.sheetClose()
                            isTerminalOpen = false
                        },
                        modifier = Modifier.blockBackgroundTouches()
                    )
                }

                // Sandbox Setup Dialog
                if (showSandboxSetup) {
                    SandboxSetupDialog(
                        sandboxManager = terminalViewModel.sandboxManager,
                        onRunCommandInTerminal = { cmd ->
                            if (isAgentSettingsOpen) {
                                agentViewModel.toggleSettings()
                            }
                            isTerminalOpen = true
                            terminalViewModel.executeCommand(cmd)
                        },
                        onDismiss = { terminalViewModel.closeSetupDialog() }
                    )
                }

                // Sandbox Warning Dialog
                if (showSandboxWarningDialog) {
                    SandboxWarningDialog(
                        onDismiss = { showSandboxWarningDialog = false },
                        onInstallSandbox = {
                            showSandboxWarningDialog = false
                            scope.launch { drawerState.close() }
                            terminalViewModel.openSetupDialog()
                        }
                    )
                }

                // On-Demand Toolchain Download Bento Dialog (when running JS/C/C++ or setting up Python)
                pendingToolchainPromptId?.let { promptToolId ->
                    ToolchainDownloadDialog(
                        toolId = promptToolId,
                        spec = terminalViewModel.sandboxManager.getOnDemandSpec(promptToolId),
                        downloadState = activeDownload,
                        onStartDownload = {
                            terminalViewModel.sandboxManager.launchInstallToolchain(promptToolId) { result ->
                                result.onSuccess {
                                    val tabToRun = pendingRunTabAfterDownload
                                    pendingToolchainPromptId = null
                                    pendingRunTabAfterDownload = null
                                    if (tabToRun != null) {
                                        val rerun = LanguageRunner.resolveRunCommand(
                                            tab = tabToRun,
                                            workspace = activeWorkspace,
                                            sandboxManager = terminalViewModel.sandboxManager
                                        )
                                        if (rerun.command != null) {
                                            StreakManager.recordActivityRun(
                                                context = applicationContext,
                                                activityType = StreakActivityType.CODE_RUN
                                            )
                                            terminalViewModel.executeCommand(rerun.command)
                                            isTerminalOpen = true
                                        }
                                    }
                                }.onFailure { err ->
                                    Toast.makeText(
                                        applicationContext,
                                        err.message ?: "Failed to install runtime",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        onCancelDownload = {
                            terminalViewModel.sandboxManager.cancelActiveDownload()
                            pendingToolchainPromptId = null
                            pendingRunTabAfterDownload = null
                        },
                        onDismiss = {
                            pendingToolchainPromptId = null
                            pendingRunTabAfterDownload = null
                            terminalViewModel.sandboxManager.dismissDownloadBanner()
                        }
                    )
                }

                // Global Floating Bento Download Card (visible whenever any download runs outside the modal/settings)
                if (activeDownload != null &&
                    pendingToolchainPromptId == null &&
                    !showSandboxSetup &&
                    !isAgentSettingsOpen
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        ActiveDownloadBentoCard(
                            downloadState = activeDownload,
                            visible = true,
                            onCancel = { terminalViewModel.sandboxManager.cancelActiveDownload() },
                            onDismiss = { terminalViewModel.sandboxManager.dismissDownloadBanner() },
                            modifier = Modifier.statusBarsPadding()
                        )
                    }
                }

                // Daily Streak Dialog
                if (showDailyStreakDialog) {
                    DailyStreakDialog(
                        mission = currentStreakMission,
                        onStartMission = { mission ->
                            showDailyStreakDialog = false
                            when (mission.kind) {
                                StreakMissionKind.COMPLETE_CHALLENGE -> {
                                    val targetChallengeId = mission.challengeId
                                    val alreadyOpen = currentOpenTab != null &&
                                        challengeViewModel.getChallengeForUri(currentOpenTab.uri)?.id == targetChallengeId
                                    if (!alreadyOpen && targetChallengeId != null) {
                                        scope.launch {
                                            val file = challengeViewModel.prepareChallengeFile(
                                                challengeId = targetChallengeId,
                                                workspaceDir = activeWorkspaceDir
                                            )
                                            if (file != null) {
                                                viewModel.refreshTree()
                                                viewModel.openFile(
                                                    FileNode(
                                                        uri = Uri.fromFile(file),
                                                        name = file.name,
                                                        isDirectory = false
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                                StreakMissionKind.PLAY_GAME -> {
                                    isArenaOpen = true
                                    arenaViewModel.startChallenge(
                                        gameType = mission.arenaGameType ?: ArenaGameType.SCHULTE_TABLE,
                                        schulteGridSize = mission.schulteGridSize
                                    )
                                }
                                StreakMissionKind.RUN_CODE -> {
                                    val targetTab = currentOpenTab?.takeIf {
                                        mission.targetFileName == null || it.name == mission.targetFileName
                                    }
                                    if (targetTab != null) {
                                        saveIfNeededAndRun(targetTab)
                                    } else if (mission.targetFilePath != null) {
                                        val file = File(mission.targetFilePath)
                                        if (file.exists()) {
                                            val uri = Uri.fromFile(file)
                                            viewModel.openFile(
                                                FileNode(
                                                    uri = uri,
                                                    name = file.name,
                                                    isDirectory = false
                                                )
                                            )
                                            executeRunForTab(
                                                EditorTab(
                                                    uri = uri,
                                                    name = file.name,
                                                    content = ""
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        onDismiss = { showDailyStreakDialog = false }
                    )
                }

                // Arena Screen Overlay
                AnimatedVisibility(
                    visible = isArenaOpen,
                    enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180))
                ) {
                    ArenaScreen(
                        viewModel = arenaViewModel,
                        workspaceDir = activeWorkspaceDir,
                        sandboxWorkingDir = activeWorkspace?.relativePath ?: "/workspaces/default",
                        onOpenSandboxSetup = { terminalViewModel.openSetupDialog() },
                        onClose = { isArenaOpen = false }
                    )
                }

                // Daily Challenges Carousel Overlay
                AnimatedVisibility(
                    visible = isDailyChallengesOpen,
                    enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(260, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180))
                ) {
                    DailyChallengesCarouselScreen(
                        challenges = challengeProfile.challenges,
                        profileState = challengeProfile,
                        onSolveChallenge = { challenge ->
                            scope.launch {
                                val file = challengeViewModel.prepareChallengeFile(
                                    challengeId = challenge.id,
                                    workspaceDir = activeWorkspaceDir
                                )
                                if (file != null) {
                                    viewModel.refreshTree()
                                    viewModel.openFile(
                                        FileNode(
                                            uri = Uri.fromFile(file),
                                            name = file.name,
                                            isDirectory = false
                                        )
                                    )
                                    isDailyChallengesOpen = false
                                }
                            }
                        },
                        onRefreshChallenges = { challengeViewModel.refreshDailyChallenges() },
                        onClose = { isDailyChallengesOpen = false }
                    )
                }

                // Challenge Solved Celebration & Points Dialog
                challengeRewardEvent?.let { reward ->
                    ChallengeSolvedDialog(
                        reward = reward,
                        streakCount = streakState.streakCount,
                        isStreakClaimedToday = streakState.isClaimedToday,
                        onBackToChallenges = {
                            challengeViewModel.dismissRewardEvent()
                            isDailyChallengesOpen = true
                        },
                        onKeepCoding = {
                            challengeViewModel.dismissRewardEvent()
                        }
                    )
                }

                if (showNotificationPermissionCard && !hasSystemNotificationPermission) {
                    NotificationPermissionBentoCard(
                        onEnableClick = {
                            feedback.softTap()
                            if (KlixNotificationManager.canShowNativePermissionDialog(
                                    activity = this@MainActivity,
                                    runtime = notifRuntimeState
                                )
                            ) {
                                showNotificationPermissionCard = false
                                lastNativePromptLaunchAtMs = System.currentTimeMillis()
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                showNotificationPermissionCard = false
                                dismissedInEpoch = appOpenEpoch
                                returningFromNativeSettings = true
                                KlixNotificationManager.openNativeNotificationSettings(this@MainActivity)
                            }
                        },
                        onDismiss = {
                            feedback.sheetClose()
                            showNotificationPermissionCard = false
                            dismissedInEpoch = appOpenEpoch
                        }
                    )
                }

                // Unsaved Changes Confirmation Dialog
                pendingUnsavedTabToClose?.let { tab ->
                    UnsavedChangesDialog(
                        tab = tab,
                        onSaveAndClose = {
                            feedback.success()
                            KlixTelemetry.recordBreadcrumb(
                                category = "editor.lifecycle",
                                message = "Unsaved changes: Save & Close",
                                data = mapOf("file" to tab.name)
                            )
                            viewModel.saveAndCloseTab(tab.uri)
                            pendingUnsavedTabToClose = null
                        },
                        onCloseWithoutSaving = {
                            feedback.toggle(false)
                            KlixTelemetry.recordBreadcrumb(
                                category = "editor.lifecycle",
                                message = "Unsaved changes: Close without saving",
                                data = mapOf("file" to tab.name)
                            )
                            viewModel.closeTab(tab.uri)
                            pendingUnsavedTabToClose = null
                        },
                        onCancel = {
                            feedback.sheetClose()
                            KlixTelemetry.recordBreadcrumb(
                                category = "editor.lifecycle",
                                message = "Unsaved changes: Keep editing",
                                data = mapOf("file" to tab.name)
                            )
                            pendingUnsavedTabToClose = null
                        }
                    )
                }

                // Full-screen In-App Update Overlay
                AnimatedVisibility(
                    visible = isUpdateDialogVisible,
                    enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.98f, animationSpec = tween(180))
                ) {
                    UpdateDialog(
                        state = updateState,
                        onOpenInBrowser = { url -> updateViewModel.openInBrowser(this@MainActivity, url) },
                        onDismiss = { postpone -> updateViewModel.dismissDialog(applicationContext, postpone) }
                    )
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    StreakUnlockedToastBanner(
                        event = activeStreakUnlockedBanner,
                        onClick = {
                            activeStreakUnlockedBanner = null
                            showDailyStreakDialog = true
                        }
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
