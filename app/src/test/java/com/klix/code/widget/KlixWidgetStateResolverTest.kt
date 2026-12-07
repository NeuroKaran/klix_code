package com.klix.code.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class KlixWidgetStateResolverTest {

    private val oneHour = KlixWidgetStateResolver.ONE_HOUR_MS

    @Test
    fun `state 01 start when streak is 0 and unclaimed`() {
        val snapshot = KlixWidgetStateResolver.resolve(
            KlixWidgetInput(
                streakCount = 0,
                isClaimedToday = false,
                millisUntilMidnight = 30 * 60_000L, // even late at night, 0 streak is Start
                hourOfDay = 23,
                dayOfYear = 120
            )
        )
        assertEquals(KlixWidgetVisualState.START_SUNBURST, snapshot.visualState)
        assertEquals("Let's ship code!", snapshot.visualState.copy)
        assertEquals(0xFF0C0D14, snapshot.visualState.textColorHex)
        assertEquals(KlixWidgetDestination.DAILY_CHALLENGES, snapshot.destination)
        assertFalse(snapshot.showUrgentExclamation)
    }

    @Test
    fun `states 02 and 03 rotate during morning and early afternoon`() {
        val seen = mutableSetOf<KlixWidgetVisualState>()
        for (hour in 8..15) {
            val snapshot = KlixWidgetStateResolver.resolve(
                KlixWidgetInput(
                    streakCount = 5,
                    isClaimedToday = false,
                    millisUntilMidnight = (24 - hour) * oneHour,
                    hourOfDay = hour,
                    dayOfYear = 100
                )
            )
            seen.add(snapshot.visualState)
            assertEquals("Time to code!", snapshot.visualState.copy)
            assertEquals(0xFFFFFFFF, snapshot.visualState.textColorHex)
            assertTrue(
                snapshot.destination == KlixWidgetDestination.DAILY_CHALLENGES ||
                    snapshot.destination == KlixWidgetDestination.DUEL_ARENA
            )
        }
        assertTrue(seen.contains(KlixWidgetVisualState.PRACTICE_MOON))
        assertTrue(seen.contains(KlixWidgetVisualState.PRACTICE_CYBER_GRID))
    }

    @Test
    fun `state 04 practice rain spot during late afternoon before 4h risk`() {
        val snapshot = KlixWidgetStateResolver.resolve(
            KlixWidgetInput(
                streakCount = 4,
                isClaimedToday = false,
                millisUntilMidnight = 6 * oneHour,
                hourOfDay = 17,
                dayOfYear = 100
            )
        )
        assertEquals(KlixWidgetVisualState.PRACTICE_RAIN_SPOT, snapshot.visualState)
        assertEquals("Time to code!", snapshot.visualState.copy)
        assertEquals(KlixWidgetDestination.DAILY_CHALLENGES, snapshot.destination)
    }

    @Test
    fun `states 05 and 06 streak at risk under 4h and 3h`() {
        val under4h = KlixWidgetStateResolver.resolve(
            KlixWidgetInput(
                streakCount = 12,
                isClaimedToday = false,
                millisUntilMidnight = 3 * oneHour + 30 * 60_000L,
                hourOfDay = 20,
                dayOfYear = 100
            )
        )
        assertEquals(KlixWidgetVisualState.RISK_STORM_RAIN, under4h.visualState)
        assertEquals("Don't let it break!", under4h.visualState.copy)
        assertTrue(under4h.showUrgentExclamation)
        assertEquals("\uD83D\uDD25 12!", under4h.streakBadgeText)

        val under3h = KlixWidgetStateResolver.resolve(
            KlixWidgetInput(
                streakCount = 12,
                isClaimedToday = false,
                millisUntilMidnight = 2 * oneHour + 45 * 60_000L,
                hourOfDay = 21,
                dayOfYear = 100
            )
        )
        assertEquals(KlixWidgetVisualState.RISK_EMERALD_SPOT, under3h.visualState)
        assertEquals("Don't let it break!", under3h.visualState.copy)
        assertTrue(under3h.showUrgentExclamation)
        assertEquals(KlixWidgetDestination.DUEL_ARENA, under3h.destination)
    }

    @Test
    fun `states 07 and 08 last chance under 2h and 1h`() {
        val under2h = KlixWidgetStateResolver.resolve(
            KlixWidgetInput(
                streakCount = 9,
                isClaimedToday = false,
                millisUntilMidnight = 1 * oneHour + 30 * 60_000L,
                hourOfDay = 22,
                dayOfYear = 100
            )
        )
        assertEquals(KlixWidgetVisualState.CRITICAL_FLAMES, under2h.visualState)
        assertEquals("Last chance!", under2h.visualState.copy)
        assertTrue(under2h.showUrgentExclamation)
        assertEquals(KlixWidgetDestination.DAILY_CHALLENGES, under2h.destination)

        val under1h = KlixWidgetStateResolver.resolve(
            KlixWidgetInput(
                streakCount = 9,
                isClaimedToday = false,
                millisUntilMidnight = 45 * 60_000L,
                hourOfDay = 23,
                dayOfYear = 100
            )
        )
        assertEquals(KlixWidgetVisualState.CRITICAL_RADAR, under1h.visualState)
        assertEquals("Last chance!", under1h.visualState.copy)
        assertTrue(under1h.showUrgentExclamation)
    }

    @Test
    fun `states 09 10 11 12 streak saved and milestone`() {
        val milestone7 = KlixWidgetStateResolver.resolve(
            KlixWidgetInput(
                streakCount = 7,
                isClaimedToday = true,
                millisUntilMidnight = 2 * oneHour,
                hourOfDay = 22,
                dayOfYear = 100,
                todayRuns = 1
            )
        )
        assertEquals(KlixWidgetVisualState.SAVED_HERO_SKY, milestone7.visualState)
        assertEquals("Hero!", milestone7.visualState.copy)
        assertEquals(KlixWidgetDestination.STREAK_DIALOG, milestone7.destination)
        assertFalse(milestone7.showUrgentExclamation)

        val milestone30 = KlixWidgetStateResolver.resolve(
            KlixWidgetInput(
                streakCount = 30,
                isClaimedToday = true,
                millisUntilMidnight = 5 * oneHour,
                hourOfDay = 19,
                dayOfYear = 100,
                todayRuns = 2
            )
        )
        assertEquals(KlixWidgetVisualState.SAVED_HERO_SKY, milestone30.visualState)

        val savedSeen = mutableSetOf<KlixWidgetVisualState>()
        for (runs in 1..6) {
            val s = KlixWidgetStateResolver.resolve(
                KlixWidgetInput(
                    streakCount = 10,
                    isClaimedToday = true,
                    millisUntilMidnight = 5 * oneHour,
                    hourOfDay = 14,
                    dayOfYear = 100,
                    todayRuns = runs
                )
            )
            savedSeen.add(s.visualState)
            assertEquals(KlixWidgetDestination.STREAK_DIALOG, s.destination)
        }
        assertTrue(savedSeen.contains(KlixWidgetVisualState.SAVED_MINT_CONFETTI))
        assertTrue(savedSeen.contains(KlixWidgetVisualState.SAVED_GENIUS_ORBIT))
        assertTrue(savedSeen.contains(KlixWidgetVisualState.SAVED_HERO_SKY))
        assertTrue(savedSeen.contains(KlixWidgetVisualState.SAVED_CHILL_SUN))
    }

    @Test
    fun `routes to duel arena when all daily challenges already solved`() {
        val snapshot = KlixWidgetStateResolver.resolve(
            KlixWidgetInput(
                streakCount = 0,
                isClaimedToday = false,
                millisUntilMidnight = 10 * oneHour,
                hourOfDay = 14,
                dayOfYear = 100,
                hasRemainingChallenges = false
            )
        )
        assertEquals(KlixWidgetDestination.DUEL_ARENA, snapshot.destination)
    }

    @Test
    fun `computeNextUpdateAtMillis targets next state boundary`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 7, 19, 45, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val next = KlixWidgetStateResolver.computeNextUpdateAtMillis(cal)
        val nextCal = Calendar.getInstance().apply { timeInMillis = next }
        assertEquals(20, nextCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, nextCal.get(Calendar.MINUTE))
    }
}

