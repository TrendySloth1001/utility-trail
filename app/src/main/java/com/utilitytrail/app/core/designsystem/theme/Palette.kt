package com.utilitytrail.app.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Raw colors. Only the color schemes in Color.kt read these; UI code uses `MaterialTheme.colorScheme` roles.
 */
internal object Palette {
    val Black = Color(0xFF000000)
    val Gray950 = Color(0xFF0D0D0E)
    val Gray900 = Color(0xFF161617)
    val Gray850 = Color(0xFF1C1C1E)
    val Gray800 = Color(0xFF262628)
    val Gray700 = Color(0xFF323235)
    val Gray600 = Color(0xFF57575B)
    val Gray500 = Color(0xFF77777C)
    val Gray400 = Color(0xFFA9A9AE)
    val Gray300 = Color(0xFFCFCFD2)
    val Gray250 = Color(0xFFDBDBDD)
    val Gray200 = Color(0xFFE4E4E6)
    val Gray150 = Color(0xFFEBEBEC)
    val Gray100 = Color(0xFFF2F2F2)
    val White = Color(0xFFFFFFFF)

    /** The one accent. Use it for a single point of attention per screen. */
    val Red = Color(0xFFD71921)
    val RedLight = Color(0xFFFF8A8A)
    val RedPale = Color(0xFFFFDAD8)
    val RedDeep = Color(0xFF5C0A0E)
}
