package com.utilitytrail.app.core.update

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import androidx.core.content.IntentCompat
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject

interface UpdateInstaller {
    /** Whether the user allowed this app to install updates. */
    val isAllowed: Boolean

    /** Whether [apk] is this same app, so it would replace it. */
    fun isThisApp(apk: File): Boolean

    /** Hands [apk] to Android, which asks the user. Android also refuses it if it isn't signed with the same key. */
    @Throws(IOException::class)
    fun install(apk: File)
}

class SystemUpdateInstaller
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : UpdateInstaller {
        override val isAllowed: Boolean get() = context.packageManager.canRequestPackageInstalls()

        override fun isThisApp(apk: File): Boolean =
            context.packageManager.getPackageArchiveInfo(apk.path, 0)?.packageName == context.packageName

        override fun install(apk: File) {
            val installer = context.packageManager.packageInstaller
            val parameters =
                PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                    setAppPackageName(context.packageName)
                    setSize(apk.length())
                }
            val id = installer.createSession(parameters)
            installer.openSession(id).use { session ->
                session.openWrite("update", 0, apk.length()).use { output ->
                    apk.inputStream().use { it.copyTo(output) }
                    session.fsync(output)
                }
                val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val result =
                    PendingIntent.getBroadcast(
                        context,
                        id,
                        Intent(context, InstallResultReceiver::class.java),
                        // Android adds the result to it.
                        PendingIntent.FLAG_UPDATE_CURRENT or mutable,
                    )
                session.commit(result.intentSender)
            }
        }
    }

/** Hears from Android how the installation goes. After a success the app has already been replaced. */
@AndroidEntryPoint
class InstallResultReceiver : BroadcastReceiver() {
    @Inject lateinit var updater: AppUpdater

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                IntentCompat
                    .getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
                    ?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }

            PackageInstaller.STATUS_SUCCESS -> {}

            else -> {
                Log.w(
                    "Update",
                    "Not installed: $status ${intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)}",
                )
                updater.onNotInstalled(canceled = status == PackageInstaller.STATUS_FAILURE_ABORTED)
            }
        }
    }
}
