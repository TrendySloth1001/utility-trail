package com.utilitytrail.app.core.model

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val dynamicColor: Boolean = false,
    /** Whether the user has been through the introduction or skipped it. */
    val introSeen: Boolean = false,
    /** Null until the user picks one. Until then the app only checks when asked. */
    val updateMode: UpdateMode? = null,
    /** In milliseconds since 1970. */
    val lastUpdateCheck: Long = 0,
    /** The newest version the last check found, which may be the installed one. */
    val latestVersion: String? = null,
    /** The version whose notice the user closed. */
    val dismissedVersion: String? = null,
)

/** When the app may go online for updates. [key] is what gets stored. */
enum class UpdateMode(
    val key: String,
) {
    Daily("daily"),
    OnRequest("on_request"),

    /** Never. The browser does everything. */
    Offline("offline"),
}

enum class ThemeMode { System, Light, Dark }
