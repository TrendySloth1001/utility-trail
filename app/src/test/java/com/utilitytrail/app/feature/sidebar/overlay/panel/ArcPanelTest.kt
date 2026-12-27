package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.PanelLayout
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.feature.sidebar.controls.ControlsState
import com.utilitytrail.app.feature.sidebar.controls.DeviceControls
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment

@RunWith(AndroidJUnit4::class)
class ArcPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val opened = mutableListOf<String>()

    @Test
    fun `opens an app`() {
        show(count = 3)

        composeRule.onNodeWithContentDescription("App 1").performClick()

        assertThat(opened).containsExactly("app1")
    }

    @Test
    fun `turns to reach apps that do not fit`() {
        show(count = 12)
        composeRule.onNodeWithContentDescription("App 0").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("App 11").assertDoesNotExist()

        repeat(3) { composeRule.onRoot().performTouchInput { swipeUp() } }

        composeRule.onNodeWithContentDescription("App 11").assertIsDisplayed()
    }

    @Test
    fun `expands to the full panel`() {
        show(count = 3)

        composeRule.onNodeWithContentDescription("Open the full panel").performClick()

        composeRule.onNodeWithContentDescription("Controls").assertIsDisplayed()
        composeRule.onNodeWithText("App 1").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Open the full panel").assertDoesNotExist()
    }

    @Test
    fun `tells when it is fully closed`() {
        val visible = MutableTransitionState(true)
        var hidden = false
        show(count = 3, visible = visible, onHidden = { hidden = true })

        visible.targetState = false
        composeRule.waitForIdle()

        assertThat(hidden).isTrue()
    }

    @Test
    fun `keeps every app apart and within reach`() {
        for (count in 1..20) {
            val arc = ArcGeometry(count, radius = 112f, tile = 56f)
            val first = arc.position(arc.angle(0, arc.maxRotation), onLeft = true)
            assertThat(first.x).isAtLeast(56f / 2)
            if (count > 1) {
                val second = arc.position(arc.angle(1, arc.maxRotation), onLeft = true)
                assertThat((second - first).getDistance()).isAtLeast(56f)
            }
        }
    }

    private fun show(
        count: Int,
        visible: MutableTransitionState<Boolean> = MutableTransitionState(true),
        onHidden: () -> Unit = {},
    ) {
        val apps = List(count) { InstalledApp("app$it", "App $it", isGameByDefault = false) }
        val settings = SidebarSettings(panelLayout = PanelLayout.Arc, shortcuts = apps.map { it.packageName })
        composeRule.setContent {
            UtilityTrailTheme {
                SidebarPanel(
                    visible = visible,
                    state = PanelState(settings, MutableStateFlow(emptyList()), ControlsState(), emptyList(), null),
                    actions =
                        PanelActions(
                            loadApps = { apps },
                            openApp = opened::add,
                            editShortcuts = {},
                            setHud = {},
                            controls = DeviceControls(RuntimeEnvironment.getApplication()),
                            saveClipboard = {},
                            copyClip = {},
                            removeClip = {},
                            close = {},
                            onTabChange = {},
                            onHidden = onHidden,
                        ),
                )
            }
        }
    }
}
