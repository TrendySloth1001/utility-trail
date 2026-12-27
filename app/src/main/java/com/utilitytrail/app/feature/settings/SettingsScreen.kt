package com.utilitytrail.app.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.utilitytrail.app.BuildConfig
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.AppScaffold
import com.utilitytrail.app.core.designsystem.component.ChoiceRow
import com.utilitytrail.app.core.designsystem.component.LeadingIcon
import com.utilitytrail.app.core.designsystem.component.RowSwitch
import com.utilitytrail.app.core.designsystem.component.ScreenColumn
import com.utilitytrail.app.core.designsystem.component.SectionLabel
import com.utilitytrail.app.core.designsystem.component.Tile
import com.utilitytrail.app.core.designsystem.component.TileDivider
import com.utilitytrail.app.core.designsystem.component.TileRow
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.designsystem.theme.numeric
import com.utilitytrail.app.core.designsystem.theme.supportsDynamicColor
import com.utilitytrail.app.core.model.AppSettings
import com.utilitytrail.app.core.model.ThemeMode

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    SettingsScreen(
        settings = settings,
        showDynamicColor = supportsDynamicColor,
        onThemeModeChange = viewModel::setThemeMode,
        onDynamicColorChange = viewModel::setDynamicColor,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun SettingsScreen(
    settings: AppSettings?,
    showDynamicColor: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(title = stringResource(R.string.settings_title), onBack = onBack, modifier = modifier) { innerPadding ->
        if (settings != null) {
            ScreenColumn(innerPadding) {
                SectionLabel(stringResource(R.string.settings_theme))
                ChoiceRow(
                    options = ThemeMode.entries,
                    selected = settings.themeMode,
                    label = { stringResource(it.label) },
                    onSelect = onThemeModeChange,
                )
                if (showDynamicColor) {
                    Tile(modifier = Modifier.padding(top = Spacing.medium)) {
                        TileRow(
                            title = stringResource(R.string.settings_dynamic_color),
                            body = stringResource(R.string.settings_dynamic_color_body),
                            trailing = { RowSwitch(checked = settings.dynamicColor) },
                            modifier =
                                Modifier.toggleable(
                                    value = settings.dynamicColor,
                                    role = Role.Switch,
                                    onValueChange = onDynamicColorChange,
                                ),
                        )
                    }
                }
                SectionLabel(stringResource(R.string.settings_about))
                Tile {
                    TileRow(
                        title = stringResource(R.string.settings_private),
                        body = stringResource(R.string.settings_private_body),
                        leading = { LeadingIcon(R.drawable.ic_lock) },
                    )
                    TileDivider()
                    TileRow(
                        title = stringResource(R.string.settings_version),
                        trailing = {
                            Text(
                                text = BuildConfig.VERSION_NAME,
                                style = MaterialTheme.typography.numeric,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        leading = { LeadingIcon(R.drawable.ic_layers) },
                    )
                }
            }
        }
    }
}

@get:StringRes
private val ThemeMode.label: Int
    get() =
        when (this) {
            ThemeMode.System -> R.string.settings_theme_system
            ThemeMode.Light -> R.string.settings_theme_light
            ThemeMode.Dark -> R.string.settings_theme_dark
        }

@PreviewLightDark
@Composable
private fun SettingsScreenPreview() {
    UtilityTrailTheme {
        SettingsScreen(
            settings = AppSettings(),
            showDynamicColor = true,
            onThemeModeChange = {},
            onDynamicColorChange = {},
            onBack = {},
        )
    }
}
