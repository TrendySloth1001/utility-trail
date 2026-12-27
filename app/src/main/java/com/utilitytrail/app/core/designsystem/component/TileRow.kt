package com.utilitytrail.app.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing

/** A row inside a [Tile]. Pass the click behavior in [modifier] so the whole row responds. */
@Composable
fun TileRow(
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.listItemMinHeight)
                .padding(horizontal = Spacing.medium, vertical = Spacing.compact),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading?.invoke()
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            if (body != null) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        trailing?.invoke()
    }
}

/** The icon at the start of a [TileRow]. Decorative: the row's title says what it is. */
@Composable
fun LeadingIcon(
    @DrawableRes icon: Int,
    highlighted: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(Sizes.leadingIcon)
                .clip(CircleShape)
                .background(if (highlighted) colors.primary else colors.surfaceContainerHigh),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = if (highlighted) colors.onPrimary else colors.onSurface,
            modifier = Modifier.size(Sizes.icon),
        )
    }
}

/** Shows that a [TileRow] opens another screen. */
@Composable
fun RowChevron() {
    Icon(
        painter = painterResource(R.drawable.ic_chevron_right),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(Sizes.icon),
    )
}

/** A switch for display only; the row it sits in handles the toggle. */
@Composable
fun RowSwitch(
    checked: Boolean,
    enabled: Boolean = true,
) {
    Switch(checked = checked, onCheckedChange = null, enabled = enabled)
}
