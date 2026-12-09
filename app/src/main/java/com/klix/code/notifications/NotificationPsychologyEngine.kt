package com.klix.code.notifications

import java.util.Calendar
import java.util.concurrent.TimeUnit

object NotificationPsychologyEngine {

    val ONE_HOUR_MS: Long = TimeUnit.HOURS.toMillis(1)
    val ONE_DAY_MS: Long = TimeUnit.DAYS.toMillis(1)
    val RECENT_ACTIVITY_SUPPRESSION_MS: Long = TimeUnit.HOURS.toMillis(6)
    val SNOOZE_DURATION_MS: Long = TimeUnit.DAYS.toMillis(3)
    const val DEFAULT_PREFERRED_HOUR = 19
    const val MAX_RECENT_COPY_HISTORY = 8

    private val milestoneStreaks = setOf(3, 7, 14, 21, 30, 50, 75, 100, 150, 200, 365)

    fun isWithinQuietHours(
        hourOfDay: Int,
        minuteOfHour: Int,
        settings: NotificationSettings
    ): Boolean {
        if (!settings.quietHoursEnabled) return false
        val currentMinutes = hourOfDay.coerceIn(0, 23) * 60 + minuteOfHour.coerceIn(0, 59)
        val start = settings.quietStartMinutes.coerceIn(0, 24 * 60 - 1)
        val end = settings.quietEndMinutes.coerceIn(0, 24 * 60 - 1)
        return if (start == end) {
            false
        } else if (start < end) {
            currentMinutes in start until end
        } else {
            // Wraps past midnight (e.g., 22:30 -> 08:30)
            currentMinutes >= start || currentMinutes < end
        }
    }

    /**
     * Learns the user's most frequent active hour from recorded usage,
     * clamped safely outside typical sleep windows (09:00..21:00).
     * Falls back to 19:00 until at least 3 engagement events are observed.
     */
    fun computePreferredHour(
        activeHourCounts: Map<Int, Int>,
        settings: NotificationSettings
    ): Int {
        val totalSamples = activeHourCounts.values.sum()
        if (totalSamples < 3) {
            return clampHourOutsideQuietHours(DEFAULT_PREFERRED_HOUR, settings)
        }
        val bestHour = activeHourCounts.entries
            .filter { it.key in 8..21 && it.value > 0 }
            .maxWithOrNull(compareBy<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })
            ?.key
            ?: DEFAULT_PREFERRED_HOUR
        return clampHourOutsideQuietHours(bestHour, settings)
    }

    fun clampHourOutsideQuietHours(candidateHour: Int, settings: NotificationSettings): Int {
        val clamped = candidateHour.coerceIn(9, 21)
        if (!isWithinQuietHours(clamped, 0, settings)) return clamped
        for (offset in 1..12) {
            val earlier = (clamped - offset).coerceIn(9, 21)
            if (!isWithinQuietHours(earlier, 0, settings)) return earlier
            val later = (clamped + offset).coerceIn(9, 21)
            if (!isWithinQuietHours(later, 0, settings)) return later
        }
        return 18
    }

    /**
     * Exponential circuit breaker against notification fatigue and reactance:
     * - 0-1 consecutive unengaged notifications: normal cadence
     * - 2 consecutive unengaged: 48h cooldown
     * - 3 consecutive unengaged: 5-day cooldown
     * - 4+ consecutive unengaged: 10-day cooldown
     */
    fun computeCooldownDurationMs(consecutiveUnengagedCount: Int): Long = when {
        consecutiveUnengagedCount <= 1 -> 0L
        consecutiveUnengagedCount == 2 -> TimeUnit.HOURS.toMillis(48)
        consecutiveUnengagedCount == 3 -> TimeUnit.DAYS.toMillis(5)
        else -> TimeUnit.DAYS.toMillis(10)
    }

    fun evaluateSendDecision(ctx: NotificationEvaluationContext): NotificationSendDecision {
        val settings = ctx.settings
        val runtime = ctx.runtime

        if (!settings.enabled) {
            return NotificationSendDecision.Suppress(NotificationSuppressionReason.DISABLED)
        }
        if (ctx.nowMs < settings.snoozedUntilMs) {
            return NotificationSendDecision.Suppress(NotificationSuppressionReason.SNOOZED)
        }
        if (ctx.nowMs < runtime.cooldownUntilMs) {
            return NotificationSendDecision.Suppress(NotificationSuppressionReason.BACKOFF_COOLDOWN)
        }
        if (isWithinQuietHours(ctx.hourOfDay, ctx.minuteOfHour, settings)) {
            return NotificationSendDecision.Suppress(NotificationSuppressionReason.QUIET_HOURS)
        }
        if (ctx.isClaimedToday) {
            return NotificationSendDecision.Suppress(NotificationSuppressionReason.ALREADY_CLAIMED_TODAY)
        }
        if (runtime.lastOpenedAppAtMs > 0L && (ctx.nowMs - runtime.lastOpenedAppAtMs) < RECENT_ACTIVITY_SUPPRESSION_MS) {
            return NotificationSendDecision.Suppress(NotificationSuppressionReason.RECENTLY_ACTIVE)
        }

        val sentToday = if (runtime.sentTodayDateKey == ctx.todayDateKey) runtime.sentCountToday else 0
        if (sentToday >= settings.cadence.maxPerDay) {
            return NotificationSendDecision.Suppress(NotificationSuppressionReason.DAILY_CAP_REACHED)
        }

        val sevenDaysAgoMs = ctx.nowMs - TimeUnit.DAYS.toMillis(7)
        val sentLast7Days = runtime.sentTimestampsLast7Days.count { it >= sevenDaysAgoMs }
        if (sentLast7Days >= settings.cadence.maxPerWeek) {
            return NotificationSendDecision.Suppress(NotificationSuppressionReason.WEEKLY_CAP_REACHED)
        }

        val minGapMs = TimeUnit.HOURS.toMillis(settings.cadence.minGapHours.toLong())
        if (runtime.lastSentAtMs > 0L && (ctx.nowMs - runtime.lastSentAtMs) < minGapMs) {
            return NotificationSendDecision.Suppress(NotificationSuppressionReason.MIN_GAP_NOT_MET)
        }

        val isEveningRiskWindow = ctx.streakCount >= 1 && ctx.millisUntilMidnight <= 5 * ONE_HOUR_MS
        if (sentToday >= 1) {
            val eligibleForEveningSave = settings.cadence.allowEveningRiskSave &&
                ctx.streakCount >= 2 &&
                ctx.millisUntilMidnight <= 3 * ONE_HOUR_MS
            if (!eligibleForEveningSave) {
                return NotificationSendDecision.Suppress(NotificationSuppressionReason.EVENING_SAVE_NOT_ELIGIBLE)
            }
        } else {
            val preferredHour = computePreferredHour(runtime.activeHourCounts, settings)
            if (ctx.hourOfDay < preferredHour && !isEveningRiskWindow) {
                return NotificationSendDecision.Suppress(NotificationSuppressionReason.WAITING_FOR_PREFERRED_HOUR)
            }
        }

        val scenario = selectScenario(ctx)
        val rendered = KlixNotificationCopyCatalog.selectAndRender(
            scenario = scenario,
            tone = settings.tone,
            recentCopyIds = runtime.recentCopyIds,
            context = ctx
        )
        return NotificationSendDecision.Send(rendered)
    }

    fun selectScenario(ctx: NotificationEvaluationContext): NotificationScenario {
        if (ctx.settings.tone == NotificationTone.CHILL_LOWKEY && ctx.runtime.consecutiveUnengagedCount >= 1) {
            return NotificationScenario.CHILL_VIBE_CHECK
        }
        val nextStreak = ctx.streakCount + 1
        if (ctx.streakCount >= 1 && nextStreak in milestoneStreaks && ctx.millisUntilMidnight <= 6 * ONE_HOUR_MS) {
            return NotificationScenario.MILESTONE_TEASE
        }
        if (ctx.streakCount >= 1 && ctx.millisUntilMidnight <= 5 * ONE_HOUR_MS) {
            return NotificationScenario.STREAK_AT_RISK
        }
        if (ctx.streakCount == 0 && ctx.daysSinceLastAppOpen >= 2) {
            return NotificationScenario.COMEBACK_ZERO_STREAK
        }
        if (ctx.hasRemainingChallenges && (ctx.dayOfYear + ctx.runtime.sentCountToday) % 2 == 0) {
            return NotificationScenario.CHALLENGE_DROP
        }
        return NotificationScenario.ARENA_QUEST
    }

    /**
     * Computes the next wall-clock timestamp when the scheduler should wake up and
     * evaluate whether to send a notification.
     */
    fun computeNextEvaluationTimeMs(
        nowCalendar: Calendar,
        settings: NotificationSettings,
        runtime: NotificationRuntimeState,
        isClaimedToday: Boolean,
        streakCount: Int
    ): Long {
        val nowMs = nowCalendar.timeInMillis
        val preferredHour = computePreferredHour(runtime.activeHourCounts, settings)

        val minReadyMs = maxOf(
            nowMs + TimeUnit.MINUTES.toMillis(15),
            settings.snoozedUntilMs,
            runtime.cooldownUntilMs,
            if (runtime.lastSentAtMs > 0L) runtime.lastSentAtMs + TimeUnit.HOURS.toMillis(settings.cadence.minGapHours.toLong()) else 0L
        )

        val candidate = (nowCalendar.clone() as Calendar).apply {
            set(Calendar.MINUTE, 5)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (isClaimedToday) {
            candidate.add(Calendar.DAY_OF_YEAR, 1)
            candidate.set(Calendar.HOUR_OF_DAY, preferredHour)
        } else {
            val todayPreferred = (nowCalendar.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, preferredHour)
                set(Calendar.MINUTE, 5)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (nowMs < todayPreferred.timeInMillis && todayPreferred.timeInMillis >= minReadyMs) {
                candidate.timeInMillis = todayPreferred.timeInMillis
            } else if (settings.cadence.allowEveningRiskSave && streakCount >= 2 && nowCalendar.get(Calendar.HOUR_OF_DAY) < 21) {
                val eveningSave = (nowCalendar.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, 21)
                    set(Calendar.MINUTE, 15)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                if (eveningSave.timeInMillis >= minReadyMs && !isWithinQuietHours(21, 15, settings)) {
                    candidate.timeInMillis = eveningSave.timeInMillis
                } else {
                    candidate.add(Calendar.DAY_OF_YEAR, 1)
                    candidate.set(Calendar.HOUR_OF_DAY, preferredHour)
                }
            } else {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
                candidate.set(Calendar.HOUR_OF_DAY, preferredHour)
            }
        }

        while (candidate.timeInMillis < minReadyMs) {
            candidate.add(Calendar.DAY_OF_YEAR, 1)
            candidate.set(Calendar.HOUR_OF_DAY, preferredHour)
        }

        if (isWithinQuietHours(candidate.get(Calendar.HOUR_OF_DAY), candidate.get(Calendar.MINUTE), settings)) {
            candidate.set(Calendar.HOUR_OF_DAY, (settings.quietEndMinutes / 60).coerceIn(8, 11))
            candidate.set(Calendar.MINUTE, (settings.quietEndMinutes % 60))
            if (candidate.timeInMillis <= nowMs) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        return candidate.timeInMillis
    }
}

