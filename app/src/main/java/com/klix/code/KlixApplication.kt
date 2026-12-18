package com.klix.code

import android.app.Application
import com.klix.code.data.telemetry.KlixTelemetry
import io.sentry.android.core.SentryAndroid

class KlixApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val proxyUrl = getString(com.klix.code.R.string.clerk_proxy_url).ifBlank { null }
        com.clerk.api.Clerk.initialize(
            context = this,
            publishableKey = getString(com.klix.code.R.string.clerk_publishable_key),
            options = com.clerk.api.ClerkConfigurationOptions(proxyUrl = proxyUrl)
        )
        instance = this

        // Initialize Sentry with performance & lag/jitter frame metrics and ANR detection
        SentryAndroid.init(this) { options ->
            options.isEnableAutoSessionTracking = true
            options.isAnrEnabled = true
            options.anrTimeoutIntervalMillis = 5000
            options.isEnableFramesTracking = true // Detects slow & frozen frames for UI lag/jitter
            options.tracesSampleRate = 1.0
            options.profilesSampleRate = 0.1
        }

        // Populate hardware, RAM, and OS metadata into Sentry scope
        KlixTelemetry.initEnvironmentMetadata(this)

        // Initialize theme settings defaulting to LIGHT
        com.klix.code.ui.theme.ThemeManager.init(this)

        // Initialize sound design & subtle haptic feedback engine
        com.klix.code.ui.feedback.KlixFeedbackManager.init(this)

        // Initialize smart re-engagement notifications
        com.klix.code.notifications.KlixNotificationPreferences.init(this)
        com.klix.code.notifications.KlixNotificationManager.ensureChannels(this)
        com.klix.code.notifications.KlixNotificationScheduler.reschedule(this)
    }

    companion object {
        lateinit var instance: KlixApplication
            private set
    }
}
