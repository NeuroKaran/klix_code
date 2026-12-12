package com.klix.code.ui.components.streak

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.klix.code.R
import com.klix.code.data.stats.StreakManager
import com.klix.code.data.stats.StreakMission
import com.klix.code.data.stats.StreakMissionKind
import com.klix.code.data.stats.StreakUnlockedEvent
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.theme.JetBrainsMono
import com.klix.code.ui.theme.KlixAccentLime
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.theme.LocalIsDarkTheme
import com.klix.code.ui.theme.PlusJakartaSans
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private val DarkInkOnLime = Color(0xFF0C0D14)
private val StreakLimeAccent = Color(0xFFB5FA36)
private val FlameOrange = Color(0xFFFF7A00)

private val StreakActiveColor: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) StreakLimeAccent else Color(0xFF15803D)

/**
 * Daily Streak Prompt Card modeled after the peeking-mascot bento card aesthetic:
 * - Peeking Klix Bot mascot behind top-right edge
 * - Compact white/dark elevated rounded card with zero visual clutter
 * - "CODING STREAK" header + single dark status pill + subtle close button
 * - Streak count + one short low-cognitive-load cue
 * - 7-day Monday..Sunday squircle progress strip
 * - Single direct CTA pill (or automatic-claim status when completed today)
 */
@Composable
fun DailyStreakDialog(
    mission: StreakMission,
    onStartMission: (StreakMission) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val feedback = rememberKlixFeedback()

    val streakState by StreakManager.streakState.collectAsState()
    var millisUntilMidnight by remember {
        mutableLongStateOf(StreakManager.getMillisUntilNextMidnight())
    }

    LaunchedEffect(Unit) {
        StreakManager.refresh(context)
        while (isActive) {
            delay(1000L)
            val remaining = StreakManager.getMillisUntilNextMidnight()
            millisUntilMidnight = remaining
            if (remaining <= 1000L) {
                delay(1200L)
                StreakManager.refresh(context)
            }
        }
    }

    val isClaimed = streakState.isClaimedToday
    val streakCount = streakState.streakCount
    val isDark = LocalIsDarkTheme.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            // Outer wrapper gives headroom above the card for the peeking mascot
            Box(
                modifier = modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(0.90f)
                    .padding(top = 48.dp)
            ) {
                // Peeking mascot behind the card's top-right edge
                Image(
                    painter = painterResource(id = R.drawable.mascot_peeking),
                    contentDescription = "Klix Bot Peeking",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 56.dp)
                        .offset(y = (-48).dp)
                        .size(66.dp)
                )

                // Front Elevated Bento Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 22.dp,
                            shape = RoundedCornerShape(26.dp),
                            ambientColor = Color.Black.copy(alpha = 0.24f),
                            spotColor = Color.Black.copy(alpha = 0.20f)
                        )
                        .clip(RoundedCornerShape(26.dp))
                        .background(if (isDark) Color(0xFF1E2536) else Color.White)
                        .border(
                            width = 0.5.dp,
                            color = if (isDark) Color(0x33CBD5E1) else Color(0x15000000),
                            shape = RoundedCornerShape(26.dp)
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .padding(horizontal = 20.dp, vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Header Row: "CODING STREAK", status pill, and subtle close button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "CODING STREAK",
                                style = KlixTypography.codePill,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = if (isDark) Color(0xFF94A3B8) else Color(0xFF1E293B)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF0F172A))
                                        .padding(horizontal = 13.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isClaimed) "Active" else "1 Step",
                                        style = KlixTypography.codePill,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isClaimed && streakCount > 0) Color(0xFFFDE047) else StreakLimeAccent
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0C0D14))
                                        .clickable {
                                            feedback.sheetClose()
                                            onDismiss()
                                        }
                                        .pressEffect(0.92f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        // Headline ("0 Days Streak 🔥") + 1-line calming prompt
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text(
                                    text = "$streakCount ${if (streakCount == 1) "Day" else "Days"} Streak",
                                    style = KlixTypography.sheetHeader,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isClaimed) {
                                        StreakActiveColor
                                    } else if (isDark) {
                                        Color.White
                                    } else {
                                        Color(0xFF0F172A)
                                    },
                                    letterSpacing = (-0.4).sp
                                )
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_icon_flame),
                                    contentDescription = null,
                                    tint = FlameOrange,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Text(
                                text = if (isClaimed) {
                                    "Streak locked in! Nice work today."
                                } else {
                                    mission.promptLine
                                },
                                fontFamily = PlusJakartaSans,
                                fontSize = 13.5.sp,
                                lineHeight = 18.sp,
                                color = KlixInkSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // 7-Column rolling window (past 3 days + today + next 3 days)
                        WeeklyStreakSquircleStrip(
                            weeklyActive = streakState.weeklyActive,
                            todayIndex = streakState.todayIndex,
                            isClaimedToday = isClaimed,
                            weeklyLabels = streakState.weeklyLabels,
                            squircleSize = 34.dp
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        // Bottom Single Direct Action CTA or Automatic-Claim Status
                        if (!isClaimed) {
                            val iconRes = when (mission.kind) {
                                StreakMissionKind.RUN_CODE -> R.drawable.ic_icon_play
                                StreakMissionKind.PLAY_GAME -> R.drawable.ic_icon_swords
                                StreakMissionKind.COMPLETE_CHALLENGE -> R.drawable.ic_icon_terminal_prompt
                            }

                            Button(
                                onClick = {
                                    feedback.agentSend()
                                    onStartMission(mission)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .pressEffect(0.96f),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StreakLimeAccent,
                                    contentColor = DarkInkOnLime
                                ),
                                elevation = ButtonDefaults.buttonElevation(
                                    defaultElevation = 0.dp,
                                    pressedElevation = 0.dp
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = iconRes),
                                        contentDescription = null,
                                        tint = DarkInkOnLime,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = mission.ctaLabel,
                                        fontSize = 13.5.sp,
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp,
                                        color = DarkInkOnLime,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isDark) Color(0xFF252D40) else Color(0xFFF1F5F9))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = StreakActiveColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Claimed automatically for today!",
                                        fontSize = 13.sp,
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = FontWeight.SemiBold,
                                        color = StreakActiveColor
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccessTime,
                                        contentDescription = null,
                                        tint = KlixInkSecondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Resets at midnight (${StreakManager.formatTimeRemaining(millisUntilMidnight)})",
                                        fontSize = 11.sp,
                                        fontFamily = JetBrainsMono,
                                        color = KlixInkSecondary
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

/**
 * Non-blocking top celebration pill displayed briefly when a real activity
 * automatically unlocks today's streak.
 */
@Composable
fun StreakUnlockedToastBanner(
    event: StreakUnlockedEvent?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = event != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(240)),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(200)),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        if (event != null) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Row(
                    modifier = Modifier
                        .shadow(
                            elevation = 14.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.25f),
                            spotColor = Color.Black.copy(alpha = 0.20f)
                        )
                        .clip(CircleShape)
                        .background(Color(0xFF0F172A))
                        .clickable(onClick = onClick)
                        .pressEffect(0.96f)
                        .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(KlixAccentLime),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = DarkInkOnLime,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "Day ${event.newStreakCount} streak claimed!",
                            style = KlixTypography.cardTitle.copy(fontSize = 13.5.sp),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${event.activityType.label} • Saved automatically",
                            style = KlixTypography.caption.copy(fontSize = 11.sp),
                            color = KlixAccentLime,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(2.dp))
                }
            }
        }
    }
}
