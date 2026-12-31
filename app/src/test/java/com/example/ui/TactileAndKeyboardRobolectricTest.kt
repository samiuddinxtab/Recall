package com.example.ui

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent as AndroidKeyEvent
import android.view.View
import androidx.compose.ui.input.key.KeyEvent
import androidx.test.core.app.ApplicationProvider
import com.example.domain.NumberFormatter
import com.example.ui.components.HardwareShortcut
import com.example.ui.components.SoundOutputStatus
import com.example.ui.components.TactileEffect
import com.example.ui.components.TactileFeedbackBackend
import com.example.ui.components.TactileFeedbackController
import com.example.ui.components.mapHardwareKeyEvent
import com.example.ui.components.mapHardwareShortcut
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TactileAndKeyboardRobolectricTest {

    private class FakeTactileBackend(
        var vibratorPresent: Boolean = true,
        var status: SoundOutputStatus = SoundOutputStatus.READY
    ) : TactileFeedbackBackend {
        val vibratedEffects = mutableListOf<TactileEffect>()
        val playedAccents = mutableListOf<Boolean>()
        var released = false

        override fun hasVibrator(): Boolean = vibratorPresent

        override fun vibrate(effect: TactileEffect, fallbackView: View?) {
            vibratedEffects.add(effect)
        }

        override fun playSound(accent: Boolean) {
            playedAccents.add(accent)
        }

        override fun soundStatus(): SoundOutputStatus = status

        override fun release() {
            released = true
        }
    }

    @Test
    fun tactileController_dispatchesOnlyWhenEnabledAndForwardsStatusAndRelease() {
        val backend = FakeTactileBackend(status = SoundOutputStatus.MEDIA_VOLUME_ZERO)
        val controller = TactileFeedbackController(backend)

        controller.triggerKey(
            hapticsEnabled = false,
            soundEnabled = false,
            effect = TactileEffect.CLICK,
            accentSound = true
        )
        assertEquals(emptyList<TactileEffect>(), backend.vibratedEffects)
        assertEquals(emptyList<Boolean>(), backend.playedAccents)

        controller.triggerKey(
            hapticsEnabled = true,
            soundEnabled = true,
            effect = TactileEffect.HEAVY_CLICK,
            accentSound = true
        )
        assertEquals(listOf(TactileEffect.HEAVY_CLICK), backend.vibratedEffects)
        assertEquals(listOf(true), backend.playedAccents)
        assertEquals(SoundOutputStatus.MEDIA_VOLUME_ZERO, controller.soundStatus())

        controller.release()
        assertEquals(true, backend.released)
    }

    @Test
    fun androidTactileController_reportsRingerAndMediaVolumeStatusAccurately() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val controller = TactileFeedbackController(context)
        try {
            audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
            assertEquals(SoundOutputStatus.RINGER_SILENT_OR_VIBRATE, controller.soundStatus())

            audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
            assertEquals(SoundOutputStatus.RINGER_SILENT_OR_VIBRATE, controller.soundStatus())

            audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
            assertEquals(SoundOutputStatus.MEDIA_VOLUME_ZERO, controller.soundStatus())

            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, 5, 0)
            assertEquals(SoundOutputStatus.READY, controller.soundStatus())
        } finally {
            controller.release()
        }
    }

    @Test
    fun hardwareKeyboard_shiftEqualsMapsToPlusAndPlainEqualsMapsToEquals() {
        val shiftPlusEvent = KeyEvent(
            AndroidKeyEvent(
                0L,
                0L,
                AndroidKeyEvent.ACTION_DOWN,
                AndroidKeyEvent.KEYCODE_EQUALS,
                0,
                AndroidKeyEvent.META_SHIFT_ON
            )
        )
        assertEquals(
            CalculatorAction.Operator(NumberFormatter.CHAR_PLUS),
            mapHardwareKeyEvent(shiftPlusEvent)
        )

        val plainEqualsEvent = KeyEvent(
            AndroidKeyEvent(
                0L,
                0L,
                AndroidKeyEvent.ACTION_DOWN,
                AndroidKeyEvent.KEYCODE_EQUALS,
                0,
                0
            )
        )
        assertEquals(CalculatorAction.Equals, mapHardwareKeyEvent(plainEqualsEvent))

        val numpadEqualsEvent = KeyEvent(
            AndroidKeyEvent(
                0L,
                0L,
                AndroidKeyEvent.ACTION_DOWN,
                AndroidKeyEvent.KEYCODE_NUMPAD_EQUALS,
                0,
                0
            )
        )
        assertEquals(CalculatorAction.Equals, mapHardwareKeyEvent(numpadEqualsEvent))

        val numpadCommaEvent = KeyEvent(
            AndroidKeyEvent(
                0L,
                0L,
                AndroidKeyEvent.ACTION_DOWN,
                AndroidKeyEvent.KEYCODE_NUMPAD_COMMA,
                0,
                0
            )
        )
        assertEquals(CalculatorAction.Decimal, mapHardwareKeyEvent(numpadCommaEvent))

        val openParenEvent = KeyEvent(
            AndroidKeyEvent(
                0L,
                0L,
                AndroidKeyEvent.ACTION_DOWN,
                AndroidKeyEvent.KEYCODE_9,
                0,
                AndroidKeyEvent.META_SHIFT_ON
            )
        )
        assertEquals(CalculatorAction.Parenthesis, mapHardwareKeyEvent(openParenEvent))

        val closeParenEvent = KeyEvent(
            AndroidKeyEvent(
                0L,
                0L,
                AndroidKeyEvent.ACTION_DOWN,
                AndroidKeyEvent.KEYCODE_0,
                0,
                AndroidKeyEvent.META_SHIFT_ON
            )
        )
        assertEquals(CalculatorAction.Parenthesis, mapHardwareKeyEvent(closeParenEvent))
    }

    @Test
    fun hardwareKeyboard_ctrlShortcutsMapToCopyAndPasteAndSkipRegularHandler() {
        val ctrlC = KeyEvent(
            AndroidKeyEvent(
                0L,
                0L,
                AndroidKeyEvent.ACTION_DOWN,
                AndroidKeyEvent.KEYCODE_C,
                0,
                AndroidKeyEvent.META_CTRL_ON
            )
        )
        val ctrlV = KeyEvent(
            AndroidKeyEvent(
                0L,
                0L,
                AndroidKeyEvent.ACTION_DOWN,
                AndroidKeyEvent.KEYCODE_V,
                0,
                AndroidKeyEvent.META_CTRL_ON
            )
        )
        val keyUpCtrlC = KeyEvent(
            AndroidKeyEvent(
                0L,
                0L,
                AndroidKeyEvent.ACTION_UP,
                AndroidKeyEvent.KEYCODE_C,
                0,
                AndroidKeyEvent.META_CTRL_ON
            )
        )

        assertEquals(HardwareShortcut.COPY, mapHardwareShortcut(ctrlC))
        assertEquals(HardwareShortcut.PASTE, mapHardwareShortcut(ctrlV))
        assertNull(mapHardwareShortcut(keyUpCtrlC))
        assertNull(mapHardwareKeyEvent(ctrlC))
        assertNull(mapHardwareKeyEvent(ctrlV))
    }
}
