package com.klix.code.ui.components.streak

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.klix.code.ui.theme.BricolageGrotesque
import com.klix.code.ui.theme.JetBrainsMono
import com.klix.code.ui.theme.PlusJakartaSans
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.klix.code.R
import com.klix.code.data.stats.StreakManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.klix.code.ui.theme.DarkBorder
import com.klix.code.ui.theme.DarkSurface
import com.klix.code.ui.theme.DarkSurfaceVariant
import com.klix.code.ui.theme.TextMuted
import com.klix.code.ui.theme.TextPrimary
import com.klix.code.ui.theme.LocalIsDarkTheme
import com.klix.code.ui.theme.TextSecondary
import com.klix.code.ui.components.glass.glassBorder
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.theme.GlassSurfaceColor
import com.klix.code.ui.theme.GlassSurfaceElevatedColor
import com.klix.code.ui.theme.KlixAccentLime
import com.klix.code.ui.theme.KlixBorderHairline
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixSurfaceBentoGroup
import com.klix.code.ui.theme.KlixSurfaceCardItem
import com.klix.code.ui.theme.LimeBrand
import com.klix.code.ui.theme.LimeGlow
import com.klix.code.ui.theme.ObsidianBase
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val KlixNeonLime = LimeBrand
private val FlameOrange = Color(0xFFFF9800)
private val FlameDeepOrange = Color(0xFFFF5722)
private val FlameGold = Color(0xFFFFD54F)
private val DarkInkOnLime = Color(0xFF0F172A)
private val DotInactiveColor: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) Color(0xFF334155) else Color.White

private val StreakActiveColor: Color
    @Composable
    get() = if (LocalIsDarkTheme.current) KlixAccentLime else Color(0xFF15803D)

private enum class StreakAnimStage {
    IDLE,
    BLOW_UP,
    MORPH_TO_DOT,
    FLY_TO_STREAK,
    COMPLETED
}

private data class FireParticle(
    val angle: Float,
    val distance: Float,
    val size: Float,
    val color: Color
)

private data class ConfettiParticle(
    val xOffset: Float,
    val yOffset: Float,
    val size: Float,
    val color: Color
)

@Composable
fun DailyStreakDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val feedback = rememberKlixFeedback()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val streakState by StreakManager.streakState.collectAsState()
    var displayedStreakCount by remember(streakState.streakCount) {
        mutableIntStateOf(streakState.streakCount)
    }

    // Refresh at 12 midnight timer & 1-second countdown ticker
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
                // Wait for midnight to pass then refresh
                delay(1200L)
                StreakManager.refresh(context)
            }
        }
    }

    var animStage by remember {
        mutableStateOf(if (streakState.isClaimedToday) StreakAnimStage.COMPLETED else StreakAnimStage.IDLE)
    }

    // Coordinates tracking for dynamic dot flight animation
    var dialogRootPosition by remember { mutableStateOf(Offset.Zero) }
    var fireCenterPosition by remember { mutableStateOf(Offset.Zero) }
    var targetSlotPosition by remember { mutableStateOf(Offset.Zero) }

    // Animatable values
    val fireScale = remember { Animatable(1.0f) }
    val fireAlpha = remember { Animatable(1.0f) }
    val fireExplosionProgress = remember { Animatable(0.0f) }
    val dotScale = remember { Animatable(0.0f) }
    val dotAlpha = remember { Animatable(0.0f) }
    val flyProgress = remember { Animatable(0.0f) }
    val slotShockwaveScale = remember { Animatable(1.0f) }
    val slotShockwaveAlpha = remember { Animatable(0.0f) }
    val slotScale = remember { Animatable(1.0f) }
    val counterScale = remember { Animatable(1.0f) }
    val confettiProgress = remember { Animatable(0.0f) }

    // Fiery blast particles
    val fireParticles = remember {
        List(30) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val dist = with(density) { (Random.nextInt(55, 120)).dp.toPx() }
            val sz = with(density) { (Random.nextInt(4, 9)).dp.toPx() }
            val colors = listOf(FlameGold, FlameOrange, FlameDeepOrange, Color.White, KlixNeonLime)
            FireParticle(angle, dist, sz, colors.random())
        }
    }

    // Celebration confetti particles
    val confettiParticles = remember {
        List(24) {
            val xOff = with(density) { (Random.nextInt(-140, 140)).dp.toPx() }
            val yOff = with(density) { (Random.nextInt(-60, 40)).dp.toPx() }
            val sz = with(density) { (Random.nextInt(3, 7)).dp.toPx() }
            val colors = listOf(KlixNeonLime, FlameGold, FlameOrange, Color.White, Color(0xFF64B5F6))
            ConfettiParticle(xOff, yOff, sz, colors.random())
        }
    }

    // Idle breathing animation for the flame
    val infiniteTransition = rememberInfiniteTransition(label = "dialog_flame_idle")
    val idleFlameScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_idle_scale"
    )
    val idleGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.70f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_idle_alpha"
    )

    // Trigger Claim Streak Sequence
    val triggerClaimSequence: () -> Unit = {
        if (animStage == StreakAnimStage.IDLE && !streakState.isClaimedToday) {
            scope.launch {
                // Phase 1: BLOW UP! The fire explodes outwards with intense particles
                animStage = StreakAnimStage.BLOW_UP
                feedback.sheetOpen()

                launch {
                    fireScale.animateTo(
                        targetValue = 2.4f,
                        animationSpec = tween(420, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    fireExplosionProgress.animateTo(
                        targetValue = 1.0f,
                        animationSpec = tween(450, easing = FastOutSlowInEasing)
                    )
                }
                delay(380)

                // Phase 2: Fire shrinks/implodes into a dot!
                animStage = StreakAnimStage.MORPH_TO_DOT
                launch {
                    fireScale.animateTo(
                        targetValue = 0.0f,
                        animationSpec = tween(280, easing = FastOutSlowInEasing)
                    )
                    fireAlpha.snapTo(0.0f)
                }
                delay(120)

                // Dot pops into existence at center of flame
                dotAlpha.snapTo(1.0f)
                feedback.keyTick(pitchScale = 1.06f)
                dotScale.animateTo(
                    targetValue = 1.5f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                dotScale.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(120, easing = LinearEasing)
                )

                // Phase 3: The Dot flies into the streak row!
                animStage = StreakAnimStage.FLY_TO_STREAK
                flyProgress.animateTo(
                    targetValue = 1.0f,
                    animationSpec = tween(520, easing = FastOutSlowInEasing)
                )

                // Phase 4: Dot lands in today's slot! Impact, shockwave, counter punch & celebration
                animStage = StreakAnimStage.COMPLETED
                feedback.celebration()

                // Immediately claim in manager
                val newCount = StreakManager.claimDailyStreak(context)
                displayedStreakCount = newCount

                // Shockwave ripple at slot
                slotShockwaveAlpha.snapTo(0.85f)
                launch {
                    slotShockwaveScale.animateTo(
                        targetValue = 2.8f,
                        animationSpec = tween(450, easing = FastOutSlowInEasing)
                    )
                    slotShockwaveAlpha.animateTo(
                        targetValue = 0.0f,
                        animationSpec = tween(250, easing = LinearEasing)
                    )
                }

                // Slot bounce
                launch {
                    slotScale.animateTo(
                        targetValue = 1.45f,
                        animationSpec = tween(140, easing = FastOutSlowInEasing)
                    )
                    slotScale.animateTo(
                        targetValue = 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                }

                // Counter text punch (+1)
                launch {
                    counterScale.animateTo(
                        targetValue = 1.35f,
                        animationSpec = tween(160, easing = FastOutSlowInEasing)
                    )
                    counterScale.animateTo(
                        targetValue = 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        )
                    )
                }

                // Confetti burst
                launch {
                    confettiProgress.animateTo(
                        targetValue = 1.0f,
                        animationSpec = tween(700, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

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
                .background(Color.Black.copy(alpha = 0.75f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            // Main Dialog Card
            val isDark = LocalIsDarkTheme.current
            val cardGradient = if (isDark) {
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF162032),
                        Color(0xFF111827),
                        Color(0xFF0D131F)
                    )
                )
            } else {
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFD9EEFF),
                        Color(0xFFE9FAF3),
                        Color(0xFFF6FAFD)
                    )
                )
            }

            Box(
                modifier = modifier
                    .fillMaxWidth(0.88f)
                    .shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(30.dp),
                        ambientColor = Color.Black.copy(alpha = 0.25f),
                        spotColor = Color.Black.copy(alpha = 0.25f)
                    )
                    .clip(RoundedCornerShape(30.dp))
                    .background(cardGradient)
                    .then(
                        if (isDark) {
                            Modifier.glassBorder(
                                RoundedCornerShape(30.dp),
                                strokeWidth = 1.dp,
                                highlightAlpha = 0.30f,
                                midAlpha = 0.10f
                            )
                        } else {
                            Modifier.border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(30.dp)
                            )
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {} // Consume click inside dialog
                    )
                    .onGloballyPositioned { coords ->
                        dialogRootPosition = coords.boundsInRoot().topLeft
                    }
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Top Bar: Title & Circular Close Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DAILY STREAK",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = JetBrainsMono,
                            letterSpacing = 1.8.sp,
                            color = KlixInkPrimary
                        )

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .shadow(
                                    elevation = if (isDark) 0.dp else 4.dp,
                                    shape = CircleShape,
                                    ambientColor = Color.Black.copy(alpha = 0.12f),
                                    spotColor = Color.Black.copy(alpha = 0.12f)
                                )
                                .clip(CircleShape)
                                .background(if (isDark) KlixSurfaceCardItem else Color.White)
                                .clickable {
                                    feedback.sheetClose()
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = KlixInkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Central Fire Stage & Animation Area
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(166.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Ambient Radial Lime Glow
                        val glowScale = when (animStage) {
                            StreakAnimStage.BLOW_UP -> 2.0f * fireScale.value
                            else -> idleFlameScale
                        }
                        val glowAlpha = when (animStage) {
                            StreakAnimStage.BLOW_UP -> (1.0f - fireExplosionProgress.value * 0.4f).coerceIn(0f, 1f)
                            StreakAnimStage.MORPH_TO_DOT, StreakAnimStage.FLY_TO_STREAK -> 0f
                            else -> idleGlowAlpha
                        }

                        Box(
                            modifier = Modifier
                                .size(148.dp)
                                .scale(glowScale)
                                .alpha(glowAlpha)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            KlixAccentLime.copy(alpha = 0.65f),
                                            KlixAccentLime.copy(alpha = 0.25f),
                                            Color.Transparent
                                        )
                                    ),
                                    CircleShape
                                )
                        )

                        // Fiery explosion particles canvas
                        if (animStage == StreakAnimStage.BLOW_UP || fireExplosionProgress.value > 0f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val prog = fireExplosionProgress.value
                                for (p in fireParticles) {
                                    val dist = p.distance * prog
                                    val x = center.x + cos(p.angle) * dist
                                    val y = center.y + sin(p.angle) * dist
                                    val alpha = (1.0f - prog).coerceIn(0f, 1f)
                                    val sz = (p.size * (1.0f - prog * 0.4f)).coerceAtLeast(1.5f)
                                    drawCircle(
                                        color = p.color.copy(alpha = alpha),
                                        radius = sz,
                                        center = Offset(x, y)
                                    )
                                }
                            }
                        }

                        // Central Lime Circle Badge + Dark Flame Icon
                        if (animStage != StreakAnimStage.FLY_TO_STREAK && (fireAlpha.value > 0f || animStage == StreakAnimStage.COMPLETED)) {
                            val activeScale = when (animStage) {
                                StreakAnimStage.BLOW_UP, StreakAnimStage.MORPH_TO_DOT -> fireScale.value
                                StreakAnimStage.COMPLETED -> idleFlameScale
                                else -> idleFlameScale
                            }

                            Box(
                                modifier = Modifier
                                    .size(118.dp)
                                    .scale(activeScale)
                                    .alpha(if (animStage == StreakAnimStage.COMPLETED) 1.0f else fireAlpha.value)
                                    .clip(CircleShape)
                                    .background(KlixAccentLime)
                                    .clickable(
                                        enabled = animStage == StreakAnimStage.IDLE && !streakState.isClaimedToday,
                                        onClick = triggerClaimSequence
                                    )
                                    .onGloballyPositioned { coords ->
                                        val rootBounds = coords.boundsInRoot()
                                        fireCenterPosition = Offset(
                                            rootBounds.left + rootBounds.width / 2f - dialogRootPosition.x,
                                            rootBounds.top + rootBounds.height / 2f - dialogRootPosition.y
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = "Flame",
                                    tint = DarkInkOnLime,
                                    modifier = Modifier.size(56.dp)
                                )
                            }
                        }

                        // The Morphing Dot (appears after fire collapses)
                        if (animStage == StreakAnimStage.MORPH_TO_DOT && dotAlpha.value > 0f) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .scale(dotScale.value)
                                    .alpha(dotAlpha.value)
                                    .clip(CircleShape)
                                    .background(StreakActiveColor)
                                    .border(2.dp, Color.White, CircleShape)
                            )
                        }

                        // Flying Dot (travels from flame center to today's slot)
                        if (animStage == StreakAnimStage.FLY_TO_STREAK) {
                            val p = flyProgress.value
                            val start = fireCenterPosition
                            // If target slot wasn't measured, fallback to straight down
                            val target = if (targetSlotPosition != Offset.Zero) {
                                targetSlotPosition
                            } else {
                                Offset(start.x, start.y + with(density) { 150.dp.toPx() })
                            }

                            // Curved arc path: parabolic hump upwards
                            val arcOffset = with(density) { (-32).dp.toPx() } * sin((p * PI).toFloat())
                            val currentX = start.x + (target.x - start.x) * p
                            val currentY = start.y + (target.y - start.y) * p + arcOffset
                            val activeDotColor = StreakActiveColor

                            // Trailing particles canvas
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                for (i in 1..4) {
                                    val trailP = (p - i * 0.08f).coerceIn(0f, 1f)
                                    val trailArc = arcOffset * (trailP / p.coerceAtLeast(0.01f))
                                    val trailX = start.x + (target.x - start.x) * trailP
                                    val trailY = start.y + (target.y - start.y) * trailP + trailArc
                                    val trailAlpha = (1f - i * 0.22f) * 0.7f
                                    drawCircle(
                                        color = activeDotColor.copy(alpha = trailAlpha),
                                        radius = 6f - i * 1f,
                                        center = Offset(trailX, trailY)
                                    )
                                }
                            }

                            // The traveling dot
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (currentX - with(density) { 8.dp.toPx() }).roundToInt(),
                                             (currentY - with(density) { 8.dp.toPx() }).roundToInt()
                                        )
                                    }
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(StreakActiveColor)
                                    .border(1.5.dp, Color.White, CircleShape)
                            )
                        }
                    }

                    // Streak Count & Motivation Title
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "$displayedStreakCount ${if (displayedStreakCount == 1) "day" else "days"}",
                            fontFamily = BricolageGrotesque,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                            color = if (animStage == StreakAnimStage.COMPLETED || streakState.isClaimedToday) {
                                StreakActiveColor
                            } else {
                                KlixInkPrimary
                            },
                            modifier = Modifier.scale(counterScale.value)
                        )

                        Text(
                            text = if (animStage == StreakAnimStage.COMPLETED || streakState.isClaimedToday) {
                                "You're on fire! Daily login recorded."
                            } else {
                                "Tap below to start your streak."
                            },
                            fontFamily = PlusJakartaSans,
                            fontSize = 14.sp,
                            lineHeight = 19.sp,
                            color = KlixInkSecondary,
                            textAlign = TextAlign.Center
                        )
                    }

                    // 7-Day Activity Matrix
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(KlixSurfaceBentoGroup)
                            .padding(vertical = 8.dp, horizontal = 10.dp)
                    ) {
                        // Celebration Confetti Canvas
                        if (animStage == StreakAnimStage.COMPLETED && confettiProgress.value in 0.01f..0.99f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val prog = confettiProgress.value
                                for (c in confettiParticles) {
                                    val x = center.x + c.xOffset * prog
                                    val y = center.y + c.yOffset * prog
                                    val alpha = (1.0f - prog).coerceIn(0f, 1f)
                                    drawCircle(
                                        color = c.color.copy(alpha = alpha),
                                        radius = c.size * (1f - prog * 0.3f),
                                        center = Offset(x, y)
                                    )
                                }
                            }
                        }

                        val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (i in 0 until 7) {
                                val isToday = i == streakState.todayIndex
                                val isDayActive = if (isToday) {
                                    animStage == StreakAnimStage.COMPLETED || streakState.isClaimedToday
                                } else {
                                    if (i < streakState.weeklyActive.size) streakState.weeklyActive[i] else false
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (isToday) {
                                                Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(KlixAccentLime)
                                            } else Modifier
                                        )
                                        .padding(vertical = 8.dp, horizontal = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(20.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        // Shockwave ripple on today's slot upon impact
                                        if (isToday && slotShockwaveAlpha.value > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .scale(slotShockwaveScale.value)
                                                    .alpha(slotShockwaveAlpha.value)
                                                    .border(2.dp, DarkInkOnLime, CircleShape)
                                            )
                                        }

                                        // The Dot Slot
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .then(if (isToday) Modifier.scale(slotScale.value) else Modifier)
                                                .then(
                                                    if (isToday) {
                                                        Modifier.onGloballyPositioned { coords ->
                                                            val bounds = coords.boundsInRoot()
                                                            targetSlotPosition = Offset(
                                                                bounds.left + bounds.width / 2f - dialogRootPosition.x,
                                                                bounds.top + bounds.height / 2f - dialogRootPosition.y
                                                            )
                                                        }
                                                    } else Modifier
                                                )
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isToday -> DarkInkOnLime
                                                        isDayActive -> if (isDark) KlixAccentLime else Color(0xFF16A34A)
                                                        else -> DotInactiveColor
                                                    }
                                                )
                                        )
                                    }

                                    Text(
                                        text = dayLabels[i],
                                        fontSize = 12.sp,
                                        fontFamily = PlusJakartaSans,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isToday) DarkInkOnLime else KlixInkPrimary
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Action / Midnight Refresh Info
                    val isClaimed = animStage == StreakAnimStage.COMPLETED || streakState.isClaimedToday

                    if (!isClaimed) {
                        Button(
                            onClick = triggerClaimSequence,
                            enabled = animStage == StreakAnimStage.IDLE,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .pressEffect(0.96f),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KlixAccentLime,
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
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = DarkInkOnLime,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "CLAIM TODAY'S STREAK",
                                    fontSize = 14.sp,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.6.sp,
                                    color = DarkInkOnLime
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(KlixSurfaceBentoGroup)
                                .border(1.dp, KlixBorderHairline, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    text = "Claimed for today!",
                                    fontSize = 13.sp,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StreakActiveColor
                                )
                            }

                            // Midnight countdown indicator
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
                                    text = "Refreshes at 12 midnight (${StreakManager.formatTimeRemaining(millisUntilMidnight)})",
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

