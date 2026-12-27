package com.utilitytrail.app.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.utilitytrail.app.R

/** Dot matrix. Its dots blur together at small sizes, so keep it to 24sp and up. */
@OptIn(ExperimentalTextApi::class)
private val DotMatrixFont =
    FontFamily(
        Font(
            R.font.doto,
            weight = FontWeight.Black,
            variationSettings = FontVariation.Settings(FontVariation.weight(900), FontVariation.Setting("ROND", 100f)),
        ),
    )

private val TextFont = FontFamily(textFont(400), textFont(500), textFont(700))

private val MonoFont =
    FontFamily(
        Font(R.font.space_mono_regular, FontWeight.Normal),
        Font(R.font.space_mono_bold, FontWeight.Bold),
    )

@OptIn(ExperimentalTextApi::class)
private fun textFont(weight: Int) =
    Font(
        R.font.space_grotesk,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    )

/** Everything people read is Space Grotesk. Display is dot matrix, for one large live number at a time. */
internal val AppTypography =
    Typography(
        displayLarge = dotMatrix(size = 64.sp, lineHeight = 68.sp),
        displayMedium = dotMatrix(size = 52.sp, lineHeight = 56.sp),
        displaySmall = dotMatrix(size = 38.sp, lineHeight = 40.sp),
        headlineLarge = text(size = 32.sp, lineHeight = 40.sp, weight = FontWeight.Medium),
        headlineMedium = text(size = 28.sp, lineHeight = 36.sp, weight = FontWeight.Medium),
        headlineSmall = text(size = 24.sp, lineHeight = 32.sp, weight = FontWeight.Medium),
        titleLarge = text(size = 20.sp, lineHeight = 28.sp, weight = FontWeight.Medium),
        titleMedium = text(size = 16.sp, lineHeight = 24.sp, weight = FontWeight.Medium),
        titleSmall = text(size = 14.sp, lineHeight = 20.sp, weight = FontWeight.Medium),
        bodyLarge = text(size = 16.sp, lineHeight = 24.sp),
        bodyMedium = text(size = 14.sp, lineHeight = 20.sp),
        bodySmall = text(size = 12.sp, lineHeight = 16.sp),
        labelLarge = text(size = 14.sp, lineHeight = 20.sp, weight = FontWeight.Medium),
        labelMedium = text(size = 12.sp, lineHeight = 16.sp, weight = FontWeight.Medium),
        labelSmall = text(size = 11.sp, lineHeight = 16.sp, weight = FontWeight.Medium),
    )

/** The app's name, and nothing else. */
val Typography.wordmark: TextStyle
    get() = Wordmark

/** Live values. Digits are equally wide, so numbers don't jump around as they change. */
val Typography.numeric: TextStyle
    get() = Numeric

val Typography.numericSmall: TextStyle
    get() = NumericSmall

private val Wordmark = dotMatrix(size = 26.sp, lineHeight = 32.sp)
private val Numeric = mono(size = 14.sp, lineHeight = 20.sp)
private val NumericSmall = mono(size = 11.sp, lineHeight = 16.sp)

private fun dotMatrix(
    size: TextUnit,
    lineHeight: TextUnit,
) = TextStyle(fontFamily = DotMatrixFont, fontWeight = FontWeight.Black, fontSize = size, lineHeight = lineHeight)

private fun text(
    size: TextUnit,
    lineHeight: TextUnit,
    weight: FontWeight = FontWeight.Normal,
) = TextStyle(fontFamily = TextFont, fontWeight = weight, fontSize = size, lineHeight = lineHeight)

private fun mono(
    size: TextUnit,
    lineHeight: TextUnit,
) = TextStyle(fontFamily = MonoFont, fontWeight = FontWeight.Normal, fontSize = size, lineHeight = lineHeight)
