package com.utilitytrail.app.core.model

data class SidebarSettings(
    val enabled: Boolean = false,
    /** Shows the sidebar in every app instead of only in games. */
    val showEverywhere: Boolean = false,
    val side: SidebarSide = SidebarSide.Right,
    /** Handle position from 0 (top) to 1 (bottom). */
    val position: Float = 0.35f,
    /** Lets the handle stay wherever it is dropped instead of going to the nearest edge. */
    val freePlacement: Boolean = false,
    /** Handle position across the screen, from 0 (left) to 1 (right). Null while it is at an edge. */
    val floatingAt: Float? = null,
    val accent: SidebarAccent = SidebarAccent.Mono,
    val handleStyle: HandleStyle = HandleStyle.Line,
    val handleSize: HandleSize = HandleSize.Medium,
    val handleOpacity: Float = 0.7f,
    val panelLayout: PanelLayout = PanelLayout.Arc,
    val panelOpacity: Float = 0.9f,
    val panelTheme: PanelTheme = PanelTheme.Dark,
    val iconSize: IconSize = IconSize.Medium,
    /** How much the screen darkens behind the open panel, from 0 to 1. */
    val dim: Float = 0.2f,
    val arcSize: ArcSize = ArcSize.Compact,
    /** Puts each app in the arc on a tile in the panel's color. */
    val arcTiles: Boolean = false,
    val arcTrack: ArcTrack = ArcTrack.Band,
    /** Clicks for each app that passes while the arc turns. */
    val arcHaptics: Boolean = true,
    /** Lets a swipe from the middle of the arc toward an app open it. */
    val arcSwipe: Boolean = false,
    /** Tools the user left out of the full panel. */
    val hiddenSections: Set<PanelSection> = emptySet(),
    /** Keeps live stats on screen while the panel is closed. */
    val showHud: Boolean = false,
    /** Opens the panel with the Essential Key of a Nothing phone, next to that key. */
    val essentialKey: Boolean = false,
    val keyWhileClosed: KeyMap = KeyMap.WhileClosed,
    val keyWhileOpen: KeyMap = KeyMap.WhileOpen,
    /** How far down the phone the key is, from 0 to 1, if the user corrected it. Null uses the phone's own value. */
    val keyHeight: Float? = null,
    /** Leaves only the key to open the panel. Without the key the handle always shows. */
    val hideHandle: Boolean = false,
    /** Package names in the order they appear in the panel. */
    val shortcuts: List<String> = listOf("com.whatsapp", "com.instagram.android"),
    /** Apps the user marked as games that Android doesn't list as games. */
    val addedGames: Set<String> = emptySet(),
    /** Games the user doesn't want the sidebar in. */
    val removedGames: Set<String> = emptySet(),
) {
    /** Without a way to open the sidebar with the key, the handle has to stay. */
    val canHideHandle: Boolean get() = essentialKey && keyWhileClosed.has(KeyAction.OpenSidebar)

    fun isGame(
        packageName: String,
        isGameByDefault: Boolean,
    ): Boolean = packageName in addedGames || (isGameByDefault && packageName !in removedGames)

    fun withShortcut(
        packageName: String,
        included: Boolean,
    ): SidebarSettings {
        val others = shortcuts - packageName
        return copy(shortcuts = if (included) others + packageName else others)
    }

    fun withGame(
        packageName: String,
        isGame: Boolean,
    ): SidebarSettings =
        if (isGame) {
            copy(addedGames = addedGames + packageName, removedGames = removedGames - packageName)
        } else {
            copy(addedGames = addedGames - packageName, removedGames = removedGames + packageName)
        }
}

enum class SidebarSide { Left, Right }

/** [key] is what gets stored, so entries can be renamed safely. */
enum class HandleStyle(
    val key: String,
) {
    Line("line"),
    Dots("dots"),
    Pill("pill"),
    Tab("tab"),
}

enum class HandleSize(
    val key: String,
    val scale: Float,
) {
    Small("small", 0.7f),
    Medium("medium", 1f),
    Large("large", 1.35f),
}

/** The parts of the full panel that can be left out. The apps always stay. */
enum class PanelSection(
    val key: String,
) {
    Controls("controls"),
    Stats("stats"),
    Clipboard("clipboard"),
}

enum class PanelLayout(
    val key: String,
) {
    /** Apps, stats, controls and clipboard in tabs. */
    Full("full"),

    /** One column of app icons. */
    Slim("slim"),

    /** App icons fanned out around the handle. */
    Arc("arc"),
}

/** Color of the handle and of the ring in the arc. Bright enough to see over any game. */
enum class SidebarAccent(
    val key: String,
    val argb: Int,
) {
    Mono("mono", 0xFFFFFFFF.toInt()),
    Red("red", 0xFFFF4A50.toInt()),
    Yellow("yellow", 0xFFFFC93C.toInt()),
    Green("green", 0xFF4CD787.toInt()),
    Blue("blue", 0xFF5AA9FF.toInt()),
}

enum class PanelTheme(
    val key: String,
) {
    Dark("dark"),
    Black("black"),
    Light("light"),
}

enum class IconSize(
    val key: String,
    val scale: Float,
) {
    Small("small", 0.85f),
    Medium("medium", 1f),
    Large("large", 1.2f),
}

/** How far the arc reaches into the screen. */
enum class ArcSize(
    val key: String,
    val scale: Float,
) {
    Compact("compact", 1f),
    Wide("wide", 1.25f),
}

/** What is drawn behind the apps in the arc. */
enum class ArcTrack(
    val key: String,
) {
    None("none"),
    Dots("dots"),
    Band("band"),
}
