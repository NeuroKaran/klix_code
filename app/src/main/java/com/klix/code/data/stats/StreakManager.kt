package com.klix.code.data.stats

import android.content.Context
import android.content.SharedPreferences
import com.klix.code.notifications.KlixNotificationManager
import com.klix.code.notifications.KlixNotificationScheduler
import com.klix.code.widget.KlixWidgets
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class StreakActivityType(val label: String) {
    CODE_RUN("Code Run"),
    GAME_PLAYED("Arena Game"),
    CHALLENGE_COMPLETED("Challenge Solved")
}

data class StreakUnlockedEvent(
    val newStreakCount: Int,
    val activityType: StreakActivityType,
    val timestampMs: Long = System.currentTimeMillis()
)

data class DayActivity(
    val dayOfMonth: Int,
    val dateString: String,
    val runCount: Int,
    val isToday: Boolean,
    val isFuture: Boolean,
    val intensityLevel: Int
)

data class StreakState(
    val streakCount: Int = 0,
    val isClaimedToday: Boolean = false,
    val weeklyActive: BooleanArray = BooleanArray(7),
    val weeklyLabels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
    val todayIndex: Int = 3,
    val millisUntilMidnight: Long = 0L,
    val totalMonthRuns: Int = 0,
    val monthActivities: List<DayActivity> = emptyList()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as StreakState
        if (streakCount != other.streakCount) return false
        if (isClaimedToday != other.isClaimedToday) return false
        if (!weeklyActive.contentEquals(other.weeklyActive)) return false
        if (weeklyLabels != other.weeklyLabels) return false
        if (todayIndex != other.todayIndex) return false
        if (millisUntilMidnight != other.millisUntilMidnight) return false
        if (totalMonthRuns != other.totalMonthRuns) return false
        if (monthActivities != other.monthActivities) return false
        return true
    }

    override fun hashCode(): Int {
        var result = streakCount
        result = 31 * result + isClaimedToday.hashCode()
        result = 31 * result + weeklyActive.contentHashCode()
        result = 31 * result + weeklyLabels.hashCode()
        result = 31 * result + todayIndex
        result = 31 * result + millisUntilMidnight.hashCode()
        result = 31 * result + totalMonthRuns
        result = 31 * result + monthActivities.hashCode()
        return result
    }
}

object StreakManager {
    private const val PREFS_NAME = "klix_streak_prefs"
    private const val KEY_ACTIVE_DAYS = "active_days_set"
    private const val KEY_RUN_COUNTS_PREFIX = "run_count_"
    const val ROLLING_TODAY_INDEX = 3
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val _streakState = MutableStateFlow(StreakState())
    val streakState: StateFlow<StreakState> = _streakState.asStateFlow()

    private val _streakUnlockedEvents = MutableSharedFlow<StreakUnlockedEvent>(extraBufferCapacity = 8)
    val streakUnlockedEvents: SharedFlow<StreakUnlockedEvent> = _streakUnlockedEvents.asSharedFlow()

    private fun getPrefs(context: Context): SharedPreferences? {
        return try {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        } catch (_: Throwable) {
            null
        }
    }

    private fun formatDate(date: Date): String = synchronized(dateFormat) {
        dateFormat.format(date)
    }

    /**
     * Checks whether today's daily streak has already been claimed via qualifying activity.
     */
    fun isClaimedToday(context: Context): Boolean {
        val prefs = getPrefs(context) ?: return false
        val todayStr = formatDate(Date())
        val daysSet = prefs.getStringSet(KEY_ACTIVE_DAYS, emptySet()) ?: emptySet()
        return daysSet.contains(todayStr)
    }

    /**
     * Records a qualifying engagement activity (running code, playing an Arena game,
     * or completing a coding challenge). Automatically claims today's streak on the first
     * qualifying action of the day, refreshes reactive state, and notifies widgets.
     *
     * Returns true if today's streak was newly claimed by this call.
     */
    @JvmOverloads
    fun recordActivityRun(
        context: Context,
        count: Int = 1,
        activityType: StreakActivityType = StreakActivityType.CODE_RUN
    ): Boolean {
        val prefs = getPrefs(context) ?: return false
        val safeCount = count.coerceAtLeast(1)
        val todayStr = formatDate(Date())
        val daysSet = prefs.getStringSet(KEY_ACTIVE_DAYS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val wasClaimedBefore = daysSet.contains(todayStr)
        daysSet.add(todayStr)

        val runKey = KEY_RUN_COUNTS_PREFIX + todayStr
        val currentRuns = prefs.getInt(runKey, 0)
        val newRuns = currentRuns + safeCount

        prefs.edit()
            .putStringSet(KEY_ACTIVE_DAYS, daysSet)
            .putInt(runKey, newRuns)
            .apply()

        refresh(context)
        KlixWidgets.updateAll(context)
        try {
            KlixNotificationManager.cancelActiveNotifications(context)
            KlixNotificationScheduler.reschedule(context)
        } catch (_: Throwable) {
        }

        if (!wasClaimedBefore) {
            _streakUnlockedEvents.tryEmit(
                StreakUnlockedEvent(
                    newStreakCount = _streakState.value.streakCount,
                    activityType = activityType
                )
            )
        }
        return !wasClaimedBefore
    }

    /**
     * Returns the recorded run count for a specific date (yyyy-MM-dd).
     */
    fun getRunCountForDay(context: Context, dateStr: String): Int {
        val prefs = getPrefs(context) ?: return 0
        val explicitRuns = prefs.getInt(KEY_RUN_COUNTS_PREFIX + dateStr, 0)
        if (explicitRuns > 0) return explicitRuns
        val daysSet = prefs.getStringSet(KEY_ACTIVE_DAYS, emptySet()) ?: emptySet()
        return if (daysSet.contains(dateStr)) 1 else 0
    }

    /**
     * Returns real activity data for every day of the given calendar month.
     */
    fun getMonthActivities(context: Context, calendar: Calendar = Calendar.getInstance()): List<DayActivity> {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val todayCal = Calendar.getInstance()
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayMonth = todayCal.get(Calendar.MONTH)
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
        val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)

        val activities = ArrayList<DayActivity>(daysInMonth)
        for (day in 1..daysInMonth) {
            val dateStr = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
            val isCurrentMonthAndYear = year == todayYear && month == todayMonth
            val isToday = isCurrentMonthAndYear && day == todayDay
            val isFuture = if (isCurrentMonthAndYear) {
                day > todayDay
            } else {
                year > todayYear || (year == todayYear && month > todayMonth)
            }

            val runCount = if (isFuture) 0 else getRunCountForDay(context, dateStr)
            val intensity = when {
                isFuture || runCount == 0 -> 0
                runCount in 1..2 -> 1
                runCount in 3..5 -> 2
                else -> 3
            }

            activities.add(
                DayActivity(
                    dayOfMonth = day,
                    dateString = dateStr,
                    runCount = runCount,
                    isToday = isToday,
                    isFuture = isFuture,
                    intensityLevel = intensity
                )
            )
        }
        return activities
    }

    /**
     * Calculates the current continuous coding streak in days.
     * - If claimed today: count consecutive days ending today.
     * - If not claimed today: count consecutive days ending yesterday (unbroken streak awaiting claim).
     *   If yesterday was missed, streak is 0 until claimed.
     */
    fun getStreakCount(context: Context): Int {
        val prefs = getPrefs(context) ?: return 0
        val daysSet = prefs.getStringSet(KEY_ACTIVE_DAYS, emptySet()) ?: emptySet()
        if (daysSet.isEmpty()) return 0

        val cal = Calendar.getInstance()
        val todayStr = formatDate(cal.time)

        var streak = 0
        if (daysSet.contains(todayStr)) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
            while (daysSet.contains(formatDate(cal.time))) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
        } else {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            val yesterdayStr = formatDate(cal.time)
            if (daysSet.contains(yesterdayStr)) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
                while (daysSet.contains(formatDate(cal.time))) {
                    streak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                }
            } else {
                streak = 0
            }
        }

        return streak
    }

    /**
     * Returns the 0-based index for today in the Monday..Sunday week:
     * 0 = Monday, 1 = Tuesday, ..., 6 = Sunday.
     */
    fun getCurrentDayOfWeekIndex(): Int {
        val cal = Calendar.getInstance()
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        return if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
    }

    /**
     * Returns a 7-element boolean array for Monday..Sunday of the current week.
     */
    fun getWeeklyActiveDays(context: Context): BooleanArray {
        val prefs = getPrefs(context) ?: return BooleanArray(7)
        val daysSet = prefs.getStringSet(KEY_ACTIVE_DAYS, emptySet()) ?: emptySet()

        val cal = Calendar.getInstance()
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val daysFromMonday = if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
        cal.add(Calendar.DAY_OF_YEAR, -daysFromMonday)

        val result = BooleanArray(7)
        for (i in 0..6) {
            val dateStr = formatDate(cal.time)
            result[i] = daysSet.contains(dateStr)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }

    /**
     * Returns a 7-element boolean array centered on today:
     * indices 0..2 = past 3 days, index 3 = today, indices 4..6 = next 3 days.
     */
    fun getRollingWeeklyActiveDays(
        context: Context,
        nowCalendar: Calendar = Calendar.getInstance()
    ): BooleanArray {
        val prefs = getPrefs(context) ?: return BooleanArray(7)
        val daysSet = prefs.getStringSet(KEY_ACTIVE_DAYS, emptySet()) ?: emptySet()

        val cal = (nowCalendar.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -ROLLING_TODAY_INDEX)
        }
        val result = BooleanArray(7)
        for (i in 0..6) {
            result[i] = i <= ROLLING_TODAY_INDEX && daysSet.contains(formatDate(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }

    /**
     * Returns single-letter weekday labels ("M".."S") for the rolling 7-day window
     * [today - 3 .. today + 3].
     */
    fun getRollingWeekDayLabels(nowCalendar: Calendar = Calendar.getInstance()): List<String> {
        val cal = (nowCalendar.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -ROLLING_TODAY_INDEX)
        }
        val labels = ArrayList<String>(7)
        for (i in 0..6) {
            val label = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "M"
                Calendar.TUESDAY -> "T"
                Calendar.WEDNESDAY -> "W"
                Calendar.THURSDAY -> "T"
                Calendar.FRIDAY -> "F"
                Calendar.SATURDAY -> "S"
                Calendar.SUNDAY -> "S"
                else -> ""
            }
            labels.add(label)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return labels
    }

    /**
     * Returns milliseconds remaining until the upcoming 12:00:00 AM midnight.
     */
    fun getMillisUntilNextMidnight(): Long {
        val now = Calendar.getInstance()
        val midnight = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return maxOf(0L, midnight.timeInMillis - now.timeInMillis)
    }

    /**
     * Formats milliseconds into e.g. "01h 24m 35s".
     */
    fun formatTimeRemaining(millis: Long): String {
        val totalSeconds = (millis / 1000).coerceAtLeast(0)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02dh %02dm %02ds", hours, minutes, seconds)
    }

    /**
     * Re-reads shared preferences and updates the reactive [streakState] Flow.
     */
    fun refresh(context: Context) {
        val count = getStreakCount(context)
        val claimed = isClaimedToday(context)
        val weekly = getRollingWeeklyActiveDays(context)
        val labels = getRollingWeekDayLabels()
        val millis = getMillisUntilNextMidnight()
        val monthActivities = getMonthActivities(context)
        val totalMonthRuns = monthActivities.sumOf { it.runCount }
        _streakState.value = StreakState(
            streakCount = count,
            isClaimedToday = claimed,
            weeklyActive = weekly,
            weeklyLabels = labels,
            todayIndex = ROLLING_TODAY_INDEX,
            millisUntilMidnight = millis,
            totalMonthRuns = totalMonthRuns,
            monthActivities = monthActivities
        )
    }
}
