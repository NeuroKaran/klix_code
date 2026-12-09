package com.klix.code.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class NotificationPsychologyEngineTest {

    private val oneHour = TimeUnit.HOURS.toMillis(1)
    private val oneDay = TimeUnit.DAYS.toMillis(1)
    private val baseNowMs = 1_760_000_000_000L

    private fun baseContext(
        nowMs: Long = baseNowMs,
        hourOfDay: Int = 19,
        minuteOfHour: Int = 15,
        dayOfYear: Int = 100,
        settings: NotificationSettings = NotificationSettings(),
        runtime: NotificationRuntimeState = NotificationRuntimeState(),
        streakCount: Int = 4,
        isClaimedToday: Boolean = false,
        millisUntilMidnight: Long = 4 * oneHour,
        hasRemainingChallenges: Boolean = true,
        remainingChallengesCount: Int = 3,
        arenaPoints: Int = 420,
        preferredLanguage: String = "Python",
        daysSinceLastAppOpen: Int = 1
    ) = NotificationEvaluationContext(
        nowMs = nowMs,
        todayDateKey = "2026-12-09",
        hourOfDay = hourOfDay,
        minuteOfHour = minuteOfHour,
        dayOfYear = dayOfYear,
        settings = settings,
        runtime = runtime,
        streakCount = streakCount,
        isClaimedToday = isClaimedToday,
        millisUntilMidnight = millisUntilMidnight,
        hasRemainingChallenges = hasRemainingChallenges,
        remainingChallengesCount = remainingChallengesCount,
        arenaPoints = arenaPoints,
        preferredLanguage = preferredLanguage,
        daysSinceLastAppOpen = daysSinceLastAppOpen
    )

    @Test
    fun `quiet hours wrap around midnight accurately`() {
        val settings = NotificationSettings(
            quietHoursEnabled = true,
            quietStartMinutes = 22 * 60 + 30,
            quietEndMinutes = 8 * 60 + 30
        )
        assertFalse(NotificationPsychologyEngine.isWithinQuietHours(22, 29, settings))
        assertTrue(NotificationPsychologyEngine.isWithinQuietHours(22, 30, settings))
        assertTrue(NotificationPsychologyEngine.isWithinQuietHours(2, 15, settings))
        assertTrue(NotificationPsychologyEngine.isWithinQuietHours(8, 29, settings))
        assertFalse(NotificationPsychologyEngine.isWithinQuietHours(8, 30, settings))
        assertFalse(NotificationPsychologyEngine.isWithinQuietHours(19, 0, settings))

        val disabledQuiet = settings.copy(quietHoursEnabled = false)
        assertFalse(NotificationPsychologyEngine.isWithinQuietHours(2, 0, disabledQuiet))
    }

    @Test
    fun `suppresses notification when claimed today or user was recently active`() {
        val claimed = NotificationPsychologyEngine.evaluateSendDecision(
            baseContext(isClaimedToday = true)
        )
        assertEquals(
            NotificationSendDecision.Suppress(NotificationSuppressionReason.ALREADY_CLAIMED_TODAY),
            claimed
        )

        val recentOpen = NotificationPsychologyEngine.evaluateSendDecision(
            baseContext(
                runtime = NotificationRuntimeState(lastOpenedAppAtMs = baseNowMs - 2 * oneHour)
            )
        )
        assertEquals(
            NotificationSendDecision.Suppress(NotificationSuppressionReason.RECENTLY_ACTIVE),
            recentOpen
        )
    }

    @Test
    fun `suppresses notification during snooze, backoff cooldown, and quiet hours`() {
        val snoozed = NotificationPsychologyEngine.evaluateSendDecision(
            baseContext(settings = NotificationSettings(snoozedUntilMs = baseNowMs + oneDay))
        )
        assertEquals(
            NotificationSendDecision.Suppress(NotificationSuppressionReason.SNOOZED),
            snoozed
        )

        val cooldown = NotificationPsychologyEngine.evaluateSendDecision(
            baseContext(runtime = NotificationRuntimeState(cooldownUntilMs = baseNowMs + oneDay))
        )
        assertEquals(
            NotificationSendDecision.Suppress(NotificationSuppressionReason.BACKOFF_COOLDOWN),
            cooldown
        )

        val quiet = NotificationPsychologyEngine.evaluateSendDecision(
            baseContext(hourOfDay = 23, minuteOfHour = 10)
        )
        assertEquals(
            NotificationSendDecision.Suppress(NotificationSuppressionReason.QUIET_HOURS),
            quiet
        )
    }

    @Test
    fun `enforces daily and weekly frequency caps and minimum gaps`() {
        val dailyCapHit = NotificationPsychologyEngine.evaluateSendDecision(
            baseContext(
                settings = NotificationSettings(cadence = NotificationCadence.BALANCED),
                runtime = NotificationRuntimeState(
                    sentTodayDateKey = "2026-12-09",
                    sentCountToday = 1,
                    lastSentAtMs = baseNowMs - 20 * oneHour
                )
            )
        )
        assertEquals(
            NotificationSendDecision.Suppress(NotificationSuppressionReason.DAILY_CAP_REACHED),
            dailyCapHit
        )

        val weeklyCapHit = NotificationPsychologyEngine.evaluateSendDecision(
            baseContext(
                settings = NotificationSettings(cadence = NotificationCadence.CHILL),
                runtime = NotificationRuntimeState(
                    sentTimestampsLast7Days = listOf(
                        baseNowMs - 6 * oneDay,
                        baseNowMs - 4 * oneDay,
                        baseNowMs - 2 * oneDay
                    ),
                    lastSentAtMs = baseNowMs - 48 * oneHour
                )
            )
        )
        assertEquals(
            NotificationSendDecision.Suppress(NotificationSuppressionReason.WEEKLY_CAP_REACHED),
            weeklyCapHit
        )

        val minGapHit = NotificationPsychologyEngine.evaluateSendDecision(
            baseContext(
                settings = NotificationSettings(cadence = NotificationCadence.BALANCED),
                runtime = NotificationRuntimeState(
                    sentTodayDateKey = "2026-12-08",
                    sentCountToday = 1,
                    lastSentAtMs = baseNowMs - 10 * oneHour
                )
            )
        )
        assertEquals(
            NotificationSendDecision.Suppress(NotificationSuppressionReason.MIN_GAP_NOT_MET),
            minGapHit
        )
    }

    @Test
    fun `streak saver allows second ping only for 2 plus day streak close to midnight`() {
        val saverSettings = NotificationSettings(cadence = NotificationCadence.STREAK_SAVER)

        val eligible = NotificationPsychologyEngine.evaluateSendDecision(
            baseContext(
                hourOfDay = 21,
                minuteOfHour = 30,
                millisUntilMidnight = 2 * oneHour + 30 * 60_000L,
                streakCount = 5,
                settings = saverSettings,
                runtime = NotificationRuntimeState(
                    sentTodayDateKey = "2026-12-09",
                    sentCountToday = 1,
                    lastSentAtMs = baseNowMs - 7 * oneHour
                )
            )
        )
        assertTrue(eligible is NotificationSendDecision.Send)

        val ineligibleLowStreak = NotificationPsychologyEngine.evaluateSendDecision(
            baseContext(
                hourOfDay = 21,
                minuteOfHour = 30,
                millisUntilMidnight = 2 * oneHour,
                streakCount = 1,
                settings = saverSettings,
                runtime = NotificationRuntimeState(
                    sentTodayDateKey = "2026-12-09",
                    sentCountToday = 1,
                    lastSentAtMs = baseNowMs - 7 * oneHour
                )
            )
        )
        assertEquals(
            NotificationSendDecision.Suppress(NotificationSuppressionReason.EVENING_SAVE_NOT_ELIGIBLE),
            ineligibleLowStreak
        )
    }

    @Test
    fun `exponential backoff escalates cleanly on repeated unengaged notifications`() {
        assertEquals(0L, NotificationPsychologyEngine.computeCooldownDurationMs(0))
        assertEquals(0L, NotificationPsychologyEngine.computeCooldownDurationMs(1))
        assertEquals(TimeUnit.HOURS.toMillis(48), NotificationPsychologyEngine.computeCooldownDurationMs(2))
        assertEquals(TimeUnit.DAYS.toMillis(5), NotificationPsychologyEngine.computeCooldownDurationMs(3))
        assertEquals(TimeUnit.DAYS.toMillis(10), NotificationPsychologyEngine.computeCooldownDurationMs(4))
    }

    @Test
    fun `preferred hour adapts from user open histogram and respects quiet hours`() {
        val settings = NotificationSettings()
        assertEquals(
            NotificationPsychologyEngine.DEFAULT_PREFERRED_HOUR,
            NotificationPsychologyEngine.computePreferredHour(mapOf(14 to 2), settings)
        )

        val learnedMorning = NotificationPsychologyEngine.computePreferredHour(
            mapOf(10 to 6, 19 to 2),
            settings
        )
        assertEquals(10, learnedMorning)
    }

    @Test
    fun `selects gamified scenarios and avoids repeating recent copy ids`() {
        val milestoneDecision = NotificationPsychologyEngine.evaluateSendDecision(
            baseContext(streakCount = 6, millisUntilMidnight = 4 * oneHour)
        )
        assertTrue(milestoneDecision is NotificationSendDecision.Send)
        assertEquals(
            NotificationScenario.MILESTONE_TEASE,
            (milestoneDecision as NotificationSendDecision.Send).notification.scenario
        )

        val comebackDecision = NotificationPsychologyEngine.evaluateSendDecision(
            baseContext(streakCount = 0, daysSinceLastAppOpen = 3, millisUntilMidnight = 5 * oneHour)
        )
        assertTrue(comebackDecision is NotificationSendDecision.Send)
        assertEquals(
            NotificationScenario.COMEBACK_ZERO_STREAK,
            (comebackDecision as NotificationSendDecision.Send).notification.scenario
        )

        val firstRendered = KlixNotificationCopyCatalog.selectAndRender(
            scenario = NotificationScenario.STREAK_AT_RISK,
            tone = NotificationTone.UNHINGED_GENZ,
            recentCopyIds = emptyList(),
            context = baseContext()
        )
        val secondRendered = KlixNotificationCopyCatalog.selectAndRender(
            scenario = NotificationScenario.STREAK_AT_RISK,
            tone = NotificationTone.UNHINGED_GENZ,
            recentCopyIds = listOf(firstRendered.copyId),
            context = baseContext()
        )
        assertNotEquals(firstRendered.copyId, secondRendered.copyId)
        assertFalse(firstRendered.title.contains("{"))
        assertFalse(firstRendered.body.contains("{"))
        assertFalse(firstRendered.ctaLabel.contains("{"))
    }

    @Test
    fun `every copy template renders cleanly without leftover placeholders`() {
        val ctx = baseContext(streakCount = 6, arenaPoints = 1337, remainingChallengesCount = 4, daysSinceLastAppOpen = 5)
        for (template in KlixNotificationCopyCatalog.templates) {
            val rendered = KlixNotificationCopyCatalog.selectAndRender(
                scenario = template.scenario,
                tone = template.tone,
                recentCopyIds = emptyList(),
                context = ctx
            )
            assertFalse("Title had placeholder: ${rendered.title}", rendered.title.contains("{"))
            assertFalse("Body had placeholder: ${rendered.body}", rendered.body.contains("{"))
            assertFalse("CTA had placeholder: ${rendered.ctaLabel}", rendered.ctaLabel.contains("{"))
            assertTrue(rendered.title.isNotBlank())
            assertTrue(rendered.body.isNotBlank())
            assertTrue(rendered.ctaLabel.isNotBlank())
        }
    }

    @Test
    fun `next evaluation time skips today when claimed and avoids quiet hours`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 9, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val settings = NotificationSettings()
        val runtime = NotificationRuntimeState()

        val nextWhenClaimed = NotificationPsychologyEngine.computeNextEvaluationTimeMs(
            nowCalendar = now,
            settings = settings,
            runtime = runtime,
            isClaimedToday = true,
            streakCount = 3
        )
        val nextCal = Calendar.getInstance().apply { timeInMillis = nextWhenClaimed }
        assertEquals(10, nextCal.get(Calendar.DAY_OF_MONTH))
        assertFalse(
            NotificationPsychologyEngine.isWithinQuietHours(
                nextCal.get(Calendar.HOUR_OF_DAY),
                nextCal.get(Calendar.MINUTE),
                settings
            )
        )
    }
}

