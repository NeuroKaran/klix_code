package com.klix.code.ui.components.agent

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.klix.code.ui.components.KlixPrimaryPillButton
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.feedback.HapticStrength
import com.klix.code.ui.feedback.KlixFeedbackEvent
import com.klix.code.ui.feedback.KlixFeedbackManager
import com.klix.code.ui.feedback.KlixHapticType
import com.klix.code.ui.feedback.KlixSoundEffect
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.theme.KlixBorderHairline
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixSurfaceBentoGroup
import com.klix.code.ui.theme.KlixSurfaceCardItem
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.theme.LocalIsDarkTheme
import kotlin.math.roundToInt

@Composable
fun SoundHapticsSettingsPanel(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val feedback = rememberKlixFeedback()
    val settings by KlixFeedbackManager.settings.collectAsState()

    val badgeText = AgentSettingsUiHelper.getFeedbackBadgeLabel(settings)
    val badgePositive = settings.soundEffectsEnabled || settings.hapticsEnabled

    Column(modifier = Modifier.fillMaxSize()) {
        // SubPanel Header matching Settings sub-panels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(KlixSurfaceBentoGroup)
                        .border(1.dp, KlixBorderHairline, CircleShape)
                        .clickable {
                            feedback.sheetClose()
                            onBack()
                        }
                        .pressEffect(0.92f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = KlixInkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = "Sound & Haptics",
                    style = KlixTypography.sheetHeader,
                    fontWeight = FontWeight.Bold,
                    color = KlixInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (badgePositive) {
                            if (isDark) Color(0xFF2A3626) else Color(0xFFE2F9C8)
                        } else {
                            if (isDark) Color(0xFF23293D) else Color(0xFFE7EEF5)
                        }
                    )
                    .padding(horizontal = 11.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    style = KlixTypography.codePill,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (badgePositive) {
                        if (isDark) Color(0xFFD5FB66) else Color(0xFF3F6212)
                    } else {
                        KlixInkSecondary
                    },
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Card 1: Soft Sound Effects & Volume Slider
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(KlixSurfaceCardItem)
                    .border(1.dp, KlixBorderHairline, RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (settings.soundEffectsEnabled) Color(0xFFD5FB66)
                                else KlixSurfaceBentoGroup
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (settings.soundEffectsEnabled) Icons.Default.GraphicEq else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = null,
                            tint = if (settings.soundEffectsEnabled) Color(0xFF0C0D14) else KlixInkSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Soft Sound Effects",
                            style = KlixTypography.cardTitle,
                            fontWeight = FontWeight.Bold,
                            color = KlixInkPrimary
                        )
                        Text(
                            text = "Warm marimba & airy transitions",
                            style = KlixTypography.bodySecondary,
                            color = KlixInkSecondary
                        )
                    }

                    KlixTonalSwitch(
                        checked = settings.soundEffectsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                KlixFeedbackManager.setSoundEffectsEnabled(context, true)
                                KlixFeedbackManager.perform(KlixFeedbackEvent.TOGGLE_ON, context = context)
                            } else {
                                KlixFeedbackManager.performSound(KlixSoundEffect.TOGGLE_OFF, context = context, bypassCooldown = true)
                                KlixFeedbackManager.performHaptic(KlixHapticType.MICRO_TICK, context = context)
                                KlixFeedbackManager.setSoundEffectsEnabled(context, false)
                            }
                        }
                    )
                }

                AnimatedVisibility(
                    visible = settings.soundEffectsEnabled,
                    enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                        expandVertically(tween(240, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(150, easing = FastOutLinearInEasing)) +
                        shrinkVertically(tween(180, easing = FastOutLinearInEasing))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(KlixSurfaceBentoGroup)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = null,
                                    tint = KlixInkSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "SOUND LEVEL",
                                    style = KlixTypography.codePill,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    color = KlixInkSecondary
                                )
                            }

                            Text(
                                text = "${(settings.soundVolume * 100f).roundToInt()}%",
                                style = KlixTypography.codePill,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = KlixInkPrimary
                            )
                        }

                        Slider(
                            value = settings.soundVolume,
                            onValueChange = { vol ->
                                KlixFeedbackManager.setSoundVolume(context, vol)
                            },
                            onValueChangeFinished = {
                                feedback.softTap()
                            },
                            valueRange = 0.05f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = if (isDark) Color(0xFFD5FB66) else Color(0xFF0C0D14),
                                activeTrackColor = Color(0xFFD5FB66),
                                inactiveTrackColor = if (isDark) Color(0xFF2B344D) else Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Keyboard,
                                contentDescription = null,
                                tint = KlixInkSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "Mechanical Keystrokes",
                                    style = KlixTypography.caption.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = KlixInkPrimary
                                )
                                Text(
                                    text = "Soft PBT switch sound when typing anywhere",
                                    style = KlixTypography.bodySecondary,
                                    fontSize = 11.5.sp,
                                    color = KlixInkSecondary
                                )
                            }
                            KlixTonalSwitch(
                                checked = settings.typingSoundsEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) {
                                        KlixFeedbackManager.setTypingSoundsEnabled(context, true)
                                        feedback.mechKey()
                                    } else {
                                        feedback.toggle(false)
                                        KlixFeedbackManager.setTypingSoundsEnabled(context, false)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Card 2: Subtle Vibrations & Strength Selector
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(KlixSurfaceCardItem)
                    .border(1.dp, KlixBorderHairline, RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (settings.hapticsEnabled) {
                                    if (isDark) Color(0xFF16302B) else Color(0xFFD5F5E3)
                                } else {
                                    KlixSurfaceBentoGroup
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = null,
                            tint = if (settings.hapticsEnabled) {
                                if (isDark) Color(0xFF6EE7B7) else Color(0xFF0F766E)
                            } else {
                                KlixInkSecondary
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Subtle Vibrations",
                            style = KlixTypography.cardTitle,
                            fontWeight = FontWeight.Bold,
                            color = KlixInkPrimary
                        )
                        Text(
                            text = "Light micro-pulses on touch & milestones",
                            style = KlixTypography.bodySecondary,
                            color = KlixInkSecondary
                        )
                    }

                    KlixTonalSwitch(
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                KlixFeedbackManager.setHapticsEnabled(context, true)
                                KlixFeedbackManager.perform(KlixFeedbackEvent.TOGGLE_ON, context = context)
                            } else {
                                KlixFeedbackManager.perform(KlixFeedbackEvent.TOGGLE_OFF, context = context)
                                KlixFeedbackManager.setHapticsEnabled(context, false)
                            }
                        }
                    )
                }

                AnimatedVisibility(
                    visible = settings.hapticsEnabled,
                    enter = fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                        expandVertically(tween(240, easing = FastOutSlowInEasing)),
                    exit = fadeOut(tween(150, easing = FastOutLinearInEasing)) +
                        shrinkVertically(tween(180, easing = FastOutLinearInEasing))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(KlixSurfaceBentoGroup)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "HAPTIC TEXTURE",
                            style = KlixTypography.codePill,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            color = KlixInkSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HapticStrength.entries.forEach { strength ->
                                val isSelected = settings.hapticStrength == strength
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) Color(0xFFD5FB66) else KlixSurfaceCardItem
                                        )
                                        .clickable {
                                            KlixFeedbackManager.setHapticStrength(context, strength)
                                            KlixFeedbackManager.performHaptic(
                                                KlixHapticType.SOFT_TAP,
                                                context = context,
                                                bypassCooldown = true
                                            )
                                            KlixFeedbackManager.performSound(
                                                KlixSoundEffect.NAV_SWITCH,
                                                context = context
                                            )
                                        }
                                        .pressEffect(0.95f),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = strength.displayName,
                                        style = KlixTypography.caption.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) Color(0xFF0C0D14) else KlixInkPrimary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Card 3: Interactive Acoustic & Touch Palette Preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(KlixSurfaceBentoGroup)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "PREVIEW PALETTE",
                        style = KlixTypography.codePill,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = KlixInkSecondary
                    )
                    Text(
                        text = if (badgePositive) {
                            "Tap any cue below to audition its sound and vibration"
                        } else {
                            "Turn on sound or vibrations above to audition cues"
                        },
                        style = KlixTypography.bodySecondary,
                        color = KlixInkSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeedbackPreviewPill(
                        label = "Soft Tap",
                        icon = Icons.Default.TouchApp,
                        enabled = badgePositive,
                        onClick = { feedback.softTap() },
                        modifier = Modifier.weight(1f)
                    )
                    FeedbackPreviewPill(
                        label = "Sheet Glide",
                        icon = Icons.Default.Layers,
                        enabled = badgePositive,
                        onClick = { feedback.sheetOpen() },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeedbackPreviewPill(
                        label = "Success Chime",
                        icon = Icons.Default.CheckCircle,
                        enabled = badgePositive,
                        onClick = { feedback.success() },
                        modifier = Modifier.weight(1f)
                    )
                    FeedbackPreviewPill(
                        label = "Celebration",
                        icon = Icons.Default.AutoAwesome,
                        enabled = badgePositive,
                        onClick = { feedback.celebration() },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeedbackPreviewPill(
                        label = "Mechanical Key",
                        icon = Icons.Default.Keyboard,
                        enabled = badgePositive,
                        onClick = { feedback.mechKey() },
                        modifier = Modifier.weight(1f)
                    )
                    FeedbackPreviewPill(
                        label = "Tile Pop",
                        icon = Icons.Default.GridView,
                        enabled = badgePositive,
                        onClick = { feedback.tilePop() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        KlixPrimaryPillButton(
            text = "Done",
            onClick = onBack,
            feedbackEvent = KlixFeedbackEvent.SHEET_CLOSE,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun KlixTonalSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) Color(0xFFD5FB66) else if (isDark) Color(0xFF2B344D) else Color(0xFFD9E2EC),
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "klixSwitchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "klixSwitchThumb"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) Color(0xFF0C0D14) else if (isDark) Color(0xFFE2E8F0) else Color.White,
        animationSpec = tween(180),
        label = "klixSwitchThumbColor"
    )

    Box(
        modifier = Modifier
            .width(48.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .pressEffect(0.93f),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

@Composable
private fun FeedbackPreviewPill(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(KlixSurfaceCardItem.copy(alpha = if (enabled) 1f else 0.6f))
            .clickable(enabled = enabled, onClick = onClick)
            .pressEffect(if (enabled) 0.95f else 1f)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) KlixInkPrimary else KlixInkSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = KlixTypography.bodySecondary,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) KlixInkPrimary else KlixInkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
