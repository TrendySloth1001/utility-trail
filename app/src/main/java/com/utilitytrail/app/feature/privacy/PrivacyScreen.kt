package com.utilitytrail.app.feature.privacy

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.utilitytrail.app.BuildConfig
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.AppScaffold
import com.utilitytrail.app.core.designsystem.component.ScreenColumn
import com.utilitytrail.app.core.designsystem.component.SectionLabel
import com.utilitytrail.app.core.designsystem.component.Tile
import com.utilitytrail.app.core.designsystem.component.TileDivider
import com.utilitytrail.app.core.designsystem.component.TileRow
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme

/** The policy in docs/privacy-policy.md, in short form and readable offline. Keep the two in step. */
@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(title = stringResource(R.string.privacy_title), onBack = onBack, modifier = modifier) { innerPadding ->
        ScreenColumn(innerPadding) {
            Tile {
                Column(
                    modifier = Modifier.padding(Spacing.large),
                    verticalArrangement = Arrangement.spacedBy(Spacing.small),
                ) {
                    Text(
                        text = stringResource(R.string.privacy_headline),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = stringResource(R.string.privacy_summary),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Section(
                R.string.privacy_on_phone,
                R.string.privacy_settings to R.string.privacy_settings_body,
                R.string.privacy_clips to R.string.privacy_clips_body,
                R.string.privacy_delete to R.string.privacy_delete_body,
            )
            Section(
                R.string.privacy_permissions,
                R.string.permission_overlay to R.string.privacy_overlay_body,
                R.string.permission_usage to R.string.privacy_usage_body,
                R.string.privacy_dnd to R.string.privacy_dnd_body,
                R.string.privacy_brightness to R.string.privacy_brightness_body,
                R.string.privacy_app_list to R.string.privacy_app_list_body,
                R.string.privacy_background to R.string.privacy_background_body,
                R.string.fps_title to R.string.privacy_fps_body,
                *ifSelfUpdating(R.string.privacy_install to R.string.privacy_install_body),
            )
            Section(
                R.string.privacy_more,
                *ifSelfUpdating(R.string.privacy_updates to R.string.privacy_updates_body),
                R.string.privacy_links to R.string.privacy_links_body,
                R.string.privacy_changes to R.string.privacy_changes_body,
            )
            Text(
                text = stringResource(R.string.privacy_date),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(Spacing.medium),
            )
        }
    }
}

private fun ifSelfUpdating(row: Pair<Int, Int>): Array<Pair<Int, Int>> =
    if (BuildConfig.SELF_UPDATE) arrayOf(row) else emptyArray()

@Composable
private fun Section(
    @StringRes title: Int,
    vararg rows: Pair<Int, Int>,
) {
    SectionLabel(stringResource(title))
    Tile {
        rows.forEachIndexed { index, (name, body) ->
            if (index > 0) TileDivider()
            TileRow(title = stringResource(name), body = stringResource(body))
        }
    }
}

@PreviewLightDark
@Composable
private fun PrivacyScreenPreview() {
    UtilityTrailTheme {
        PrivacyScreen(onBack = {})
    }
}
