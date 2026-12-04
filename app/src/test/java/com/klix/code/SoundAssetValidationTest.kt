package com.klix.code

import com.klix.code.ui.feedback.KlixSoundEffect
import com.klix.code.ui.feedback.KlixSoundPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class SoundAssetValidationTest {

    private fun getRawResDir(): File {
        val candidates = listOf(
            File("src/main/res/raw"),
            File("app/src/main/res/raw"),
            File("../app/src/main/res/raw")
        )
        return candidates.firstOrNull { it.exists() && it.isDirectory }
            ?: throw IllegalStateException("Could not locate res/raw directory")
    }

    @Test
    fun `every KlixSoundEffect maps to a valid soft non-clipping mono 44100Hz WAV asset`() {
        val rawDir = getRawResDir()
        val expectedNames = mapOf(
            KlixSoundEffect.SOFT_TAP to "sfx_soft_tap.wav",
            KlixSoundEffect.KEY_TICK to "sfx_key_tick.wav",
            KlixSoundEffect.NAV_SWITCH to "sfx_nav_switch.wav",
            KlixSoundEffect.SHEET_OPEN to "sfx_sheet_open.wav",
            KlixSoundEffect.SHEET_CLOSE to "sfx_sheet_close.wav",
            KlixSoundEffect.TOGGLE_ON to "sfx_toggle_on.wav",
            KlixSoundEffect.TOGGLE_OFF to "sfx_toggle_off.wav",
            KlixSoundEffect.SUCCESS_CHIME to "sfx_success_chime.wav",
            KlixSoundEffect.CELEBRATION to "sfx_celebration.wav",
            KlixSoundEffect.GENTLE_ERROR to "sfx_gentle_error.wav",
            KlixSoundEffect.AGENT_SEND to "sfx_agent_send.wav",
            KlixSoundEffect.AGENT_REPLY to "sfx_agent_reply.wav",
            KlixSoundEffect.COUNTDOWN_TICK to "sfx_countdown_tick.wav",
            KlixSoundEffect.ARENA_GO to "sfx_arena_go.wav",
            KlixSoundEffect.MECH_KEY to "sfx_mech_key.wav",
            KlixSoundEffect.MECH_SPACE to "sfx_mech_space.wav",
            KlixSoundEffect.MECH_ENTER to "sfx_mech_enter.wav",
            KlixSoundEffect.MECH_BACKSPACE to "sfx_mech_backspace.wav",
            KlixSoundEffect.TILE_POP to "sfx_tile_pop.wav",
            KlixSoundEffect.MEMORY_REVEAL to "sfx_memory_reveal.wav",
            KlixSoundEffect.ROUND_CLEAR to "sfx_round_clear.wav"
        )

        assertEquals(KlixSoundEffect.entries.size, expectedNames.size)

        for (effect in KlixSoundEffect.entries) {
            // Also ensure resolveRawRes handles every enum branch cleanly
            assertTrue(KlixSoundPlayer.resolveRawRes(effect) != 0)

            val fileName = expectedNames.getValue(effect)
            val wavFile = File(rawDir, fileName)
            assertTrue("Expected WAV asset $fileName to exist", wavFile.exists())

            val bytes = wavFile.readBytes()
            assertTrue("$fileName must contain standard WAV header", bytes.size > 44)

            val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
            assertEquals("fmt ", String(bytes, 12, 4, Charsets.US_ASCII))

            val audioFormat = buf.getShort(20).toInt()
            val channels = buf.getShort(22).toInt()
            val sampleRate = buf.getInt(24)
            val bitsPerSample = buf.getShort(34).toInt()

            assertEquals("$fileName must be PCM", 1, audioFormat)
            assertEquals("$fileName must be mono", 1, channels)
            assertEquals("$fileName must be 44100 Hz", 44100, sampleRate)
            assertEquals("$fileName must be 16-bit", 16, bitsPerSample)

            // Verify soft headroom (no clipping above -5 dBFS) and smooth zero endpoints
            val sampleCount = (bytes.size - 44) / 2
            assertTrue("$fileName must have audio samples", sampleCount > 500)

            val firstSample = buf.getShort(44).toInt()
            val lastSample = buf.getShort(44 + (sampleCount - 1) * 2).toInt()
            assertEquals("$fileName must start at zero crossing", 0, firstSample)
            assertEquals("$fileName must end at zero crossing", 0, lastSample)

            var maxAbs = 0
            for (i in 0 until sampleCount) {
                val s = abs(buf.getShort(44 + i * 2).toInt())
                if (s > maxAbs) maxAbs = s
            }
            assertTrue("$fileName should have audible signal", maxAbs > 1000)
            // Keep peaks <= ~0.50 full scale (-6 dBFS) so UI SFX stay soothing and never harsh
            assertTrue("$fileName peak $maxAbs should stay soft (<= 16500)", maxAbs <= 16500)
        }
    }
}

