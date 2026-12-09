package com.klix.code.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.klix.code.data.arena.ArenaStatsRepositoryImpl
import com.klix.code.data.challenges.ChallengeCatalog
import com.klix.code.data.challenges.ChallengeRepositoryImpl
import com.klix.code.data.stats.StreakManager
import java.util.Calendar

class KlixNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val appContext = context.applicationContext ?: context

        when (action) {
            KlixNotificationScheduler.ACTION_EVALUATE_AND_NOTIFY -> {
                handleEvaluateAndNotify(appContext)
            }
            ACTION_NOTIFICATION_DISMISSED -> {
                KlixNotificationPreferences.recordNotificationDismissed(appContext)
                KlixNotificationScheduler.reschedule(appContext)
            }
            ACTION_SNOOZE_3_DAYS -> {
                KlixNotificationPreferences.snoozeForDays(appContext, days = 3)
                Toast.makeText(
                    appContext,
                    "Got it — Klix Bot is chilling for 3 days.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                KlixNotificationScheduler.reschedule(appContext)
            }
        }
    }

    private fun handleEvaluateAndNotify(context: Context) {
        val klixPrefs = context.getSharedPreferences("klix_prefs", Context.MODE_PRIVATE)
        val onboardingCompleted = klixPrefs.getBoolean("onboarding_completed", false)
        if (!onboardingCompleted) {
            KlixNotificationScheduler.reschedule(context)
            return
        }

        val nowMs = System.currentTimeMillis()
        KlixNotificationPreferences.finalizeStaleUnengagedIfNeeded(context, nowMs)

        val settings = KlixNotificationPreferences.loadSettings(context)
        val runtime = KlixNotificationPreferences.loadRuntimeState(context)
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val todayDateKey = KlixNotificationPreferences.formatDateKey(nowMs)

        val streakCount = StreakManager.getStreakCount(context)
        val isClaimedToday = StreakManager.isClaimedToday(context)
        val millisUntilMidnight = StreakManager.getMillisUntilNextMidnight()

        val remainingChallengesCount = try {
            val progress = ChallengeRepositoryImpl(context).loadProgress()
            ChallengeCatalog.dailyChallenges.count { progress[it.id]?.isSolved != true }
        } catch (_: Throwable) {
            ChallengeCatalog.dailyChallenges.size
        }

        val arenaPoints = try {
            ArenaStatsRepositoryImpl(context).loadRankings().stats.totalArenaPoints
        } catch (_: Throwable) {
            0
        }

        val preferredLanguage = klixPrefs.getString("preferred_language", "Python") ?: "Python"
        val daysSinceLastOpen = KlixNotificationPreferences.computeDaysSinceLastOpen(runtime, nowMs)

        val evaluationContext = NotificationEvaluationContext(
            nowMs = nowMs,
            todayDateKey = todayDateKey,
            hourOfDay = nowCal.get(Calendar.HOUR_OF_DAY),
            minuteOfHour = nowCal.get(Calendar.MINUTE),
            dayOfYear = nowCal.get(Calendar.DAY_OF_YEAR),
            settings = settings,
            runtime = runtime,
            streakCount = streakCount,
            isClaimedToday = isClaimedToday,
            millisUntilMidnight = millisUntilMidnight,
            hasRemainingChallenges = remainingChallengesCount > 0,
            remainingChallengesCount = remainingChallengesCount,
            arenaPoints = arenaPoints,
            preferredLanguage = preferredLanguage,
            daysSinceLastAppOpen = daysSinceLastOpen
        )

        val decision = NotificationPsychologyEngine.evaluateSendDecision(evaluationContext)
        if (decision is NotificationSendDecision.Send) {
            val shown = KlixNotificationManager.showReengagementNotification(context, decision.notification)
            if (shown) {
                KlixNotificationPreferences.recordNotificationSent(
                    context = context,
                    copyId = decision.notification.copyId,
                    nowMs = nowMs,
                    todayDateKey = todayDateKey
                )
            }
        }

        KlixNotificationScheduler.reschedule(context)
    }

    companion object {
        const val ACTION_NOTIFICATION_DISMISSED = "com.klix.code.action.NOTIFICATION_DISMISSED"
        const val ACTION_SNOOZE_3_DAYS = "com.klix.code.action.NOTIFICATION_SNOOZE_3_DAYS"
    }
}

