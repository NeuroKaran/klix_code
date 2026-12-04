package com.klix.code.ui.feedback

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View

internal interface HapticPlaybackSink {
    fun trigger(
        context: Context,
        type: KlixHapticType,
        strength: HapticStrength,
        fallbackView: View? = null
    )
}

internal class KlixHapticEngine : HapticPlaybackSink {

    private val touchAudioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    @SuppressLint("MissingPermission")
    override fun trigger(
        context: Context,
        type: KlixHapticType,
        strength: HapticStrength,
        fallbackView: View?
    ) {
        val appContext = context.applicationContext ?: context
        val vibrator = resolveVibrator(appContext)
        if (vibrator != null && runCatching { vibrator.hasVibrator() }.getOrDefault(false)) {
            val effect = buildEffect(vibrator, type, strength)
            if (effect != null) {
                val vibrated = tryVibrate(vibrator, effect)
                if (vibrated) return
            }
        }
        performViewFallback(fallbackView, type)
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    private fun tryVibrate(vibrator: Vibrator, effect: VibrationEffect): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_TOUCH)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect, touchAudioAttributes)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun buildEffect(
        vibrator: Vibrator,
        type: KlixHapticType,
        strength: HapticStrength
    ): VibrationEffect? {
        // 1. Prefer high-definition hardware primitives on API 30/31+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val composed = tryBuildCompositionEffect(vibrator, type, strength)
            if (composed != null) return composed
        }

        // 2. Amplitude-controlled subtle waveforms on API 26+
        if (runCatching { vibrator.hasAmplitudeControl() }.getOrDefault(false)) {
            return buildAmplitudeWaveform(type, strength)
        }

        // 3. Predefined system effects on API 29+ when amplitude control is absent
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return when (type) {
                KlixHapticType.MICRO_TICK,
                KlixHapticType.SELECTION_SHIFT,
                KlixHapticType.SHEET_CLOSE -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                KlixHapticType.SOFT_TAP,
                KlixHapticType.SHEET_OPEN -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                KlixHapticType.SUCCESS,
                KlixHapticType.CELEBRATION,
                KlixHapticType.GENTLE_WARNING -> VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
            }
        }

        // 4. Short micro-duration fallback for API 26-28 without amplitude control
        val fallbackMs = when (type) {
            KlixHapticType.MICRO_TICK -> 7L
            KlixHapticType.SELECTION_SHIFT, KlixHapticType.SHEET_CLOSE -> 9L
            KlixHapticType.SOFT_TAP, KlixHapticType.SHEET_OPEN -> 12L
            KlixHapticType.SUCCESS, KlixHapticType.GENTLE_WARNING -> 14L
            KlixHapticType.CELEBRATION -> 18L
        }
        return VibrationEffect.createOneShot(fallbackMs, VibrationEffect.DEFAULT_AMPLITUDE)
    }

    private fun tryBuildCompositionEffect(
        vibrator: Vibrator,
        type: KlixHapticType,
        strength: HapticStrength
    ): VibrationEffect? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null

        fun scale(base: Float): Float = FeedbackAudioMath.scalePrimitiveIntensity(base, strength)

        fun supports(vararg primitives: Int): Boolean {
            return runCatching { vibrator.areAllPrimitivesSupported(*primitives) }.getOrDefault(false)
        }

        val lowTick = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibrationEffect.Composition.PRIMITIVE_LOW_TICK
        } else {
            VibrationEffect.Composition.PRIMITIVE_TICK
        }
        val thud = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibrationEffect.Composition.PRIMITIVE_THUD
        } else {
            VibrationEffect.Composition.PRIMITIVE_CLICK
        }
        val tick = VibrationEffect.Composition.PRIMITIVE_TICK
        val click = VibrationEffect.Composition.PRIMITIVE_CLICK
        val quickRise = VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
        val quickFall = VibrationEffect.Composition.PRIMITIVE_QUICK_FALL

        return when (type) {
            KlixHapticType.MICRO_TICK -> {
                val p = if (supports(lowTick)) lowTick else if (supports(tick)) tick else return null
                VibrationEffect.startComposition()
                    .addPrimitive(p, scale(0.26f))
                    .compose()
            }
            KlixHapticType.SOFT_TAP -> {
                if (!supports(tick)) return null
                VibrationEffect.startComposition()
                    .addPrimitive(tick, scale(0.38f))
                    .compose()
            }
            KlixHapticType.SELECTION_SHIFT -> {
                val p = if (supports(lowTick)) lowTick else if (supports(tick)) tick else return null
                VibrationEffect.startComposition()
                    .addPrimitive(p, scale(0.42f))
                    .compose()
            }
            KlixHapticType.SHEET_OPEN -> {
                if (supports(quickRise, tick)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(quickRise, scale(0.34f))
                        .addPrimitive(tick, scale(0.24f), 16)
                        .compose()
                } else if (supports(tick)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(tick, scale(0.32f))
                        .compose()
                } else null
            }
            KlixHapticType.SHEET_CLOSE -> {
                if (supports(quickFall)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(quickFall, scale(0.28f))
                        .compose()
                } else if (supports(lowTick)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(lowTick, scale(0.25f))
                        .compose()
                } else null
            }
            KlixHapticType.SUCCESS -> {
                if (!supports(tick, click)) return null
                VibrationEffect.startComposition()
                    .addPrimitive(tick, scale(0.42f))
                    .addPrimitive(click, scale(0.60f), 46)
                    .compose()
            }
            KlixHapticType.CELEBRATION -> {
                if (supports(quickRise, tick, thud)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(quickRise, scale(0.40f))
                        .addPrimitive(tick, scale(0.56f), 36)
                        .addPrimitive(thud, scale(0.72f), 54)
                        .compose()
                } else if (supports(tick, click)) {
                    VibrationEffect.startComposition()
                        .addPrimitive(tick, scale(0.38f))
                        .addPrimitive(tick, scale(0.52f), 36)
                        .addPrimitive(click, scale(0.72f), 52)
                        .compose()
                } else null
            }
            KlixHapticType.GENTLE_WARNING -> {
                val p = if (supports(lowTick)) lowTick else if (supports(tick)) tick else return null
                VibrationEffect.startComposition()
                    .addPrimitive(p, scale(0.50f))
                    .addPrimitive(p, scale(0.38f), 48)
                    .compose()
            }
        }
    }

    private fun buildAmplitudeWaveform(
        type: KlixHapticType,
        strength: HapticStrength
    ): VibrationEffect {
        fun amp(base: Int): Int = FeedbackAudioMath.scaleAmplitude(base, strength)

        return when (type) {
            KlixHapticType.MICRO_TICK ->
                VibrationEffect.createOneShot(7L, amp(34))
            KlixHapticType.SOFT_TAP ->
                VibrationEffect.createOneShot(11L, amp(54))
            KlixHapticType.SELECTION_SHIFT ->
                VibrationEffect.createOneShot(9L, amp(46))
            KlixHapticType.SHEET_OPEN ->
                VibrationEffect.createWaveform(
                    longArrayOf(0L, 8L, 14L, 10L),
                    intArrayOf(0, amp(30), 0, amp(50)),
                    -1
                )
            KlixHapticType.SHEET_CLOSE ->
                VibrationEffect.createWaveform(
                    longArrayOf(0L, 9L, 12L, 7L),
                    intArrayOf(0, amp(42), 0, amp(24)),
                    -1
                )
            KlixHapticType.SUCCESS ->
                VibrationEffect.createWaveform(
                    longArrayOf(0L, 9L, 42L, 14L),
                    intArrayOf(0, amp(48), 0, amp(86)),
                    -1
                )
            KlixHapticType.CELEBRATION ->
                VibrationEffect.createWaveform(
                    longArrayOf(0L, 9L, 34L, 12L, 48L, 18L),
                    intArrayOf(0, amp(42), 0, amp(72), 0, amp(108)),
                    -1
                )
            KlixHapticType.GENTLE_WARNING ->
                VibrationEffect.createWaveform(
                    longArrayOf(0L, 14L, 42L, 12L),
                    intArrayOf(0, amp(74), 0, amp(52)),
                    -1
                )
        }
    }

    private fun performViewFallback(view: View?, type: KlixHapticType) {
        if (view == null) return
        try {
            val constant = when (type) {
                KlixHapticType.MICRO_TICK,
                KlixHapticType.SELECTION_SHIFT,
                KlixHapticType.SHEET_CLOSE -> HapticFeedbackConstants.CLOCK_TICK
                KlixHapticType.SOFT_TAP,
                KlixHapticType.SHEET_OPEN -> HapticFeedbackConstants.KEYBOARD_TAP
                KlixHapticType.SUCCESS,
                KlixHapticType.CELEBRATION -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.CONTEXT_CLICK
                    }
                }
                KlixHapticType.GENTLE_WARNING -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.REJECT
                    } else {
                        HapticFeedbackConstants.LONG_PRESS
                    }
                }
            }
            view.performHapticFeedback(constant)
        } catch (_: Throwable) {
        }
    }
}

