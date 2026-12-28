package com.utilitytrail.app.feature.sidebar.key

import android.content.ComponentName
import android.content.Context
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import android.os.RemoteException
import android.util.Log
import androidx.core.content.edit
import com.utilitytrail.app.BuildConfig
import com.utilitytrail.app.feature.sidebar.fps.FrameRateAccess
import com.utilitytrail.app.feature.sidebar.fps.ShizukuStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/**
 * Nothing's own apps behind the key. Nothing OS passes presses to them even if another app handles them, and its
 * settings can't turn that off, so the only way is to switch the apps off. That takes ADB-level access, from the phone's
 * own wireless debugging or from Shizuku.
 */
@Singleton
class EssentialSpace
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val access: OwnAccess,
        private val shizuku: FrameRateAccess,
    ) {
        /** How each app was set before it was stopped here. */
        private val before = context.getSharedPreferences("essential_space", Context.MODE_PRIVATE)
        private val mutableStopped = MutableStateFlow<Boolean?>(null)

        /** Whether all of them are off. Null until the first [refresh], or if there are none. */
        val isStopped: StateFlow<Boolean?> = mutableStopped.asStateFlow()

        /** Whether [setStopped] works without pairing first. */
        val canChange: Boolean
            get() = access.isPaired.value || shizuku.setup.value.shizuku == ShizukuStatus.Ready

        /** Whether they were stopped from here, so there is something to put back. */
        val stoppedHere: Boolean get() = before.all.isNotEmpty()

        /** They can be switched outside the app, so call this when a screen comes back. */
        fun refresh() {
            val enabled = SpaceCommand.PACKAGES.mapNotNull(::isEnabled)
            mutableStopped.value = if (enabled.isEmpty()) null else enabled.none { it }
        }

        private fun isEnabled(packageName: String): Boolean? =
            try {
                context.packageManager.getApplicationInfo(packageName, 0).enabled
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }

        /** What to run now. Stopping remembers how each app was, and going back restores exactly that. */
        fun commands(stopped: Boolean): List<SpaceCommand> =
            if (stopped) {
                SpaceCommand.PACKAGES.filter { isEnabled(it) == true }.map { app ->
                    before.edit { putInt(app, context.packageManager.getApplicationEnabledSetting(app)) }
                    SpaceCommand(app, SpaceCommand.Change.Stop)
                }
            } else {
                // Without a memory they were stopped elsewhere, such as from a computer.
                SpaceCommand.PACKAGES
                    .filter { isEnabled(it) == false && (!stoppedHere || before.contains(it)) }
                    .map { app ->
                        val setting = before.getInt(app, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
                        val isDefault = setting == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                        SpaceCommand(app, if (isDefault) SpaceCommand.Change.Default else SpaceCommand.Change.Enable)
                    }
            }

        /** One line for a computer with adb. */
        fun computerCommand(stopped: Boolean): String {
            val change = if (stopped) SpaceCommand.Change.Stop else SpaceCommand.Change.Enable
            val commands =
                SpaceCommand.PACKAGES.filter { isEnabled(it) != null }.joinToString("; ") {
                    SpaceCommand(it, change).arguments.joinToString(" ")
                }
            return "adb shell \"$commands\""
        }

        /** Returns whether it worked. Needs [canChange]. */
        suspend fun setStopped(stopped: Boolean): Boolean {
            val commands = commands(stopped)
            withContext(Dispatchers.IO) {
                if (!access.isPaired.value || !access.run(commands)) {
                    withTimeoutOrNull(TIMEOUT_MILLIS) { throughShizuku(commands) }
                }
            }
            return finish(stopped)
        }

        /** Checks the result, and forgets the earlier state once it is back. */
        fun finish(stopped: Boolean): Boolean {
            refresh()
            val isDone = commandsLeft(stopped) == 0
            if (!stopped && isDone) before.edit { clear() }
            return isDone
        }

        private fun commandsLeft(stopped: Boolean): Int =
            if (stopped) SpaceCommand.PACKAGES.count { isEnabled(it) == true } else commands(stopped = false).size

        private suspend fun throughShizuku(commands: List<SpaceCommand>) {
            if (shizuku.setup.value.shizuku != ShizukuStatus.Ready) return
            val service =
                Shizuku
                    .UserServiceArgs(ComponentName(context.packageName, EssentialSpaceService::class.java.name))
                    .tag("key")
                    .processNameSuffix("key")
                    .version(BuildConfig.VERSION_CODE)
                    .debuggable(BuildConfig.DEBUG)
                    .daemon(false)
            var connection: ServiceConnection? = null
            try {
                val binder =
                    suspendCancellableCoroutine { continuation ->
                        val waiting =
                            object : ServiceConnection {
                                override fun onServiceConnected(
                                    name: ComponentName?,
                                    binder: IBinder?,
                                ) {
                                    if (continuation.isActive) continuation.resume(binder)
                                }

                                override fun onServiceDisconnected(name: ComponentName?) = Unit
                            }
                        connection = waiting
                        Shizuku.bindUserService(service, waiting)
                    }
                val remote = IEssentialSpaceService.Stub.asInterface(binder) ?: return
                commands.forEach { remote.change(it.packageName, it.change.ordinal) }
            } catch (error: RemoteException) {
                Log.w(TAG, "Shizuku stopped", error)
            } catch (error: IllegalStateException) {
                Log.w(TAG, "Shizuku isn't running", error)
            } finally {
                try {
                    connection?.let { Shizuku.unbindUserService(service, it, true) }
                } catch (_: RuntimeException) {
                    // Shizuku already stopped, and the service with it.
                }
            }
        }

        private companion object {
            const val TAG = "EssentialSpace"
            const val TIMEOUT_MILLIS = 15_000L
        }
    }
