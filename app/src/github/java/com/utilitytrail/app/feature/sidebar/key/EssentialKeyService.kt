package com.utilitytrail.app.feature.sidebar.key

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.utilitytrail.app.core.model.KeyAction
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Hears the Essential Key, which Android only allows accessibility services to do. It asks for no events and can't read the
 * screen; every other key is passed on untouched.
 */
@AndroidEntryPoint
class EssentialKeyService : AccessibilityService() {
    @Inject lateinit var essentialKey: EssentialKey

    override fun onServiceConnected() {
        essentialKey.system = ::run
        essentialKey.setConnected(true)
    }

    private fun run(action: KeyAction) {
        when (action) {
            KeyAction.Notifications -> {
                performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            }

            KeyAction.QuickSettings -> {
                performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
            }

            KeyAction.Screenshot, KeyAction.LockScreen -> {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
                performGlobalAction(
                    if (action == KeyAction.Screenshot) {
                        GLOBAL_ACTION_TAKE_SCREENSHOT
                    } else {
                        GLOBAL_ACTION_LOCK_SCREEN
                    },
                )
            }

            else -> {}
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.scanCode != EssentialKey.SCAN_CODE) return false
        if (getSystemService(KeyguardManager::class.java).isKeyguardLocked) return false
        return essentialKey.onKey(
            isDown = event.action == KeyEvent.ACTION_DOWN,
            isRepeat = event.repeatCount > 0,
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        essentialKey.system = null
        essentialKey.setConnected(false)
        return super.onUnbind(intent)
    }
}
