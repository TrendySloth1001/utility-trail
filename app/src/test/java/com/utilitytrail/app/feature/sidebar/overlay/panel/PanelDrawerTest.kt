package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.model.PanelLayout
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import com.utilitytrail.app.feature.sidebar.controls.ControlsState
import com.utilitytrail.app.feature.sidebar.controls.DeviceControls
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment

@RunWith(AndroidJUnit4::class)
class PanelDrawerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val visible = MutableTransitionState(true)
    private var hidden = false

    @Test
    fun `sits level with the handle and stays on screen`() {
        val screen = Size(1000f, 2000f)
        val middle = PanelPlacement(screen, Offset(1000f, 900f), 28f, 16f, onLeft = false, docked = true)
        assertThat(middle.top(600f)).isEqualTo(600f)
        assertThat(middle.left(400f)).isEqualTo(600f)

        val high = PanelPlacement(screen, Offset(0f, 60f), 28f, 16f, onLeft = true, docked = true)
        assertThat(high.top(600f)).isEqualTo(16f)
        assertThat(high.left(400f)).isEqualTo(0f)
    }

    @Test
    fun `opens beside a handle away from the edges`() {
        val screen = Size(2000f, 1000f)

        val right = PanelPlacement(screen, Offset(1500f, 500f), 60f, 16f, onLeft = false, docked = false)
        assertThat(right.left(400f)).isEqualTo(1070f)
        val under = PanelPlacement(screen, Offset(900f, 0f), 60f, 16f, onLeft = false, docked = false, centered = true)
        assertThat(under.left(400f)).isEqualTo(700f)
        val left = PanelPlacement(screen, Offset(300f, 500f), 60f, 16f, onLeft = true, docked = false)
        assertThat(left.left(400f)).isEqualTo(330f)
    }

    @Test
    fun `pushing it back to the right edge closes it`() {
        show(SidebarSettings(panelLayout = PanelLayout.Slim))
        pushOut(distance = 120f, toRight = true)

        assertThat(hidden).isTrue()
    }

    @Test
    fun `pushing it back to the left edge closes it`() {
        show(SidebarSettings(panelLayout = PanelLayout.Slim, side = SidebarSide.Left))
        pushOut(distance = 120f, toRight = false)

        assertThat(hidden).isTrue()
    }

    @Test
    fun `a small push springs back`() {
        show(SidebarSettings(panelLayout = PanelLayout.Slim))
        pushOut(distance = 30f, toRight = true)

        assertThat(visible.targetState).isTrue()
        composeRule.onNodeWithContentDescription("More tools").assertIsDisplayed()
    }

    @Test
    fun `tapping the handle in its side closes it`() {
        show(SidebarSettings(panelLayout = PanelLayout.Full))

        composeRule.onNodeWithContentDescription("Close sidebar").performClick()
        composeRule.waitForIdle()

        assertThat(hidden).isTrue()
    }

    @Test
    fun `slim turns into the full panel`() {
        show(SidebarSettings(panelLayout = PanelLayout.Slim))

        composeRule.onNodeWithContentDescription("More tools").performClick()

        composeRule.onNodeWithText("Apps").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Controls").assertIsDisplayed()
    }

    private fun pushOut(
        distance: Float,
        toRight: Boolean,
    ) {
        val start =
            composeRule
                .onNodeWithContentDescription("Close sidebar")
                .fetchSemanticsNode()
                .boundsInRoot.center
        composeRule.onRoot().performTouchInput {
            val end = start + Offset(distance.dp.toPx() * if (toRight) 1 else -1, 0f)
            swipe(start, end, durationMillis = 1500)
        }
        composeRule.waitForIdle()
    }

    private fun show(settings: SidebarSettings) {
        composeRule.setContent {
            UtilityTrailTheme {
                SidebarPanel(
                    visible = visible,
                    state = PanelState(settings, MutableStateFlow(emptyList()), ControlsState(), emptyList(), null),
                    actions =
                        PanelActions(
                            loadApps = { emptyList() },
                            openApp = {},
                            editShortcuts = {},
                            setHud = {},
                            controls = DeviceControls(RuntimeEnvironment.getApplication()),
                            saveClipboard = {},
                            copyClip = {},
                            removeClip = {},
                            close = { visible.targetState = false },
                            onTabChange = {},
                            onHidden = { hidden = true },
                        ),
                )
            }
        }
    }
}
