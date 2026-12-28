package com.utilitytrail.app.core.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.utilitytrail.app.core.model.ArcSize
import com.utilitytrail.app.core.model.ArcTrack
import com.utilitytrail.app.core.model.HandleSize
import com.utilitytrail.app.core.model.HandleStyle
import com.utilitytrail.app.core.model.IconSize
import com.utilitytrail.app.core.model.KeyMap
import com.utilitytrail.app.core.model.PanelLayout
import com.utilitytrail.app.core.model.PanelSection
import com.utilitytrail.app.core.model.PanelTheme
import com.utilitytrail.app.core.model.SidebarAccent
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class DataStoreSidebarRepository
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : SidebarRepository {
        override val settings: Flow<SidebarSettings> =
            dataStore.data
                .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
                .map { preferences -> preferences.toSidebarSettings() }
                .distinctUntilChanged()

        override suspend fun update(transform: (SidebarSettings) -> SidebarSettings) {
            dataStore.edit { preferences ->
                val settings = transform(preferences.toSidebarSettings())
                preferences[Keys.Enabled] = settings.enabled
                preferences[Keys.Everywhere] = settings.showEverywhere
                preferences[Keys.OnLeft] = settings.side == SidebarSide.Left
                preferences[Keys.Position] = settings.position.coerceIn(0f, 1f)
                preferences[Keys.FreePlacement] = settings.freePlacement
                val floatingAt = settings.floatingAt.takeIf { settings.freePlacement }
                if (floatingAt == null) {
                    preferences.remove(Keys.FloatingAt)
                } else {
                    preferences[Keys.FloatingAt] = floatingAt.coerceIn(0f, 1f)
                }
                preferences[Keys.Accent] = settings.accent.key
                preferences[Keys.HandleStyle] = settings.handleStyle.key
                preferences[Keys.HandleSize] = settings.handleSize.key
                preferences[Keys.HandleOpacity] = settings.handleOpacity.coerceIn(0f, 1f)
                preferences[Keys.PanelLayout] = settings.panelLayout.key
                preferences[Keys.PanelOpacity] = settings.panelOpacity.coerceIn(0f, 1f)
                preferences[Keys.PanelTheme] = settings.panelTheme.key
                preferences[Keys.IconSize] = settings.iconSize.key
                preferences[Keys.Dim] = settings.dim.coerceIn(0f, 1f)
                preferences[Keys.ArcSize] = settings.arcSize.key
                preferences[Keys.ArcTiles] = settings.arcTiles
                preferences[Keys.ArcTrack] = settings.arcTrack.key
                preferences[Keys.ArcHaptics] = settings.arcHaptics
                preferences[Keys.ArcSwipe] = settings.arcSwipe
                preferences[Keys.HiddenSections] = settings.hiddenSections.map { it.key }.toSet()
                preferences[Keys.Hud] = settings.showHud
                preferences[Keys.EssentialKey] = settings.essentialKey
                preferences[Keys.KeyWhileClosed] = settings.keyWhileClosed.encode()
                preferences[Keys.KeyWhileOpen] = settings.keyWhileOpen.encode()
                val keyHeight = settings.keyHeight
                if (keyHeight == null) {
                    preferences.remove(Keys.KeyHeight)
                } else {
                    preferences[Keys.KeyHeight] = keyHeight.coerceIn(0f, 1f)
                }
                preferences[Keys.HideHandle] = settings.hideHandle
                preferences[Keys.Shortcuts] = settings.shortcuts.joinToString(SEPARATOR)
                preferences[Keys.AddedGames] = settings.addedGames
                preferences[Keys.RemovedGames] = settings.removedGames
            }
        }

        private fun Preferences.toSidebarSettings(): SidebarSettings {
            val defaults = SidebarSettings()
            return SidebarSettings(
                enabled = this[Keys.Enabled] ?: defaults.enabled,
                showEverywhere = this[Keys.Everywhere] ?: defaults.showEverywhere,
                side = if (this[Keys.OnLeft] == true) SidebarSide.Left else SidebarSide.Right,
                position = this[Keys.Position] ?: defaults.position,
                freePlacement = this[Keys.FreePlacement] ?: defaults.freePlacement,
                floatingAt = this[Keys.FloatingAt],
                accent = SidebarAccent.entries.find { it.key == this[Keys.Accent] } ?: defaults.accent,
                handleStyle =
                    HandleStyle.entries.find { it.key == this[Keys.HandleStyle] } ?: defaults.handleStyle,
                handleSize = HandleSize.entries.find { it.key == this[Keys.HandleSize] } ?: defaults.handleSize,
                handleOpacity = this[Keys.HandleOpacity] ?: defaults.handleOpacity,
                panelLayout =
                    PanelLayout.entries.find { it.key == this[Keys.PanelLayout] } ?: defaults.panelLayout,
                panelOpacity = this[Keys.PanelOpacity] ?: defaults.panelOpacity,
                panelTheme = PanelTheme.entries.find { it.key == this[Keys.PanelTheme] } ?: defaults.panelTheme,
                iconSize = IconSize.entries.find { it.key == this[Keys.IconSize] } ?: defaults.iconSize,
                dim = this[Keys.Dim] ?: defaults.dim,
                arcSize = ArcSize.entries.find { it.key == this[Keys.ArcSize] } ?: defaults.arcSize,
                arcTiles = this[Keys.ArcTiles] ?: defaults.arcTiles,
                arcTrack = ArcTrack.entries.find { it.key == this[Keys.ArcTrack] } ?: defaults.arcTrack,
                arcHaptics = this[Keys.ArcHaptics] ?: defaults.arcHaptics,
                arcSwipe = this[Keys.ArcSwipe] ?: defaults.arcSwipe,
                hiddenSections =
                    PanelSection.entries.filter { it.key in this[Keys.HiddenSections].orEmpty() }.toSet(),
                showHud = this[Keys.Hud] ?: defaults.showHud,
                essentialKey = this[Keys.EssentialKey] ?: defaults.essentialKey,
                keyWhileClosed = this[Keys.KeyWhileClosed]?.let(KeyMap::decode) ?: defaults.keyWhileClosed,
                keyWhileOpen = this[Keys.KeyWhileOpen]?.let(KeyMap::decode) ?: defaults.keyWhileOpen,
                keyHeight = this[Keys.KeyHeight],
                hideHandle = this[Keys.HideHandle] ?: defaults.hideHandle,
                shortcuts =
                    this[Keys.Shortcuts]?.split(SEPARATOR)?.filter { it.isNotEmpty() } ?: defaults.shortcuts,
                addedGames = this[Keys.AddedGames].orEmpty(),
                removedGames = this[Keys.RemovedGames].orEmpty(),
            )
        }

        private object Keys {
            val Enabled = booleanPreferencesKey("sidebar_enabled")
            val Everywhere = booleanPreferencesKey("sidebar_everywhere")
            val OnLeft = booleanPreferencesKey("sidebar_on_left")
            val Position = floatPreferencesKey("sidebar_position")
            val HandleStyle = stringPreferencesKey("sidebar_handle_style")
            val HandleSize = stringPreferencesKey("sidebar_handle_size")
            val HandleOpacity = floatPreferencesKey("sidebar_handle_opacity")
            val PanelLayout = stringPreferencesKey("sidebar_panel_layout")
            val PanelOpacity = floatPreferencesKey("sidebar_panel_opacity")
            val FreePlacement = booleanPreferencesKey("sidebar_free_placement")
            val FloatingAt = floatPreferencesKey("sidebar_floating_at")
            val Accent = stringPreferencesKey("sidebar_accent")
            val PanelTheme = stringPreferencesKey("sidebar_panel_theme")
            val IconSize = stringPreferencesKey("sidebar_icon_size")
            val Dim = floatPreferencesKey("sidebar_dim")
            val ArcSize = stringPreferencesKey("sidebar_arc_size")
            val ArcTiles = booleanPreferencesKey("sidebar_arc_tiles")
            val ArcTrack = stringPreferencesKey("sidebar_arc_track")
            val ArcHaptics = booleanPreferencesKey("sidebar_arc_haptics")
            val ArcSwipe = booleanPreferencesKey("sidebar_arc_swipe")
            val HiddenSections = stringSetPreferencesKey("sidebar_hidden_sections")
            val Hud = booleanPreferencesKey("sidebar_hud")
            val EssentialKey = booleanPreferencesKey("sidebar_essential_key")
            val KeyWhileClosed = stringPreferencesKey("sidebar_key_while_closed")
            val KeyWhileOpen = stringPreferencesKey("sidebar_key_while_open")
            val KeyHeight = floatPreferencesKey("sidebar_key_height")
            val HideHandle = booleanPreferencesKey("sidebar_hide_handle")
            val Shortcuts = stringPreferencesKey("sidebar_shortcuts")
            val AddedGames = stringSetPreferencesKey("sidebar_added_games")
            val RemovedGames = stringSetPreferencesKey("sidebar_removed_games")
        }

        private companion object {
            /** Not allowed in package names. */
            const val SEPARATOR = ","
        }
    }
