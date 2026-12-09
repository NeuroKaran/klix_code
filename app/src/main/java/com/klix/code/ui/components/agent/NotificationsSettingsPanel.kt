package com.klix.code.ui.components.agent

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.klix.code.notifications.KlixNotificationCopyCatalog
import com.klix.code.notifications.KlixNotificationManager
import com.klix.code.notifications.KlixNotificationPreferences
import com.klix.code.notifications.NotificationCadence
import com.klix.code.notifications.NotificationEvaluationContext
import com.klix.code.notifications.NotificationPsychologyEngine
import com.klix.code.notifications.NotificationScenario
import com.klix.code.notifications.NotificationTone
import com.klix.code.ui.components.KlixPrimaryPillButton
import com.klix.code.ui.components.glass.pressEffect
import com.klix.code.ui.feedback.KlixFeedbackEvent
import com.klix.code.ui.feedback.KlixFeedbackManager
import com.klix.code.ui.feedback.rememberKlixFeedback
import com.klix.code.ui.theme.KlixBorderHairline
import com.klix.code.ui.theme.KlixInkPrimary
import com.klix.code.ui.theme.KlixInkSecondary
import com.klix.code.ui.theme.KlixSurfaceBentoGroup
import com.klix.code.ui.theme.KlixSurfaceCardItem
import com.klix.code.ui.theme.KlixTypography
import com.klix.code.ui.theme.LocalIsDarkTheme
import java.util.Calendar
import java.util.concurrent.TimeUnit

@Composable
fun NotificationsSettingsPanel(
    streakCount: Int,
    arenaPoints: Int,
    preferredLanguage: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val feedback = rememberKlixFeedback()
    val settings by KlixNotificationPreferences.settings.collectAsState()
    val runtime by KlixNotificationPreferences.runtimeState.collectAsState()

    var permissionCheckTrigger by remember { mutableIntStateOf(0) }
    val hasSystemPermission = remember(permissionCheckTrigger, settings) {
        KlixNotificationManager.hasSystemPermission(context)
    }

    val nowMs = System.currentTimeMillis()
    val isSnoozed = settings.snoozedUntilMs > nowMs
    val isCoolingDown = runtime.cooldownUntilMs > nowMs

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionCheckTrigger++
        if (granted) {
            KlixNotificationPreferences.markPrimingOutcome(context, declined = false)
            KlixNotificationPreferences.setEnabled(context, true)
        } else {
            Toast.makeText(
                context,
                "Enable notifications in Android Settings anytime",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val badgeText = when {
        !hasSystemPermission -> "OS Off"
        !settings.enabled -> "Paused"
        isSnoozed -> "Chilling"
        isCoolingDown -> "Cooldown"
        else -> settings.cadence.badgeLabel
    }
    val badgePositive = hasSystemPermission && settings.enabled && !isSnoozed

    val preferredHour = remember(runtime.activeHourCounts, settings) {
        NotificationPsychologyEngine.computePreferredHour(runtime.activeHourCounts, settings)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // SubPanel Header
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
                    text = "Klix Bot Nudges",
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // OS Permission Banner if disabled
            if (!hasSystemPermission) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (isDark) Color(0xFF3A2E14) else Color(0xFFFEF3C7))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Android Notifications Are Off",
                        style = KlixTypography.cardTitle,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFFFCD34D) else Color(0xFF92400E)
                    )
                    Text(
                        text = "Grant notification permission so Klix Bot can send witty streak saves and Arena quests.",
                        style = KlixTypography.bodySecondary,
                        color = if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF0C0D14))
                            .clickable {
                                feedback.softTap()
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !runtime.primingDeclined) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                    context.startActivity(intent)
                                }
                            }
                            .pressEffect(0.96f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Enable System Notifications",
                            style = KlixTypography.bodySecondary,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD5FB66)
                        )
                    }
                }
            }

            // Master Toggle Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(KlixSurfaceCardItem)
                    .border(1.dp, KlixBorderHairline, RoundedCornerShape(22.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (settings.enabled) Color(0xFFD5FB66)
                            else KlixSurfaceBentoGroup
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (settings.enabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                        contentDescription = null,
                        tint = if (settings.enabled) Color(0xFF0C0D14) else KlixInkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Smart Re-Engagement",
                        style = KlixTypography.cardTitle,
                        fontWeight = FontWeight.Bold,
                        color = KlixInkPrimary
                    )
                    Text(
                        text = "Adaptive timing & auto-backoff if ignored",
                        style = KlixTypography.bodySecondary,
                        color = KlixInkSecondary
                    )
                }

                KlixTonalSwitch(
                    checked = settings.enabled,
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            KlixFeedbackManager.perform(KlixFeedbackEvent.TOGGLE_ON, context = context)
                        } else {
                            KlixFeedbackManager.perform(KlixFeedbackEvent.TOGGLE_OFF, context = context)
                        }
                        KlixNotificationPreferences.setEnabled(context, enabled)
                    }
                )
            }

            AnimatedVisibility(
                visible = settings.enabled,
                enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                    expandVertically(tween(240, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(150, easing = FastOutLinearInEasing)) +
                    shrinkVertically(tween(180, easing = FastOutLinearInEasing))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Bot Vibe / Tone Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(KlixSurfaceCardItem)
                            .border(1.dp, KlixBorderHairline, RoundedCornerShape(22.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Bot Personality",
                            style = KlixTypography.sectionHeader,
                            fontWeight = FontWeight.Bold,
                            color = KlixInkPrimary
                        )

                        NotificationTone.entries.forEach { toneOption ->
                            val selected = settings.tone == toneOption
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (selected) {
                                            if (isDark) Color(0xFF212B1E) else Color(0xFFF0FDF4)
                                        } else {
                                            KlixSurfaceBentoGroup
                                        }
                                    )
                                    .clickable {
                                        feedback.navTab()
                                        KlixNotificationPreferences.setTone(context, toneOption)
                                    }
                                    .pressEffect(0.97f)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = toneOption.displayName,
                                        style = KlixTypography.bodyPrimary,
                                        fontWeight = FontWeight.Bold,
                                        color = KlixInkPrimary
                                    )
                                    Text(
                                        text = toneOption.description,
                                        style = KlixTypography.caption,
                                        color = KlixInkSecondary
                                    )
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFD5FB66)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color(0xFF0C0D14),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Cadence / Anti-Irritation Cap Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(KlixSurfaceCardItem)
                            .border(1.dp, KlixBorderHairline, RoundedCornerShape(22.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Frequency Cap",
                            style = KlixTypography.sectionHeader,
                            fontWeight = FontWeight.Bold,
                            color = KlixInkPrimary
                        )

                        NotificationCadence.entries.forEach { cadenceOption ->
                            val selected = settings.cadence == cadenceOption
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (selected) {
                                            if (isDark) Color(0xFF212B1E) else Color(0xFFF0FDF4)
                                        } else {
                                            KlixSurfaceBentoGroup
                                        }
                                    )
                                    .clickable {
                                        feedback.navTab()
                                        KlixNotificationPreferences.setCadence(context, cadenceOption)
                                    }
                                    .pressEffect(0.97f)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = cadenceOption.displayName,
                                            style = KlixTypography.bodyPrimary,
                                            fontWeight = FontWeight.Bold,
                                            color = KlixInkPrimary
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (selected) Color(0xFFD5FB66) else KlixSurfaceCardItem)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = cadenceOption.badgeLabel,
                                                style = KlixTypography.codePill,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) Color(0xFF0C0D14) else KlixInkSecondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = cadenceOption.description,
                                        style = KlixTypography.caption,
                                        color = KlixInkSecondary
                                    )
                                }
                                if (selected) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFD5FB66)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color(0xFF0C0D14),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Quiet Hours & Anti-Fatigue Guardrails Card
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
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(KlixSurfaceBentoGroup),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bedtime,
                                    contentDescription = null,
                                    tint = KlixInkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Quiet Sleep Hours",
                                    style = KlixTypography.cardTitle,
                                    fontWeight = FontWeight.Bold,
                                    color = KlixInkPrimary
                                )
                                Text(
                                    text = "10:30 PM – 8:30 AM stays silent",
                                    style = KlixTypography.caption,
                                    color = KlixInkSecondary
                                )
                            }

                            KlixTonalSwitch(
                                checked = settings.quietHoursEnabled,
                                onCheckedChange = { enabled ->
                                    KlixFeedbackManager.perform(
                                        if (enabled) KlixFeedbackEvent.TOGGLE_ON else KlixFeedbackEvent.TOGGLE_OFF,
                                        context = context
                                    )
                                    KlixNotificationPreferences.setQuietHoursEnabled(context, enabled)
                                }
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(KlixSurfaceBentoGroup)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = KlixInkPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            val hourFormatted = formatHourAmPm(preferredHour)
                            val statusCopy = when {
                                isSnoozed -> {
                                    val daysLeft = TimeUnit.MILLISECONDS.toDays(settings.snoozedUntilMs - nowMs).coerceAtLeast(0) + 1
                                    "Snoozed for ~$daysLeft day(s). Best window: $hourFormatted."
                                }
                                isCoolingDown -> "Auto-cooldown active after dismissed/ignored pings. Resumes gently."
                                runtime.activeHourCounts.values.sum() >= 3 -> "Learned active coding window: ~$hourFormatted."
                                else -> "Default window: $hourFormatted (adapts as you code)."
                            }
                            Text(
                                text = statusCopy,
                                style = KlixTypography.caption,
                                color = KlixInkSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(KlixSurfaceBentoGroup)
                                    .clickable {
                                        feedback.softTap()
                                        if (isSnoozed) {
                                            KlixNotificationPreferences.clearSnooze(context)
                                            Toast.makeText(context, "Klix Bot nudges resumed", Toast.LENGTH_SHORT).show()
                                        } else {
                                            KlixNotificationPreferences.snoozeForDays(context, days = 3)
                                            Toast.makeText(context, "Chilling for 3 days", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .pressEffect(0.95f),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isSnoozed) "Resume Now" else "Chill 3 Days",
                                    style = KlixTypography.bodySecondary,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KlixInkPrimary
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFD5FB66))
                                    .clickable {
                                        feedback.softTap()
                                        if (!hasSystemPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            return@clickable
                                        }
                                        val cal = Calendar.getInstance()
                                        val scenario = if (streakCount > 0) {
                                            NotificationScenario.STREAK_AT_RISK
                                        } else {
                                            NotificationScenario.ARENA_QUEST
                                        }
                                        val previewCtx = NotificationEvaluationContext(
                                            nowMs = nowMs,
                                            todayDateKey = KlixNotificationPreferences.formatDateKey(nowMs),
                                            hourOfDay = cal.get(Calendar.HOUR_OF_DAY),
                                            minuteOfHour = cal.get(Calendar.MINUTE),
                                            dayOfYear = cal.get(Calendar.DAY_OF_YEAR) + (nowMs % 7).toInt(),
                                            settings = settings,
                                            runtime = runtime,
                                            streakCount = streakCount,
                                            isClaimedToday = false,
                                            millisUntilMidnight = TimeUnit.HOURS.toMillis(2),
                                            hasRemainingChallenges = true,
                                            remainingChallengesCount = 3,
                                            arenaPoints = arenaPoints,
                                            preferredLanguage = preferredLanguage.ifBlank { "Python" },
                                            daysSinceLastAppOpen = 2
                                        )
                                        val rendered = KlixNotificationCopyCatalog.selectAndRender(
                                            scenario = scenario,
                                            tone = settings.tone,
                                            recentCopyIds = emptyList(),
                                            context = previewCtx
                                        )
                                        val sent = KlixNotificationManager.showReengagementNotification(
                                            context = context,
                                            rendered = rendered,
                                            isPreview = true
                                        )
                                        if (!sent) {
                                            Toast.makeText(
                                                context,
                                                "Enable OS notifications first to preview",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                    .pressEffect(0.95f),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = null,
                                        tint = Color(0xFF0C0D14),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Test Vibe",
                                        style = KlixTypography.bodySecondary,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0C0D14)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        KlixPrimaryPillButton(
            text = "Done",
            onClick = {
                feedback.sheetClose()
                onBack()
            },
            feedbackEvent = null,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private fun formatHourAmPm(hour24: Int): String {
    val h = hour24.coerceIn(0, 23)
    return when {
        h == 0 -> "12:00 AM"
        h < 12 -> "$h:00 AM"
        h == 12 -> "12:00 PM"
        else -> "${h - 12}:00 PM"
    }
}

