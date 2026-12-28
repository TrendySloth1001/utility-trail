package com.utilitytrail.app.feature.sidebar.overlay.panel

import android.provider.Settings
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.model.PanelLayout
import com.utilitytrail.app.core.model.PanelSection
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.feature.sidebar.controls.ControlsState
import com.utilitytrail.app.feature.sidebar.controls.DeviceControls
import com.utilitytrail.app.feature.sidebar.controls.allowBrightness
import com.utilitytrail.app.feature.sidebar.stats.PerformanceSample
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class PanelTabsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val stats = MutableStateFlow(emptyList<PerformanceSample>())

    @Test
    fun `chips turn controls on and off`() {
        val controls = DeviceControls(RuntimeEnvironment.getApplication())
        composeRule.setContent {
            val state by controls.state.collectAsState()
            UtilityTrailTheme {
                ControlsTab(
                    state = PanelState(SidebarSettings(), stats, state, emptyList(), null),
                    actions = actions(controls),
                )
            }
        }

        val chip = composeRule.onNodeWithText("Rotation").performScrollTo()
        chip.assertIsOff()
        chip.performClick()
        chip.assertIsOn()
        assertThat(controls.state.value.rotationLocked).isTrue()
        chip.performClick()
        chip.assertIsOff()
    }

    @Test
    fun `shows frame rate with its low and average`() {
        stats.value = listOf(sample(frameRate = 40f), sample(frameRate = 60f))
        composeRule.setContent { UtilityTrailTheme { StatsTab(stats = stats, sessionStartedAt = null) } }

        composeRule.onNodeWithText("60 FPS").assertIsDisplayed()
        composeRule.onNodeWithText("Low 40 · Avg 50").assertIsDisplayed()
    }

    @Test
    fun `leaves out frame rate without Shizuku`() {
        stats.value = listOf(sample(frameRate = null))
        composeRule.setContent { UtilityTrailTheme { StatsTab(stats = stats, sessionStartedAt = null) } }

        composeRule.onNodeWithText("FPS", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Memory used").assertIsDisplayed()
    }

    @Test
    fun `opens on the tab used last and reports changes`() {
        val controls = DeviceControls(RuntimeEnvironment.getApplication())
        val opened = mutableListOf<PanelTab>()
        composeRule.setContent {
            UtilityTrailTheme {
                SidebarPanel(
                    visible = MutableTransitionState(true),
                    state =
                        PanelState(FullPanel, stats, ControlsState(), emptyList(), null, PanelTab.Clipboard),
                    actions = actions(controls, onTabChange = opened::add),
                )
            }
        }

        composeRule.onNodeWithText("Save copied text").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Controls").performClick()
        composeRule.onNodeWithText("Rotation").assertIsDisplayed()
        assertThat(opened).containsExactly(PanelTab.Controls)
    }

    @Test
    fun `leaves out tools the user turned off`() {
        val controls = DeviceControls(RuntimeEnvironment.getApplication())
        val settings = mutableStateOf(FullPanel.copy(hiddenSections = setOf(PanelSection.Stats)))
        composeRule.setContent {
            UtilityTrailTheme {
                SidebarPanel(
                    visible = MutableTransitionState(true),
                    state = PanelState(settings.value, stats, ControlsState(), emptyList(), null, PanelTab.Stats),
                    actions = actions(controls),
                )
            }
        }

        // It was used last, but is gone, so the apps open.
        composeRule.onNodeWithContentDescription("Stats").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Apps").assertIsSelected()
        composeRule.onNodeWithContentDescription("Clipboard").assertIsDisplayed()

        // With only the apps left there is nothing to switch between.
        settings.value = FullPanel.copy(hiddenSections = PanelSection.entries.toSet())
        composeRule.onNodeWithContentDescription("Apps").assertDoesNotExist()
        composeRule.onNodeWithText("Apps").assertIsDisplayed()
    }

    @Test
    fun `asks for access before showing the brightness slider`() {
        val controls = DeviceControls(RuntimeEnvironment.getApplication())
        composeRule.setContent {
            UtilityTrailTheme {
                ControlsTab(PanelState(SidebarSettings(), stats, ControlsState(), emptyList(), null), actions(controls))
            }
        }

        composeRule.onNodeWithContentDescription("Brightness").assertDoesNotExist()
        composeRule.onNodeWithText("Allow brightness control").performClick()

        val opened = shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertThat(opened.action).isEqualTo(Settings.ACTION_MANAGE_WRITE_SETTINGS)
    }

    @Test
    fun `sliders can be set by screen readers`() {
        RuntimeEnvironment.getApplication().allowBrightness(true)
        val controls = DeviceControls(RuntimeEnvironment.getApplication()).apply { refresh() }
        composeRule.setContent {
            val state by controls.state.collectAsState()
            UtilityTrailTheme {
                ControlsTab(PanelState(SidebarSettings(), stats, state, emptyList(), null), actions(controls))
            }
        }

        composeRule.onNodeWithContentDescription("Brightness").performSemanticsAction(SemanticsActions.SetProgress) {
            it(0.8f)
        }

        assertThat(controls.state.value.brightness).isEqualTo(0.8f)
        composeRule.onNodeWithText("Auto").assertIsOff()
    }

    @Test
    fun `leaves out a battery level the device does not report`() {
        assertThat(clockAndBattery("22:41", 53) { "$it%" }).isEqualTo("22:41  53%")
        assertThat(clockAndBattery("22:41", Int.MIN_VALUE) { "$it%" }).isEqualTo("22:41")
    }

    private fun actions(
        controls: DeviceControls,
        onTabChange: (PanelTab) -> Unit = {},
    ) = PanelActions(
        loadApps = { emptyList() },
        openApp = {},
        editShortcuts = {},
        setHud = {},
        controls = controls,
        saveClipboard = {},
        copyClip = {},
        removeClip = {},
        close = {},
        onTabChange = onTabChange,
        onHidden = {},
    )

    private fun sample(frameRate: Float?) =
        PerformanceSample(
            frameRate = frameRate,
            refreshRateHz = 120,
            cpuSpeed = 0.5f,
            batteryTemperature = 36f,
            heat = null,
            memoryUsed = 0.6f,
            memoryFreeBytes = 4_000_000_000,
            batteryPercent = 80,
            downloadBytesPerSecond = 0,
        )
}

private val FullPanel = SidebarSettings(panelLayout = PanelLayout.Full)
