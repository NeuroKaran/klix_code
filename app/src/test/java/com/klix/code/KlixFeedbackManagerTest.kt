package com.klix.code

import android.content.Context
import android.content.SharedPreferences
import android.view.View
import com.klix.code.ui.feedback.FeedbackAudioMath
import com.klix.code.ui.feedback.HapticPlaybackSink
import com.klix.code.ui.feedback.HapticStrength
import com.klix.code.ui.feedback.KlixFeedbackEvent
import com.klix.code.ui.feedback.KlixFeedbackManager
import com.klix.code.ui.feedback.KlixHapticType
import com.klix.code.ui.feedback.KlixSoundEffect
import com.klix.code.ui.feedback.SoundPlaybackSink
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.anyBoolean
import org.mockito.ArgumentMatchers.anyFloat
import org.mockito.ArgumentMatchers.anyInt
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class KlixFeedbackManagerTest {

    private class FakeSoundSink : SoundPlaybackSink {
        var preloadCount = 0
        val played = mutableListOf<Triple<KlixSoundEffect, Float, Float>>()

        override fun preload(context: Context) {
            preloadCount++
        }

        override fun play(context: Context, effect: KlixSoundEffect, gain: Float, pitchRate: Float) {
            played.add(Triple(effect, gain, pitchRate))
        }

        override fun release() {}
    }

    private class FakeHapticSink : HapticPlaybackSink {
        val triggered = mutableListOf<Pair<KlixHapticType, HapticStrength>>()

        override fun trigger(
            context: Context,
            type: KlixHapticType,
            strength: HapticStrength,
            fallbackView: View?
        ) {
            triggered.add(type to strength)
        }
    }

    private lateinit var mockContext: Context
    private lateinit var mockPrefs: SharedPreferences
    private lateinit var mockEditor: SharedPreferences.Editor
    private lateinit var fakeSound: FakeSoundSink
    private lateinit var fakeHaptic: FakeHapticSink
    private var fakeTimeMs: Long = 10_000L

    @Before
    fun setup() {
        mockContext = mock(Context::class.java)
        mockPrefs = mock(SharedPreferences::class.java)
        mockEditor = mock(SharedPreferences.Editor::class.java)

        `when`(mockContext.applicationContext).thenReturn(mockContext)
        `when`(mockContext.getSharedPreferences(anyString(), anyInt())).thenReturn(mockPrefs)
        `when`(mockPrefs.edit()).thenReturn(mockEditor)
        `when`(mockEditor.putBoolean(anyString(), anyBoolean())).thenReturn(mockEditor)
        `when`(mockEditor.putFloat(anyString(), anyFloat())).thenReturn(mockEditor)
        `when`(mockEditor.putString(anyString(), anyString())).thenReturn(mockEditor)

        `when`(mockPrefs.getBoolean(KlixFeedbackManager.KEY_SOUND_ENABLED, true)).thenReturn(true)
        `when`(mockPrefs.getBoolean(KlixFeedbackManager.KEY_TYPING_SOUNDS_ENABLED, true)).thenReturn(true)
        `when`(mockPrefs.getBoolean(KlixFeedbackManager.KEY_HAPTICS_ENABLED, true)).thenReturn(true)
        `when`(mockPrefs.getFloat(KlixFeedbackManager.KEY_SOUND_VOLUME, 0.85f)).thenReturn(0.85f)
        `when`(mockPrefs.getString(KlixFeedbackManager.KEY_HAPTIC_STRENGTH, HapticStrength.SOFT.name))
            .thenReturn(HapticStrength.SOFT.name)

        fakeSound = FakeSoundSink()
        fakeHaptic = FakeHapticSink()
        fakeTimeMs = 10_000L

        KlixFeedbackManager.resetForTest(
            soundSinkOverride = fakeSound,
            hapticSinkOverride = fakeHaptic,
            clockOverride = { fakeTimeMs },
            randomOverride = { 0.5f }
        )
    }

    @After
    fun tearDown() {
        KlixFeedbackManager.resetForTest()
    }

    @Test
    fun `default settings enable soft audio and subtle vibrations`() {
        val defaults = KlixFeedbackManager.settings.value
        assertTrue(defaults.soundEffectsEnabled)
        assertTrue(defaults.hapticsEnabled)
        assertEquals(0.85f, defaults.soundVolume, 0.001f)
        assertEquals(HapticStrength.SOFT, defaults.hapticStrength)
    }

    @Test
    fun `init loads persisted preferences and preloads sounds`() {
        `when`(mockPrefs.getBoolean(KlixFeedbackManager.KEY_SOUND_ENABLED, true)).thenReturn(false)
        `when`(mockPrefs.getBoolean(KlixFeedbackManager.KEY_HAPTICS_ENABLED, true)).thenReturn(true)
        `when`(mockPrefs.getFloat(KlixFeedbackManager.KEY_SOUND_VOLUME, 0.85f)).thenReturn(1.4f)
        `when`(mockPrefs.getString(KlixFeedbackManager.KEY_HAPTIC_STRENGTH, HapticStrength.SOFT.name))
            .thenReturn(HapticStrength.WHISPER.name)

        KlixFeedbackManager.init(mockContext)

        val state = KlixFeedbackManager.settings.value
        assertFalse(state.soundEffectsEnabled)
        assertTrue(state.hapticsEnabled)
        assertEquals(1.0f, state.soundVolume, 0.001f)
        assertEquals(HapticStrength.WHISPER, state.hapticStrength)
        assertEquals(1, fakeSound.preloadCount)
    }

    @Test
    fun `init falls back safely on corrupted haptic strength string`() {
        `when`(mockPrefs.getString(KlixFeedbackManager.KEY_HAPTIC_STRENGTH, HapticStrength.SOFT.name))
            .thenReturn("CORRUPTED_VALUE")

        KlixFeedbackManager.init(mockContext)
        assertEquals(HapticStrength.SOFT, KlixFeedbackManager.settings.value.hapticStrength)
    }

    @Test
    fun `setters update StateFlow and persist to SharedPreferences`() {
        KlixFeedbackManager.init(mockContext)

        KlixFeedbackManager.setSoundEffectsEnabled(mockContext, false)
        assertFalse(KlixFeedbackManager.settings.value.soundEffectsEnabled)
        verify(mockEditor).putBoolean(KlixFeedbackManager.KEY_SOUND_ENABLED, false)

        KlixFeedbackManager.setHapticsEnabled(mockContext, false)
        assertFalse(KlixFeedbackManager.settings.value.hapticsEnabled)
        verify(mockEditor).putBoolean(KlixFeedbackManager.KEY_HAPTICS_ENABLED, false)

        KlixFeedbackManager.setSoundVolume(mockContext, -0.5f)
        assertEquals(0f, KlixFeedbackManager.settings.value.soundVolume, 0.001f)
        verify(mockEditor).putFloat(KlixFeedbackManager.KEY_SOUND_VOLUME, 0f)

        KlixFeedbackManager.setHapticStrength(mockContext, HapticStrength.CRISP)
        assertEquals(HapticStrength.CRISP, KlixFeedbackManager.settings.value.hapticStrength)
        verify(mockEditor).putString(KlixFeedbackManager.KEY_HAPTIC_STRENGTH, HapticStrength.CRISP.name)
    }

    @Test
    fun `perform triggers both sound and haptic when enabled and respects channel toggles`() {
        KlixFeedbackManager.init(mockContext)

        KlixFeedbackManager.perform(KlixFeedbackEvent.SUCCESS, context = mockContext)
        assertEquals(1, fakeSound.played.size)
        assertEquals(KlixSoundEffect.CELEBRATION, fakeSound.played[0].first)
        assertEquals(1, fakeHaptic.triggered.size)
        assertEquals(KlixHapticType.SUCCESS to HapticStrength.SOFT, fakeHaptic.triggered[0])

        // Disable sound only
        fakeTimeMs += 1_000L
        KlixFeedbackManager.setSoundEffectsEnabled(mockContext, false)
        KlixFeedbackManager.perform(KlixFeedbackEvent.SOFT_TAP, context = mockContext)
        assertEquals(1, fakeSound.played.size)
        assertEquals(2, fakeHaptic.triggered.size)

        // Enable sound, disable haptics
        fakeTimeMs += 1_000L
        KlixFeedbackManager.setSoundEffectsEnabled(mockContext, true)
        KlixFeedbackManager.setHapticsEnabled(mockContext, false)
        KlixFeedbackManager.perform(KlixFeedbackEvent.CELEBRATION, context = mockContext)
        assertEquals(2, fakeSound.played.size)
        assertEquals(KlixSoundEffect.CELEBRATION, fakeSound.played[1].first)
        assertEquals(2, fakeHaptic.triggered.size)
    }

    @Test
    fun `perform respects cooldown intervals and prevents rapid stacking`() {
        KlixFeedbackManager.init(mockContext)

        KlixFeedbackManager.perform(KlixFeedbackEvent.SOFT_TAP, context = mockContext)
        assertEquals(1, fakeSound.played.size)
        assertEquals(1, fakeHaptic.triggered.size)

        // Within cooldown (10ms later < 28ms/32ms)
        fakeTimeMs += 10L
        KlixFeedbackManager.perform(KlixFeedbackEvent.SOFT_TAP, context = mockContext)
        assertEquals(1, fakeSound.played.size)
        assertEquals(1, fakeHaptic.triggered.size)

        // After cooldown expires (50ms later)
        fakeTimeMs += 50L
        KlixFeedbackManager.perform(KlixFeedbackEvent.SOFT_TAP, context = mockContext)
        assertEquals(2, fakeSound.played.size)
        assertEquals(2, fakeHaptic.triggered.size)
    }

    @Test
    fun `FeedbackAudioMath applies linear gain and safe bounds`() {
        assertEquals(0f, FeedbackAudioMath.computeGain(0f, 0.8f), 0.0001f)
        assertEquals(0.40f, FeedbackAudioMath.computeGain(0.5f, 0.8f), 0.0001f)
        assertEquals(0.80f, FeedbackAudioMath.computeGain(1.0f, 0.8f), 0.0001f)

        assertEquals(0.95f, FeedbackAudioMath.computePitchRate(1.0f, 0.05f, 0.0f), 0.0001f)
        assertEquals(1.00f, FeedbackAudioMath.computePitchRate(1.0f, 0.05f, 0.5f), 0.0001f)
        assertEquals(1.05f, FeedbackAudioMath.computePitchRate(1.0f, 0.05f, 1.0f), 0.0001f)
        assertEquals(2.0f, FeedbackAudioMath.computePitchRate(3.0f, 0.1f, 0.5f), 0.0001f)
        assertEquals(0.5f, FeedbackAudioMath.computePitchRate(0.1f, 0.1f, 0.5f), 0.0001f)

        assertEquals(44, FeedbackAudioMath.scaleAmplitude(80, HapticStrength.WHISPER))
        assertEquals(64, FeedbackAudioMath.scaleAmplitude(80, HapticStrength.SOFT))
        assertEquals(80, FeedbackAudioMath.scaleAmplitude(80, HapticStrength.CRISP))
        assertEquals(255, FeedbackAudioMath.scaleAmplitude(300, HapticStrength.CRISP))
    }

    @Test
    fun `detectTypingEvent classifies inserts spaces newlines and backspaces accurately`() {
        assertEquals(null, KlixFeedbackManager.detectTypingEvent("hello", "hello"))
        assertEquals(KlixFeedbackEvent.MECH_KEY, KlixFeedbackManager.detectTypingEvent("hell", "hello"))
        assertEquals(KlixFeedbackEvent.MECH_SPACE, KlixFeedbackManager.detectTypingEvent("hello", "hello "))
        assertEquals(KlixFeedbackEvent.MECH_ENTER, KlixFeedbackManager.detectTypingEvent("line1", "line1\n"))
        assertEquals(KlixFeedbackEvent.MECH_BACKSPACE, KlixFeedbackManager.detectTypingEvent("hello", "hell"))
        // Middle insertion of space & character
        assertEquals(KlixFeedbackEvent.MECH_SPACE, KlixFeedbackManager.detectTypingEvent("helloworld", "hello world"))
        assertEquals(KlixFeedbackEvent.MECH_KEY, KlixFeedbackManager.detectTypingEvent("ac", "abc"))
    }

    @Test
    fun `typingSoundsEnabled gates mechanical typing while allowing game and UI sounds`() {
        KlixFeedbackManager.init(mockContext)
        assertTrue(KlixFeedbackManager.settings.value.typingSoundsEnabled)

        KlixFeedbackManager.performTypingDiff("a", "ab", context = mockContext)
        assertEquals(1, fakeSound.played.size)
        assertEquals(KlixSoundEffect.MECH_KEY, fakeSound.played[0].first)

        fakeTimeMs += 200L
        KlixFeedbackManager.setTypingSoundsEnabled(mockContext, false)
        assertFalse(KlixFeedbackManager.settings.value.typingSoundsEnabled)
        verify(mockEditor).putBoolean(KlixFeedbackManager.KEY_TYPING_SOUNDS_ENABLED, false)

        KlixFeedbackManager.performTypingDiff("ab", "abc", context = mockContext)
        assertEquals(1, fakeSound.played.size)

        // Soft taps, game loss, and celebration still work when only typing sounds are muted
        fakeTimeMs += 200L
        KlixFeedbackManager.perform(KlixFeedbackEvent.SOFT_TAP, context = mockContext)
        assertEquals(2, fakeSound.played.size)
        assertEquals(KlixSoundEffect.SOFT_TAP, fakeSound.played[1].first)

        fakeTimeMs += 300L
        KlixFeedbackManager.perform(KlixFeedbackEvent.GAME_LOSS, context = mockContext)
        assertEquals(3, fakeSound.played.size)
        assertEquals(KlixSoundEffect.GAME_LOSS, fakeSound.played[2].first)
    }
}

