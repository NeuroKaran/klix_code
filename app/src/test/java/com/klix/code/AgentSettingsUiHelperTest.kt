package com.klix.code

import com.klix.code.ui.components.agent.AgentSettingsUiHelper
import com.klix.code.ui.feedback.HapticStrength
import com.klix.code.ui.feedback.KlixFeedbackSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class AgentSettingsUiHelperTest {

    @Test
    fun `test provider shows Ready only when API key is set`() {
        // When key is configured, whether selected or unselected, it must be Ready
        assertEquals("Ready", AgentSettingsUiHelper.getProviderStatusLabel(hasKey = true, isSelected = true))
        assertEquals("Ready", AgentSettingsUiHelper.getProviderStatusLabel(hasKey = true, isSelected = false))
    }

    @Test
    fun `test provider shows Not Ready when selected and API key is not configured`() {
        // When key is NOT set and provider is selected, must show "Not Ready" (negation of ready)
        val status = AgentSettingsUiHelper.getProviderStatusLabel(hasKey = false, isSelected = true)
        assertEquals("Not Ready", status)
        assertNotEquals("Ready", status)
    }

    @Test
    fun `test provider shows Add Key when unselected and API key is not configured`() {
        // When key is NOT set and provider is unselected, shows "Add Key" prompt
        val status = AgentSettingsUiHelper.getProviderStatusLabel(hasKey = false, isSelected = false)
        assertEquals("Add Key", status)
        assertNotEquals("Ready", status)
    }

    @Test
    fun `test provider never shows Ready under any condition if API key is not configured`() {
        // Invariant: If hasKey is false, it MUST NEVER show "Ready"
        assertNotEquals("Ready", AgentSettingsUiHelper.getProviderStatusLabel(hasKey = false, isSelected = true))
        assertNotEquals("Ready", AgentSettingsUiHelper.getProviderStatusLabel(hasKey = false, isSelected = false))
    }

    @Test
    fun `test feedback summary badge and subtitle across sound and haptic states`() {
        val both = KlixFeedbackSettings(soundEffectsEnabled = true, hapticsEnabled = true, hapticStrength = HapticStrength.SOFT)
        assertEquals("Active", AgentSettingsUiHelper.getFeedbackBadgeLabel(both))
        assertEquals("Soft audio • Soft touch", AgentSettingsUiHelper.getFeedbackSubtitle(both))

        val audioOnly = KlixFeedbackSettings(soundEffectsEnabled = true, hapticsEnabled = false)
        assertEquals("Audio", AgentSettingsUiHelper.getFeedbackBadgeLabel(audioOnly))
        assertEquals("Soft sound effects only", AgentSettingsUiHelper.getFeedbackSubtitle(audioOnly))

        val hapticsOnly = KlixFeedbackSettings(soundEffectsEnabled = false, hapticsEnabled = true, hapticStrength = HapticStrength.WHISPER)
        assertEquals("Haptics", AgentSettingsUiHelper.getFeedbackBadgeLabel(hapticsOnly))
        assertEquals("Whisper vibrations only", AgentSettingsUiHelper.getFeedbackSubtitle(hapticsOnly))

        val muted = KlixFeedbackSettings(soundEffectsEnabled = false, hapticsEnabled = false)
        assertEquals("Muted", AgentSettingsUiHelper.getFeedbackBadgeLabel(muted))
        assertEquals("Sound and vibrations off", AgentSettingsUiHelper.getFeedbackSubtitle(muted))
    }
}
