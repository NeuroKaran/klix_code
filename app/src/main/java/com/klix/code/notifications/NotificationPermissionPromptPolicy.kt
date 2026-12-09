package com.klix.code.notifications

/**
 * Policy governing when the in-app notification permission Bento card is shown.
 *
 * - Never shows once native OS notification permission is enabled.
 * - Shows once per app open session until dismissed/ignored; shows again the next
 *   time the user opens the app.
 */
object NotificationPermissionPromptPolicy {

    fun shouldShowPrompt(
        hasSystemPermission: Boolean,
        appOpenEpoch: Int,
        dismissedInEpoch: Int
    ): Boolean {
        if (hasSystemPermission) return false
        return dismissedInEpoch < appOpenEpoch
    }
}
