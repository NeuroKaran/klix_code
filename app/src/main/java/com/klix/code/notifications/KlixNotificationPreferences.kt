package com.klix.code.notifications

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object KlixNotificationPreferences {

    private const val PREFS_NAME = "klix_notification_prefs"

    private const val KEY_ENABLED = "notif_enabled"
    private const val KEY_TONE = "notif_tone"
    private const val KEY_CADENCE = "notif_cadence"
    private const val KEY_QUIET_ENABLED = "notif_quiet_enabled"
    private const val KEY_QUIET_START_MIN = "notif_quiet_start_min"
    private const val KEY_QUIET_END_MIN = "notif_quiet_end_min"
    private const val KEY_SNOOZED_UNTIL = "notif_snoozed_until"

    private const val KEY_LAST_SENT_AT = "rt_last_sent_at"
    private const val KEY_LAST_OPENED_AT = "rt_last_opened_at"
    private const val KEY_LAST_ENGAGED_AT = "rt_last_engaged_at"
    private const val KEY_SENT_TODAY_COUNT = "rt_sent_today_count"
    private const val KEY_SENT_TODAY_DATE = "rt_sent_today_date"
    private const val KEY_SENT_TIMESTAMPS_7D = "rt_sent_timestamps_7d"
    private const val KEY_UNENGAGED_COUNT = "rt_unengaged_count"
    private const val KEY_COOLDOWN_UNTIL = "rt_cooldown_until"
    private const val KEY_RECENT_COPY_IDS = "rt_recent_copy_ids"
    private const val KEY_ACTIVE_HOURS = "rt_active_hours_csv"
    private const val KEY_PRIMING_SHOWN = "rt_priming_shown"
    private const val KEY_PRIMING_DECLINED = "rt_priming_declined"
    private const val KEY_AWAITING_ENGAGEMENT = "rt_awaiting_engagement"
    private const val KEY_NATIVE_PROMPT_ATTEMPTED = "rt_native_perm_attempted"
    private const val KEY_NATIVE_PROMPT_PERMANENTLY_DENIED = "rt_native_perm_perm_denied"

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val _settings = MutableStateFlow(NotificationSettings())
    val settings: StateFlow<NotificationSettings> = _settings.asStateFlow()

    private val _runtimeState = MutableStateFlow(NotificationRuntimeState())
    val runtimeState: StateFlow<NotificationRuntimeState> = _runtimeState.asStateFlow()

    private fun getPrefs(context: Context): SharedPreferences? = try {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    } catch (_: Throwable) {
        null
    }

    fun formatDateKey(timeMs: Long = System.currentTimeMillis()): String = synchronized(dateFormat) {
        dateFormat.format(Date(timeMs))
    }

    fun init(context: Context) {
        _settings.value = loadSettings(context)
        _runtimeState.value = loadRuntimeState(context)
    }

    fun loadSettings(context: Context): NotificationSettings {
        val prefs = getPrefs(context) ?: return NotificationSettings()
        val tone = try {
            NotificationTone.valueOf(prefs.getString(KEY_TONE, NotificationTone.UNHINGED_GENZ.name) ?: NotificationTone.UNHINGED_GENZ.name)
        } catch (_: Throwable) {
            NotificationTone.UNHINGED_GENZ
        }
        val cadence = try {
            NotificationCadence.valueOf(prefs.getString(KEY_CADENCE, NotificationCadence.BALANCED.name) ?: NotificationCadence.BALANCED.name)
        } catch (_: Throwable) {
            NotificationCadence.BALANCED
        }
        return NotificationSettings(
            enabled = prefs.getBoolean(KEY_ENABLED, true),
            tone = tone,
            cadence = cadence,
            quietHoursEnabled = prefs.getBoolean(KEY_QUIET_ENABLED, true),
            quietStartMinutes = prefs.getInt(KEY_QUIET_START_MIN, 22 * 60 + 30),
            quietEndMinutes = prefs.getInt(KEY_QUIET_END_MIN, 8 * 60 + 30),
            snoozedUntilMs = prefs.getLong(KEY_SNOOZED_UNTIL, 0L)
        )
    }

    fun loadRuntimeState(context: Context): NotificationRuntimeState {
        val prefs = getPrefs(context) ?: return NotificationRuntimeState()
        val timestampsRaw = prefs.getString(KEY_SENT_TIMESTAMPS_7D, "").orEmpty()
        val timestamps = timestampsRaw.split(",")
            .mapNotNull { it.trim().toLongOrNull() }
        val copyIds = prefs.getString(KEY_RECENT_COPY_IDS, "").orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val activeHours = parseHourMap(prefs.getString(KEY_ACTIVE_HOURS, "").orEmpty())

        return NotificationRuntimeState(
            lastSentAtMs = prefs.getLong(KEY_LAST_SENT_AT, 0L),
            lastOpenedAppAtMs = prefs.getLong(KEY_LAST_OPENED_AT, 0L),
            lastEngagedNotificationAtMs = prefs.getLong(KEY_LAST_ENGAGED_AT, 0L),
            sentCountToday = prefs.getInt(KEY_SENT_TODAY_COUNT, 0),
            sentTodayDateKey = prefs.getString(KEY_SENT_TODAY_DATE, "").orEmpty(),
            sentTimestampsLast7Days = timestamps,
            consecutiveUnengagedCount = prefs.getInt(KEY_UNENGAGED_COUNT, 0),
            cooldownUntilMs = prefs.getLong(KEY_COOLDOWN_UNTIL, 0L),
            recentCopyIds = copyIds,
            activeHourCounts = activeHours,
            primingShown = prefs.getBoolean(KEY_PRIMING_SHOWN, false),
            primingDeclined = prefs.getBoolean(KEY_PRIMING_DECLINED, false),
            awaitingEngagementFromLastNotification = prefs.getBoolean(KEY_AWAITING_ENGAGEMENT, false),
            nativePermissionPromptAttempted = prefs.getBoolean(KEY_NATIVE_PROMPT_ATTEMPTED, false),
            nativePermissionPermanentlyDenied = prefs.getBoolean(KEY_NATIVE_PROMPT_PERMANENTLY_DENIED, false)
        )
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        val updated = loadSettings(context).copy(enabled = enabled)
        saveSettings(context, updated)
        if (!enabled) {
            KlixNotificationManager.cancelActiveNotifications(context)
        }
        KlixNotificationScheduler.reschedule(context)
    }

    fun setTone(context: Context, tone: NotificationTone) {
        val updated = loadSettings(context).copy(tone = tone)
        saveSettings(context, updated)
    }

    fun setCadence(context: Context, cadence: NotificationCadence) {
        val updated = loadSettings(context).copy(cadence = cadence)
        saveSettings(context, updated)
        KlixNotificationScheduler.reschedule(context)
    }

    fun setQuietHoursEnabled(context: Context, enabled: Boolean) {
        val updated = loadSettings(context).copy(quietHoursEnabled = enabled)
        saveSettings(context, updated)
        KlixNotificationScheduler.reschedule(context)
    }

    fun setQuietHoursWindow(context: Context, startMinutes: Int, endMinutes: Int) {
        val updated = loadSettings(context).copy(
            quietStartMinutes = startMinutes.coerceIn(0, 24 * 60 - 1),
            quietEndMinutes = endMinutes.coerceIn(0, 24 * 60 - 1)
        )
        saveSettings(context, updated)
        KlixNotificationScheduler.reschedule(context)
    }

    fun snoozeForDays(context: Context, days: Int = 3, nowMs: Long = System.currentTimeMillis()) {
        val until = nowMs + TimeUnit.DAYS.toMillis(days.coerceAtLeast(1).toLong())
        val updated = loadSettings(context).copy(snoozedUntilMs = until)
        saveSettings(context, updated)
        KlixNotificationManager.cancelActiveNotifications(context)
        KlixNotificationScheduler.reschedule(context)
    }

    fun clearSnooze(context: Context) {
        val updated = loadSettings(context).copy(snoozedUntilMs = 0L)
        saveSettings(context, updated)
        KlixNotificationScheduler.reschedule(context)
    }

    fun recordAppOpened(context: Context, nowMs: Long = System.currentTimeMillis()) {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val current = loadRuntimeState(context)
        val updatedHours = current.activeHourCounts.toMutableMap()
        updatedHours[hour] = ((updatedHours[hour] ?: 0) + 1).coerceAtMost(50)

        val engagedFromNotif = current.awaitingEngagementFromLastNotification
        val updated = current.copy(
            lastOpenedAppAtMs = nowMs,
            activeHourCounts = updatedHours,
            consecutiveUnengagedCount = if (engagedFromNotif) 0 else current.consecutiveUnengagedCount,
            cooldownUntilMs = if (engagedFromNotif) 0L else current.cooldownUntilMs,
            awaitingEngagementFromLastNotification = false,
            lastEngagedNotificationAtMs = if (engagedFromNotif) nowMs else current.lastEngagedNotificationAtMs
        )
        saveRuntimeState(context, updated)
    }

    fun recordNotificationTapped(context: Context, nowMs: Long = System.currentTimeMillis()) {
        val current = loadRuntimeState(context)
        val updated = current.copy(
            lastEngagedNotificationAtMs = nowMs,
            consecutiveUnengagedCount = 0,
            cooldownUntilMs = 0L,
            awaitingEngagementFromLastNotification = false
        )
        saveRuntimeState(context, updated)
    }

    fun recordNotificationDismissed(context: Context, nowMs: Long = System.currentTimeMillis()) {
        val current = loadRuntimeState(context)
        val newUnengaged = current.consecutiveUnengagedCount + 1
        val cooldownDuration = NotificationPsychologyEngine.computeCooldownDurationMs(newUnengaged)
        val updated = current.copy(
            consecutiveUnengagedCount = newUnengaged,
            cooldownUntilMs = if (cooldownDuration > 0L) nowMs + cooldownDuration else current.cooldownUntilMs,
            awaitingEngagementFromLastNotification = false
        )
        saveRuntimeState(context, updated)
    }

    /**
     * If a previously sent notification received no tap or app open within 20 hours,
     * count it as ignored and apply adaptive backoff before deciding on the next nudge.
     */
    fun finalizeStaleUnengagedIfNeeded(context: Context, nowMs: Long = System.currentTimeMillis()) {
        val current = loadRuntimeState(context)
        if (!current.awaitingEngagementFromLastNotification) return
        val elapsedSinceSent = nowMs - current.lastSentAtMs
        if (elapsedSinceSent < TimeUnit.HOURS.toMillis(20)) return

        val newUnengaged = current.consecutiveUnengagedCount + 1
        val cooldownDuration = NotificationPsychologyEngine.computeCooldownDurationMs(newUnengaged)
        val updated = current.copy(
            consecutiveUnengagedCount = newUnengaged,
            cooldownUntilMs = if (cooldownDuration > 0L) nowMs + cooldownDuration else current.cooldownUntilMs,
            awaitingEngagementFromLastNotification = false
        )
        saveRuntimeState(context, updated)
    }

    fun recordNotificationSent(
        context: Context,
        copyId: String,
        nowMs: Long = System.currentTimeMillis(),
        todayDateKey: String = formatDateKey(nowMs)
    ) {
        val current = loadRuntimeState(context)
        val newSentToday = if (current.sentTodayDateKey == todayDateKey) {
            current.sentCountToday + 1
        } else {
            1
        }
        val sevenDaysAgo = nowMs - TimeUnit.DAYS.toMillis(7)
        val updatedTimestamps = (current.sentTimestampsLast7Days.filter { it >= sevenDaysAgo } + nowMs)
            .takeLast(20)
        val updatedRecentCopies = (current.recentCopyIds.filter { it != copyId } + copyId)
            .takeLast(NotificationPsychologyEngine.MAX_RECENT_COPY_HISTORY)

        val updated = current.copy(
            lastSentAtMs = nowMs,
            sentCountToday = newSentToday,
            sentTodayDateKey = todayDateKey,
            sentTimestampsLast7Days = updatedTimestamps,
            recentCopyIds = updatedRecentCopies,
            awaitingEngagementFromLastNotification = true
        )
        saveRuntimeState(context, updated)
    }

    fun markPrimingOutcome(context: Context, declined: Boolean) {
        val current = loadRuntimeState(context)
        saveRuntimeState(
            context,
            current.copy(
                primingShown = true,
                primingDeclined = declined
            )
        )
    }

    fun recordNativePermissionOutcome(
        context: Context,
        granted: Boolean,
        permanentlyDenied: Boolean
    ) {
        val current = loadRuntimeState(context)
        saveRuntimeState(
            context,
            current.copy(
                primingShown = true,
                primingDeclined = !granted,
                nativePermissionPromptAttempted = true,
                nativePermissionPermanentlyDenied = if (granted) false else permanentlyDenied
            )
        )
    }

    fun computeDaysSinceLastOpen(runtime: NotificationRuntimeState, nowMs: Long = System.currentTimeMillis()): Int {
        if (runtime.lastOpenedAppAtMs <= 0L) return 1
        val diff = (nowMs - runtime.lastOpenedAppAtMs).coerceAtLeast(0L)
        return TimeUnit.MILLISECONDS.toDays(diff).toInt().coerceAtLeast(0)
    }

    private fun saveSettings(context: Context, settings: NotificationSettings) {
        _settings.value = settings
        getPrefs(context)?.edit()
            ?.putBoolean(KEY_ENABLED, settings.enabled)
            ?.putString(KEY_TONE, settings.tone.name)
            ?.putString(KEY_CADENCE, settings.cadence.name)
            ?.putBoolean(KEY_QUIET_ENABLED, settings.quietHoursEnabled)
            ?.putInt(KEY_QUIET_START_MIN, settings.quietStartMinutes)
            ?.putInt(KEY_QUIET_END_MIN, settings.quietEndMinutes)
            ?.putLong(KEY_SNOOZED_UNTIL, settings.snoozedUntilMs)
            ?.apply()
    }

    private fun saveRuntimeState(context: Context, state: NotificationRuntimeState) {
        _runtimeState.value = state
        getPrefs(context)?.edit()
            ?.putLong(KEY_LAST_SENT_AT, state.lastSentAtMs)
            ?.putLong(KEY_LAST_OPENED_AT, state.lastOpenedAppAtMs)
            ?.putLong(KEY_LAST_ENGAGED_AT, state.lastEngagedNotificationAtMs)
            ?.putInt(KEY_SENT_TODAY_COUNT, state.sentCountToday)
            ?.putString(KEY_SENT_TODAY_DATE, state.sentTodayDateKey)
            ?.putString(KEY_SENT_TIMESTAMPS_7D, state.sentTimestampsLast7Days.joinToString(","))
            ?.putInt(KEY_UNENGAGED_COUNT, state.consecutiveUnengagedCount)
            ?.putLong(KEY_COOLDOWN_UNTIL, state.cooldownUntilMs)
            ?.putString(KEY_RECENT_COPY_IDS, state.recentCopyIds.joinToString(","))
            ?.putString(KEY_ACTIVE_HOURS, serializeHourMap(state.activeHourCounts))
            ?.putBoolean(KEY_PRIMING_SHOWN, state.primingShown)
            ?.putBoolean(KEY_PRIMING_DECLINED, state.primingDeclined)
            ?.putBoolean(KEY_AWAITING_ENGAGEMENT, state.awaitingEngagementFromLastNotification)
            ?.putBoolean(KEY_NATIVE_PROMPT_ATTEMPTED, state.nativePermissionPromptAttempted)
            ?.putBoolean(KEY_NATIVE_PROMPT_PERMANENTLY_DENIED, state.nativePermissionPermanentlyDenied)
            ?.apply()
    }

    private fun parseHourMap(raw: String): Map<Int, Int> {
        if (raw.isBlank()) return emptyMap()
        val result = mutableMapOf<Int, Int>()
        raw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val h = parts[0].trim().toIntOrNull()
                val c = parts[1].trim().toIntOrNull()
                if (h != null && c != null && h in 0..23 && c > 0) {
                    result[h] = c
                }
            }
        }
        return result
    }

    private fun serializeHourMap(map: Map<Int, Int>): String =
        map.entries.sortedBy { it.key }.joinToString(",") { "${it.key}:${it.value}" }
}

