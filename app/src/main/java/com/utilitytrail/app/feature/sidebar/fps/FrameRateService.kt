package com.utilitytrail.app.feature.sidebar.fps

import androidx.annotation.Keep
import kotlin.system.exitProcess

/** Shizuku creates this by name in its own process, outside the app. Nothing else from the app is running there. */
@Keep
class FrameRateService : IFrameRateService.Stub() {
    private val reader = FrameRateReader(::runCommand)

    override fun readFrameRate(): Float {
        val app = mainApp(runCommand(listOf("am", "stack", "list"))) ?: return UNKNOWN
        return reader.read(setOf(app), System.nanoTime()) ?: UNKNOWN
    }

    override fun destroy() {
        exitProcess(0)
    }

    companion object {
        const val UNKNOWN = -1f
    }
}
