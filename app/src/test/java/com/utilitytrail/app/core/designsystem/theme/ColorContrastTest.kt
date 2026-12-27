package com.utilitytrail.app.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/** Holds the color tokens to WCAG AA: 4.5:1 for text, 3:1 for controls and graphics. */
class ColorContrastTest {
    @Test
    fun `light colors meet contrast`() = checkContrast("light", LightColors)

    @Test
    fun `dark colors meet contrast`() = checkContrast("dark", DarkColors)

    private fun checkContrast(
        name: String,
        colors: ColorScheme,
    ) = with(colors) {
        listOf(
            Pair("onPrimary", onPrimary to primary),
            Pair("onPrimaryContainer", onPrimaryContainer to primaryContainer),
            Pair("onSecondary", onSecondary to secondary),
            Pair("onSecondaryContainer", onSecondaryContainer to secondaryContainer),
            Pair("onTertiary", onTertiary to tertiary),
            Pair("onTertiaryContainer", onTertiaryContainer to tertiaryContainer),
            Pair("onError", onError to error),
            Pair("onErrorContainer", onErrorContainer to errorContainer),
            Pair("inverseOnSurface", inverseOnSurface to inverseSurface),
            Pair("onSurface", onSurface to surfaceContainerHighest),
            Pair("onSurfaceVariant on background", onSurfaceVariant to background),
            Pair("onSurfaceVariant on tile", onSurfaceVariant to surfaceContainerLow),
            Pair("onSurfaceVariant on highest", onSurfaceVariant to surfaceContainerHighest),
            Pair("error on background", error to background),
            Pair("error on tile", error to surfaceContainerLow),
        ).forEach { (role, pair) -> assertContrast("$name $role", pair, minimum = 4.5f) }

        listOf(
            Pair("accent on background", tertiary to background),
            Pair("accent on tile", tertiary to surfaceContainerLow),
            Pair("outline on background", outline to background),
            Pair("outline on tile", outline to surfaceContainerLow),
        ).forEach { (role, pair) -> assertContrast("$name $role", pair, minimum = 3f) }
    }

    private fun assertContrast(
        label: String,
        pair: Pair<Color, Color>,
        minimum: Float,
    ) {
        val (first, second) = pair.first.luminance() to pair.second.luminance()
        val ratio = (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
        assertWithMessage(label).that(ratio).isAtLeast(minimum)
    }
}
