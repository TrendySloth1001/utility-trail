package com.utilitytrail.app.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme

/*
 * Material 3 roles, mapped to a monochrome look:
 *  - primary and secondary are black or white, so controls stay neutral
 *  - tertiary is the red accent
 *  - surfaceContainerLow is the tile color: white on gray in light, dark gray on black in dark
 */

internal val LightColors =
    lightColorScheme(
        primary = Palette.Black,
        onPrimary = Palette.White,
        primaryContainer = Palette.Gray850,
        onPrimaryContainer = Palette.White,
        inversePrimary = Palette.White,
        secondary = Palette.Gray600,
        onSecondary = Palette.White,
        secondaryContainer = Palette.Gray250,
        onSecondaryContainer = Palette.Black,
        tertiary = Palette.Red,
        onTertiary = Palette.White,
        tertiaryContainer = Palette.RedPale,
        onTertiaryContainer = Palette.RedDeep,
        error = Palette.Red,
        onError = Palette.White,
        errorContainer = Palette.RedPale,
        onErrorContainer = Palette.RedDeep,
        background = Palette.Gray100,
        onBackground = Palette.Black,
        surface = Palette.Gray100,
        onSurface = Palette.Black,
        surfaceVariant = Palette.Gray200,
        onSurfaceVariant = Palette.Gray600,
        surfaceTint = Palette.Black,
        inverseSurface = Palette.Gray850,
        inverseOnSurface = Palette.White,
        outline = Palette.Gray500,
        outlineVariant = Palette.Gray300,
        scrim = Palette.Black,
        surfaceBright = Palette.White,
        surfaceDim = Palette.Gray250,
        surfaceContainerLowest = Palette.White,
        surfaceContainerLow = Palette.White,
        surfaceContainer = Palette.Gray150,
        surfaceContainerHigh = Palette.Gray200,
        surfaceContainerHighest = Palette.Gray250,
    )

internal val DarkColors =
    darkColorScheme(
        primary = Palette.White,
        onPrimary = Palette.Black,
        primaryContainer = Palette.Gray200,
        onPrimaryContainer = Palette.Black,
        inversePrimary = Palette.Black,
        secondary = Palette.Gray400,
        onSecondary = Palette.Black,
        secondaryContainer = Palette.Gray700,
        onSecondaryContainer = Palette.White,
        tertiary = Palette.Red,
        onTertiary = Palette.White,
        tertiaryContainer = Palette.RedDeep,
        onTertiaryContainer = Palette.RedPale,
        // Red text is too dark on black, so errors use a lighter tint.
        error = Palette.RedLight,
        onError = Palette.Black,
        errorContainer = Palette.RedDeep,
        onErrorContainer = Palette.RedPale,
        background = Palette.Black,
        onBackground = Palette.White,
        surface = Palette.Black,
        onSurface = Palette.White,
        surfaceVariant = Palette.Gray800,
        onSurfaceVariant = Palette.Gray400,
        surfaceTint = Palette.White,
        inverseSurface = Palette.Gray100,
        inverseOnSurface = Palette.Black,
        outline = Palette.Gray500,
        outlineVariant = Palette.Gray700,
        scrim = Palette.Black,
        surfaceBright = Palette.Gray700,
        surfaceDim = Palette.Black,
        surfaceContainerLowest = Palette.Gray950,
        surfaceContainerLow = Palette.Gray900,
        surfaceContainer = Palette.Gray850,
        surfaceContainerHigh = Palette.Gray800,
        surfaceContainerHighest = Palette.Gray700,
    )
