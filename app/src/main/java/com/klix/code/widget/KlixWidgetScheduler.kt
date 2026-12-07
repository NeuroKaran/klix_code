package com.klix.code.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import java.util.Calendar

object KlixWidgetScheduler {
    private const val REQUEST_CODE_SCHEDULED_REFRESH = 4041
    const val ACTION_REFRESH_WIDGET = "com.klix.code.action.REFRESH_WIDGET"

    fun scheduleNextUpdate(context: Context) {
        try {
            val appContext = context.applicationContext ?: return
            val appWidgetManager = AppWidgetManager.getInstance(appContext) ?: return
            val widgetIds = appWidgetManager.getAppWidgetIds(
                ComponentName(appContext, KlixStreakWidgetProvider::class.java)
            )
            if (widgetIds.isEmpty()) {
                cancelScheduledUpdate(appContext)
                return
            }

            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pendingIntent = buildPendingIntent(appContext)
            val nextTriggerAtMillis = KlixWidgetStateResolver.computeNextUpdateAtMillis(Calendar.getInstance())

            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC,
                nextTriggerAtMillis,
                pendingIntent
            )
        } catch (_: Throwable) {
            // Safe no-op in unit tests or restricted environments
        }
    }

    fun cancelScheduledUpdate(context: Context) {
        try {
            val appContext = context.applicationContext ?: return
            val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(buildPendingIntent(appContext))
        } catch (_: Throwable) {
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, KlixWidgetUpdateReceiver::class.java).apply {
            action = ACTION_REFRESH_WIDGET
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_SCHEDULED_REFRESH,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

