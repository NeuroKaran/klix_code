package com.klix.code.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.klix.code.data.stats.StreakManager
import java.util.Calendar

object KlixNotificationScheduler {

    private const val REQUEST_CODE_EVALUATE = 7410
    const val ACTION_EVALUATE_AND_NOTIFY = "com.klix.code.action.EVALUATE_REENGAGEMENT_NOTIFICATION"

    fun reschedule(context: Context) {
        try {
            val appContext = context.applicationContext ?: return
            val settings = KlixNotificationPreferences.loadSettings(appContext)
            if (!settings.enabled || !KlixNotificationManager.hasSystemPermission(appContext)) {
                cancel(appContext)
                return
            }

            val runtime = KlixNotificationPreferences.loadRuntimeState(appContext)
            val isClaimedToday = StreakManager.isClaimedToday(appContext)
            val streakCount = StreakManager.getStreakCount(appContext)

            val nextTriggerAtMs = NotificationPsychologyEngine.computeNextEvaluationTimeMs(
                nowCalendar = Calendar.getInstance(),
                settings = settings,
                runtime = runtime,
                isClaimedToday = isClaimedToday,
                streakCount = streakCount
            )

            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC,
                nextTriggerAtMs,
                buildPendingIntent(appContext)
            )
        } catch (_: Throwable) {
            // Safe no-op in unit tests or restricted environments
        }
    }

    fun cancel(context: Context) {
        try {
            val appContext = context.applicationContext ?: return
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(buildPendingIntent(appContext))
        } catch (_: Throwable) {
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, KlixNotificationReceiver::class.java).apply {
            action = ACTION_EVALUATE_AND_NOTIFY
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_EVALUATE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

