package com.utilitytrail.app.feature.sidebar.overlay.panel

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.MonotonicFrameClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.PanelLayout
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.feature.sidebar.controls.ControlsState
import com.utilitytrail.app.feature.sidebar.controls.DeviceControls
import com.utilitytrail.app.feature.sidebar.overlay.ScreenEdge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import kotlin.math.abs
import kotlin.math.sign

@RunWith(AndroidJUnit4::class)
class ArcPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val opened = mutableListOf<String>()
    private var closed = false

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

        // Backward from the first app comes the last one.
        turn(degrees = 40f)

        composeRule.onNodeWithContentDescription("App 11").assertIsDisplayed()
        assertThat(opened).isEmpty()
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
            val first = arc.position(arc.angle(0, arc.start), ScreenEdge.Left)
            assertThat(first.x).isAtLeast(56f / 2)
            if (count > 1) {
                val second = arc.position(arc.angle(1, arc.start), ScreenEdge.Left)
                assertThat((second - first).getDistance()).isAtLeast(56f)
            }
        }
    }

    @Test
    fun `turns even if every app fits`() {
        show(count = 3)
        val before = top("App 1")

        turn(degrees = 48f)

        assertThat(top("App 1")).isGreaterThan(before)
    }

    @Test
    fun `a touch while spinning stops it without opening an app`() {
        show(count = 12)
        val middle = middle()
        composeRule.mainClock.autoAdvance = false
        composeRule.onRoot().performTouchInput { swipeUp(durationMillis = 60) }
        composeRule.mainClock.advanceTimeBy(100)

        composeRule.onRoot().performTouchInput { click(middle - Offset(ArcRadius.toPx(), 0f)) }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertThat(opened).isEmpty()
        assertThat(closed).isFalse()
    }

    @Test
    fun `stops with an app in each place`() =
        runTest {
            val arc = ArcGeometry(12, radius = 112f, tile = 56f)
            for (velocity in listOf(0f, 40f, -300f, 900f, -5000f)) {
                val dial = ArcDial(arc, CoroutineScope(coroutineContext + TestFrames()))
                dial.turnBy(7f)
                dial.release(velocity)
                testScheduler.advanceUntilIdle()

                assertThat(dial.rotation).isWithin(0.1f).of(arc.nearestStop(dial.rotation))
                if (abs(velocity) > 200f) assertThat(sign(dial.rotation - arc.start)).isEqualTo(sign(velocity))
            }
        }

    @Test
    fun `goes around without a visible jump`() {
        for (count in 2..20) {
            val arc = ArcGeometry(count, radius = 112f, tile = 56f)
            for (tenth in 0..7200) {
                val before = arc.angle(0, tenth / 10f)
                val after = arc.angle(0, (tenth + 1) / 10f)
                if (abs(after - before) > 1f) {
                    assertThat(arc.visibility(before)).isLessThan(0.05f)
                    assertThat(arc.visibility(after)).isLessThan(0.05f)
                }
            }
        }
    }

    @Test
    fun `follows the finger on both sides`() {
        val down = Offset(0f, 10f)

        assertThat(dragDegrees(Offset(100f, 0f), down, ScreenEdge.Left, radius = 100f)).isGreaterThan(5f)
        assertThat(dragDegrees(Offset(-100f, 0f), down, ScreenEdge.Right, radius = 100f)).isGreaterThan(5f)
        // Straight away from the center doesn't turn it.
        assertThat(dragDegrees(Offset(100f, 0f), Offset(10f, 0f), ScreenEdge.Left, radius = 100f)).isEqualTo(0f)
    }

    @Test
    fun `a swipe from the middle opens the app it points at`() {
        show(count = 3, swipe = true)

        swipeToward("App 2")

        assertThat(opened).containsExactly("app2")
    }

    @Test
    fun `sliding back cancels the swipe`() {
        show(count = 3, swipe = true)
        val middle = middle() - InsideEdge
        val toward = center("App 0") - middle

        composeRule.onRoot().performTouchInput {
            down(middle)
            moveBy(toward / 2f)
            moveBy(toward / -2f)
            up()
        }

        assertThat(opened).isEmpty()
    }

    @Test
    fun `rolling still turns the dial with swipes on`() {
        show(count = 3, swipe = true)
        val before = top("App 1")

        turn(degrees = 48f)

        assertThat(top("App 1")).isGreaterThan(before)
        assertThat(opened).isEmpty()
    }

    @Test
    fun `a swipe from the middle opens nothing unless turned on`() {
        show(count = 3)

        swipeToward("App 2")

        assertThat(opened).isEmpty()
    }

    private fun swipeToward(app: String) {
        val middle = middle() - InsideEdge
        val target = center(app)
        composeRule.onRoot().performTouchInput { swipe(middle, middle + (target - middle) / 2f, durationMillis = 120) }
        composeRule.waitForIdle()
    }

    private fun center(app: String) =
        composeRule
            .onNodeWithContentDescription(app)
            .fetchSemanticsNode()
            .boundsInRoot.center

    /** Drags slowly, so it doesn't spin on. */
    private fun turn(degrees: Float) {
        val middle = middle()
        composeRule.onRoot().performTouchInput {
            val start = middle - Offset(ArcRadius.toPx(), 0f)
            val distance = degrees / ArcGeometry.DEGREES * ArcRadius.toPx() + viewConfiguration.touchSlop
            swipe(start, start + Offset(0f, distance), durationMillis = 2000)
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `fans into the screen from every edge`() {
        val arc = ArcGeometry(count = 3, radius = 100f, tile = 40f)
        ScreenEdge.entries.forEach { edge ->
            val inward = arc.position(0f, edge)
            assertThat((inward - edge.inward * 100f).getDistance()).isLessThan(0.1f)
            // A small move toward growing angles turns it by just as much.
            val moved = arc.position(1f, edge)
            assertThat(dragDegrees(inward, moved - inward, edge, radius = 100f)).isWithin(0.1f).of(1f)
        }
    }

    private fun middle() =
        composeRule
            .onNodeWithContentDescription("Open the full panel")
            .fetchSemanticsNode()
            .boundsInRoot.center

    private fun top(app: String) =
        composeRule
            .onNodeWithContentDescription(app)
            .fetchSemanticsNode()
            .boundsInRoot.top

    private fun show(
        count: Int,
        swipe: Boolean = false,
        visible: MutableTransitionState<Boolean> = MutableTransitionState(true),
        onHidden: () -> Unit = {},
    ) {
        val apps = List(count) { InstalledApp("app$it", "App $it", isGameByDefault = false) }
        val settings =
            SidebarSettings(
                panelLayout = PanelLayout.Arc,
                arcSwipe = swipe,
                shortcuts = apps.map { it.packageName },
            )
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
                            close = { closed = true },
                            onTabChange = {},
                            onHidden = onHidden,
                        ),
                )
            }
        }
    }
}

/** The middle of the arc is right at the edge, where a touch would miss the screen. */
private val InsideEdge = Offset(8f, 0f)
private val ArcRadius = Sizes.arcRadius

private class TestFrames : MonotonicFrameClock {
    private var nanos = 0L

    override suspend fun <R> withFrameNanos(onFrame: (Long) -> R): R {
        delay(FRAME_MILLIS)
        nanos += FRAME_MILLIS * 1_000_000
        return onFrame(nanos)
    }
}

private const val FRAME_MILLIS = 16L
