package com.utilitytrail.app.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing

/** A small on/off control that fills with the primary color while on. [description] is for screen readers. */
@Composable
fun ToggleChip(
    label: String,
    on: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    description: String = label,
) {
    val haptics = LocalHapticFeedback.current
    Chip(
        icon = icon,
        label = label,
        description = description,
        highlighted = on,
        modifier =
            modifier.clip(MaterialTheme.shapes.small).toggleable(value = on, role = Role.Switch) {
                haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                onChange(it)
            },
    )
}

/** A button that looks like a [ToggleChip]. Without [showLabel], only screen readers get the label. */
@Composable
fun ActionChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    showLabel: Boolean = true,
) = Chip(
    icon = icon,
    label = label,
    description = label,
    highlighted = false,
    showLabel = showLabel,
    modifier = modifier.clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClick = onClick),
)

@Composable
private fun Chip(
    @DrawableRes icon: Int?,
    label: String,
    description: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (highlighted) colors.primary else colors.onSurface.copy(alpha = CONTROL_OPACITY),
        label = "container",
    )
    val content = if (highlighted) colors.onPrimary else colors.onSurface
    val alignment = if (showLabel) Alignment.Start else Alignment.CenterHorizontally
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.small, alignment),
        modifier =
            modifier
                .drawBehind { drawRect(container) }
                .height(Sizes.control)
                .padding(horizontal = Sizes.chipPadding),
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = description.takeUnless { showLabel },
                tint = content,
                modifier = Modifier.size(Sizes.chipIcon),
            )
        }
        if (showLabel) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { if (description != label) contentDescription = description },
            )
        }
    }
}
