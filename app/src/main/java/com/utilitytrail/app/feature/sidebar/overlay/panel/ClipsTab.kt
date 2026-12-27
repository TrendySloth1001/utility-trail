package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.ActionChip
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import kotlinx.coroutines.delay

@Composable
internal fun ColumnScope.ClipsTab(
    clips: List<String>,
    actions: PanelActions,
) {
    var nothingToSave by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(nothingToSave, copied) {
        delay(MESSAGE_MILLIS)
        nothingToSave = false
        copied = null
    }

    if (clips.isEmpty()) {
        EmptyState(icon = R.drawable.ic_clipboard, text = stringResource(R.string.clips_empty))
    } else {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
            items(clips, key = { it }) { clip ->
                Clip(
                    text = clip,
                    copied = clip == copied,
                    onCopy = {
                        actions.copyClip(clip)
                        copied = clip
                    },
                    onRemove = { actions.removeClip(clip) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
    ActionChip(
        icon = R.drawable.ic_add,
        label = stringResource(if (nothingToSave) R.string.clips_nothing else R.string.clips_save),
        onClick = { actions.saveClipboard { saved -> nothingToSave = !saved } },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Clip(
    text: String,
    copied: Boolean,
    onCopy: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .background(colors.onSurface.copy(alpha = BLOCK_OPACITY))
                .clickable(onClickLabel = stringResource(R.string.clips_copy), onClick = onCopy)
                .padding(start = Spacing.compact),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(vertical = Spacing.small)) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (copied) {
                Text(
                    text = stringResource(R.string.clips_copied),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onRemove) {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = stringResource(R.string.clips_remove),
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(Sizes.chipIcon),
            )
        }
    }
}

private const val MESSAGE_MILLIS = 2_000L
