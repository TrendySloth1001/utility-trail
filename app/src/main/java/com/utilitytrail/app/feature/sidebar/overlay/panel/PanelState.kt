package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.utilitytrail.app.R
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.PanelSection
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.feature.sidebar.controls.ControlsState
import com.utilitytrail.app.feature.sidebar.controls.DeviceControls
import com.utilitytrail.app.feature.sidebar.key.KeyAnchor
import com.utilitytrail.app.feature.sidebar.stats.PerformanceSample
import kotlinx.coroutines.flow.StateFlow

data class PanelState(
    val settings: SidebarSettings,
    /** Only measured while collected. */
    val stats: StateFlow<List<PerformanceSample>>,
    val controls: ControlsState,
    val clips: List<String>,
    /** In elapsed realtime, or null outside a game. */
    val sessionStartedAt: Long?,
    /** Where the user left off, so a control they use often is one tap away. */
    val startTab: PanelTab = PanelTab.Apps,
    /** The key it was opened with, or null for the handle. */
    val anchor: KeyAnchor? = null,
    /** The app the key picked. Goes around, so it can be below zero or past the last app. */
    val selection: Int? = null,
)

enum class PanelTab(
    @param:StringRes val title: Int,
    @param:DrawableRes val icon: Int,
    /** Null for the tab that is always there. */
    val section: PanelSection? = null,
) {
    Apps(R.string.panel_apps, R.drawable.ic_apps),
    Controls(R.string.panel_controls, R.drawable.ic_settings, PanelSection.Controls),
    Stats(R.string.panel_stats, R.drawable.ic_stats, PanelSection.Stats),
    Clipboard(R.string.panel_clipboard, R.drawable.ic_clipboard, PanelSection.Clipboard),
    ;

    companion object {
        fun shownFor(settings: SidebarSettings): List<PanelTab> =
            entries.filter { it.section == null || it.section !in settings.hiddenSections }
    }
}

class PanelActions(
    val loadApps: suspend () -> List<InstalledApp>,
    val openApp: (packageName: String) -> Unit,
    val editShortcuts: () -> Unit,
    val setHud: (Boolean) -> Unit,
    val controls: DeviceControls,
    val saveClipboard: (onResult: (saved: Boolean) -> Unit) -> Unit,
    val copyClip: (String) -> Unit,
    val removeClip: (String) -> Unit,
    val close: () -> Unit,
    val onTabChange: (PanelTab) -> Unit,
    /** Called once the closing animation is done. */
    val onHidden: () -> Unit,
)
