package com.utilitytrail.app.feature.sidebar.controls

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.KeyEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

data class ControlsState(
    /** Media volume from 0 to 1. */
    val volume: Float = 0f,
    val muted: Boolean = false,
    /** The phone's own brightness as a slider position from 0 to 1. */
    val brightness: Float = 0f,
    val autoBrightness: Boolean = false,
    /** Android lets the user decide which apps may change the brightness. */
    val canSetBrightness: Boolean = false,
    val keepAwake: Boolean = false,
    /** Keeps the screen the way it is turned now. */
    val rotationLocked: Boolean = false,
    /** In elapsed realtime, or null while the timer is off. */
    val timerStartedAt: Long? = null,
    val doNotDisturb: Boolean = false,
    val flashlight: Boolean = false,
    val hasFlashlight: Boolean = false,
)

/**
 * The quick controls. Keep-awake and rotation lock only apply while the sidebar is on screen, so they are carried out by
 * its window. Brightness is the phone's own setting: a window that sets it would lock the system's slider.
 */
@Singleton
class DeviceControls
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        private val audio = context.getSystemService(AudioManager::class.java)
        private val notifications = context.getSystemService(NotificationManager::class.java)
        private val cameras = context.getSystemService(CameraManager::class.java)
        private val flashCamera: String? = findFlashCamera()
        private var turnedOnDoNotDisturb = false
        private var turnedOnMute = false

        private val mutableState = MutableStateFlow(ControlsState(hasFlashlight = flashCamera != null))
        val state: StateFlow<ControlsState> = mutableState.asStateFlow()

        private val brightnessObserver =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) = readBrightness()
            }

        /** Follows the system's brightness slider. Only needed while the panel shows its own. */
        fun followBrightness(on: Boolean) {
            val resolver = context.contentResolver
            resolver.unregisterContentObserver(brightnessObserver)
            if (!on) return
            listOf(Settings.System.SCREEN_BRIGHTNESS, Settings.System.SCREEN_BRIGHTNESS_MODE).forEach {
                resolver.registerContentObserver(Settings.System.getUriFor(it), false, brightnessObserver)
            }
            readBrightness()
        }

        private fun readBrightness() {
            val resolver = context.contentResolver
            val stored = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, 0)
            val mode =
                Settings.System.getInt(
                    resolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                )
            mutableState.update {
                it.copy(
                    // The stored value is coarser than the slider, so keep the exact position if it still fits.
                    brightness =
                        it.brightness.takeIf { shown -> BrightnessScale.toStored(shown) == stored }
                            ?: BrightnessScale.toSlider(stored),
                    autoBrightness = mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC,
                    canSetBrightness = Settings.System.canWrite(context),
                )
            }
        }

        /** Volume, brightness and Do Not Disturb can change outside the app. */
        fun refresh() {
            readBrightness()
            val maximum = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            mutableState.update {
                it.copy(
                    volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maximum,
                    muted = isSilent,
                    doNotDisturb =
                        notifications.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL,
                )
            }
        }

        /** At zero nothing can be heard either, so it counts as muted. */
        private val isSilent: Boolean
            get() =
                audio.isStreamMute(AudioManager.STREAM_MUSIC) || audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0

        fun setVolume(volume: Float) {
            val maximum = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val target = (volume * maximum).roundToInt()
            try {
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            } catch (error: SecurityException) {
                Log.w(TAG, "Volume is locked by Do Not Disturb", error)
                return
            }
            // Android can ignore the request without an error. Only show the new volume if it was applied.
            if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) == target) {
                mutableState.update { it.copy(volume = volume, muted = isSilent) }
            } else {
                refresh()
            }
        }

        /** Silences games and media and keeps the volume for later. */
        fun setMuted(on: Boolean) {
            val change = if (on) AudioManager.ADJUST_MUTE else AudioManager.ADJUST_UNMUTE
            try {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, change, 0)
                // Without a volume to go back to, use the lowest audible one.
                if (!on && isSilent) audio.setStreamVolume(AudioManager.STREAM_MUSIC, 1, 0)
            } catch (error: SecurityException) {
                Log.w(TAG, "Volume is locked by Do Not Disturb", error)
                return
            }
            turnedOnMute = on
            refresh()
        }

        /** Reaches whichever app played media last, the same way headset buttons do. */
        fun sendMediaKey(keyCode: Int) {
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        }

        fun setTimer(on: Boolean) =
            mutableState.update { it.copy(timerStartedAt = if (on) SystemClock.elapsedRealtime() else null) }

        val hasNetworkPanel: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

        /** Apps can't switch Wi-Fi or mobile data themselves, so this opens the system's own small panel. */
        fun openNetworkPanel() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
            context.startActivity(
                Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }

        /** Moves the phone's own brightness, the same as the system's slider. That also works in automatic mode. */
        fun setBrightness(brightness: Float) {
            if (writeSetting(Settings.System.SCREEN_BRIGHTNESS, BrightnessScale.toStored(brightness))) {
                mutableState.update { it.copy(brightness = brightness) }
            }
        }

        fun setAutoBrightness(on: Boolean) {
            val mode =
                if (on) {
                    Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                } else {
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                }
            if (writeSetting(Settings.System.SCREEN_BRIGHTNESS_MODE, mode)) {
                mutableState.update { it.copy(autoBrightness = on) }
            }
        }

        private fun writeSetting(
            name: String,
            value: Int,
        ): Boolean {
            if (!Settings.System.canWrite(context)) {
                mutableState.update { it.copy(canSetBrightness = false) }
                return false
            }
            return Settings.System.putInt(context.contentResolver, name, value)
        }

        /** Opens the system screen where the user can allow this app to change the brightness. */
        fun requestBrightnessAccess() {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }

        fun setKeepAwake(on: Boolean) = mutableState.update { it.copy(keepAwake = on) }

        fun setRotationLocked(on: Boolean) = mutableState.update { it.copy(rotationLocked = on) }

        /** Opens the system's access screen the first time, because the user has to allow this one. */
        fun setDoNotDisturb(on: Boolean) {
            if (!notifications.isNotificationPolicyAccessGranted) {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                return
            }
            notifications.setInterruptionFilter(
                if (on) {
                    NotificationManager.INTERRUPTION_FILTER_PRIORITY
                } else {
                    NotificationManager.INTERRUPTION_FILTER_ALL
                },
            )
            turnedOnDoNotDisturb = on
            mutableState.update { it.copy(doNotDisturb = on) }
        }

        fun setFlashlight(on: Boolean) {
            val camera = flashCamera ?: return
            try {
                cameras.setTorchMode(camera, on)
                mutableState.update { it.copy(flashlight = on) }
            } catch (error: CameraAccessException) {
                Log.w(TAG, "Flashlight is in use", error)
            }
        }

        /** Undoes what the user turned on here for the game. Volume and brightness stay, like with the system's sliders. */
        fun reset() {
            if (turnedOnDoNotDisturb) setDoNotDisturb(false)
            if (turnedOnMute) setMuted(false)
            if (mutableState.value.flashlight) setFlashlight(false)
            mutableState.update {
                it.copy(keepAwake = false, rotationLocked = false, timerStartedAt = null)
            }
        }

        private fun findFlashCamera(): String? =
            try {
                cameras.cameraIdList.firstOrNull {
                    cameras.getCameraCharacteristics(it)[CameraCharacteristics.FLASH_INFO_AVAILABLE] == true
                }
            } catch (_: CameraAccessException) {
                null
            }

        private companion object {
            const val TAG = "DeviceControls"
        }
    }
