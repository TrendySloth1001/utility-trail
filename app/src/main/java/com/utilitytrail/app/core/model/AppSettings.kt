package com.utilitytrail.app.core.model

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val dynamicColor: Boolean = false,
    /** Whether the user has been through the introduction or skipped it. */
    val introSeen: Boolean = false,
)

enum class ThemeMode { System, Light, Dark }
