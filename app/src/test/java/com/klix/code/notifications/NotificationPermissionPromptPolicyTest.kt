package com.klix.code.notifications

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPermissionPromptPolicyTest {

    @Test
    fun `never shows prompt when native notification permission is already enabled`() {
        assertFalse(
            NotificationPermissionPromptPolicy.shouldShowPrompt(
                hasSystemPermission = true,
                appOpenEpoch = 1,
                dismissedInEpoch = 0
            )
        )
        assertFalse(
            NotificationPermissionPromptPolicy.shouldShowPrompt(
                hasSystemPermission = true,
                appOpenEpoch = 5,
                dismissedInEpoch = 1
            )
        )
    }

    @Test
    fun `shows prompt when permission is off and not dismissed in current app open`() {
        assertTrue(
            NotificationPermissionPromptPolicy.shouldShowPrompt(
                hasSystemPermission = false,
                appOpenEpoch = 1,
                dismissedInEpoch = 0
            )
        )
    }

    @Test
    fun `suppresses prompt for remainder of current app open after dismissal`() {
        assertFalse(
            NotificationPermissionPromptPolicy.shouldShowPrompt(
                hasSystemPermission = false,
                appOpenEpoch = 1,
                dismissedInEpoch = 1
            )
        )
    }

    @Test
    fun `shows prompt again when user opens app again`() {
        assertTrue(
            NotificationPermissionPromptPolicy.shouldShowPrompt(
                hasSystemPermission = false,
                appOpenEpoch = 2,
                dismissedInEpoch = 1
            )
        )
    }
}
