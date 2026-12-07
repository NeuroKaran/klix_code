package com.klix.code.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class KlixWidgetUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == KlixWidgetScheduler.ACTION_REFRESH_WIDGET ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            KlixWidgets.updateAll(context)
        }
    }
}

