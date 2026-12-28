package com.utilitytrail.app.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.model.ArcSize
import com.utilitytrail.app.core.model.ArcTrack
import com.utilitytrail.app.core.model.HandleSize
import com.utilitytrail.app.core.model.HandleStyle
import com.utilitytrail.app.core.model.IconSize
import com.utilitytrail.app.core.model.KeyAction
import com.utilitytrail.app.core.model.KeyGesture
import com.utilitytrail.app.core.model.KeyMap
import com.utilitytrail.app.core.model.KeyTask
import com.utilitytrail.app.core.model.PanelLayout
import com.utilitytrail.app.core.model.PanelSection
import com.utilitytrail.app.core.model.PanelTheme
import com.utilitytrail.app.core.model.SidebarAccent
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DataStoreSidebarRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun TestScope.createRepository() =
        DataStoreSidebarRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) {
                File(temporaryFolder.root, "settings.preferences_pb")
            },
        )

    @Test
    fun `starts with defaults`() =
        runTest {
            assertThat(createRepository().settings.first()).isEqualTo(SidebarSettings())
        }

    @Test
    fun `adds shortcuts at the end and removes them`() =
        runTest {
            val repository = createRepository()

            repository.update { settings -> settings.withShortcut("maps", included = true) }
            repository.update { settings -> settings.withShortcut("com.whatsapp", included = false) }

            assertThat(repository.settings.first().shortcuts)
                .containsExactly("com.instagram.android", "maps")
                .inOrder()
        }

    @Test
    fun `stays empty after removing every shortcut`() =
        runTest {
            val repository = createRepository()

            SidebarSettings().shortcuts.forEach { shortcut ->
                repository.update { it.withShortcut(shortcut, included = false) }
            }

            assertThat(repository.settings.first().shortcuts).isEmpty()
        }

    @Test
    fun `user choice overrides game detection`() =
        runTest {
            val repository = createRepository()

            repository.update { it.withGame("undetected", isGame = true) }
            repository.update { it.withGame("detected", isGame = false) }
            val settings = repository.settings.first()

            assertThat(settings.isGame("undetected", isGameByDefault = false)).isTrue()
            assertThat(settings.isGame("detected", isGameByDefault = true)).isFalse()
        }

    @Test
    fun `turning a game off and on again restores it`() =
        runTest {
            val repository = createRepository()

            repository.update { it.withGame("detected", isGame = false) }
            repository.update { it.withGame("detected", isGame = true) }

            assertThat(repository.settings.first().isGame("detected", isGameByDefault = true)).isTrue()
        }

    @Test
    fun `keeps the handle on screen`() =
        runTest {
            val repository = createRepository()

            repository.update { it.copy(side = SidebarSide.Left, position = 1.4f) }
            val settings = repository.settings.first()

            assertThat(settings.side).isEqualTo(SidebarSide.Left)
            assertThat(settings.position).isEqualTo(1f)
        }

    @Test
    fun `stores every setting`() =
        runTest {
            val repository = createRepository()
            val changed =
                SidebarSettings(
                    enabled = true,
                    showEverywhere = true,
                    side = SidebarSide.Left,
                    position = 0.8f,
                    freePlacement = true,
                    floatingAt = 0.4f,
                    accent = SidebarAccent.Blue,
                    panelTheme = PanelTheme.Light,
                    iconSize = IconSize.Large,
                    dim = 0.5f,
                    arcSize = ArcSize.Wide,
                    arcTiles = true,
                    arcTrack = ArcTrack.None,
                    arcHaptics = false,
                    arcSwipe = true,
                    hiddenSections = setOf(PanelSection.Stats, PanelSection.Clipboard),
                    handleStyle = HandleStyle.Tab,
                    handleSize = HandleSize.Large,
                    handleOpacity = 0.3f,
                    panelLayout = PanelLayout.Slim,
                    panelOpacity = 0.6f,
                    showHud = true,
                    essentialKey = true,
                    keyWhileClosed =
                        KeyMap(KeyGesture.Press to KeyAction.Screenshot)
                            .with(KeyGesture.Hold, KeyTask(KeyAction.OpenApp, "com.example.maps")),
                    keyWhileOpen = KeyMap(KeyGesture.PressThrice to KeyAction.PreviousApp),
                    keyHeight = 0.4f,
                    hideHandle = true,
                    shortcuts = listOf("maps"),
                    addedGames = setOf("added"),
                    removedGames = setOf("removed"),
                )

            repository.update { changed }

            assertThat(repository.settings.first()).isEqualTo(changed)
        }
}
