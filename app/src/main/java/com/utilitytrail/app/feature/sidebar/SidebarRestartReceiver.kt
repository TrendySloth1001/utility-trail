package com.utilitytrail.app.feature.sidebar

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.utilitytrail.app.core.data.SidebarRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Brings the sidebar back after a reboot or an app update. */
@AndroidEntryPoint
class SidebarRestartReceiver : BroadcastReceiver() {
    @Inject lateinit var sidebarRepository: SidebarRepository

    @Inject lateinit var permissions: SidebarPermissions

    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val settings = sidebarRepository.settings.first()
                if (settings.enabled && permissions.areGrantedFor(settings)) SidebarService.start(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
