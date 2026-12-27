package com.utilitytrail.app.core.model

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.System,
    val dynamicColor: Boolean = false,
)

enum class ThemeMode { System, Light, Dark }
