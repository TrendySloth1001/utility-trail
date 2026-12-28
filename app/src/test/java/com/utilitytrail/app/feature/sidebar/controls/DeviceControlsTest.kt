package com.utilitytrail.app.feature.sidebar.controls

import android.content.Context
import android.media.AudioManager
import android.os.Looper
import android.provider.Settings
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class DeviceControlsTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val audio = context.getSystemService(AudioManager::class.java)
    private val controls = DeviceControls(context)

    @Test
    fun `mutes and unmutes media`() {
        controls.setMuted(true)
        assertThat(audio.isStreamMute(AudioManager.STREAM_MUSIC)).isTrue()
        assertThat(controls.state.value.muted).isTrue()

        controls.setMuted(false)
        assertThat(audio.isStreamMute(AudioManager.STREAM_MUSIC)).isFalse()
        assertThat(controls.state.value.muted).isFalse()
    }

    @Test
    fun `unmuting works when the volume was already at zero`() {
        controls.setVolume(0f)
        assertThat(controls.state.value.muted).isTrue()

        controls.setMuted(false)

        assertThat(audio.getStreamVolume(AudioManager.STREAM_MUSIC)).isGreaterThan(0)
        assertThat(controls.state.value.muted).isFalse()
    }

    @Test
    fun `sets the media volume`() {
        controls.setVolume(1f)

        assertThat(audio.getStreamVolume(AudioManager.STREAM_MUSIC))
            .isEqualTo(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC))
    }

    @Test
    fun `leaving the game undoes everything`() {
        controls.setMuted(true)
        controls.setKeepAwake(true)
        controls.setRotationLocked(true)
        controls.setTimer(true)

        controls.reset()

        val state = controls.state.value
        assertThat(audio.isStreamMute(AudioManager.STREAM_MUSIC)).isFalse()
        assertThat(state.keepAwake).isFalse()
        assertThat(state.rotationLocked).isFalse()
        assertThat(state.timerStartedAt).isNull()
    }

    @Test
    fun `changes the phone's own brightness`() {
        context.allowBrightness(true)

        controls.setBrightness(0.5f)
        controls.setAutoBrightness(true)

        assertThat(stored(Settings.System.SCREEN_BRIGHTNESS)).isEqualTo(BrightnessScale.toStored(0.5f))
        assertThat(stored(Settings.System.SCREEN_BRIGHTNESS_MODE)).isEqualTo(1)
        assertThat(controls.state.value.brightness).isEqualTo(0.5f)
        assertThat(controls.state.value.autoBrightness).isTrue()
    }

    @Test
    fun `follows the system's brightness slider while the panel is open`() {
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 20)
        controls.followBrightness(true)
        assertThat(controls.state.value.brightness).isEqualTo(BrightnessScale.toSlider(20))

        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 255)
        shadowOf(Looper.getMainLooper()).idle()
        assertThat(controls.state.value.brightness).isWithin(0.001f).of(1f)

        controls.followBrightness(false)
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 20)
        shadowOf(Looper.getMainLooper()).idle()
        assertThat(controls.state.value.brightness).isWithin(0.001f).of(1f)
    }

    @Test
    fun `leaves brightness alone without access`() {
        context.allowBrightness(false)
        Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 20)

        controls.setBrightness(1f)

        assertThat(stored(Settings.System.SCREEN_BRIGHTNESS)).isEqualTo(20)
        assertThat(controls.state.value.canSetBrightness).isFalse()
    }

    @Test
    fun `brightness survives the trip to the slider and back`() {
        for (stored in 1..255) assertThat(BrightnessScale.toStored(BrightnessScale.toSlider(stored))).isEqualTo(stored)
    }

    private fun stored(name: String) = Settings.System.getInt(context.contentResolver, name, -1)

    @Test
    fun `leaves a mute from outside the app alone`() {
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)

        controls.reset()

        assertThat(audio.isStreamMute(AudioManager.STREAM_MUSIC)).isTrue()
    }
}
