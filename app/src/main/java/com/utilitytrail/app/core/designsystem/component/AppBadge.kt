package com.utilitytrail.app.core.designsystem.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.theme.Sizes

/** This app's own icon. Its outline keeps the black tile visible on a black screen. */
@Composable
fun AppBadge(
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(percent = 28)
    Box(
        modifier =
            modifier
                .size(size)
                .clip(shape)
                .background(colorResource(R.color.ic_launcher_background))
                .border(Sizes.divider, MaterialTheme.colorScheme.outlineVariant, shape),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().scale(VISIBLE_SCALE),
        )
    }
}

/** Launchers show the middle 72 of an icon's 108 units. */
private const val VISIBLE_SCALE = 108f / 72f
