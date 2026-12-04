package com.klix.code.ui.feedback

import android.content.Context
import android.view.View
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

interface KlixFeedbackDispatcher {
    fun perform(
        event: KlixFeedbackEvent,
        context: Context? = null,
        view: View? = null,
        pitchScale: Float = 1.0f
    )
}

object KlixFeedbackManager : KlixFeedbackDispatcher {
    const val PREFS_NAME = "klix_feedback_prefs"
    const val KEY_SOUND_ENABLED = "sound_effects_enabled"
    const val KEY_TYPING_SOUNDS_ENABLED = "typing_sounds_enabled"
    const val KEY_HAPTICS_ENABLED = "haptics_enabled"
    const val KEY_SOUND_VOLUME = "sound_volume"
    const val KEY_HAPTIC_STRENGTH = "haptic_strength"

    private val _settings = MutableStateFlow(KlixFeedbackSettings())
    val settings: StateFlow<KlixFeedbackSettings> = _settings.asStateFlow()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    internal var soundSink: SoundPlaybackSink = KlixSoundPlayer()

    @Volatile
    internal var hapticSink: HapticPlaybackSink = KlixHapticEngine()

    @Volatile
    internal var clockMs: () -> Long = { System.currentTimeMillis() }

    @Volatile
    internal var randomFloat: () -> Float = { Random.nextFloat() }

    private val lastSoundPlayedMs = ConcurrentHashMap<KlixSoundEffect, Long>()
    private val lastHapticPlayedMs = ConcurrentHashMap<KlixHapticType, Long>()

    fun init(context: Context) {
        val resolved = context.applicationContext ?: context
        appContext = resolved
        val prefs = resolved.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        val typingSoundsEnabled = prefs.getBoolean(KEY_TYPING_SOUNDS_ENABLED, true)
        val hapticsEnabled = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
        val volume = prefs.getFloat(KEY_SOUND_VOLUME, 0.75f).coerceIn(0f, 1f)
        val strengthName = prefs.getString(KEY_HAPTIC_STRENGTH, HapticStrength.SOFT.name)
        val strength = try {
            HapticStrength.valueOf(strengthName ?: HapticStrength.SOFT.name)
        } catch (_: Exception) {
            HapticStrength.SOFT
        }
        _settings.value = KlixFeedbackSettings(
            soundEffectsEnabled = soundEnabled,
            typingSoundsEnabled = typingSoundsEnabled,
            hapticsEnabled = hapticsEnabled,
            soundVolume = volume,
            hapticStrength = strength
        )
        soundSink.preload(resolved)
    }

    fun setSoundEffectsEnabled(context: Context, enabled: Boolean) {
        val current = _settings.value
        _settings.value = current.copy(soundEffectsEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_SOUND_ENABLED, enabled)
            .apply()
    }

    fun setTypingSoundsEnabled(context: Context, enabled: Boolean) {
        val current = _settings.value
        _settings.value = current.copy(typingSoundsEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_TYPING_SOUNDS_ENABLED, enabled)
            .apply()
    }

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        val current = _settings.value
        _settings.value = current.copy(hapticsEnabled = enabled)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAPTICS_ENABLED, enabled)
            .apply()
    }

    fun setSoundVolume(context: Context, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        val current = _settings.value
        _settings.value = current.copy(soundVolume = clamped)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putFloat(KEY_SOUND_VOLUME, clamped)
            .apply()
    }

    fun setHapticStrength(context: Context, strength: HapticStrength) {
        val current = _settings.value
        _settings.value = current.copy(hapticStrength = strength)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HAPTIC_STRENGTH, strength.name)
            .apply()
    }

    override fun perform(
        event: KlixFeedbackEvent,
        context: Context?,
        view: View?,
        pitchScale: Float
    ) {
        event.sound?.let { performSound(it, context = context, pitchScale = pitchScale) }
        event.haptic?.let { performHaptic(it, context = context, view = view) }
    }

    fun performSound(
        effect: KlixSoundEffect,
        context: Context? = null,
        pitchScale: Float = 1.0f,
        bypassCooldown: Boolean = false
    ) {
        val current = _settings.value
        if (!current.soundEffectsEnabled) return
        if (isTypingSoundEffect(effect) && !current.typingSoundsEnabled) return

        val ctx = (context?.applicationContext ?: context) ?: appContext ?: return
        val gain = FeedbackAudioMath.computeGain(current.soundVolume, effect.baseGain)
        if (gain <= 0.001f) return

        val now = clockMs()
        if (!bypassCooldown) {
            val prev = lastSoundPlayedMs[effect] ?: 0L
            if (now - prev < effect.minIntervalMs) return
        }
        lastSoundPlayedMs[effect] = now

        val pitchRate = FeedbackAudioMath.computePitchRate(
            basePitch = pitchScale,
            jitter = effect.pitchJitter,
            unitRandom = randomFloat()
        )
        soundSink.play(ctx, effect, gain, pitchRate)
    }

    fun performHaptic(
        type: KlixHapticType,
        context: Context? = null,
        view: View? = null,
        bypassCooldown: Boolean = false
    ) {
        val current = _settings.value
        if (!current.hapticsEnabled) return

        val ctx = (context?.applicationContext ?: context) ?: appContext ?: view?.context ?: return
        val now = clockMs()
        if (!bypassCooldown) {
            val prev = lastHapticPlayedMs[type] ?: 0L
            if (now - prev < type.minIntervalMs) return
        }
        lastHapticPlayedMs[type] = now

        hapticSink.trigger(ctx, type, current.hapticStrength, view)
    }

    fun performTypingDiff(
        previousText: String,
        newText: String,
        context: Context? = null,
        view: View? = null
    ) {
        val event = detectTypingEvent(previousText, newText) ?: return
        perform(event, context = context, view = view)
    }

    fun detectTypingEvent(previousText: String, newText: String): KlixFeedbackEvent? {
        if (previousText == newText) return null
        if (newText.length < previousText.length) {
            return KlixFeedbackEvent.MECH_BACKSPACE
        }
        val insertedChar = findLastInsertedChar(previousText, newText)
        return when (insertedChar) {
            '\n' -> KlixFeedbackEvent.MECH_ENTER
            ' ', '\t' -> KlixFeedbackEvent.MECH_SPACE
            else -> KlixFeedbackEvent.MECH_KEY
        }
    }

    private fun findLastInsertedChar(previousText: String, newText: String): Char? {
        if (newText.isEmpty()) return null
        var prefix = 0
        val minLen = minOf(previousText.length, newText.length)
        while (prefix < minLen && previousText[prefix] == newText[prefix]) {
            prefix++
        }
        var suffix = 0
        while (
            suffix < (minLen - prefix) &&
            previousText[previousText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
        ) {
            suffix++
        }
        val insertedEndExclusive = (newText.length - suffix).coerceIn(1, newText.length)
        return newText[insertedEndExclusive - 1]
    }

    private fun isTypingSoundEffect(effect: KlixSoundEffect): Boolean = when (effect) {
        KlixSoundEffect.MECH_KEY,
        KlixSoundEffect.MECH_SPACE,
        KlixSoundEffect.MECH_ENTER,
        KlixSoundEffect.MECH_BACKSPACE -> true
        else -> false
    }

    fun release() {
        soundSink.release()
    }

    internal fun resetForTest(
        soundSinkOverride: SoundPlaybackSink? = null,
        hapticSinkOverride: HapticPlaybackSink? = null,
        clockOverride: (() -> Long)? = null,
        randomOverride: (() -> Float)? = null
    ) {
        _settings.value = KlixFeedbackSettings()
        appContext = null
        lastSoundPlayedMs.clear()
        lastHapticPlayedMs.clear()
        soundSink = soundSinkOverride ?: KlixSoundPlayer()
        hapticSink = hapticSinkOverride ?: KlixHapticEngine()
        clockMs = clockOverride ?: { System.currentTimeMillis() }
        randomFloat = randomOverride ?: { Random.nextFloat() }
    }
}

