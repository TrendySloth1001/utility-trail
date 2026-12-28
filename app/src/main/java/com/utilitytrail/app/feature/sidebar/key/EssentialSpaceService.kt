package com.utilitytrail.app.feature.sidebar.key

import androidx.annotation.Keep
import com.utilitytrail.app.feature.sidebar.fps.runCommand
import kotlin.system.exitProcess

/** Shizuku creates this by name in its own process, outside the app. Nothing else from the app is running there. */
@Keep
class EssentialSpaceService : IEssentialSpaceService.Stub() {
    override fun change(
        packageName: String,
        change: Int,
    ) {
        // Refuses any other app.
        runCommand(SpaceCommand(packageName, SpaceCommand.Change.entries[change]).arguments)
    }

    override fun destroy() {
        exitProcess(0)
    }
}
