package com.utilitytrail.app.feature.sidebar.controls

import android.content.Context
import android.media.AudioManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment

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
        controls.setBrightness(0.3f)
        controls.setKeepAwake(true)
        controls.setRotationLocked(true)
        controls.setTimer(true)

        controls.reset()

        val state = controls.state.value
        assertThat(audio.isStreamMute(AudioManager.STREAM_MUSIC)).isFalse()
        assertThat(state.brightness).isNull()
        assertThat(state.keepAwake).isFalse()
        assertThat(state.rotationLocked).isFalse()
        assertThat(state.timerStartedAt).isNull()
    }

    @Test
    fun `leaves a mute from outside the app alone`() {
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, 0)

        controls.reset()

        assertThat(audio.isStreamMute(AudioManager.STREAM_MUSIC)).isTrue()
    }
}
