package com.utilitytrail.app.core.data

import com.utilitytrail.app.core.model.InstalledApp

interface AppsRepository {
    /** Every app with a launcher icon except this one, sorted by name. */
    suspend fun installedApps(): List<InstalledApp>

    /** Whether the app's developer declared it as a game. */
    fun isGameByDefault(packageName: String): Boolean
}
