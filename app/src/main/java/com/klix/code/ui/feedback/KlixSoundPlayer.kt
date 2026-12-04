package com.klix.code.ui.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import com.klix.code.R
import java.util.concurrent.ConcurrentHashMap

internal interface SoundPlaybackSink {
    fun preload(context: Context)
    fun play(context: Context, effect: KlixSoundEffect, gain: Float, pitchRate: Float)
    fun release()
}

internal class KlixSoundPlayer : SoundPlaybackSink {
    private val lock = Any()
    @Volatile
    private var soundPool: SoundPool? = null
    private val soundIds = ConcurrentHashMap<KlixSoundEffect, Int>()
    private val loadedIds = ConcurrentHashMap<Int, Boolean>()
    private val pendingPlays = ConcurrentHashMap<Int, PendingPlay>()

    private data class PendingPlay(
        val gain: Float,
        val pitchRate: Float
    )

    override fun preload(context: Context) {
        val appContext = context.applicationContext ?: context
        ensureInitialized(appContext)
    }

    override fun play(context: Context, effect: KlixSoundEffect, gain: Float, pitchRate: Float) {
        if (gain <= 0.001f) return
        val appContext = context.applicationContext ?: context
        if (!isOutputAllowed(appContext)) return

        val pool = ensureInitialized(appContext) ?: return
        val soundId = soundIds[effect] ?: return

        if (loadedIds[soundId] == true) {
            try {
                pool.play(soundId, gain, gain, 1, 0, pitchRate.coerceIn(0.5f, 2.0f))
            } catch (_: Throwable) {
            }
        } else {
            pendingPlays[soundId] = PendingPlay(gain, pitchRate.coerceIn(0.5f, 2.0f))
        }
    }

    override fun release() {
        synchronized(lock) {
            try {
                soundPool?.release()
            } catch (_: Throwable) {
            }
            soundPool = null
            soundIds.clear()
            loadedIds.clear()
            pendingPlays.clear()
        }
    }

    private fun ensureInitialized(context: Context): SoundPool? {
        soundPool?.let { return it }
        return synchronized(lock) {
            soundPool?.let { return@synchronized it }
            try {
                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()

                val pool = SoundPool.Builder()
                    .setMaxStreams(8)
                    .setAudioAttributes(attributes)
                    .build()

                pool.setOnLoadCompleteListener { sp, sampleId, status ->
                    if (status == 0) {
                        loadedIds[sampleId] = true
                        pendingPlays.remove(sampleId)?.let { pending ->
                            try {
                                sp.play(
                                    sampleId,
                                    pending.gain,
                                    pending.gain,
                                    1,
                                    0,
                                    pending.pitchRate
                                )
                            } catch (_: Throwable) {
                            }
                        }
                    }
                }

                KlixSoundEffect.entries.forEach { effect ->
                    val id = pool.load(context, resolveRawRes(effect), 1)
                    if (id > 0) {
                        soundIds[effect] = id
                    }
                }

                soundPool = pool
                pool
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun isOutputAllowed(context: Context): Boolean {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return true
            if (audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
                return true
            }
            // In Silent or Vibrate mode, stay silent on speaker but allow private headphone playback
            val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            outputs.any { device ->
                when (device.type) {
                    AudioDeviceInfo.TYPE_WIRED_HEADSET,
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_USB_HEADSET -> true
                    else -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        device.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                }
            }
        } catch (_: Throwable) {
            true
        }
    }

    companion object {
        fun resolveRawRes(effect: KlixSoundEffect): Int = when (effect) {
            KlixSoundEffect.SOFT_TAP -> R.raw.sfx_soft_tap
            KlixSoundEffect.KEY_TICK -> R.raw.sfx_key_tick
            KlixSoundEffect.NAV_SWITCH -> R.raw.sfx_nav_switch
            KlixSoundEffect.SHEET_OPEN -> R.raw.sfx_sheet_open
            KlixSoundEffect.SHEET_CLOSE -> R.raw.sfx_sheet_close
            KlixSoundEffect.TOGGLE_ON -> R.raw.sfx_toggle_on
            KlixSoundEffect.TOGGLE_OFF -> R.raw.sfx_toggle_off
            KlixSoundEffect.SUCCESS_CHIME -> R.raw.sfx_success_chime
            KlixSoundEffect.CELEBRATION -> R.raw.sfx_celebration
            KlixSoundEffect.GENTLE_ERROR -> R.raw.sfx_gentle_error
            KlixSoundEffect.AGENT_SEND -> R.raw.sfx_agent_send
            KlixSoundEffect.AGENT_REPLY -> R.raw.sfx_agent_reply
            KlixSoundEffect.COUNTDOWN_TICK -> R.raw.sfx_countdown_tick
            KlixSoundEffect.ARENA_GO -> R.raw.sfx_arena_go
            KlixSoundEffect.MECH_KEY -> R.raw.sfx_mech_key
            KlixSoundEffect.MECH_SPACE -> R.raw.sfx_mech_space
            KlixSoundEffect.MECH_ENTER -> R.raw.sfx_mech_enter
            KlixSoundEffect.MECH_BACKSPACE -> R.raw.sfx_mech_backspace
            KlixSoundEffect.TILE_POP -> R.raw.sfx_tile_pop
            KlixSoundEffect.MEMORY_REVEAL -> R.raw.sfx_memory_reveal
            KlixSoundEffect.ROUND_CLEAR -> R.raw.sfx_round_clear
        }
    }
}

