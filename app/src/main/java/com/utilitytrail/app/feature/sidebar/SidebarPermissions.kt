package com.utilitytrail.app.feature.sidebar

import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import android.provider.Settings
import com.utilitytrail.app.core.model.SidebarSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class SidebarPermissions
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) {
        val canDrawOverApps: Boolean
            get() = Settings.canDrawOverlays(context)

        val canSeeUsage: Boolean
            get() {
                val appOps = context.getSystemService(AppOpsManager::class.java)

                @Suppress("DEPRECATION") // The replacement only exists on recent Android versions.
                val mode =
                    appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
                return mode == AppOpsManager.MODE_ALLOWED
            }

        /** Usage access is only needed to recognize games. */
        fun areGrantedFor(settings: SidebarSettings): Boolean =
            canDrawOverApps && (settings.showEverywhere || canSeeUsage)
    }
