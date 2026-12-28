package com.utilitytrail.app.core.model

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val dynamicColor: Boolean = false,
    /** Whether the user has been through the introduction or skipped it. */
    val introSeen: Boolean = false,
    /** Looks for updates once a day. Off until the user asks for it. */
    val autoUpdateCheck: Boolean = false,
    /** In milliseconds since 1970. */
    val lastUpdateCheck: Long = 0,
    /** The newest version the last check found, which may be the installed one. */
    val latestVersion: String? = null,
)

enum class ThemeMode { System, Light, Dark }
