package com.utilitytrail.app.core.model

data class InstalledApp(
    val packageName: String,
    val label: String,
    val isGameByDefault: Boolean,
)
