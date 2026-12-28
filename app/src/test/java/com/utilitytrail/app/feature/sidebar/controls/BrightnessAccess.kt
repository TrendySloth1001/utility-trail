package com.utilitytrail.app.feature.sidebar.controls

import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import org.robolectric.Shadows.shadowOf

/** Answers for the user on the system's "Modify system settings" screen. */
internal fun Context.allowBrightness(allowed: Boolean) {
    val mode = if (allowed) AppOpsManager.MODE_ALLOWED else AppOpsManager.MODE_ERRORED
    shadowOf(getSystemService(AppOpsManager::class.java))
        .setMode(AppOpsManager.OPSTR_WRITE_SETTINGS, Process.myUid(), packageName, mode)
}
