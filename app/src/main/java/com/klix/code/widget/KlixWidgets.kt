package com.klix.code.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object KlixWidgets {
    const val ACTION_NEW_PROJECT = "com.klix.code.action.NEW_PROJECT"
    const val ACTION_OPEN_FOLDER = "com.klix.code.action.OPEN_FOLDER"
    const val ACTION_ASK_AGENT = "com.klix.code.action.ASK_AGENT"
    const val ACTION_OPEN_PROJECT = "com.klix.code.action.OPEN_PROJECT"
    const val ACTION_SEE_ALL_PROJECTS = "com.klix.code.action.SEE_ALL_PROJECTS"
    const val ACTION_OPEN_STREAK = "com.klix.code.action.OPEN_STREAK"
    const val ACTION_OPEN_DAILY_CHALLENGES = "com.klix.code.action.OPEN_DAILY_CHALLENGES"
    const val ACTION_OPEN_DUEL_ARENA = "com.klix.code.action.OPEN_DUEL_ARENA"

    const val EXTRA_PROJECT_URI = "extra_project_uri"
    const val EXTRA_PROJECT_NAME = "extra_project_name"

    private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun updateAll(context: Context) {
        try {
            val appContext = context.applicationContext ?: return
            updateScope.launch {
                try {
                    KlixMascotGlanceWidget().updateAll(appContext)
                    KlixWidgetScheduler.scheduleNextUpdate(appContext)
                } catch (_: Throwable) {
                    // Ignored in unit tests or when Glance/AppWidgetManager is unavailable
                }
            }
        } catch (_: Throwable) {
            // Ignored in unit test or environments where AppWidgetManager is uninitialized
        }
    }
}
