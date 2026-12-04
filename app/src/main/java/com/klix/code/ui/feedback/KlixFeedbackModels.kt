package com.klix.code.ui.feedback

import kotlin.math.roundToInt

enum class HapticStrength(
    val displayName: String,
    val scale: Float
) {
    WHISPER("Whisper", 0.55f),
    SOFT("Soft", 0.80f),
    CRISP("Crisp", 1.0f)
}

enum class KlixSoundEffect(
    val baseGain: Float,
    val pitchJitter: Float,
    val minIntervalMs: Long
) {
    SOFT_TAP(baseGain = 0.72f, pitchJitter = 0.045f, minIntervalMs = 28L),
    KEY_TICK(baseGain = 0.65f, pitchJitter = 0.060f, minIntervalMs = 22L),
    NAV_SWITCH(baseGain = 0.76f, pitchJitter = 0.020f, minIntervalMs = 55L),
    SHEET_OPEN(baseGain = 0.78f, pitchJitter = 0.015f, minIntervalMs = 90L),
    SHEET_CLOSE(baseGain = 0.74f, pitchJitter = 0.015f, minIntervalMs = 80L),
    TOGGLE_ON(baseGain = 0.80f, pitchJitter = 0.0f, minIntervalMs = 55L),
    TOGGLE_OFF(baseGain = 0.74f, pitchJitter = 0.0f, minIntervalMs = 55L),
    SUCCESS_CHIME(baseGain = 0.86f, pitchJitter = 0.0f, minIntervalMs = 180L),
    CELEBRATION(baseGain = 0.92f, pitchJitter = 0.0f, minIntervalMs = 300L),
    GENTLE_ERROR(baseGain = 0.82f, pitchJitter = 0.0f, minIntervalMs = 140L),
    AGENT_SEND(baseGain = 0.78f, pitchJitter = 0.020f, minIntervalMs = 80L),
    AGENT_REPLY(baseGain = 0.84f, pitchJitter = 0.0f, minIntervalMs = 250L),
    COUNTDOWN_TICK(baseGain = 0.82f, pitchJitter = 0.0f, minIntervalMs = 120L),
    ARENA_GO(baseGain = 0.88f, pitchJitter = 0.0f, minIntervalMs = 200L),
    MECH_KEY(baseGain = 0.78f, pitchJitter = 0.055f, minIntervalMs = 14L),
    MECH_SPACE(baseGain = 0.82f, pitchJitter = 0.030f, minIntervalMs = 18L),
    MECH_ENTER(baseGain = 0.86f, pitchJitter = 0.020f, minIntervalMs = 24L),
    MECH_BACKSPACE(baseGain = 0.76f, pitchJitter = 0.040f, minIntervalMs = 14L),
    TILE_POP(baseGain = 0.90f, pitchJitter = 0.0f, minIntervalMs = 18L),
    MEMORY_REVEAL(baseGain = 0.86f, pitchJitter = 0.0f, minIntervalMs = 120L),
    ROUND_CLEAR(baseGain = 0.92f, pitchJitter = 0.0f, minIntervalMs = 160L)
}

enum class KlixHapticType(val minIntervalMs: Long) {
    MICRO_TICK(22L),
    SOFT_TAP(32L),
    SELECTION_SHIFT(36L),
    SHEET_OPEN(80L),
    SHEET_CLOSE(80L),
    SUCCESS(140L),
    CELEBRATION(260L),
    GENTLE_WARNING(120L)
}

enum class KlixFeedbackEvent(
    val sound: KlixSoundEffect?,
    val haptic: KlixHapticType?
) {
    SOFT_TAP(KlixSoundEffect.SOFT_TAP, KlixHapticType.SOFT_TAP),
    KEY_TICK(KlixSoundEffect.KEY_TICK, KlixHapticType.MICRO_TICK),
    NAV_TAB(KlixSoundEffect.NAV_SWITCH, KlixHapticType.SELECTION_SHIFT),
    TAB_SWITCH(KlixSoundEffect.NAV_SWITCH, KlixHapticType.MICRO_TICK),
    SHEET_OPEN(KlixSoundEffect.SHEET_OPEN, KlixHapticType.SHEET_OPEN),
    SHEET_CLOSE(KlixSoundEffect.SHEET_CLOSE, KlixHapticType.SHEET_CLOSE),
    TOGGLE_ON(KlixSoundEffect.TOGGLE_ON, KlixHapticType.SELECTION_SHIFT),
    TOGGLE_OFF(KlixSoundEffect.TOGGLE_OFF, KlixHapticType.MICRO_TICK),
    AGENT_SEND(KlixSoundEffect.AGENT_SEND, KlixHapticType.SOFT_TAP),
    AGENT_REPLY(KlixSoundEffect.AGENT_REPLY, KlixHapticType.SELECTION_SHIFT),
    SUCCESS(KlixSoundEffect.SUCCESS_CHIME, KlixHapticType.SUCCESS),
    CELEBRATION(KlixSoundEffect.CELEBRATION, KlixHapticType.CELEBRATION),
    ERROR(KlixSoundEffect.GENTLE_ERROR, KlixHapticType.GENTLE_WARNING),
    COUNTDOWN_TICK(KlixSoundEffect.COUNTDOWN_TICK, KlixHapticType.MICRO_TICK),
    ARENA_GO(KlixSoundEffect.ARENA_GO, KlixHapticType.SUCCESS),
    MECH_KEY(KlixSoundEffect.MECH_KEY, null),
    MECH_SPACE(KlixSoundEffect.MECH_SPACE, null),
    MECH_ENTER(KlixSoundEffect.MECH_ENTER, KlixHapticType.MICRO_TICK),
    MECH_BACKSPACE(KlixSoundEffect.MECH_BACKSPACE, null),
    TILE_POP(KlixSoundEffect.TILE_POP, KlixHapticType.MICRO_TICK),
    MEMORY_REVEAL(KlixSoundEffect.MEMORY_REVEAL, KlixHapticType.SELECTION_SHIFT),
    ROUND_CLEAR(KlixSoundEffect.ROUND_CLEAR, KlixHapticType.SUCCESS),
    HAPTIC_ONLY_TICK(null, KlixHapticType.MICRO_TICK)
}

data class KlixFeedbackSettings(
    val soundEffectsEnabled: Boolean = true,
    val typingSoundsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val soundVolume: Float = 0.75f,
    val hapticStrength: HapticStrength = HapticStrength.SOFT
)

/**
 * Pure Kotlin helpers for perceptual volume curves, subtle organic pitch variation,
 * and clamped haptic amplitude calculations.
 */
object FeedbackAudioMath {
    /**
     * Maps a linear 0..1 UI slider quadratically to perceptual gain so volume changes
     * feel smooth across the whole travel rather than jumping at the bottom fifth.
     */
    fun computeGain(userVolume: Float, baseGain: Float): Float {
        val clampedVol = userVolume.coerceIn(0f, 1f)
        if (clampedVol <= 0.001f) return 0f
        val perceptual = clampedVol * clampedVol
        return (perceptual * baseGain).coerceIn(0f, 1f)
    }

    /**
     * Computes a gentle pitch multiplier within SoundPool's safe [0.5f, 2.0f] range.
     * [unitRandom] should be in [0f, 1f].
     */
    fun computePitchRate(basePitch: Float, jitter: Float, unitRandom: Float): Float {
        val centered = (unitRandom.coerceIn(0f, 1f) - 0.5f) * 2f
        val raw = basePitch * (1f + centered * jitter.coerceAtLeast(0f))
        return raw.coerceIn(0.5f, 2.0f)
    }

    /**
     * Scales a base Android VibrationEffect amplitude (1..255) by [HapticStrength].
     */
    fun scaleAmplitude(baseAmplitude: Int, strength: HapticStrength): Int {
        val scaled = (baseAmplitude.coerceIn(1, 255) * strength.scale).roundToInt()
        return scaled.coerceIn(1, 255)
    }

    /**
     * Scales a Composition primitive intensity (0f..1f) by [HapticStrength].
     */
    fun scalePrimitiveIntensity(baseIntensity: Float, strength: HapticStrength): Float {
        return (baseIntensity.coerceIn(0f, 1f) * strength.scale).coerceIn(0.05f, 1f)
    }
}

