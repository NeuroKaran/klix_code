package com.klix.code.ui.components.streak

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.klix.code.R
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixSurfaceCardItem
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.theme.LimeBrand
import com.klix.code.ui.theme.LocalIsDarkTheme
import com.klix.code.ui.theme.PlusJakartaSans

private val FlameOrange = Color(0xFFFF9800)
private val FlameRed = Color(0xFFFF5722)
private val DotInactiveColor: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFF2B313E) else Color(0xFFD0D7DE)

private val StreakActiveColor: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) LimeBrand else Color(0xFF15803D)

/**
 * Compact Borderless Soft-Tonal Streak Pill Button for the TopAppBar.
 * Displays the flame and streak count, with a warm tonal fill and pulse while today's streak awaits action.
 */
@Composable
fun StreakPillButton(
    streakCount: Int,
    isClaimedToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val infiniteTransition = rememberInfiniteTransition(label = "streak_pill_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (!isClaimedToday) 1.15f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val pillShape = CircleShape
    val containerColor = when {
        !isClaimedToday && isDark -> Color(0xFF2D2218)
        !isClaimedToday && !isDark -> Color(0xFFFFF3E0)
        else -> KlixSurfaceCardItem
    }

    Box(
        modifier = modifier
            .height(34.dp)
            .shadow(
                elevation = if (isClaimedToday) 3.dp else 5.dp,
                shape = pillShape,
                ambientColor = if (!isClaimedToday) FlameOrange.copy(alpha = 0.24f) else Color(0x180F172A),
                spotColor = if (!isClaimedToday) FlameOrange.copy(alpha = 0.18f) else Color(0x140F172A)
            )
            .clip(pillShape)
            .background(containerColor)
            .pressEffect(targetScale = 0.92f)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_icon_flame),
                contentDescription = "Streak Flame",
                tint = FlameOrange,
                modifier = Modifier
                    .size(16.dp)
                    .scale(if (!isClaimedToday) pulseScale else 1.0f)
            )

            Text(
                text = "$streakCount",
                style = KlixTypography.cardTitle,
                fontSize = 13.sp,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                color = if (isClaimedToday) KlixInkPrimary else FlameOrange
            )

            if (!isClaimedToday) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(FlameOrange)
                )
            }
        }
    }
}

/**
 * Bento Streak Card for the Sidebar / File Tree matching Reference Image.
 */
@Composable
fun StreakSidebarCard(
    streakCount: Int,
    isClaimedToday: Boolean,
    weeklyActive: BooleanArray,
    todayIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    weeklyLabels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S")
) {
    val isDark = LocalIsDarkTheme.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 34.dp)
    ) {
        // Peeking mascot in the BACK side (rendered before card so card covers lower body)
        Image(
            painter = painterResource(id = R.drawable.mascot_peeking),
            contentDescription = "Streak Mascot",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 40.dp)
                .offset(y = (-48).dp)
                .size(64.dp)
        )

        // Main Bento Card in the FRONT
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(if (isDark) Color(0xFF1E2536) else Color.White)
                .border(
                    width = 0.5.dp,
                    color = if (isDark) Color(0x33CBD5E1) else Color(0x15000000),
                    shape = RoundedCornerShape(26.dp)
                )
                .clickable(onClick = onClick)
                .pressEffect(0.96f)
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header row: "CODING STREAK" on left, status pill on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "CODING STREAK",
                        style = com.klix.code.ui.theme.KlixTypography.codePill,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = if (isDark) Color(0xFF94A3B8) else Color(0xFF1E293B)
                    )

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF0F172A))
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isClaimedToday) "Active" else "1 Step",
                            style = com.klix.code.ui.theme.KlixTypography.codePill,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (!isClaimedToday && streakCount > 0) Color(0xFFFDE047) else Color(0xFFB5FA36)
                        )
                    }
                }

                // Title row: "3 Days Streak 🔥"
                Text(
                    text = "$streakCount ${if (streakCount == 1) "Day" else "Days"} Streak \uD83D\uDD25",
                    style = com.klix.code.ui.theme.KlixTypography.sheetHeader,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color.White else Color(0xFF0F172A),
                    letterSpacing = (-0.3).sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                WeeklyStreakSquircleStrip(
                    weeklyActive = weeklyActive,
                    todayIndex = todayIndex,
                    isClaimedToday = isClaimedToday,
                    weeklyLabels = weeklyLabels,
                    squircleSize = 34.dp
                )
            }
        }
    }
}

/**
 * Shared 7-column Monday..Sunday squircle streak indicator matching the bento card reference.
 */
@Composable
fun WeeklyStreakSquircleStrip(
    weeklyActive: BooleanArray,
    todayIndex: Int,
    isClaimedToday: Boolean,
    modifier: Modifier = Modifier,
    weeklyLabels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
    squircleSize: Dp = 34.dp
) {
    val fallbackLabels = listOf("M", "T", "W", "T", "F", "S", "S")
    val dayLabels = if (weeklyLabels.size == 7) weeklyLabels else fallbackLabels
    val isDark = LocalIsDarkTheme.current

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val minGap = 4.dp
        val effectiveSquircleSize = ((maxWidth - minGap * 6) / 7f)
            .coerceIn(22.dp, squircleSize)
        val iconSize = (effectiveSquircleSize * 0.5f).coerceAtLeast(12.dp)
        val crossSize = (effectiveSquircleSize * 0.76f).coerceAtLeast(16.dp)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until 7) {
                val isToday = i == todayIndex
                val isPast = i < todayIndex
                val isActive = if (isToday) {
                    isClaimedToday || (i < weeklyActive.size && weeklyActive[i])
                } else {
                    i < weeklyActive.size && weeklyActive[i]
                }
                val isMissed = isPast && !isActive

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = dayLabels[i],
                        style = com.klix.code.ui.theme.KlixTypography.codePill,
                        fontSize = 12.sp,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF1E293B)
                    )

                    Box(
                        modifier = Modifier
                            .size(effectiveSquircleSize)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                when {
                                    isActive -> Color(0xFFB5FA36)
                                    isMissed -> Color.Transparent
                                    isDark -> Color(0xFF2B3346)
                                    else -> Color(0xFFBAC7DF)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isActive) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color(0xFF0C0D14),
                                modifier = Modifier.size(iconSize)
                            )
                        } else if (isMissed) {
                            TapedCrossMark(
                                isDark = isDark,
                                modifier = Modifier.size(crossSize)
                            )
                        } else if (isToday) {
                            Box(
                                modifier = Modifier
                                    .size((effectiveSquircleSize * 0.32f).coerceAtLeast(8.dp))
                                    .border(
                                        width = 2.dp,
                                        color = if (isDark) Color(0xFFB5FA36) else Color(0xFF0F172A),
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TapedCrossMark(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val baseColor = if (isDark) Color(0xFF475569) else Color(0xFF2D2729)
    val topTapeColor = if (isDark) Color(0xFF64748B) else Color(0xFF3E3538)
    val seamColor = if (isDark) Color(0xFF94A3B8).copy(alpha = 0.45f) else Color(0xFFD97757).copy(alpha = 0.55f)

    Canvas(modifier = modifier) {
        val barWidth = size.width * 0.92f
        val barHeight = size.height * 0.30f
        val topLeft = Offset((size.width - barWidth) / 2f, (size.height - barHeight) / 2f)
        val barSize = Size(barWidth, barHeight)
        val radius = CornerRadius(barHeight * 0.38f, barHeight * 0.38f)

        rotate(degrees = 45f) {
            drawRoundRect(
                color = baseColor,
                topLeft = topLeft,
                size = barSize,
                cornerRadius = radius
            )
        }
        rotate(degrees = -45f) {
            drawRoundRect(
                color = topTapeColor,
                topLeft = topLeft,
                size = barSize,
                cornerRadius = radius
            )
            drawRoundRect(
                color = seamColor,
                topLeft = topLeft,
                size = barSize,
                cornerRadius = radius,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}
