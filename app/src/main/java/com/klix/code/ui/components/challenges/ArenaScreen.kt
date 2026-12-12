package com.klix.code.ui.components.challenges

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.klix.code.R
import com.klix.code.data.arena.ArenaConnectionMode
import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.arena.ArenaPlayer
import com.klix.code.data.arena.ArenaRankingsState
import com.klix.code.data.arena.ArenaSprintCatalog
import com.klix.code.data.arena.SchulteTableEngine
import com.klix.code.ui.components.glass.blockBackgroundTouches
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.theme.KlixBgRootGradient
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.theme.LocalIsDarkTheme
import com.klix.code.ui.viewmodel.ActiveArenaGameState
import com.klix.code.ui.viewmodel.ArenaUiState
import com.klix.code.ui.viewmodel.ArenaViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ScoreboardTab {
    LIVE_ROOM,
    RANKINGS
}

@Composable
fun ArenaScreen(
    viewModel: ArenaViewModel,
    workspaceDir: File,
    sandboxWorkingDir: String?,
    onOpenSandboxSetup: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val feedback = rememberKlixFeedback()

    var showHostDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showLeaveRoomConfirm by remember { mutableStateOf(false) }
    var showClearRankingsConfirm by remember { mutableStateOf(false) }
    var selectedChallengeForLaunch by remember { mutableStateOf<ArenaGameType?>(null) }
    var selectedScoreboardTab by remember { mutableStateOf(ScoreboardTab.LIVE_ROOM) }

    LaunchedEffect(Unit) {
        viewModel.refreshNetworkStatus()
    }

    LaunchedEffect(viewModel, feedback) {
        viewModel.audioCues.collect { cue ->
            feedback.perform(cue.event, pitchScale = cue.pitchScale)
        }
    }

    // Automatically dismiss Join dialog once client successfully joins a room
    LaunchedEffect(uiState.connectionMode, uiState.isConnectingToRoom, uiState.roomCode) {
        if (uiState.connectionMode == ArenaConnectionMode.CLIENT &&
            !uiState.isConnectingToRoom &&
            !uiState.roomCode.isNullOrBlank()
        ) {
            showJoinDialog = false
        }
    }

    // Intercept system back cleanly across sub-screens & dialogs
    BackHandler(enabled = true) {
        when {
            showClearRankingsConfirm -> showClearRankingsConfirm = false
            showLeaveRoomConfirm -> showLeaveRoomConfirm = false
            selectedChallengeForLaunch != null -> selectedChallengeForLaunch = null
            showJoinDialog -> {
                viewModel.stopScanningRooms()
                showJoinDialog = false
            }
            showHostDialog -> showHostDialog = false
            uiState.activeGame != ActiveArenaGameState.Idle -> viewModel.endMatchOrLeaveGame()
            uiState.connectionMode != ArenaConnectionMode.SOLO -> showLeaveRoomConfirm = true
            else -> onClose()
        }
    }

    // Active Game / Match State Overlay
    when (val active = uiState.activeGame) {
        is ActiveArenaGameState.Countdown -> {
            ArenaCountdownScreen(
                state = active,
                players = uiState.roomPlayers,
                onCancel = { viewModel.endMatchOrLeaveGame() }
            )
            return
        }
        is ActiveArenaGameState.SchultePlaying -> {
            SchulteTableGameScreen(
                state = active,
                players = uiState.roomPlayers,
                isHost = uiState.connectionMode == ArenaConnectionMode.HOST,
                onCellTap = viewModel::onSchulteCellTap,
                onFinishEarlyOrLeave = viewModel::endMatchOrLeaveGame
            )
            return
        }
        is ActiveArenaGameState.BlockMemoryPlaying -> {
            BlockMemoryGameScreen(
                state = active,
                players = uiState.roomPlayers,
                isHost = uiState.connectionMode == ArenaConnectionMode.HOST,
                onCellTap = viewModel::onBlockMemoryCellTap,
                onFinishEarlyOrLeave = viewModel::endMatchOrLeaveGame
            )
            return
        }
        is ActiveArenaGameState.CodingSprintPlaying -> {
            CodingSprintDuelScreen(
                state = active,
                players = uiState.roomPlayers,
                isHost = uiState.connectionMode == ArenaConnectionMode.HOST,
                onCodeChange = viewModel::onCodingSprintCodeChange,
                onRunAndVerify = {
                    viewModel.verifyCodingSprintSolution(
                        workspaceDir = workspaceDir,
                        sandboxWorkingDir = sandboxWorkingDir
                    )
                },
                onResetStarter = viewModel::resetCodingSprintStarter,
                onOpenSandboxSetup = onOpenSandboxSetup,
                onFinishEarlyOrLeave = viewModel::endMatchOrLeaveGame
            )
            return
        }
        is ActiveArenaGameState.MatchResults -> {
            ArenaMatchResultScreen(
                state = active,
                isHost = uiState.connectionMode == ArenaConnectionMode.HOST,
                onPlayAgain = {
                    viewModel.startChallenge(
                        gameType = active.gameType,
                        schulteGridSize = active.schulteGridSize ?: SchulteTableEngine.DEFAULT_GRID_SIZE
                    )
                },
                onBackToLobby = viewModel::dismissMatchResults
            )
            return
        }
        ActiveArenaGameState.Idle -> Unit
    }

    val scrollState = rememberScrollState()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .blockBackgroundTouches()
            .background(KlixBgRootGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val useTwoPane = maxWidth >= 600.dp

        Column(
            modifier = Modifier
                .widthIn(max = if (useTwoPane) 1020.dp else androidx.compose.ui.unit.Dp.Unspecified)
                .fillMaxSize()
                .padding(horizontal = if (useTwoPane) 24.dp else 18.dp, vertical = 12.dp)
        ) {
            // 1. Top Navigation Row
            ArenaTopBar(
                uiState = uiState,
                onBackClick = {
                    if (uiState.connectionMode != ArenaConnectionMode.SOLO) {
                        showLeaveRoomConfirm = true
                    } else {
                        onClose()
                    }
                },
                isDark = isDark
            )

            // Optional error / connection banner
            if (!uiState.errorBanner.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isDark) Color(0xFF3B181E) else Color(0xFFFEE2E2))
                        .clickable { viewModel.clearBanners() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = uiState.errorBanner.orEmpty(),
                        style = KlixTypography.caption.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                        color = if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = if (isDark) Color(0xFFFCA5A5) else Color(0xFFB91C1C),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            val renderScoreboard: @Composable (Modifier) -> Unit = { mod ->
                ArenaLiveScoreboardCard(
                    uiState = uiState,
                    selectedTab = selectedScoreboardTab,
                    onSelectTab = {
                        if (selectedScoreboardTab != it) feedback.tabSwitch()
                        selectedScoreboardTab = it
                    },
                    isDark = isDark,
                    onRoomBadgeClick = {
                        when (uiState.connectionMode) {
                            ArenaConnectionMode.HOST -> showHostDialog = true
                            ArenaConnectionMode.CLIENT -> {
                                val code = uiState.roomCode ?: return@ArenaLiveScoreboardCard
                                copyTextToClipboard(context, "Arena Room Code", "#$code")
                                Toast.makeText(context, "Copied Room #$code", Toast.LENGTH_SHORT).show()
                            }
                            ArenaConnectionMode.SOLO -> showJoinDialog = true
                        }
                    },
                    onClearRankingsRequest = { showClearRankingsConfirm = true },
                    modifier = mod
                )
            }

            val renderChallengeList: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Choose Challenge",
                        style = KlixTypography.sheetHeader.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = KlixInkPrimary,
                        modifier = Modifier.padding(start = 2.dp)
                    )

                    ArenaGameType.entries.forEach { gameType ->
                        val personalBestText = personalBestBadgeForGame(gameType, uiState.rankings)
                        ArenaChallengeCard(
                            gameType = gameType,
                            personalBestPill = personalBestText,
                            isDark = isDark,
                            onClick = {
                                feedback.softTap()
                                selectedChallengeForLaunch = gameType
                            }
                        )
                    }
                }
            }

            // 2. Scrollable Body (2-pane on wide/landscape screens, single column on portrait phones)
            if (useTwoPane) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        renderScoreboard(Modifier.fillMaxWidth())
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        renderChallengeList(Modifier.fillMaxWidth())
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .padding(top = 4.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    renderScoreboard(Modifier.fillMaxWidth())
                    renderChallengeList(Modifier.fillMaxWidth())
                }
            }

            // 3. Bottom Action Buttons (Mini-Militia Local Hotspot Host/Join)
            ArenaBottomActionBar(
                uiState = uiState,
                isDark = isDark,
                onHostClick = {
                    feedback.softTap()
                    if (uiState.connectionMode == ArenaConnectionMode.HOST) {
                        showHostDialog = true
                    } else {
                        viewModel.startHostingRoom()
                        showHostDialog = true
                    }
                },
                onJoinHotspotClick = {
                    feedback.sheetOpen()
                    showJoinDialog = true
                },
                onToggleReady = {
                    feedback.toggle(true)
                    viewModel.toggleLocalReady()
                },
                onLeaveRoom = {
                    feedback.softTap()
                    showLeaveRoomConfirm = true
                }
            )
        }
    }

    // Host Room Info & Lobby Dialog
    if (showHostDialog && uiState.connectionMode == ArenaConnectionMode.HOST) {
        val code = uiState.roomCode.orEmpty()
        ArenaHostRoomDialog(
            roomCode = code,
            hostIp = uiState.hostIp,
            tcpPort = uiState.tcpPort,
            networkStatus = uiState.networkStatus,
            players = uiState.roomPlayers,
            isDark = isDark,
            onCopyInfo = { value ->
                copyTextToClipboard(context, "Klix Arena Room", value)
                Toast.makeText(context, "Copied $value", Toast.LENGTH_SHORT).show()
            },
            onShareInvite = {
                val ipLine = if (!uiState.hostIp.isNullOrBlank()) " (${uiState.hostIp}:${uiState.tcpPort})" else ""
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Join my KlixCode Arena on local Wi-Fi/Hotspot! Room #$code$ipLine"
                    )
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Arena Room"))
            },
            onRefreshNetwork = viewModel::refreshNetworkStatus,
            onStopHosting = {
                showHostDialog = false
                viewModel.leaveRoom()
            },
            onDismiss = { showHostDialog = false }
        )
    }

    // Join Nearby Hotspot / LAN Games Scanner Dialog
    if (showJoinDialog) {
        ArenaJoinHotspotDialog(
            discoveredRooms = uiState.discoveredRooms,
            isScanning = uiState.isScanningRooms,
            isConnecting = uiState.isConnectingToRoom,
            networkStatus = uiState.networkStatus,
            errorBanner = uiState.errorBanner,
            isDark = isDark,
            onStartScan = viewModel::startScanningRooms,
            onStopScan = viewModel::stopScanningRooms,
            onJoinRoom = viewModel::joinDiscoveredRoom,
            onJoinManual = viewModel::joinByCodeOrIp,
            onDismiss = {
                viewModel.stopScanningRooms()
                showJoinDialog = false
            }
        )
    }

    // Confirm leaving active room
    if (showLeaveRoomConfirm) {
        val containerBg = if (isDark) Color(0xFF161D2E) else Color.White
        val isHost = uiState.connectionMode == ArenaConnectionMode.HOST
        AlertDialog(
            onDismissRequest = { showLeaveRoomConfirm = false },
            containerColor = containerBg,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = if (isHost) "End Hosted Room?" else "Leave Room #${uiState.roomCode.orEmpty()}?",
                    style = KlixTypography.sheetHeader,
                    color = KlixInkPrimary
                )
            },
            text = {
                Text(
                    text = if (isHost) {
                        "Closing the room will disconnect all connected players on your Hotspot."
                    } else {
                        "You will return to Solo mode."
                    },
                    style = KlixTypography.bodySecondary,
                    color = KlixInkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveRoomConfirm = false
                        viewModel.leaveRoom()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF4444),
                        contentColor = Color.White
                    )
                ) {
                    Text(if (isHost) "End Room" else "Leave", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveRoomConfirm = false }) {
                    Text("Stay", color = KlixInkSecondary)
                }
            }
        )
    }

    // Confirm clearing local rankings
    if (showClearRankingsConfirm) {
        val containerBg = if (isDark) Color(0xFF161D2E) else Color.White
        AlertDialog(
            onDismissRequest = { showClearRankingsConfirm = false },
            containerColor = containerBg,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text("Reset Arena Rankings?", style = KlixTypography.sheetHeader, color = KlixInkPrimary)
            },
            text = {
                Text(
                    text = "This clears your recorded local Arena stats, personal bests, and match history.",
                    style = KlixTypography.bodySecondary,
                    color = KlixInkSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearRankingsConfirm = false
                        viewModel.clearAllRankings()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEF4444),
                        contentColor = Color.White
                    )
                ) {
                    Text("Reset", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearRankingsConfirm = false }) {
                    Text("Cancel", color = KlixInkSecondary)
                }
            }
        )
    }

    // Challenge Launch / Config Dialog
    selectedChallengeForLaunch?.let { gameType ->
        ArenaChallengeLaunchDialog(
            gameType = gameType,
            uiState = uiState,
            isDark = isDark,
            onStart = { selectedCodingId, selectedSchulteGrid ->
                feedback.softTap()
                selectedChallengeForLaunch = null
                viewModel.startChallenge(
                    gameType = gameType,
                    codingChallengeId = selectedCodingId,
                    schulteGridSize = selectedSchulteGrid
                )
            },
            onHostNow = {
                selectedChallengeForLaunch = null
                viewModel.startHostingRoom()
                showHostDialog = true
            },
            onToggleReady = {
                viewModel.toggleLocalReady()
                selectedChallengeForLaunch = null
            },
            onDismiss = { selectedChallengeForLaunch = null }
        )
    }
}

@Composable
private fun ArenaTopBar(
    uiState: ArenaUiState,
    onBackClick: () -> Unit,
    isDark: Boolean
) {
    val pillBg = if (isDark) Color(0xFF1E2638) else Color.White
    val isInRoom = uiState.connectionMode != ArenaConnectionMode.SOLO
    val feedback = rememberKlixFeedback()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(42.dp)
                .shadow(
                    elevation = 5.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x1C0F172A),
                    spotColor = Color(0x140F172A)
                )
                .clip(CircleShape)
                .background(pillBg)
                .clickable {
                    feedback.sheetClose()
                    onBackClick()
                }
                .pressEffect(0.92f),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = KlixInkPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Text(
            text = "Arena",
            style = KlixTypography.screenTitle.copy(
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = KlixInkPrimary,
            modifier = Modifier.align(Alignment.Center)
        )

        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .height(36.dp)
                .shadow(
                    elevation = 5.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x1C0F172A),
                    spotColor = Color(0x140F172A)
                )
                .clip(CircleShape)
                .background(pillBg)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (isInRoom) "${uiState.roomPlayers.size} in Room" else "Solo",
                style = KlixTypography.bodySecondary.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = KlixInkPrimary
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isInRoom) Color(0xFF5DC472) else Color(0xFF94A3B8))
            )
        }
    }
}

@Composable
private fun ArenaLiveScoreboardCard(
    uiState: ArenaUiState,
    selectedTab: ScoreboardTab,
    onSelectTab: (ScoreboardTab) -> Unit,
    isDark: Boolean,
    onRoomBadgeClick: () -> Unit,
    onClearRankingsRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardBg = if (isDark) Color(0xFF161D2E) else Color.White
    val roomPillBg = if (isDark) Color(0xFF232C46) else Color(0xFFDCEAFB)
    val roomPillFg = if (isDark) Color(0xFF93C5FD) else Color(0xFF0F172A)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 28.dp)
    ) {
        // Dual Peeking Klix Bot Mascots + Lightning Bolt behind top-right of the card
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 18.dp)
                .offset(y = (-34).dp)
                .zIndex(0f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((-6).dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.mascot_peeking),
                contentDescription = "Klix Challenger 1",
                modifier = Modifier
                    .size(width = 62.dp, height = 35.dp)
                    .graphicsLayer { scaleX = -1f }
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_arena_bolt),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier
                    .size(18.dp)
                    .offset(y = (-3).dp)
            )
            Image(
                painter = painterResource(id = R.drawable.mascot_peeking),
                contentDescription = "Klix Challenger 2",
                modifier = Modifier
                    .size(width = 62.dp, height = 35.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = Color(0x1F0F172A),
                    spotColor = Color(0x140F172A)
                )
                .clip(RoundedCornerShape(26.dp))
                .background(cardBg)
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            // Header: Live Room / Rankings tabs + Room Code Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF1F273B) else Color(0xFFEDF2F8))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ScoreboardTabChip(
                        label = if (uiState.connectionMode == ArenaConnectionMode.SOLO) "Live" else "Room",
                        selected = selectedTab == ScoreboardTab.LIVE_ROOM,
                        isDark = isDark,
                        onClick = { onSelectTab(ScoreboardTab.LIVE_ROOM) }
                    )
                    ScoreboardTabChip(
                        label = "Rankings",
                        selected = selectedTab == ScoreboardTab.RANKINGS,
                        isDark = isDark,
                        onClick = { onSelectTab(ScoreboardTab.RANKINGS) }
                    )
                }

                val badgeLabel = when (uiState.connectionMode) {
                    ArenaConnectionMode.HOST -> "Host #${uiState.roomCode.orEmpty()}"
                    ArenaConnectionMode.CLIENT -> "Room #${uiState.roomCode.orEmpty()}"
                    ArenaConnectionMode.SOLO -> "Offline • Solo"
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(roomPillBg)
                        .clickable(onClick = onRoomBadgeClick)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        style = KlixTypography.caption.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = roomPillFg
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (selectedTab) {
                ScoreboardTab.LIVE_ROOM -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.roomPlayers.forEach { player ->
                            ArenaScoreboardRow(
                                player = player,
                                isDark = isDark
                            )
                        }
                    }

                    if (uiState.connectionMode == ArenaConnectionMode.CLIENT) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Connected to ${uiState.roomName}",
                            style = KlixTypography.caption.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                            color = if (isDark) Color(0xFF93C5FD) else Color(0xFF1E40AF)
                        )
                    }
                }

                ScoreboardTab.RANKINGS -> {
                    ArenaRankingsContent(
                        rankings = uiState.rankings,
                        isDark = isDark,
                        onClearRequest = onClearRankingsRequest
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreboardTabChip(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val feedback = rememberKlixFeedback()
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (selected) {
                    if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14)
                } else {
                    Color.Transparent
                }
            )
            .clickable {
                feedback.softTap()
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = KlixTypography.caption.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
            color = if (selected) {
                if (isDark) Color(0xFF0C0D14) else Color.White
            } else {
                KlixInkSecondary
            }
        )
    }
}

@Composable
private fun ArenaRankingsContent(
    rankings: ArenaRankingsState,
    isDark: Boolean,
    onClearRequest: () -> Unit
) {
    val tileBg = if (isDark) Color(0xFF1F273B) else Color(0xFFEDF2F8)
    val stats = rankings.stats

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Core aggregate stats
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RankingStatBox(
                label = "Total Pts",
                value = "${stats.totalArenaPoints}",
                bg = tileBg,
                modifier = Modifier.weight(1f)
            )
            RankingStatBox(
                label = "LAN Wins",
                value = "${stats.matchesWon}",
                bg = tileBg,
                modifier = Modifier.weight(1f)
            )
            RankingStatBox(
                label = "Matches",
                value = "${stats.matchesPlayed}",
                bg = tileBg,
                modifier = Modifier.weight(1f)
            )
        }

        if (rankings.peerStandings.isEmpty() && rankings.recentMatches.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(tileBg)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "No matches yet.",
                    style = KlixTypography.caption.copy(fontSize = 12.sp),
                    color = KlixInkSecondary
                )
            }
        } else {
            if (rankings.peerStandings.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "STANDINGS",
                        style = KlixTypography.caption.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                        color = KlixInkSecondary
                    )
                    Text(
                        text = "Reset",
                        style = KlixTypography.caption.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFEF4444),
                        modifier = Modifier.clickable(onClick = onClearRequest)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rankings.peerStandings.take(3).forEachIndexed { idx, peer ->
                        val rowBg = if (peer.isLocalUser) Color(0xFFD5FB66) else tileBg
                        val fg = if (peer.isLocalUser) Color(0xFF0C0D14) else KlixInkPrimary
                        val subFg = if (peer.isLocalUser) Color(0xFF365314) else KlixInkSecondary
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CircleShape)
                                .background(rowBg)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = KlixTypography.bodyPrimary.copy(fontSize = 13.sp),
                                color = fg
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (peer.isLocalUser) "${peer.displayName} (You)" else peer.displayName,
                                    style = KlixTypography.cardTitle.copy(fontSize = 13.5.sp),
                                    color = fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${peer.matchesPlayed} played • ${peer.wins} wins",
                                    style = KlixTypography.caption.copy(fontSize = 10.5.sp),
                                    color = subFg
                                )
                            }
                            Text(
                                text = "${peer.totalPoints} pts",
                                style = KlixTypography.cardTitle.copy(fontSize = 13.5.sp),
                                color = fg
                            )
                        }
                    }
                }
            }

            if (rankings.recentMatches.isNotEmpty()) {
                Text(
                    text = "RECENT MATCHES",
                    style = KlixTypography.caption.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                    color = KlixInkSecondary
                )
                val dateFmt = remember { SimpleDateFormat("MMM d, HH:mm", Locale.US) }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 166.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(rankings.recentMatches, key = { it.matchId }) { match ->
                        val myRow = match.placements.firstOrNull { it.isCurrentUser } ?: match.placements.firstOrNull()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(tileBg)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${match.gameType.title} • ${if (match.isMultiplayer) "#${match.roomCode ?: "LAN"}" else "Solo"}",
                                    style = KlixTypography.caption.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = KlixInkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${myRow?.metricDisplay.orEmpty()} • ${dateFmt.format(Date(match.timestampMs))}",
                                    style = KlixTypography.caption.copy(fontSize = 10.5.sp),
                                    color = KlixInkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (myRow != null) {
                                Text(
                                    text = "#${myRow.rank} (+${myRow.scoreEarned + myRow.placementBonus})",
                                    style = KlixTypography.caption.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                    color = if (isDark) Color(0xFFD5FB66) else Color(0xFF4D7C0F)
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
private fun RankingStatBox(
    label: String,
    value: String,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = KlixTypography.caption.copy(fontSize = 10.sp),
            color = KlixInkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = KlixTypography.cardTitle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold),
            color = KlixInkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ArenaScoreboardRow(
    player: ArenaPlayer,
    isDark: Boolean
) {
    if (player.isCurrentUser) {
        val limeGradient = Brush.horizontalGradient(
            listOf(Color(0xFFC9FF47), Color(0xFFD5FB66))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(CircleShape)
                .background(limeGradient)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${player.rank}",
                style = KlixTypography.bodyPrimary.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color(0xFF0C0D14)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (player.isHost) "${player.name} (Host)" else player.name,
                    style = KlixTypography.cardTitle.copy(
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFF0C0D14),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (player.liveStatusText.isNotBlank()) {
                    Text(
                        text = player.liveStatusText,
                        style = KlixTypography.caption.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF365314),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (player.progressFraction > 0f) {
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .padding(end = 10.dp)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(Color(0x66FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(player.progressFraction.coerceIn(0.08f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(Color(0xFF0C0D14))
                    )
                }
            }

            Text(
                text = "${player.points} pts",
                style = KlixTypography.cardTitle.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFF0C0D14)
            )
        }
    } else {
        val rowBg = if (isDark) Color(0xFF1F273B) else Color(0xFFEDF2F8)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(CircleShape)
                .background(rowBg)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${player.rank}",
                style = KlixTypography.bodyPrimary.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = KlixInkSecondary
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (player.isHost) "${player.name} (Host)" else player.name,
                    style = KlixTypography.bodyPrimary.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = KlixInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (player.liveStatusText.isNotBlank()) {
                    Text(
                        text = player.liveStatusText,
                        style = KlixTypography.caption.copy(fontSize = 10.sp),
                        color = KlixInkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = "${player.points} pts",
                style = KlixTypography.cardTitle.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = KlixInkPrimary
            )
        }
    }
}

@Composable
private fun ArenaChallengeCard(
    gameType: ArenaGameType,
    personalBestPill: String?,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val cardBg = if (isDark) Color(0xFF161D2E) else Color.White
    val iconBoxBg = if (isDark) Color(0xFFCFE3FD) else Color(0xFFDCEBFE)
    val (badgeBg, badgeFg) = when (gameType) {
        ArenaGameType.CODING_SPRINT -> if (isDark) {
            Color(0xFF263513) to Color(0xFFD5FB66)
        } else {
            Color(0xFFEAFCBA) to Color(0xFF3F6212)
        }
        ArenaGameType.BLOCK_MEMORY -> if (isDark) {
            Color(0xFF1E2C4A) to Color(0xFF93C5FD)
        } else {
            Color(0xFFDCEBFE) to Color(0xFF1E40AF)
        }
        ArenaGameType.SCHULTE_TABLE -> if (isDark) {
            Color(0xFF133A2E) to Color(0xFF6EE7B7)
        } else {
            Color(0xFFD5F7E6) to Color(0xFF15803D)
        }
    }
    val arrowBg = if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14)
    val arrowTint = if (isDark) Color(0xFF0C0D14) else Color.White
    val feedback = rememberKlixFeedback()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color(0x1D0F172A),
                spotColor = Color(0x120F172A)
            )
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .clickable {
                feedback.softTap()
                onClick()
            }
            .pressEffect(0.97f)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(iconBoxBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = arenaGameIconRes(gameType)),
                contentDescription = gameType.title,
                tint = Color.Unspecified,
                modifier = Modifier.size(28.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = gameType.title,
                    style = KlixTypography.cardTitle.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = KlixInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = personalBestPill ?: gameType.badge,
                        style = KlixTypography.caption.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = badgeFg
                    )
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = gameType.subtitle,
                style = KlixTypography.bodySecondary.copy(fontSize = 12.5.sp),
                color = KlixInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(arrowBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Start ${gameType.title}",
                tint = arrowTint,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun ArenaBottomActionBar(
    uiState: ArenaUiState,
    isDark: Boolean,
    onHostClick: () -> Unit,
    onJoinHotspotClick: () -> Unit,
    onToggleReady: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    val localReady = uiState.roomPlayers.firstOrNull { it.isCurrentUser }?.isReady == true
    val feedback = rememberKlixFeedback()
    val leftText = when (uiState.connectionMode) {
        ArenaConnectionMode.SOLO -> "Host Arena"
        ArenaConnectionMode.HOST -> "Room #${uiState.roomCode.orEmpty()}"
        ArenaConnectionMode.CLIENT -> if (localReady) "Ready ✓" else "Tap Ready"
    }
    val rightText = when (uiState.connectionMode) {
        ArenaConnectionMode.SOLO -> "Join Hotspot"
        ArenaConnectionMode.HOST -> "End Room"
        ArenaConnectionMode.CLIENT -> "Leave Room"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x220F172A),
                    spotColor = Color(0x160F172A)
                )
                .clip(CircleShape)
                .background(
                    if (uiState.connectionMode == ArenaConnectionMode.CLIENT && localReady) {
                        Color(0xFF5DC472)
                    } else {
                        Color(0xFFD5FB66)
                    }
                )
                .clickable {
                    feedback.softTap()
                    when (uiState.connectionMode) {
                        ArenaConnectionMode.SOLO, ArenaConnectionMode.HOST -> onHostClick()
                        ArenaConnectionMode.CLIENT -> onToggleReady()
                    }
                }
                .pressEffect(0.96f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = leftText,
                style = KlixTypography.buttonText.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFF0C0D14),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = CircleShape,
                    ambientColor = Color(0x240F172A),
                    spotColor = Color(0x180F172A)
                )
                .clip(CircleShape)
                .background(if (isDark) Color(0xFF23293D) else Color(0xFF0C0D14))
                .clickable {
                    feedback.softTap()
                    when (uiState.connectionMode) {
                        ArenaConnectionMode.SOLO -> onJoinHotspotClick()
                        ArenaConnectionMode.HOST, ArenaConnectionMode.CLIENT -> onLeaveRoom()
                    }
                }
                .pressEffect(0.96f),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = rightText,
                style = KlixTypography.buttonText.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ArenaChallengeLaunchDialog(
    gameType: ArenaGameType,
    uiState: ArenaUiState,
    isDark: Boolean,
    onStart: (selectedCodingId: String?, selectedSchulteGridSize: Int) -> Unit,
    onHostNow: () -> Unit,
    onToggleReady: () -> Unit,
    onDismiss: () -> Unit
) {
    val containerBg = if (isDark) Color(0xFF161D2E) else Color.White
    var selectedChallengeId by remember { mutableStateOf<String?>(null) }
    var selectedSchulteGridSize by remember { mutableStateOf(SchulteTableEngine.DEFAULT_GRID_SIZE) }
    val isClient = uiState.connectionMode == ArenaConnectionMode.CLIENT
    val isHost = uiState.connectionMode == ArenaConnectionMode.HOST
    val feedback = rememberKlixFeedback()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerBg,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = gameType.title,
                style = KlixTypography.sheetHeader,
                color = KlixInkPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val desc = when {
                    isClient -> "You're connected to Room #${uiState.roomCode.orEmpty()}. Only the Host starts matches for the room."
                    isHost -> "Launch ${gameType.title} for all ${uiState.roomPlayers.size} players in Room #${uiState.roomCode.orEmpty()} with a synchronized seed."
                    else -> "${gameType.subtitle}. Play Solo right now or Host a Wi-Fi Hotspot room!"
                }
                Text(
                    text = desc,
                    style = KlixTypography.bodySecondary,
                    color = KlixInkSecondary
                )

                if (gameType == ArenaGameType.SCHULTE_TABLE && !isClient) {
                    Text(
                        text = "1:00 TIMER • CHOOSE GRID SIZE",
                        style = KlixTypography.caption.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                        color = KlixInkSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SchulteTableEngine.SUPPORTED_GRID_SIZES.forEach { size ->
                            val maxNum = size * size
                            ChallengePickChip(
                                label = "${size}×${size} (1–$maxNum)",
                                selected = selectedSchulteGridSize == size,
                                isDark = isDark,
                                onClick = { selectedSchulteGridSize = size }
                            )
                        }
                    }
                }

                if (gameType == ArenaGameType.CODING_SPRINT && !isClient) {
                    Text(
                        text = "SELECT PROBLEM",
                        style = KlixTypography.caption.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                        color = KlixInkSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ChallengePickChip(
                            label = "Random",
                            selected = selectedChallengeId == null,
                            isDark = isDark,
                            onClick = { selectedChallengeId = null }
                        )
                        ArenaSprintCatalog.allChallenges.forEach { ch ->
                            ChallengePickChip(
                                label = ch.shortTitle,
                                selected = selectedChallengeId == ch.id,
                                isDark = isDark,
                                onClick = { selectedChallengeId = ch.id }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when {
                isClient -> {
                    Button(
                        onClick = {
                            feedback.softTap()
                            onToggleReady()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD5FB66),
                            contentColor = Color(0xFF0C0D14)
                        )
                    ) {
                        Text("Toggle Ready", fontWeight = FontWeight.Bold)
                    }
                }
                isHost -> {
                    Button(
                        onClick = {
                            feedback.softTap()
                            onStart(selectedChallengeId, selectedSchulteGridSize)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD5FB66),
                            contentColor = Color(0xFF0C0D14)
                        )
                    ) {
                        Text("Start Match", fontWeight = FontWeight.Bold)
                    }
                }
                else -> {
                    Button(
                        onClick = {
                            feedback.softTap()
                            onStart(selectedChallengeId, selectedSchulteGridSize)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD5FB66),
                            contentColor = Color(0xFF0C0D14)
                        )
                    ) {
                        Text("Play Solo", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!isHost && !isClient) {
                    TextButton(onClick = {
                        feedback.softTap()
                        onHostNow()
                    }) {
                        Text(
                            text = "Host Match",
                            color = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                TextButton(onClick = {
                    feedback.softTap()
                    onDismiss()
                }) {
                    Text("Cancel", color = KlixInkSecondary)
                }
            }
        }
    )
}

@Composable
private fun ChallengePickChip(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val feedback = rememberKlixFeedback()
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (selected) Color(0xFFD5FB66)
                else if (isDark) Color(0xFF232C46) else Color(0xFFEDF2F8)
            )
            .clickable {
                feedback.softTap()
                onClick()
            }
            .padding(horizontal = 11.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = KlixTypography.caption.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
            color = if (selected) Color(0xFF0C0D14) else KlixInkPrimary
        )
    }
}

private fun bestSchulteRankingsDisplay(stats: com.klix.code.data.arena.ArenaPlayerStats): String {
    if (stats.bestSchulteTablesSolved > 0) {
        val word = if (stats.bestSchulteTablesSolved == 1) "table" else "tables"
        return "${stats.bestSchulteTablesSolved} $word / 1m"
    }
    stats.bestSchulteTimeMs?.let {
        return "5×5 ${SchulteTableEngine.formatDurationSeconds(it)}"
    }
    stats.bestSchulte3x3TimeMs?.let {
        return "3×3 ${SchulteTableEngine.formatDurationSeconds(it)}"
    }
    stats.bestSchulte2x2TimeMs?.let {
        return "2×2 ${SchulteTableEngine.formatDurationSeconds(it)}"
    }
    return "—"
}

private fun personalBestBadgeForGame(
    gameType: ArenaGameType,
    rankings: ArenaRankingsState
): String? {
    val stats = rankings.stats
    return when (gameType) {
        ArenaGameType.CODING_SPRINT -> if (stats.codingSprintsSolved > 0) "${stats.codingSprintsSolved} solved" else null
        ArenaGameType.BLOCK_MEMORY -> if (stats.bestBlockMemoryLevel > 0) "Best R${stats.bestBlockMemoryLevel}" else null
        ArenaGameType.SCHULTE_TABLE -> {
            val best = bestSchulteRankingsDisplay(stats)
            if (best == "—") null else best
        }
    }
}

private fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}
