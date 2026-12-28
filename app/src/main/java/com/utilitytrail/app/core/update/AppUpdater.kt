package com.utilitytrail.app.core.update

import android.content.Context
import android.util.Log
import com.utilitytrail.app.BuildConfig
import com.utilitytrail.app.core.data.SettingsRepository
import com.utilitytrail.app.core.di.ApplicationScope
import com.utilitytrail.app.core.model.UpdateMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

sealed interface UpdateState {
    data object Idle : UpdateState

    data object Checking : UpdateState

    data object UpToDate : UpdateState

    data class Available(
        val release: Release,
    ) : UpdateState

    data class Downloading(
        val release: Release,
        val bytes: Long,
    ) : UpdateState

    /** Downloaded and verified. */
    data class Ready(
        val release: Release,
    ) : UpdateState

    /** Android is asking the user to confirm. */
    data class Installing(
        val release: Release,
    ) : UpdateState

    /** [release] is null if the check itself failed. */
    data class Failed(
        val problem: UpdateProblem,
        val release: Release? = null,
    ) : UpdateState
}

enum class UpdateProblem { Offline, NoRelease, Damaged, NotInstalled }

/** Finds, downloads and installs new versions. It keeps working while the user looks at another screen. */
@Singleton
class AppUpdater
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        @param:ApplicationScope private val scope: CoroutineScope,
        private val source: ReleaseSource,
        private val installer: UpdateInstaller,
        private val settings: SettingsRepository,
    ) {
        private val mutableState = MutableStateFlow<UpdateState>(UpdateState.Idle)
        val state: StateFlow<UpdateState> = mutableState.asStateFlow()

        val newerVersion: Flow<String?> = settings.newerVersion

        val canInstall: Boolean get() = installer.isAllowed

        private var job: Job? = null
        private val apk get() = File(context.cacheDir, "update.apk")

        /** Checks once a day, only if the user turned that on. Stays quiet if it fails. */
        fun checkIfDue(now: Long = System.currentTimeMillis()) {
            scope.launch {
                val stored = settings.settings.first()
                if (stored.updateMode != UpdateMode.Daily || now - stored.lastUpdateCheck < DAY_MILLIS) return@launch
                if (mutableState.value == UpdateState.Idle) check(quiet = true)
            }
        }

        fun check(quiet: Boolean = false) {
            if (job?.isActive == true) return
            job =
                scope.launch {
                    if (isOffline()) return@launch
                    mutableState.value = UpdateState.Checking
                    mutableState.value =
                        try {
                            val release = source.latest()
                            if (release != null) settings.setUpdateChecked(System.currentTimeMillis(), release.version)
                            when {
                                release == null -> UpdateState.Failed(UpdateProblem.NoRelease)
                                release.version.isNewerThan(BuildConfig.VERSION_NAME) -> UpdateState.Available(release)
                                else -> UpdateState.UpToDate
                            }
                        } catch (error: IOException) {
                            ensureActive()
                            Log.w(TAG, "Check failed", error)
                            if (quiet) UpdateState.Idle else UpdateState.Failed(UpdateProblem.Offline)
                        } catch (error: SerializationException) {
                            Log.w(TAG, "Unexpected answer", error)
                            if (quiet) UpdateState.Idle else UpdateState.Failed(UpdateProblem.NoRelease)
                        }
                }
        }

        /** Downloads the release and goes on to install it if the user already allowed that. */
        fun download(release: Release) {
            if (job?.isActive == true) return
            job =
                scope.launch {
                    if (isOffline()) return@launch
                    mutableState.value = UpdateState.Downloading(release, bytes = 0)
                    try {
                        source.download(release, apk) { bytes ->
                            // Leaves the state alone once the download was canceled.
                            mutableState.update { if (it is UpdateState.Downloading) it.copy(bytes = bytes) else it }
                        }
                    } catch (error: IOException) {
                        ensureActive()
                        Log.w(TAG, "Download failed", error)
                        apk.delete()
                        mutableState.value = UpdateState.Failed(UpdateProblem.Offline, release)
                        return@launch
                    }
                    if (apk.sha256() != release.sha256 || !installer.isThisApp(apk)) {
                        apk.delete()
                        mutableState.value = UpdateState.Failed(UpdateProblem.Damaged, release)
                        return@launch
                    }
                    mutableState.value = UpdateState.Ready(release)
                    if (installer.isAllowed) commit(release)
                }
        }

        private suspend fun isOffline() = settings.settings.first().updateMode == UpdateMode.Offline

        /** Stops anything that is online right now, for when the user no longer wants that. */
        fun goOffline() {
            job?.cancel()
            job = null
            apk.delete()
            mutableState.value = UpdateState.Idle
        }

        fun cancelDownload() {
            val current = mutableState.value as? UpdateState.Downloading ?: return
            job?.cancel()
            job = null
            apk.delete()
            mutableState.value = UpdateState.Available(current.release)
        }

        fun install() {
            val release = (mutableState.value as? UpdateState.Ready)?.release ?: return
            if (!installer.isAllowed || job?.isActive == true) return
            job = scope.launch { commit(release) }
        }

        internal fun onNotInstalled(canceled: Boolean) {
            val release = (mutableState.value as? UpdateState.Installing)?.release ?: return
            mutableState.value =
                if (canceled) UpdateState.Ready(release) else UpdateState.Failed(UpdateProblem.NotInstalled, release)
        }

        private fun commit(release: Release) {
            mutableState.value = UpdateState.Installing(release)
            try {
                installer.install(apk)
            } catch (error: IOException) {
                Log.w(TAG, "Install failed", error)
                mutableState.value = UpdateState.Failed(UpdateProblem.NotInstalled, release)
            }
        }

        private companion object {
            const val TAG = "Update"
            const val DAY_MILLIS = 24 * 60 * 60 * 1000L
        }
    }

/** The newer version found by the last check, or null. Survives closing the app. */
val SettingsRepository.newerVersion: Flow<String?>
    get() = settings.map { stored -> stored.latestVersion?.takeIf { it.isNewerThan(BuildConfig.VERSION_NAME) } }

private fun File.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    inputStream().use { input ->
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            digest.update(buffer, 0, count)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
