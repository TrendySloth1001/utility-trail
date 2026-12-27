package com.utilitytrail.app.core.data

import com.utilitytrail.app.core.model.SidebarSettings
import kotlinx.coroutines.flow.Flow

interface SidebarRepository {
    val settings: Flow<SidebarSettings>

    /** Changes the stored settings atomically. */
    suspend fun update(transform: (SidebarSettings) -> SidebarSettings)
}
