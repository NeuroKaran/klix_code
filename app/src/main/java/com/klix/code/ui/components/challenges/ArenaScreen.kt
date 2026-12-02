package com.klix.code.ui.components.challenges

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.theme.KlixBgRootGradient
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.theme.LocalIsDarkTheme

data class ArenaPlayer(
    val rank: Int,
    val name: String,
    val points: Int,
    val isCurrentUser: Boolean = false,
    val progressFraction: Float = 0f
)

enum class ArenaChallengeType(
    val id: String,
    val title: String,
    val badge: String,
    val subtitle: String,
    val iconRes: Int
) {
    CODING_SPRINT(
        id = "coding_sprint",
        title = "Coding Sprint",
        badge = "Multi",
        subtitle = "Algorithms & live debugging",
        iconRes = R.drawable.ic_arena_trophy
    ),
    BLOCK_MEMORY(
        id = "block_memory",
        title = "Block Memory",
        badge = "Recall",
        subtitle = "Visual pattern memory duel",
        iconRes = R.drawable.ic_arena_block_memory
    ),
    SCHULTE_TABLE(
        id = "schulte_table",
        title = "Schulte Table",
        badge = "Speed",
        subtitle = "1–25 rapid focus sprint",
        iconRes = R.drawable.ic_arena_schulte
    )
}

private val DefaultArenaPlayers = listOf(
    ArenaPlayer(rank = 1, name = "You", points = 920, isCurrentUser = true, progressFraction = 0.72f),
    ArenaPlayer(rank = 2, name = "Aarav", points = 860),
    ArenaPlayer(rank = 3, name = "Riya", points = 790),
    ArenaPlayer(rank = 4, name = "Kabir", points = 640)
)

/**
 * Arena Screen:
 * - Soft pastel gradient background matching the Klix Neo-Bento design system
 * - Top bar with circular Back button, centered "Arena" title, and "4 Online" live status pill
 * - Live Scoreboard Bento Card with "Room #K48" pill, dual Klix Bot mascots + lightning bolt,
 *   lime-highlighted #1 row with progress bar, and tonal peer rows
 * - "Choose Challenge" section with Coding Sprint, Block Memory, and Schulte Table cards
 * - Bottom dual pill CTAs: "+ Invite Friends" (lime) and "Join Code" (obsidian)
 */
@Composable
fun ArenaScreen(
    onClose: () -> Unit,
    initialRoomCode: String = "K48",
    players: List<ArenaPlayer> = DefaultArenaPlayers,
    onLaunchCodingSprint: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current

    var roomCode by remember(initialRoomCode) { mutableStateOf(initialRoomCode) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var selectedChallengeForLobby by remember { mutableStateOf<ArenaChallengeType?>(null) }

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KlixBgRootGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            // 1. Top Navigation Row
            ArenaTopBar(
                onlineCount = players.size,
                onBackClick = onClose,
                isDark = isDark
            )

            // 2. Scrollable Body (Live Scoreboard + Choose Challenge)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(top = 6.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                ArenaLiveScoreboardCard(
                    roomCode = roomCode,
                    players = players,
                    isDark = isDark,
                    onCopyRoomCode = {
                        copyTextToClipboard(context, "Arena Room Code", "#$roomCode")
                        Toast.makeText(context, "Copied Room #$roomCode", Toast.LENGTH_SHORT).show()
                    }
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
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

                    ArenaChallengeType.entries.forEach { challengeType ->
                        ArenaChallengeCard(
                            challengeType = challengeType,
                            isDark = isDark,
                            onClick = { selectedChallengeForLobby = challengeType }
                        )
                    }
                }
            }

            // 3. Bottom Action Buttons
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
                        .background(Color(0xFFD5FB66))
                        .clickable { showInviteDialog = true }
                        .pressEffect(0.96f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+ Invite Friends",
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
                        .clickable { showJoinDialog = true }
                        .pressEffect(0.96f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Join Code",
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
    }

    // Invite Friends Dialog
    if (showInviteDialog) {
        ArenaInviteFriendsDialog(
            roomCode = roomCode,
            isDark = isDark,
            onCopyCode = {
                copyTextToClipboard(context, "Arena Room Code", roomCode)
                Toast.makeText(context, "Copied room code $roomCode", Toast.LENGTH_SHORT).show()
            },
            onShareInvite = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Join my Klix Code Arena duel! Use room code #$roomCode."
                    )
                }
                context.startActivity(Intent.createChooser(shareIntent, "Invite Friends to Arena"))
                showInviteDialog = false
            },
            onDismiss = { showInviteDialog = false }
        )
    }

    // Join Room Code Dialog
    if (showJoinDialog) {
        ArenaJoinCodeDialog(
            currentRoomCode = roomCode,
            isDark = isDark,
            onJoin = { enteredCode ->
                val cleaned = enteredCode.trim().removePrefix("#").uppercase()
                if (cleaned.isNotEmpty()) {
                    roomCode = cleaned
                    Toast.makeText(context, "Joined Room #$cleaned", Toast.LENGTH_SHORT).show()
                }
                showJoinDialog = false
            },
            onDismiss = { showJoinDialog = false }
        )
    }

    // Selected Challenge Preview / Launch Dialog
    selectedChallengeForLobby?.let { challenge ->
        ArenaChallengeReadyDialog(
            challenge = challenge,
            roomCode = roomCode,
            isDark = isDark,
            onStart = {
                selectedChallengeForLobby = null
                if (challenge == ArenaChallengeType.CODING_SPRINT) {
                    onLaunchCodingSprint()
                } else {
                    Toast.makeText(
                        context,
                        "${challenge.title} match queued in Room #$roomCode",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDismiss = { selectedChallengeForLobby = null }
        )
    }
}

@Composable
private fun ArenaTopBar(
    onlineCount: Int,
    onBackClick: () -> Unit,
    isDark: Boolean
) {
    val pillBg = if (isDark) Color(0xFF1E2638) else Color.White

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        // Left circular back button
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
                .clickable(onClick = onBackClick)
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

        // Centered Title
        Text(
            text = "Arena",
            style = KlixTypography.screenTitle.copy(
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = KlixInkPrimary,
            modifier = Modifier.align(Alignment.Center)
        )

        // Right Online Pill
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
                text = "$onlineCount Online",
                style = KlixTypography.bodySecondary.copy(
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = KlixInkPrimary
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF5DC472))
            )
        }
    }
}

@Composable
private fun ArenaLiveScoreboardCard(
    roomCode: String,
    players: List<ArenaPlayer>,
    isDark: Boolean,
    onCopyRoomCode: () -> Unit
) {
    val cardBg = if (isDark) Color(0xFF161D2E) else Color.White
    val roomPillBg = if (isDark) Color(0xFF232C46) else Color(0xFFDCEAFB)
    val roomPillFg = if (isDark) Color(0xFF93C5FD) else Color(0xFF0F172A)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 28.dp)
    ) {
        // Dual Peeking Klix Bot Mascots + Lightning Bolt behind top-right of the card (matching StreakSidebarCard)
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

        // Main Scoreboard Card in front so it covers the lower edge of the peeking mascots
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
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            // Card Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "LIVE SCOREBOARD",
                    style = KlixTypography.caption.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.8.sp
                    ),
                    color = KlixInkSecondary
                )

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(roomPillBg)
                        .clickable(onClick = onCopyRoomCode)
                        .padding(horizontal = 11.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Room #$roomCode",
                        style = KlixTypography.caption.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = roomPillFg
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Leaderboard Rows
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                players.forEach { player ->
                    ArenaScoreboardRow(
                        player = player,
                        isDark = isDark
                    )
                }
            }
        }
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
                .height(44.dp)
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

            Spacer(modifier = Modifier.width(14.dp))

            Text(
                text = player.name,
                style = KlixTypography.cardTitle.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFF0C0D14),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Progress track & dark indicator pill
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 18.dp)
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

            Text(
                text = "${player.points} pts",
                style = KlixTypography.cardTitle.copy(
                    fontSize = 15.sp,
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
                .height(42.dp)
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

            Spacer(modifier = Modifier.width(14.dp))

            Text(
                text = player.name,
                style = KlixTypography.bodyPrimary.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = KlixInkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = "${player.points} pts",
                style = KlixTypography.cardTitle.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = KlixInkPrimary
            )
        }
    }
}

@Composable
private fun ArenaChallengeCard(
    challengeType: ArenaChallengeType,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val cardBg = if (isDark) Color(0xFF161D2E) else Color.White
    val iconBoxBg = when (challengeType) {
        ArenaChallengeType.CODING_SPRINT -> if (isDark) Color(0xFFC8F3DC) else Color(0xFFD5F7E6)
        ArenaChallengeType.BLOCK_MEMORY -> if (isDark) Color(0xFFCFE3FD) else Color(0xFFDCEBFE)
        ArenaChallengeType.SCHULTE_TABLE -> if (isDark) Color(0xFFC8F3DC) else Color(0xFFD5F7E6)
    }
    val (badgeBg, badgeFg) = when (challengeType) {
        ArenaChallengeType.CODING_SPRINT -> if (isDark) {
            Color(0xFF263513) to Color(0xFFD5FB66)
        } else {
            Color(0xFFEAFCBA) to Color(0xFF3F6212)
        }
        ArenaChallengeType.BLOCK_MEMORY -> if (isDark) {
            Color(0xFF1E2C4A) to Color(0xFF93C5FD)
        } else {
            Color(0xFFDCEBFE) to Color(0xFF1E40AF)
        }
        ArenaChallengeType.SCHULTE_TABLE -> if (isDark) {
            Color(0xFF133A2E) to Color(0xFF6EE7B7)
        } else {
            Color(0xFFD5F7E6) to Color(0xFF15803D)
        }
    }
    val arrowBg = if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14)
    val arrowTint = if (isDark) Color(0xFF0C0D14) else Color.White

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
            .clickable(onClick = onClick)
            .pressEffect(0.97f)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Pastel rounded-square icon badge
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(iconBoxBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = challengeType.iconRes),
                contentDescription = challengeType.title,
                tint = Color.Unspecified,
                modifier = Modifier.size(28.dp)
            )
        }

        // Title + Mode Pill + Subtitle
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = challengeType.title,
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
                        text = challengeType.badge,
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
                text = challengeType.subtitle,
                style = KlixTypography.bodySecondary.copy(fontSize = 12.5.sp),
                color = KlixInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Right circular arrow CTA
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(arrowBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Start ${challengeType.title}",
                tint = arrowTint,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun ArenaInviteFriendsDialog(
    roomCode: String,
    isDark: Boolean,
    onCopyCode: () -> Unit,
    onShareInvite: () -> Unit,
    onDismiss: () -> Unit
) {
    val containerBg = if (isDark) Color(0xFF161D2E) else Color.White
    val codePillBg = if (isDark) Color(0xFF232C46) else Color(0xFFE7EEF5)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerBg,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = "Invite Friends",
                style = KlixTypography.sheetHeader,
                color = KlixInkPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Share your room code so friends can join this live Arena scoreboard.",
                    style = KlixTypography.bodySecondary,
                    color = KlixInkSecondary
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(codePillBg)
                        .clickable(onClick = onCopyCode)
                        .padding(vertical = 14.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Room #$roomCode  •  Tap to copy",
                        style = KlixTypography.codePill.copy(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = KlixInkPrimary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onShareInvite,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD5FB66),
                    contentColor = Color(0xFF0C0D14)
                )
            ) {
                Text("Share Invite", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = KlixInkSecondary)
            }
        }
    )
}

@Composable
private fun ArenaJoinCodeDialog(
    currentRoomCode: String,
    isDark: Boolean,
    onJoin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val containerBg = if (isDark) Color(0xFF161D2E) else Color.White
    var codeInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerBg,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = "Join Room Code",
                style = KlixTypography.sheetHeader,
                color = KlixInkPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter an Arena code (currently in #$currentRoomCode).",
                    style = KlixTypography.bodySecondary,
                    color = KlixInkSecondary
                )
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { if (it.length <= 8) codeInput = it.uppercase() },
                    placeholder = { Text("e.g. K48", color = KlixInkSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14),
                        unfocusedBorderColor = if (isDark) Color(0xFF2E364F) else Color(0xFFCBD5E1),
                        focusedTextColor = KlixInkPrimary,
                        unfocusedTextColor = KlixInkPrimary,
                        cursorColor = if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onJoin(codeInput) },
                enabled = codeInput.trim().isNotEmpty(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD5FB66),
                    contentColor = Color(0xFF0C0D14)
                )
            ) {
                Text("Join Room", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = KlixInkSecondary)
            }
        }
    )
}

@Composable
private fun ArenaChallengeReadyDialog(
    challenge: ArenaChallengeType,
    roomCode: String,
    isDark: Boolean,
    onStart: () -> Unit,
    onDismiss: () -> Unit
) {
    val containerBg = if (isDark) Color(0xFF161D2E) else Color.White

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerBg,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = challenge.title,
                style = KlixTypography.sheetHeader,
                color = KlixInkPrimary
            )
        },
        text = {
            Text(
                text = "${challenge.subtitle} in Room #$roomCode. Ready to start?",
                style = KlixTypography.bodySecondary,
                color = KlixInkSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onStart,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD5FB66),
                    contentColor = Color(0xFF0C0D14)
                )
            ) {
                Text("Start Duel", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = KlixInkSecondary)
            }
        }
    )
}

private fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}
