package com.utilitytrail.app.core.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Process
import com.utilitytrail.app.core.model.InstalledApp
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import javax.inject.Inject

class DeviceAppsRepository
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
    ) : AppsRepository {
        override suspend fun installedApps(): List<InstalledApp> =
            withContext(Dispatchers.IO) {
                context
                    .getSystemService(LauncherApps::class.java)
                    .getActivityList(null, Process.myUserHandle())
                    .filter { it.applicationInfo.packageName != context.packageName }
                    .distinctBy { it.applicationInfo.packageName }
                    .map {
                        InstalledApp(
                            packageName = it.applicationInfo.packageName,
                            label = it.label.toString(),
                            isGameByDefault = it.applicationInfo.isGame,
                        )
                    }.sortedWith(compareBy(Collator.getInstance()) { it.label })
            }

        override fun isGameByDefault(packageName: String): Boolean =
            try {
                context.packageManager.getApplicationInfo(packageName, 0).isGame
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }

        @Suppress("DEPRECATION") // Older games only set FLAG_IS_GAME.
        private val ApplicationInfo.isGame: Boolean
            get() = category == ApplicationInfo.CATEGORY_GAME || flags and ApplicationInfo.FLAG_IS_GAME != 0
    }
