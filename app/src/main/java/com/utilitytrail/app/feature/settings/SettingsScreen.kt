package com.utilitytrail.app.feature.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.utilitytrail.app.BuildConfig
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.AppScaffold
import com.utilitytrail.app.core.designsystem.component.ChoiceRow
import com.utilitytrail.app.core.designsystem.component.LeadingIcon
import com.utilitytrail.app.core.designsystem.component.RowChevron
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
import com.utilitytrail.app.core.designsystem.theme.numericSmall
import com.utilitytrail.app.core.designsystem.theme.supportsDynamicColor
import com.utilitytrail.app.core.model.AppSettings
import com.utilitytrail.app.core.model.ThemeMode
import com.utilitytrail.app.core.openInBrowser

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenIntro: () -> Unit,
    onOpenUpdates: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val newerVersion by viewModel.newerVersion.collectAsStateWithLifecycle(initialValue = null)

    SettingsScreen(
        settings = settings,
        showDynamicColor = supportsDynamicColor,
        onThemeModeChange = viewModel::setThemeMode,
        onDynamicColorChange = viewModel::setDynamicColor,
        onOpenLink = context::openInBrowser,
        onOpenPrivacyPolicy = onOpenPrivacyPolicy,
        onOpenTerms = onOpenTerms,
        onOpenIntro = onOpenIntro,
        newerVersion = newerVersion,
        onOpenUpdates = onOpenUpdates.takeIf { BuildConfig.SELF_UPDATE },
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
    onOpenLink: (url: String) -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenIntro: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** Null if the app is up to date as far as it knows. */
    newerVersion: String? = null,
    /** Null in the edition that a store updates. */
    onOpenUpdates: (() -> Unit)? = null,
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
                        trailing = { RowChevron() },
                        modifier = Modifier.clickable(onClick = onOpenPrivacyPolicy),
                    )
                    TileDivider()
                    TileRow(
                        title = stringResource(R.string.terms_title),
                        body = stringResource(R.string.settings_terms_body),
                        leading = { LeadingIcon(R.drawable.ic_check) },
                        trailing = { RowChevron() },
                        modifier = Modifier.clickable(onClick = onOpenTerms),
                    )
                    TileDivider()
                    TileRow(
                        title = stringResource(R.string.settings_intro),
                        body = stringResource(R.string.settings_intro_body),
                        leading = { LeadingIcon(R.drawable.ic_sidebar) },
                        trailing = { RowChevron() },
                        modifier = Modifier.clickable(onClick = onOpenIntro),
                    )
                    TileDivider()
                    TileRow(
                        title = stringResource(R.string.settings_version),
                        body =
                            onOpenUpdates?.let {
                                newerVersion?.let { stringResource(R.string.update_available_short, it) }
                                    ?: stringResource(R.string.update_check)
                            },
                        trailing = {
                            Text(
                                text = BuildConfig.VERSION_NAME,
                                style = MaterialTheme.typography.numeric,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        leading = { LeadingIcon(R.drawable.ic_layers, highlighted = newerVersion != null) },
                        modifier = if (onOpenUpdates == null) Modifier else Modifier.clickable(onClick = onOpenUpdates),
                    )
                    TileDivider()
                    LinkRow(
                        icon = R.drawable.ic_code,
                        title = stringResource(R.string.settings_source),
                        body = stringResource(R.string.settings_source_body),
                        onClick = { onOpenLink(PROJECT_URL) },
                    )
                    TileDivider()
                    LinkRow(
                        icon = R.drawable.ic_feedback,
                        title = stringResource(R.string.settings_feedback),
                        body = stringResource(R.string.settings_feedback_body),
                        onClick = { onOpenLink("$PROJECT_URL/issues") },
                    )
                }
                SectionLabel(stringResource(R.string.settings_developer))
                DeveloperTile(onClick = { onOpenLink(DEVELOPER_URL) })
            }
        }
    }
}

@Composable
private fun DeveloperTile(onClick: () -> Unit) {
    Tile {
        Column(
            modifier =
                Modifier
                    .clickable(onClickLabel = stringResource(R.string.settings_open_profile), onClick = onClick)
                    .padding(Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.developer),
                    contentDescription = null,
                    modifier = Modifier.size(Sizes.avatar).clip(CircleShape),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.developer_name),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = stringResource(R.string.developer_handle),
                        style = MaterialTheme.typography.numericSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OpensBrowser()
            }
            Text(
                text = stringResource(R.string.developer_bio),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LinkRow(
    @DrawableRes icon: Int,
    title: String,
    body: String,
    onClick: () -> Unit,
) {
    TileRow(
        title = title,
        body = body,
        leading = { LeadingIcon(icon) },
        trailing = { OpensBrowser() },
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun OpensBrowser() {
    Icon(
        painter = painterResource(R.drawable.ic_open_link),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(Sizes.icon),
    )
}

private const val DEVELOPER_URL = "https://github.com/TrendySloth1001"
private const val PROJECT_URL = "$DEVELOPER_URL/utility-trail"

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
            onOpenLink = {},
            onOpenPrivacyPolicy = {},
            onOpenTerms = {},
            onOpenIntro = {},
            onBack = {},
        )
    }
}
