package com.klix.code.ui.components.challenges

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.klix.code.R
import com.klix.code.data.arena.ArenaGameType
import com.klix.code.data.arena.ArenaPlayer
import com.klix.code.data.arena.CodingSprintScoring
import com.klix.code.data.arena.SchulteTableEngine
import com.klix.code.ui.components.SoraEditorView
import com.klix.code.ui.components.glass.blockBackgroundTouches
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.components.rememberEditorController
import com.klix.code.ui.theme.KlixBgRootGradient
import com.klix.code.ui.theme.KlixBorderHairline
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixSurfaceBentoGroup
import com.klix.code.ui.theme.KlixSurfaceCardItem
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.theme.LocalIsDarkTheme
import com.klix.code.ui.viewmodel.ActiveArenaGameState

@Composable
fun ArenaCountdownScreen(
    state: ActiveArenaGameState.Countdown,
    players: List<ArenaPlayer>,
    onCancel: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF161D2E) else Color.White
    val feedback = rememberKlixFeedback()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .blockBackgroundTouches()
            .background(KlixBgRootGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .shadow(14.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(cardBg)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isDark) Color(0xFFCFE3FD) else Color(0xFFDCEBFE)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = arenaGameIconRes(state.gameType)),
                    contentDescription = state.gameType.title,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(34.dp)
                )
            }

            Text(
                text = state.challengeTitle ?: state.gameType.title,
                style = KlixTypography.screenTitle,
                color = KlixInkPrimary,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (state.isMultiplayer) {
                    "Synced across ${players.size} players on local room"
                } else {
                    "Solo Practice Run"
                },
                style = KlixTypography.bodySecondary,
                color = KlixInkSecondary,
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD5FB66)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${state.secondsRemaining}",
                    style = KlixTypography.displayHero.copy(fontSize = 46.sp),
                    color = Color(0xFF0C0D14)
                )
            }

            if (state.isMultiplayer && players.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    players.forEach { p ->
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF232C46) else Color(0xFFEDF2F8))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = p.name,
                                style = KlixTypography.caption.copy(fontWeight = FontWeight.Bold),
                                color = KlixInkPrimary
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF232C46) else Color(0xFFEDF2F8))
                    .clickable {
                        feedback.sheetClose()
                        onCancel()
                    }
                    .pressEffect(0.95f)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Leave Match",
                    style = KlixTypography.bodyPrimary.copy(fontSize = 13.sp),
                    color = KlixInkSecondary
                )
            }
        }
    }
}

@Composable
fun SchulteTableGameScreen(
    state: ActiveArenaGameState.SchultePlaying,
    players: List<ArenaPlayer>,
    isHost: Boolean,
    onCellTap: (Int) -> Unit,
    onFinishEarlyOrLeave: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF161D2E) else Color.White
    val remainingMs = (state.durationLimitMs - state.elapsedMs).coerceAtLeast(0L)
    val timerFraction = if (state.durationLimitMs > 0L) {
        (remainingMs.toFloat() / state.durationLimitMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val isUrgent = remainingMs in 1L..10_000L

    Box(
        modifier = Modifier
            .fillMaxSize()
            .blockBackgroundTouches()
            .background(KlixBgRootGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ArenaGameTopBar(
            title = "Schulte ${state.gridSize}×${state.gridSize}",
            timerText = formatCountdownClock(remainingMs),
            badgeText = "Solved: ${state.tablesSolved}",
            secondaryBadgeText = "${state.score} pts",
            isDark = isDark,
            onBack = onFinishEarlyOrLeave
        )

        // Running 1-minute countdown bar & current table progress strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(cardBg)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Table #${state.tableNumber}",
                style = KlixTypography.caption.copy(fontWeight = FontWeight.Bold),
                color = KlixInkPrimary
            )
            Text(
                text = "Next ${state.nextTarget}/${state.totalCells}",
                style = KlixTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = if (isDark) Color(0xFFD5FB66) else Color(0xFF4D7C0F)
            )
            LinearProgressIndicator(
                progress = { timerFraction },
                color = if (isUrgent) Color(0xFFF97316) else Color(0xFFD5FB66),
                trackColor = if (isDark) Color(0xFF232C46) else Color(0xFFE2E8F0),
                modifier = Modifier
                    .weight(1f)
                    .height(7.dp)
                    .clip(CircleShape)
            )
            Text(
                text = "${state.mistakes} err",
                style = KlixTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                color = KlixInkSecondary
            )
        }

        if (state.isMultiplayer) {
            ArenaLiveRivalStrip(players = players, isDark = isDark)
        }

        if (state.finished) {
            val tableWord = if (state.tablesSolved == 1) "table" else "tables"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(cardBg)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Time's Up!",
                    style = KlixTypography.sheetHeader,
                    color = KlixInkPrimary
                )
                Text(
                    text = "${state.tablesSolved} $tableWord solved • Score: ${state.finishScore} pts",
                    style = KlixTypography.bodyPrimary,
                    color = if (isDark) Color(0xFFD5FB66) else Color(0xFF4D7C0F)
                )
                Text(
                    text = "Waiting for other room players to finish...",
                    style = KlixTypography.bodySecondary,
                    color = KlixInkSecondary
                )
                if (isHost) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFD5FB66))
                            .clickable(onClick = onFinishEarlyOrLeave)
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "End & Show Podium",
                            style = KlixTypography.buttonText.copy(fontSize = 13.5.sp),
                            color = Color(0xFF0C0D14)
                        )
                    }
                }
            }
        }

        val tileSpacing = when (state.gridSize) {
            2 -> 14.dp
            3 -> 12.dp
            else -> 8.dp
        }
        val tileCorner = when (state.gridSize) {
            2 -> 20.dp
            3 -> 18.dp
            else -> 14.dp
        }
        val tileFontSize = when (state.gridSize) {
            2 -> 30.sp
            3 -> 25.sp
            else -> 20.sp
        }

        // Dynamic N x N Tactile Grid (2x2, 3x3, or 5x5) constrained to fit both portrait & landscape
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val boardSize = minOf(maxWidth, maxHeight).coerceAtMost(500.dp)
            Column(
                modifier = Modifier
                    .size(boardSize)
                    .shadow(10.dp, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp))
                    .background(cardBg)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(tileSpacing)
            ) {
                for (row in 0 until state.gridSize) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(tileSpacing)
                    ) {
                        for (col in 0 until state.gridSize) {
                            val number = state.boardNumbers[row * state.gridSize + col]
                            val isDone = state.completedNumbers.contains(number)
                            val isWrong = state.wrongTapNumber == number

                            val bg by animateColorAsState(
                                targetValue = when {
                                    isWrong -> Color(0xFFEF4444)
                                    isDone -> if (isDark) Color(0xFF1F3829) else Color(0xFFD9FCE2)
                                    else -> if (isDark) Color(0xFF232C46) else Color(0xFFF1F5F9)
                                },
                                animationSpec = tween(160),
                                label = "schulte_cell_bg"
                            )
                            val fg = when {
                                isWrong -> Color.White
                                isDone -> if (isDark) Color(0xFF6EE7B7) else Color(0xFF15803D)
                                else -> KlixInkPrimary
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(tileCorner))
                                    .background(bg)
                                    .clickable(enabled = !state.finished && !isDone) {
                                        onCellTap(number)
                                    }
                                    .pressEffect(0.92f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = number.toString(),
                                    style = KlixTypography.sheetHeader.copy(
                                        fontSize = tileFontSize,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = fg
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
fun BlockMemoryGameScreen(
    state: ActiveArenaGameState.BlockMemoryPlaying,
    players: List<ArenaPlayer>,
    isHost: Boolean,
    onCellTap: (Int) -> Unit,
    onFinishEarlyOrLeave: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF161D2E) else Color.White
    val remainingMs = (state.durationLimitMs - state.elapsedMs).coerceAtLeast(0L)
    val timerFraction = if (state.durationLimitMs > 0L) {
        (remainingMs.toFloat() / state.durationLimitMs.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val isUrgent = remainingMs in 1L..10_000L

    Box(
        modifier = Modifier
            .fillMaxSize()
            .blockBackgroundTouches()
            .background(KlixBgRootGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
    Column(
        modifier = Modifier
            .widthIn(max = 880.dp)
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ArenaGameTopBar(
            title = "Block Memory",
            timerText = formatCountdownClock(remainingMs),
            badgeText = "Solved: ${state.roundsSolved}",
            secondaryBadgeText = "${state.score} pts",
            isDark = isDark,
            onBack = onFinishEarlyOrLeave
        )

        // Hearts, 1-minute countdown bar & Phase Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(cardBg)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (i in 1..3) {
                    Icon(
                        imageVector = if (i <= state.livesLeft) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = null,
                        tint = if (i <= state.livesLeft) Color(0xFFEF4444) else KlixInkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = "Rnd #${state.round}",
                style = KlixTypography.caption.copy(fontWeight = FontWeight.Bold),
                color = KlixInkPrimary
            )

            if (state.isMemorizingPhase) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Memorize!",
                        style = KlixTypography.caption.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) Color(0xFFD5FB66) else Color(0xFF4D7C0F)
                    )
                    val fraction = if (state.memorizeTotalMs > 0L) {
                        (state.memorizeRemainingMs.toFloat() / state.memorizeTotalMs.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    LinearProgressIndicator(
                        progress = { fraction },
                        color = Color(0xFFD5FB66),
                        trackColor = if (isDark) Color(0xFF232C46) else Color(0xFFE2E8F0),
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(CircleShape)
                    )
                }
            } else {
                val remaining = (state.targetIndices.size - state.recalledIndices.size).coerceAtLeast(0)
                LinearProgressIndicator(
                    progress = { timerFraction },
                    color = if (isUrgent) Color(0xFFF97316) else Color(0xFFD5FB66),
                    trackColor = if (isDark) Color(0xFF232C46) else Color(0xFFE2E8F0),
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(CircleShape)
                )
                Text(
                    text = if (state.finished) "Finished!" else "$remaining left",
                    style = KlixTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = KlixInkPrimary
                )
            }
        }

        if (state.isMultiplayer) {
            ArenaLiveRivalStrip(players = players, isDark = isDark)
        }

        if (state.finished) {
            val roundWord = if (state.roundsSolved == 1) "round" else "rounds"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBg)
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (state.livesLeft <= 0) "Out of Lives!" else "Time's Up!",
                    style = KlixTypography.sheetHeader,
                    color = KlixInkPrimary
                )
                Text(
                    text = "${state.roundsSolved} $roundWord solved • Score: ${state.score} pts",
                    style = KlixTypography.bodyPrimary,
                    color = if (isDark) Color(0xFFD5FB66) else Color(0xFF4D7C0F)
                )
                Text(
                    text = "Waiting for other room players to finish...",
                    style = KlixTypography.bodySecondary,
                    color = KlixInkSecondary
                )
                if (isHost) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFD5FB66))
                            .clickable(onClick = onFinishEarlyOrLeave)
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "End & Show Podium",
                            style = KlixTypography.buttonText.copy(fontSize = 13.5.sp),
                            color = Color(0xFF0C0D14)
                        )
                    }
                }
            }
        }

        // Dynamic N x N Memory Grid constrained to fit both portrait & landscape
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val boardSize = minOf(maxWidth, maxHeight).coerceAtMost(500.dp)
            Box(
                modifier = Modifier
                    .size(boardSize)
                    .shadow(10.dp, RoundedCornerShape(26.dp))
                    .clip(RoundedCornerShape(26.dp))
                    .background(cardBg)
                    .padding(14.dp)
            ) {
                val dim = state.gridDimension
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (r in 0 until dim) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (c in 0 until dim) {
                                val index = r * dim + c
                                val isTarget = state.targetIndices.contains(index)
                                val isRecalled = state.recalledIndices.contains(index)
                                val isWrong = state.wrongIndex == index
                                val showLit = (state.isMemorizingPhase && isTarget) || isRecalled

                                val tileColor by animateColorAsState(
                                    targetValue = when {
                                        isWrong -> Color(0xFFEF4444)
                                        showLit && state.isMemorizingPhase -> Color(0xFFD5FB66)
                                        isRecalled -> Color(0xFF5DC472)
                                        else -> if (isDark) Color(0xFF232C46) else Color(0xFFE7EEF6)
                                    },
                                    animationSpec = tween(170),
                                    label = "memory_tile"
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(tileColor)
                                        .clickable(
                                            enabled = !state.finished && !state.isMemorizingPhase && !isRecalled
                                        ) {
                                            onCellTap(index)
                                        }
                                        .pressEffect(0.93f)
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
fun CodingSprintDuelScreen(
    state: ActiveArenaGameState.CodingSprintPlaying,
    players: List<ArenaPlayer>,
    isHost: Boolean,
    onCodeChange: (String) -> Unit,
    onRunAndVerify: () -> Unit,
    onResetStarter: () -> Unit,
    onOpenSandboxSetup: () -> Unit,
    onFinishEarlyOrLeave: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val feedback = rememberKlixFeedback()
    val editorController = rememberEditorController()

    LaunchedEffect(state.matchId) {
        feedback.arenaGo()
    }
    var wasSolved by remember(state.matchId) { mutableStateOf(state.solved) }
    LaunchedEffect(state.solved) {
        if (!wasSolved && state.solved) {
            feedback.celebration()
        }
        wasSolved = state.solved
    }
    var showProblemDrawer by remember { mutableStateOf(true) }
    var showTestResultsDrawer by remember { mutableStateOf(false) }

    val remainingMs = (CodingSprintScoring.DURATION_LIMIT_MS - state.elapsedMs).coerceAtLeast(0L)
    val totalSec = (remainingMs / 1000L).toInt()
    val timerText = String.format(java.util.Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .blockBackgroundTouches()
            .background(KlixBgRootGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val useSideBySide = maxWidth >= 600.dp
        val isCompactHeight = maxHeight < 480.dp

    Column(
        modifier = Modifier
            .widthIn(max = 1040.dp)
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = if (isCompactHeight) 6.dp else 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
    ) {
        ArenaGameTopBar(
            title = state.challenge.shortTitle,
            timerText = timerText,
            badgeText = "${state.passedTests}/${state.totalTests} tests",
            secondaryBadgeText = state.challenge.difficulty.label,
            isDark = isDark,
            onBack = onFinishEarlyOrLeave
        )

        if (state.isMultiplayer) {
            ArenaLiveRivalStrip(players = players, isDark = isDark)
        }

        if (state.solved && state.isMultiplayer) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFD5FB66))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Solved in ${SchulteTableEngine.formatDurationSeconds(state.solveTimeMs ?: state.elapsedMs)}! Waiting for peers...",
                    style = KlixTypography.caption.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    color = Color(0xFF0C0D14),
                    modifier = Modifier.weight(1f)
                )
                if (isHost) {
                    Text(
                        text = "End Match",
                        style = KlixTypography.caption.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF0C0D14),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable(onClick = onFinishEarlyOrLeave)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        val problemCard: @Composable (Modifier) -> Unit = { mod ->
            Column(
                modifier = mod
                    .clip(RoundedCornerShape(16.dp))
                    .background(KlixSurfaceBentoGroup)
                    .clickable { showProblemDrawer = !showProblemDrawer }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${state.challenge.title} (${state.challenge.fileName})",
                        style = KlixTypography.cardTitle.copy(fontSize = 13.5.sp),
                        color = KlixInkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (showProblemDrawer) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = KlixInkSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                AnimatedVisibility(visible = showProblemDrawer) {
                    Text(
                        text = state.challenge.description,
                        style = KlixTypography.bodySecondary.copy(fontSize = 12.sp),
                        color = KlixInkSecondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        val editorBox: @Composable (Modifier) -> Unit = { mod ->
            Box(
                modifier = mod
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, KlixBorderHairline, RoundedCornerShape(18.dp))
                    .background(if (isDark) Color(0xFF0F1422) else Color.White)
            ) {
                SoraEditorView(
                    content = state.code,
                    extension = state.challenge.language.extension,
                    isWordWrap = true,
                    fontSizeSp = 13.5f,
                    onContentChange = onCodeChange,
                    onCursorChange = { _, _ -> },
                    controller = editorController,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (state.runtimeMissing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDark) Color(0xFF3B181E) else Color(0xFFFEE2E2))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Python 3 sandbox not initialized yet.",
                    style = KlixTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFD5FB66))
                        .clickable(onClick = onOpenSandboxSetup)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Setup",
                        style = KlixTypography.caption.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0C0D14)
                    )
                }
            }
        }

        if (useSideBySide) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    problemCard(Modifier.fillMaxWidth())
                }
                editorBox(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        } else {
            problemCard(Modifier.fillMaxWidth())
            editorBox(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }

        // Expandable Test Outcome Drawer
        AnimatedVisibility(visible = showTestResultsDrawer && state.lastOutcome != null) {
            val outcome = state.lastOutcome
            if (outcome != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState())
                        .clip(RoundedCornerShape(16.dp))
                        .background(KlixSurfaceCardItem)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (outcome.combinedOutput.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0C0F1A))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = outcome.combinedOutput.trim(),
                                style = KlixTypography.codeEditor.copy(fontSize = 11.sp),
                                color = if (outcome.exitCode != 0) {
                                    Color(0xFFF87171)
                                } else {
                                    Color(0xFF86EFAC)
                                }
                            )
                        }
                    }
                    outcome.testResults.forEach { tr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (tr.passed) {
                                        if (isDark) Color(0xFF132D24) else Color(0xFFE6F7ED)
                                    } else {
                                        if (isDark) Color(0xFF32181E) else Color(0xFFFEE2E2)
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (tr.passed) Icons.Default.CheckCircle else Icons.Default.Close,
                                contentDescription = null,
                                tint = if (tr.passed) Color(0xFF22C55E) else Color(0xFFEF4444),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (tr.passed) tr.name else "${tr.name} (Exp ${tr.expected}, Got ${tr.actual})",
                                style = KlixTypography.caption.copy(fontSize = 11.sp),
                                color = KlixInkPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Quick Python Token Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isDark) Color(0xFF1E2638) else Color.White)
                    .clickable {
                        feedback.keyTick()
                        editorController.indent()
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "TAB",
                    style = KlixTypography.codePill.copy(fontSize = 11.5.sp),
                    color = KlixInkPrimary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isDark) Color(0xFF1E2638) else Color.White)
                    .clickable {
                        feedback.keyTick()
                        editorController.outdent()
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "⇤",
                    style = KlixTypography.codePill.copy(fontSize = 11.5.sp),
                    color = KlixInkPrimary
                )
            }
            listOf("def ", "return ", ":", "(", ")", "[", "]", "==").forEach { token ->
                val label = token.trim()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDark) Color(0xFF1E2638) else Color.White)
                        .clickable {
                            feedback.keyTick()
                            editorController.insertText(token)
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = label,
                        style = KlixTypography.codePill.copy(fontSize = 11.5.sp),
                        color = KlixInkPrimary
                    )
                }
            }
        }

        // Action Row: Run & Test + Results Toggle + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD5FB66))
                    .clickable(enabled = !state.isVerifying) {
                        feedback.agentSend()
                        showTestResultsDrawer = true
                        onRunAndVerify()
                    }
                    .pressEffect(0.96f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (state.isVerifying) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color(0xFF0C0D14)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color(0xFF0C0D14),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (state.isVerifying) "Testing..." else "Run & Submit",
                    style = KlixTypography.buttonText.copy(fontSize = 14.5.sp),
                    color = Color(0xFF0C0D14)
                )
            }

            Box(
                modifier = Modifier
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF1E2638) else Color.White)
                    .clickable(enabled = state.lastOutcome != null) {
                        feedback.keyTick()
                        showTestResultsDrawer = !showTestResultsDrawer
                    }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Terminal,
                        contentDescription = null,
                        tint = KlixInkPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${state.passedTests}/${state.totalTests}",
                        style = KlixTypography.caption.copy(fontWeight = FontWeight.Bold),
                        color = KlixInkPrimary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF1E2638) else Color.White)
                    .clickable {
                        feedback.toggle(false)
                        onResetStarter()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset Starter Code",
                    tint = KlixInkSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
    }
}

@Composable
fun ArenaMatchResultScreen(
    state: ActiveArenaGameState.MatchResults,
    isHost: Boolean,
    onPlayAgain: () -> Unit,
    onBackToLobby: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardBg = if (isDark) Color(0xFF161D2E) else Color.White
    val feedback = rememberKlixFeedback()

    LaunchedEffect(state.matchId) {
        if (state.isMultiplayer) {
            val isWinner = state.placements.firstOrNull()?.isCurrentUser == true
            if (isWinner) {
                feedback.celebration()
            } else {
                feedback.gameLoss()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .blockBackgroundTouches()
            .background(KlixBgRootGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .shadow(14.dp, RoundedCornerShape(28.dp))
                .clip(RoundedCornerShape(28.dp))
                .background(cardBg)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.mascot_celebration),
                contentDescription = "Match Complete",
                modifier = Modifier.size(92.dp)
            )

            Text(
                text = if (state.isMultiplayer) "${state.gameType.title} Results" else "${state.gameType.title} Complete",
                style = KlixTypography.screenTitle.copy(fontSize = 24.sp),
                color = KlixInkPrimary,
                textAlign = TextAlign.Center
            )

            if (state.isNewPersonalBest && !state.personalBestLabel.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFD5FB66))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFF0C0D14),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = state.personalBestLabel,
                        style = KlixTypography.caption.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF0C0D14)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.placements.forEach { p ->
                    val rowBg = when {
                        p.isCurrentUser -> Color(0xFFD5FB66)
                        isDark -> Color(0xFF1F273B)
                        else -> Color(0xFFEDF2F8)
                    }
                    val fg = if (p.isCurrentUser) Color(0xFF0C0D14) else KlixInkPrimary
                    val subFg = if (p.isCurrentUser) Color(0xFF365314) else KlixInkSecondary

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(rowBg)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "#${p.rank}",
                            style = KlixTypography.cardTitle,
                            color = fg
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = p.name,
                                style = KlixTypography.cardTitle.copy(fontSize = 14.5.sp),
                                color = fg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = p.metricDisplay,
                                style = KlixTypography.caption.copy(fontSize = 11.5.sp),
                                color = subFg
                            )
                        }
                        val totalEarned = p.scoreEarned + p.placementBonus
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "+$totalEarned pts",
                                style = KlixTypography.cardTitle.copy(fontSize = 14.sp),
                                color = fg
                            )
                            if (p.placementBonus > 0) {
                                Text(
                                    text = "(+${p.placementBonus} rank)",
                                    style = KlixTypography.caption.copy(fontSize = 10.sp),
                                    color = subFg
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!state.isMultiplayer || isHost) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD5FB66))
                            .clickable {
                                feedback.softTap()
                                onPlayAgain()
                            }
                            .pressEffect(0.96f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Play Again",
                            style = KlixTypography.buttonText,
                            color = Color(0xFF0C0D14)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF23293D) else Color(0xFF0C0D14))
                        .clickable {
                            feedback.sheetClose()
                            onBackToLobby()
                        }
                        .pressEffect(0.96f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.isMultiplayer) "Room Lobby" else "Done",
                        style = KlixTypography.buttonText,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun ArenaGameTopBar(
    title: String,
    timerText: String,
    badgeText: String,
    secondaryBadgeText: String?,
    isDark: Boolean,
    onBack: () -> Unit
) {
    val pillBg = if (isDark) Color(0xFF1E2638) else Color.White
    val feedback = rememberKlixFeedback()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(pillBg)
                .clickable {
                    feedback.sheetClose()
                    onBack()
                }
                .pressEffect(0.92f),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Leave Game",
                tint = KlixInkPrimary,
                modifier = Modifier.size(19.dp)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = KlixTypography.cardTitle.copy(fontSize = 15.sp),
                color = KlixInkPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color(0xFFD5FB66))
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = KlixTypography.caption.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0C0D14)
                    )
                }
                if (!secondaryBadgeText.isNullOrBlank()) {
                    Text(
                        text = secondaryBadgeText,
                        style = KlixTypography.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = KlixInkSecondary
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(pillBg)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = timerText,
                style = KlixTypography.codePill.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                color = KlixInkPrimary
            )
        }
    }
}

@Composable
private fun ArenaLiveRivalStrip(
    players: List<ArenaPlayer>,
    isDark: Boolean
) {
    if (players.isEmpty()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        players.forEach { player ->
            val progress by animateFloatAsState(
                targetValue = player.progressFraction.coerceIn(0f, 1f),
                animationSpec = tween(200),
                label = "rival_progress"
            )
            Column(
                modifier = Modifier
                    .width(126.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (player.isCurrentUser) Color(0xFFD5FB66)
                        else if (isDark) Color(0xFF1E2638) else Color.White
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = player.name,
                        style = KlixTypography.caption.copy(fontWeight = FontWeight.Bold),
                        color = if (player.isCurrentUser) Color(0xFF0C0D14) else KlixInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = player.liveStatusText.ifBlank { "${player.matchScore}" },
                        style = KlixTypography.caption.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                        color = if (player.isCurrentUser) Color(0xFF365314) else KlixInkSecondary
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            if (player.isCurrentUser) Color(0x550C0D14)
                            else if (isDark) Color(0xFF2B3654) else Color(0xFFE2E8F0)
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceAtLeast(0.05f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                if (player.isCurrentUser) Color(0xFF0C0D14) else Color(0xFF5DC472)
                            )
                    )
                }
            }
        }
    }
}

fun arenaGameIconRes(gameType: ArenaGameType): Int = when (gameType) {
    ArenaGameType.CODING_SPRINT -> R.drawable.ic_arena_trophy
    ArenaGameType.BLOCK_MEMORY -> R.drawable.ic_arena_block_memory
    ArenaGameType.SCHULTE_TABLE -> R.drawable.ic_arena_schulte
}

private fun formatCountdownClock(remainingMs: Long): String {
    val totalSec = ((remainingMs.coerceAtLeast(0L) + 999L) / 1000L).toInt()
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}
