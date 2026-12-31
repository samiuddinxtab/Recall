package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.R

/**
 * Distinct tactile intensities mapped to calculator interactions.
 */
enum class TactileEffect {
    TICK,
    CLICK,
    HEAVY_CLICK,
    BOUNDARY
}

/**
 * Reports whether bundled key-press audio can currently be heard.
 */
enum class SoundOutputStatus {
    READY,
    RINGER_SILENT_OR_VIBRATE,
    MEDIA_VOLUME_ZERO
}

/**
 * Abstraction for hardware vibration and low-latency sound playback so unit/Robolectric tests
 * can verify dispatch behavior deterministically without native audio hardware.
 */
interface TactileFeedbackBackend {
    fun hasVibrator(): Boolean
    fun vibrate(effect: TactileEffect, fallbackView: View?)
    fun playSound(accent: Boolean)
    fun soundStatus(): SoundOutputStatus
    fun release()
}

/**
 * Lifecycle-scoped controller delivering crisp hardware haptics and bundled low-latency
 * key-press sounds even when Android's global "Touch feedback" or "Touch sounds" toggles
 * are turned off—while still respecting device ringer mode (Silent/Vibrate) for audio.
 */
open class TactileFeedbackController(
    private val backend: TactileFeedbackBackend
) {
    constructor(context: Context) : this(AndroidTactileFeedbackBackend(context.applicationContext))

    fun performHaptic(
        enabled: Boolean,
        effect: TactileEffect = TactileEffect.TICK,
        fallbackView: View? = null
    ) {
        if (!enabled) return
        backend.vibrate(effect, fallbackView)
    }

    fun playSound(
        enabled: Boolean,
        accent: Boolean = false
    ) {
        if (!enabled) return
        backend.playSound(accent)
    }

    fun triggerKey(
        hapticsEnabled: Boolean,
        soundEnabled: Boolean,
        effect: TactileEffect = TactileEffect.TICK,
        accentSound: Boolean = false,
        fallbackView: View? = null
    ) {
        performHaptic(hapticsEnabled, effect, fallbackView)
        playSound(soundEnabled, accentSound)
    }

    fun soundStatus(): SoundOutputStatus = backend.soundStatus()

    fun release() = backend.release()
}

val LocalTactileFeedback = staticCompositionLocalOf<TactileFeedbackController?> { null }

private class AndroidTactileFeedbackBackend(
    appContext: Context
) : TactileFeedbackBackend {

    private val vibrator: Vibrator? = resolveVibrator(appContext)
    private val audioManager: AudioManager? =
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val soundPool: SoundPool?
    private val tapSoundId: Int
    private val accentSoundId: Int
    private val loadedSampleIds = HashSet<Int>(2)

    init {
        val pool = runCatching {
            val attrs = AudioAttributes.Builder()
                // USAGE_GAME routes through media/game audio so muted system "Touch sounds"
                // never silence the user's explicit in-app key sound toggle.
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            SoundPool.Builder()
                .setMaxStreams(4)
                .setAudioAttributes(attrs)
                .build()
        }.getOrNull()

        pool?.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                synchronized(loadedSampleIds) {
                    loadedSampleIds.add(sampleId)
                }
            }
        }

        soundPool = pool
        tapSoundId = runCatching { pool?.load(appContext, R.raw.sfx_key_tap, 1) ?: 0 }.getOrDefault(0)
        accentSoundId = runCatching { pool?.load(appContext, R.raw.sfx_key_accent, 1) ?: 0 }.getOrDefault(0)
    }

    override fun hasVibrator(): Boolean = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)

    override fun vibrate(effect: TactileEffect, fallbackView: View?) {
        val vib = vibrator
        if (vib == null || !hasVibrator()) {
            fallbackView?.performHapticFeedback(fallbackConstantFor(effect))
            return
        }

        val vibrationEffect = createVibrationEffect(effect)
        val dispatched = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // USAGE_HARDWARE_FEEDBACK avoids suppression by the generic system UI touch
                // toggle while remaining distinct from alarm-priority vibrations.
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_HARDWARE_FEEDBACK)
                    .build()
                vib.vibrate(vibrationEffect, attrs)
            } else {
                vib.vibrate(vibrationEffect)
            }
            true
        }.getOrDefault(false)

        if (!dispatched) {
            fallbackView?.performHapticFeedback(fallbackConstantFor(effect))
        }
    }

    override fun playSound(accent: Boolean) {
        if (soundStatus() != SoundOutputStatus.READY) return
        val pool = soundPool ?: return
        val sampleId = if (accent) accentSoundId else tapSoundId
        if (sampleId == 0) return
        val isLoaded = synchronized(loadedSampleIds) { sampleId in loadedSampleIds }
        if (!isLoaded) return
        val volume = if (accent) ACCENT_VOLUME else TAP_VOLUME
        runCatching {
            pool.play(sampleId, volume, volume, 1, 0, 1.0f)
        }
    }

    override fun soundStatus(): SoundOutputStatus {
        val manager = audioManager ?: return SoundOutputStatus.READY
        val ringerMode = runCatching { manager.ringerMode }.getOrDefault(AudioManager.RINGER_MODE_NORMAL)
        if (ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            return SoundOutputStatus.RINGER_SILENT_OR_VIBRATE
        }
        val mediaVol = runCatching { manager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(1)
        if (mediaVol <= 0) {
            return SoundOutputStatus.MEDIA_VOLUME_ZERO
        }
        return SoundOutputStatus.READY
    }

    override fun release() {
        synchronized(loadedSampleIds) {
            loadedSampleIds.clear()
        }
        runCatching { soundPool?.release() }
    }

    private fun createVibrationEffect(effect: TactileEffect): VibrationEffect {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val predefined = when (effect) {
                TactileEffect.TICK, TactileEffect.BOUNDARY -> VibrationEffect.EFFECT_TICK
                TactileEffect.CLICK -> VibrationEffect.EFFECT_CLICK
                TactileEffect.HEAVY_CLICK -> VibrationEffect.EFFECT_HEAVY_CLICK
            }
            VibrationEffect.createPredefined(predefined)
        } else {
            val (durationMs, amplitude) = when (effect) {
                TactileEffect.TICK -> 12L to 145
                TactileEffect.BOUNDARY -> 10L to 115
                TactileEffect.CLICK -> 18L to 185
                TactileEffect.HEAVY_CLICK -> 28L to 225
            }
            VibrationEffect.createOneShot(durationMs, amplitude)
        }
    }

    private fun fallbackConstantFor(effect: TactileEffect): Int = when (effect) {
        TactileEffect.TICK -> HapticFeedbackConstants.KEYBOARD_TAP
        TactileEffect.BOUNDARY -> HapticFeedbackConstants.CLOCK_TICK
        TactileEffect.CLICK -> HapticFeedbackConstants.VIRTUAL_KEY
        TactileEffect.HEAVY_CLICK -> HapticFeedbackConstants.LONG_PRESS
    }

    private fun resolveVibrator(context: Context): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private companion object {
        const val TAP_VOLUME = 0.50f
        const val ACCENT_VOLUME = 0.62f
    }
}
