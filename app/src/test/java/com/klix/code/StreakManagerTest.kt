package com.klix.code

import android.content.Context
import android.content.SharedPreferences
import com.klix.code.data.stats.StreakActivityType
import com.klix.code.data.stats.StreakManager
import com.klix.code.data.stats.StreakUnlockedEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class StreakManagerTest {

    private lateinit var mockContext: Context
    private lateinit var mockPrefs: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor
    private val storage = mutableMapOf<String, Any?>()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    @Before
    fun setUp() {
        storage.clear()
        mockContext = mock(Context::class.java)
        mockPrefs = mock(SharedPreferences::class.java)
        mockEditor = mock(SharedPreferences.Editor::class.java)

        `when`(mockContext.getSharedPreferences(anyString(), anyInt())).thenReturn(mockPrefs)
        `when`(mockPrefs.edit()).thenReturn(mockEditor)

        `when`(mockPrefs.getStringSet(anyString(), any())).thenAnswer { invocation ->
            val key = invocation.getArgument<String>(0)
            val default = invocation.getArgument<Set<String>?>(1)
            @Suppress("UNCHECKED_CAST")
            (storage[key] as? Set<String>) ?: default
        }

        `when`(mockPrefs.getInt(anyString(), anyInt())).thenAnswer { invocation ->
            val key = invocation.getArgument<String>(0)
            val default = invocation.getArgument<Int>(1)
            (storage[key] as? Int) ?: default
        }

        `when`(mockEditor.putInt(anyString(), anyInt())).thenAnswer { invocation ->
            val key = invocation.getArgument<String>(0)
            val value = invocation.getArgument<Int>(1)
            storage[key] = value
            mockEditor
        }

        `when`(mockEditor.putStringSet(anyString(), any())).thenAnswer { invocation ->
            val key = invocation.getArgument<String>(0)
            val set = invocation.getArgument<Set<String>?>(1)
            storage[key] = set
            mockEditor
        }
    }

    @Test
    fun testDayOfWeekIndexRange() {
        val index = StreakManager.getCurrentDayOfWeekIndex()
        assertTrue("Index should be between 0 (Mon) and 6 (Sun)", index in 0..6)
    }

    @Test
    fun testMillisUntilNextMidnight() {
        val millis = StreakManager.getMillisUntilNextMidnight()
        assertTrue("Millis should be positive", millis > 0)
        assertTrue("Millis should be less than or equal to 24 hours", millis <= 24 * 60 * 60 * 1000L)
    }

    @Test
    fun testFormatTimeRemaining() {
        val millis = (3 * 3600 + 25 * 60 + 42) * 1000L
        val formatted = StreakManager.formatTimeRemaining(millis)
        assertEquals("03h 25m 42s", formatted)
    }

    @Test
    fun testInitialStreakZeroWhenNoHistory() {
        val count = StreakManager.getStreakCount(mockContext)
        assertEquals(0, count)
        assertFalse(StreakManager.isClaimedToday(mockContext))
    }

    @Test
    fun testFirstActivityRunAutomaticallyClaimsTodayAndEmitsEventOnce() = runBlocking {
        assertFalse(StreakManager.isClaimedToday(mockContext))
        val events = mutableListOf<StreakUnlockedEvent>()
        val job = launch(Dispatchers.Unconfined) {
            StreakManager.streakUnlockedEvents.collect { events.add(it) }
        }
        try {
            val firstClaimed = StreakManager.recordActivityRun(
                context = mockContext,
                activityType = StreakActivityType.GAME_PLAYED
            )
            assertTrue(firstClaimed)
            assertEquals(1, StreakManager.getStreakCount(mockContext))
            assertTrue(StreakManager.isClaimedToday(mockContext))
            assertEquals(1, events.size)
            assertEquals(1, events.first().newStreakCount)
            assertEquals(StreakActivityType.GAME_PLAYED, events.first().activityType)

            val secondClaimed = StreakManager.recordActivityRun(
                context = mockContext,
                activityType = StreakActivityType.CODE_RUN
            )
            assertFalse(secondClaimed)
            assertEquals(1, events.size)
            assertEquals(1, StreakManager.getStreakCount(mockContext))
        } finally {
            job.cancel()
        }
    }

    @Test
    fun testUnbrokenStreakFromYesterdayIncrementsOnActivity() {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = dateFormat.format(cal.time)

        cal.add(Calendar.DAY_OF_YEAR, -1)
        val dayBefore = dateFormat.format(cal.time)

        // User was active yesterday and day before
        storage["active_days_set"] = setOf(yesterday, dayBefore)

        // Before completing an action today, streak count is 2 and unclaimed
        assertEquals(2, StreakManager.getStreakCount(mockContext))
        assertFalse(StreakManager.isClaimedToday(mockContext))

        // Completing a challenge automatically claims today and increments streak to 3
        val newlyClaimed = StreakManager.recordActivityRun(
            context = mockContext,
            activityType = StreakActivityType.CHALLENGE_COMPLETED
        )
        assertTrue(newlyClaimed)
        assertEquals(3, StreakManager.getStreakCount(mockContext))
        assertTrue(StreakManager.isClaimedToday(mockContext))
    }

    @Test
    fun testBrokenStreakWhenYesterdayMissedStartsFreshAtOne() {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -3)
        val threeDaysAgo = dateFormat.format(cal.time)

        // Last activity was 3 days ago
        storage["active_days_set"] = setOf(threeDaysAgo)

        // Streak is broken (yesterday was missed) -> count is 0 before activity
        assertEquals(0, StreakManager.getStreakCount(mockContext))
        assertFalse(StreakManager.isClaimedToday(mockContext))

        // Running code starts a fresh streak of 1
        val newlyClaimed = StreakManager.recordActivityRun(
            context = mockContext,
            activityType = StreakActivityType.CODE_RUN
        )
        assertTrue(newlyClaimed)
        assertEquals(1, StreakManager.getStreakCount(mockContext))
        assertTrue(StreakManager.isClaimedToday(mockContext))
    }

    @Test
    fun testWeeklyActiveDaysReflectsClaimedDays() {
        val todayStr = dateFormat.format(Date())
        storage["active_days_set"] = setOf(todayStr)

        val weekly = StreakManager.getWeeklyActiveDays(mockContext)
        val todayIdx = StreakManager.getCurrentDayOfWeekIndex()

        assertEquals(7, weekly.size)
        assertTrue(weekly[todayIdx])
    }

    @Test
    fun testRollingWeeklyWindowShowsPastThreeDaysTodayAndFutureThreeDays() {
        val mondayCal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 7, 10, 0, 0) // Monday
        }
        val friCal = (mondayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -3) }
        val satCal = (mondayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -2) }
        val sunCal = (mondayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val futureCal = (mondayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }

        storage["active_days_set"] = setOf(
            dateFormat.format(friCal.time),
            dateFormat.format(sunCal.time),
            dateFormat.format(futureCal.time) // future dates should never light up
        )

        val rolling = StreakManager.getRollingWeeklyActiveDays(mockContext, mondayCal)
        val labels = StreakManager.getRollingWeekDayLabels(mondayCal)

        assertEquals(7, rolling.size)
        assertEquals(listOf("F", "S", "S", "M", "T", "W", "T"), labels)
        assertTrue("3 days ago (Fri) should be active", rolling[0])
        assertFalse("2 days ago (Sat) should be missed", rolling[1])
        assertTrue("Yesterday (Sun) should be active", rolling[2])
        assertFalse("Today (Mon) not yet claimed", rolling[3])
        assertFalse("Future days must stay inactive", rolling[4])
        assertFalse(rolling[5])
        assertFalse(rolling[6])
    }

    @Test
    fun testRecordActivityRunIncrementsCounts() {
        val todayStr = dateFormat.format(Date())
        assertEquals(0, StreakManager.getRunCountForDay(mockContext, todayStr))

        StreakManager.recordActivityRun(mockContext, 2)
        assertEquals(2, StreakManager.getRunCountForDay(mockContext, todayStr))
        assertTrue(StreakManager.isClaimedToday(mockContext))

        StreakManager.recordActivityRun(mockContext, 3)
        assertEquals(5, StreakManager.getRunCountForDay(mockContext, todayStr))
    }

    @Test
    fun testMonthActivitiesHasExactDaysInMonth() {
        val cal = Calendar.getInstance()
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val activities = StreakManager.getMonthActivities(mockContext, cal)

        assertEquals(daysInMonth, activities.size)
        assertTrue(activities.size in 28..31)
        assertEquals(1, activities.first().dayOfMonth)
        assertEquals(daysInMonth, activities.last().dayOfMonth)
    }
}
