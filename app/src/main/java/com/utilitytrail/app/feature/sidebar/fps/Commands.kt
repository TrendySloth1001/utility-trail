package com.utilitytrail.app.feature.sidebar.fps

import java.io.IOException

internal val LIST_SURFACES = listOf("dumpsys", "SurfaceFlinger", "--list")

/** Runs a system tool. The arguments go straight to it, without a shell that could interpret them. */
internal fun runCommand(command: List<String>): String =
    try {
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        process.outputStream.close()
        process.inputStream.bufferedReader().use { it.readText() }
    } catch (_: IOException) {
        ""
    }

internal fun isRefused(output: String): Boolean = output.startsWith("Permission Denial")
