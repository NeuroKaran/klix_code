package com.klix.code.notifications

import android.Manifest
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.klix.code.MainActivity
import com.klix.code.R
import com.klix.code.widget.KlixWidgets

object KlixNotificationManager {

    const val CHANNEL_REENGAGEMENT_ID = "klix_reengagement"
    const val CHANNEL_STREAK_SAVER_ID = "klix_streak_saver"
    const val NOTIFICATION_ID_REENGAGEMENT = 7401
    const val EXTRA_FROM_NOTIFICATION = "extra_from_klix_notification"
    const val EXTRA_NOTIFICATION_COPY_ID = "extra_klix_notification_copy_id"

    private const val REQ_CONTENT = 7501
    private const val REQ_CTA = 7502
    private const val REQ_SNOOZE = 7503
    private const val REQ_DISMISS = 7504

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val questChannel = NotificationChannel(
                CHANNEL_REENGAGEMENT_ID,
                "Klix Bot & Daily Quests",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Playful coding check-ins, Arena side quests, and daily challenges."
            }
            val streakChannel = NotificationChannel(
                CHANNEL_STREAK_SAVER_ID,
                "Streak Rescue Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Last-call alerts when an active coding streak is close to midnight."
            }
            manager.createNotificationChannel(questChannel)
            manager.createNotificationChannel(streakChannel)
        }
    }

    fun hasSystemPermission(context: Context): Boolean {
        val osGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return osGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * Returns true when the native one-tap Android POST_NOTIFICATIONS runtime dialog
     * can still be presented in-app; false when we should redirect directly to native
     * Android App Notification Settings instead.
     */
    fun canShowNativePermissionDialog(
        activity: Activity?,
        runtime: NotificationRuntimeState
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        if (activity == null) return false
        val postGranted = ContextCompat.checkSelfPermission(
            activity,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        // If runtime permission is already granted yet system notifications are off,
        // the user disabled the app's master switch in Android Settings.
        if (postGranted) return false
        if (runtime.nativePermissionPermanentlyDenied) return false
        if (!runtime.nativePermissionPromptAttempted) return true
        return ActivityCompat.shouldShowRequestPermissionRationale(
            activity,
            Manifest.permission.POST_NOTIFICATIONS
        )
    }

    fun openNativeNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }.apply {
            if (context !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(intent)
        } catch (_: Throwable) {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            try {
                context.startActivity(fallback)
            } catch (_: Throwable) {
            }
        }
    }

    fun showReengagementNotification(
        context: Context,
        rendered: RenderedNotification,
        isPreview: Boolean = false
    ): Boolean {
        if (!hasSystemPermission(context)) return false
        ensureChannels(context)

        val channelId = when (rendered.scenario) {
            NotificationScenario.STREAK_AT_RISK,
            NotificationScenario.MILESTONE_TEASE -> CHANNEL_STREAK_SAVER_ID
            else -> CHANNEL_REENGAGEMENT_ID
        }

        val contentIntent = buildLaunchPendingIntent(
            context = context,
            requestCode = REQ_CONTENT,
            destination = rendered.destination,
            copyId = rendered.copyId,
            isPreview = isPreview
        )
        val ctaIntent = buildLaunchPendingIntent(
            context = context,
            requestCode = REQ_CTA,
            destination = rendered.destination,
            copyId = rendered.copyId,
            isPreview = isPreview
        )

        val snoozeIntent = Intent(context, KlixNotificationReceiver::class.java).apply {
            action = KlixNotificationReceiver.ACTION_SNOOZE_3_DAYS
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_SNOOZE,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val smallIconRes = when (rendered.scenario) {
            NotificationScenario.STREAK_AT_RISK,
            NotificationScenario.MILESTONE_TEASE -> R.drawable.ic_icon_flame
            NotificationScenario.ARENA_QUEST -> R.drawable.ic_icon_swords
            else -> R.drawable.ic_icon_terminal_prompt
        }

        val mascotBitmap = try {
            BitmapFactory.decodeResource(context.resources, mascotResFor(rendered.mascotMood))
        } catch (_: Throwable) {
            null
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(smallIconRes)
            .setColor(0xFFD5FB66.toInt())
            .setContentTitle(rendered.title)
            .setContentText(rendered.body)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(rendered.title)
                    .bigText(rendered.body)
            )
            .setPriority(
                if (channelId == CHANNEL_STREAK_SAVER_ID) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .addAction(0, rendered.ctaLabel, ctaIntent)
            .addAction(0, "Chill 3d", snoozePendingIntent)

        if (mascotBitmap != null) {
            builder.setLargeIcon(mascotBitmap)
        }

        if (!isPreview) {
            val dismissIntent = Intent(context, KlixNotificationReceiver::class.java).apply {
                action = KlixNotificationReceiver.ACTION_NOTIFICATION_DISMISSED
            }
            val dismissPendingIntent = PendingIntent.getBroadcast(
                context,
                REQ_DISMISS,
                dismissIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.setDeleteIntent(dismissPendingIntent)
        }

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_REENGAGEMENT, builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelActiveNotifications(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_REENGAGEMENT)
        } catch (_: Throwable) {
        }
    }

    private fun buildLaunchPendingIntent(
        context: Context,
        requestCode: Int,
        destination: NotificationDestination,
        copyId: String,
        isPreview: Boolean
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = when (destination) {
                NotificationDestination.DAILY_CHALLENGES -> KlixWidgets.ACTION_OPEN_DAILY_CHALLENGES
                NotificationDestination.DUEL_ARENA -> KlixWidgets.ACTION_OPEN_DUEL_ARENA
                NotificationDestination.STREAK_DIALOG -> KlixWidgets.ACTION_OPEN_STREAK
                NotificationDestination.HOME -> Intent.ACTION_MAIN
            }
            putExtra(EXTRA_FROM_NOTIFICATION, !isPreview)
            putExtra(EXTRA_NOTIFICATION_COPY_ID, copyId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    @DrawableRes
    private fun mascotResFor(mood: KlixMascotMood): Int = when (mood) {
        KlixMascotMood.WAVE -> R.drawable.klix_mascot_01_wave
        KlixMascotMood.SLEEP_BLANKET -> R.drawable.klix_mascot_02_sleep_blanket
        KlixMascotMood.LAPTOP_CODE -> R.drawable.klix_mascot_03_laptop_code
        KlixMascotMood.TIRED_SLUMP -> R.drawable.klix_mascot_04_tired_slump
        KlixMascotMood.CRYING_PLEAD -> R.drawable.klix_mascot_05_crying_plead
        KlixMascotMood.SWEATING_PEEK -> R.drawable.klix_mascot_06_sweating_peek
        KlixMascotMood.GRUMPY_ARMS -> R.drawable.klix_mascot_07_grumpy_arms
        KlixMascotMood.DEADPAN_MUG -> R.drawable.klix_mascot_08_deadpan_mug
        KlixMascotMood.JUMP_CHEER -> R.drawable.klix_mascot_09_jump_cheer
        KlixMascotMood.LIGHTBULB_IDEA -> R.drawable.klix_mascot_10_lightbulb_idea
        KlixMascotMood.HERO_CAPE -> R.drawable.klix_mascot_11_hero_cape
        KlixMascotMood.CHILL_SHADES -> R.drawable.klix_mascot_12_chill_shades
    }
}

