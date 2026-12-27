package com.utilitytrail.app.feature.sidebar.fps

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import com.utilitytrail.app.feature.sidebar.SidebarPermissions
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import javax.inject.Inject
import javax.inject.Singleton

/** Reading frame times ourselves, with a permission the user grants once from a computer. */
enum class DirectStatus {
    NotGranted,

    /** Usage access is missing, which says which app is on screen. */
    NeedsUsageAccess,

    /** Granted, but the system still remembers an earlier refusal. */
    NeedsRestart,
    Ready,
}

/** Reading frame times through the separate Shizuku app. */
enum class ShizukuStatus { NotInstalled, NotRunning, NotAllowed, Ready }

enum class FrameRateSource { Direct, Shizuku }

data class FrameRateSetup(
    val direct: DirectStatus = DirectStatus.NotGranted,
    val shizuku: ShizukuStatus = ShizukuStatus.NotInstalled,
) {
    /** Direct reading comes first: it needs no other app and keeps working after a restart. Null if neither works. */
    val source: FrameRateSource? =
        when {
            direct == DirectStatus.Ready -> FrameRateSource.Direct
            shizuku == ShizukuStatus.Ready -> FrameRateSource.Shizuku
            else -> null
        }
}

/** Follows which of the two optional ways to read the frame rate is available. */
@Singleton
class FrameRateAccess
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val permissions: SidebarPermissions,
    ) {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val mutableSetup = MutableStateFlow(FrameRateSetup())
        val setup: StateFlow<FrameRateSetup> = mutableSetup.asStateFlow()

        init {
            Shizuku.addBinderReceivedListenerSticky(::refresh)
            Shizuku.addBinderDeadListener(::refresh)
            Shizuku.addRequestPermissionResultListener { _, _ -> refresh() }
            refresh()
        }

        /** None of this sends an event when it changes, so call this when a screen comes back. */
        fun refresh() {
            scope.launch { mutableSetup.value = FrameRateSetup(direct = readDirect(), shizuku = readShizuku()) }
        }

        /** Returns false if the user refused Shizuku access for good, so only the Shizuku app can change it. */
        fun requestShizuku(): Boolean =
            try {
                if (Shizuku.shouldShowRequestPermissionRationale()) {
                    false
                } else {
                    Shizuku.requestPermission(0)
                    true
                }
            } catch (_: RuntimeException) {
                refresh() // Shizuku stopped in the meantime.
                false
            }

        /**
         * The system's display service remembers its first answer for each app until the phone restarts. Asking before
         * the permission is granted would lock in a refusal, so always check the permission first.
         */
        private fun readDirect(): DirectStatus =
            when {
                context.checkSelfPermission(Manifest.permission.DUMP) != PackageManager.PERMISSION_GRANTED -> {
                    DirectStatus.NotGranted
                }

                isRefused(runCommand(LIST_SURFACES)) -> {
                    DirectStatus.NeedsRestart
                }

                !permissions.canSeeUsage -> {
                    DirectStatus.NeedsUsageAccess
                }

                else -> {
                    DirectStatus.Ready
                }
            }

        private fun readShizuku(): ShizukuStatus =
            try {
                when {
                    context.packageManager.getLaunchIntentForPackage(SHIZUKU) == null -> ShizukuStatus.NotInstalled
                    !Shizuku.pingBinder() || Shizuku.isPreV11() -> ShizukuStatus.NotRunning
                    Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> ShizukuStatus.NotAllowed
                    else -> ShizukuStatus.Ready
                }
            } catch (_: RuntimeException) {
                ShizukuStatus.NotRunning // It stopped between two of the calls.
            }

        companion object {
            const val SHIZUKU = "moe.shizuku.privileged.api"
        }
    }
