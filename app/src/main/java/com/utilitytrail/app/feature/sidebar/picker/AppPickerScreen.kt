package com.utilitytrail.app.feature.sidebar.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.AppIcon
import com.utilitytrail.app.core.designsystem.component.AppScaffold
import com.utilitytrail.app.core.designsystem.component.RowSwitch
import com.utilitytrail.app.core.designsystem.component.SearchField
import com.utilitytrail.app.core.designsystem.component.SectionLabel
import com.utilitytrail.app.core.designsystem.component.TileRow
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing

@Composable
fun ShortcutsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AppPickerViewModel = hiltViewModel(),
) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    AppPickerScreen(
        title = stringResource(R.string.shortcuts_title),
        description = stringResource(R.string.shortcuts_description),
        selectedLabel = stringResource(R.string.shortcuts_selected),
        apps = apps,
        isSelected = PickableApp::isShortcut,
        onSelectedChange = viewModel::setShortcut,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
fun GamesRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AppPickerViewModel = hiltViewModel(),
) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    AppPickerScreen(
        title = stringResource(R.string.games_title),
        description = stringResource(R.string.games_description),
        selectedLabel = stringResource(R.string.games_selected),
        apps = apps,
        isSelected = PickableApp::isGame,
        onSelectedChange = viewModel::setGame,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
internal fun AppPickerScreen(
    title: String,
    description: String,
    selectedLabel: String,
    apps: List<PickableApp>?,
    isSelected: (PickableApp) -> Boolean,
    onSelectedChange: (packageName: String, selected: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    // Sorted once, so rows don't jump away from the finger as they are switched.
    val selectedAtFirst =
        remember(apps == null) {
            apps
                .orEmpty()
                .filter(isSelected)
                .map { it.app.packageName }
                .toSet()
        }
    val found = apps.orEmpty().filter { it.app.label.contains(query.trim(), ignoreCase = true) }
    val (selected, others) = found.partition { it.app.packageName in selectedAtFirst }

    AppScaffold(title = title, onBack = onBack, modifier = modifier) { innerPadding ->
        LazyColumn(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize(),
            contentPadding = innerPadding + PaddingValues(horizontal = Spacing.medium, vertical = Spacing.small),
        ) {
            item(key = "search") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(Spacing.medium),
                    modifier = Modifier.widthIn(max = Sizes.contentMaxWidth),
                ) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Spacing.medium),
                    )
                    SearchField(
                        query = query,
                        onQueryChange = { query = it },
                        hint = stringResource(R.string.search_apps),
                    )
                }
            }
            appSection(selectedLabel, selected, isSelected, onSelectedChange)
            appSection(null, others, isSelected, onSelectedChange)
            if (apps != null && found.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(R.string.search_nothing, query.trim()),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(Spacing.extraLarge),
                    )
                }
            }
        }
    }
}

private fun LazyListScope.appSection(
    label: String?,
    apps: List<PickableApp>,
    isSelected: (PickableApp) -> Boolean,
    onSelectedChange: (packageName: String, selected: Boolean) -> Unit,
) {
    if (apps.isEmpty()) return
    item(key = label ?: "all") {
        SectionLabel(
            text = label ?: stringResource(R.string.all_apps),
            modifier = Modifier.widthIn(max = Sizes.contentMaxWidth).fillMaxWidth(),
        )
    }
    items(apps, key = { it.app.packageName }) { item ->
        val on = isSelected(item)
        TileRow(
            title = item.app.label,
            leading = { AppIcon(item.app.packageName, modifier = Modifier.size(Sizes.appIconSmall)) },
            trailing = { RowSwitch(checked = on) },
            modifier =
                Modifier
                    .widthIn(max = Sizes.contentMaxWidth)
                    .clip(MaterialTheme.shapes.medium)
                    .toggleable(
                        value = on,
                        role = Role.Switch,
                        onValueChange = { onSelectedChange(item.app.packageName, it) },
                    ),
        )
    }
}
