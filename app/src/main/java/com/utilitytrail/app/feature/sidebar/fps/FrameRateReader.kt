package com.utilitytrail.app.feature.sidebar.fps

/** Works out an app's frame rate from the system's own frame timestamps. */
class FrameRateReader(
    private val run: (command: List<String>) -> String,
) {
    /**
     * The frame rate of the busiest of [apps]. Null if none of them is on screen.
     *
     * [now] is on the same clock as the timestamps, [System.nanoTime].
     */
    fun read(
        apps: Set<String>,
        now: Long,
    ): Float? {
        if (apps.isEmpty()) return null
        val layers = run(LIST_SURFACES)
        // A game can have several surfaces, such as an ad next to the game. The busiest one is the game.
        return apps
            .flatMap { surfacesOf(it, layers) }
            .map { frameRate(run(listOf("dumpsys", "SurfaceFlinger", "--latency", it)), now) }
            .maxOrNull()
    }
}

/** Package of the top app on the main screen, looking past floating windows. Null on the home screen. */
internal fun mainApp(stackList: String): String? {
    var onMainScreen = false
    var floating = false
    var home = false
    for (line in stackList.lineSequence()) {
        SCREEN.find(line)?.let {
            onMainScreen = it.groupValues[1] == "0"
            floating = false
            home = false
        }
        WINDOWING_MODE.find(line)?.let { floating = it.groupValues[1] in FLOATING_MODES }
        if ("mActivityType=home" in line) home = true
        val app = TASK.find(line)?.groupValues?.get(1)
        if (app != null && onMainScreen && !floating && "visible=true" in line) return app.takeUnless { home }
    }
    return null
}

/** Names of the layers [app] draws its frames into. */
internal fun surfacesOf(
    app: String,
    layerList: String,
): List<String> {
    val layers =
        layerList
            .lineSequence()
            // Android 14 wraps each name in a description.
            .map { it.trim().removePrefix("RequestedLayerState{").substringBefore(" parentId=") }
            .filter { "$app/" in it && NOT_DRAWN.none(it::contains) }
            .toList()
    // Games draw into a SurfaceView. The window behind it is only drawn by apps that don't use one.
    return layers.filter { "SurfaceView" in it }.ifEmpty { layers }
}

/** Frames shown per second, from `dumpsys SurfaceFlinger --latency`. Zero if nothing was drawn for a second. */
internal fun frameRate(
    latency: String,
    now: Long,
): Float {
    val shownAt =
        latency
            .lineSequence()
            .drop(1) // The screen's refresh period.
            .mapNotNull { line -> line.split('\t', ' ').getOrNull(1)?.toLongOrNull() }
            .filter { it > 0 && it != Long.MAX_VALUE } // Empty slots and frames still on their way.
            .toList()
    val last = shownAt.maxOrNull() ?: return 0f
    if (now - last > SECOND) return 0f
    val recent = shownAt.filter { it > last - SECOND }
    val coversLessThanASecond = recent.size == shownAt.size && recent.size >= FULL_HISTORY
    return if (coversLessThanASecond) {
        // The system keeps a fixed number of frames, which is under a second at high frame rates.
        (recent.size - 1) * SECOND.toFloat() / (last - recent.min()).coerceAtLeast(1)
    } else {
        recent.size.toFloat()
    }
}

private const val SECOND = 1_000_000_000L
private const val FULL_HISTORY = 50
private val SCREEN = Regex("""^(?:RootTask|Stack) id=.*displayId=(\d+)""")
private val WINDOWING_MODE = Regex("""mWindowingMode=(\w+)""")
private val TASK = Regex("""^\s+taskId=\d+: ([\w.]+)/""")
private val FLOATING_MODES = setOf("windowform", "pinnedwindow", "freeform", "pinned")
private val NOT_DRAWN = listOf("Background for ", "Bounds for ", "ActivityRecord")
