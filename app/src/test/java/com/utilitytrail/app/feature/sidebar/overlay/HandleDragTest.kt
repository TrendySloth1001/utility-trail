package com.utilitytrail.app.feature.sidebar.overlay

import android.app.Application
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.data.AppsRepository
import com.utilitytrail.app.core.data.ClipsRepository
import com.utilitytrail.app.core.data.SidebarRepository
import com.utilitytrail.app.core.model.InstalledApp
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import com.utilitytrail.app.feature.sidebar.FloatingAppLauncher
import com.utilitytrail.app.feature.sidebar.SidebarPermissions
import com.utilitytrail.app.feature.sidebar.VisibleAppsMonitor
import com.utilitytrail.app.feature.sidebar.controls.DeviceControls
import com.utilitytrail.app.feature.sidebar.fps.DirectFrameRate
import com.utilitytrail.app.feature.sidebar.fps.FrameRateAccess
import com.utilitytrail.app.feature.sidebar.fps.FrameRateMonitor
import com.utilitytrail.app.feature.sidebar.key.EssentialKey
import com.utilitytrail.app.feature.sidebar.stats.PerformanceMonitor
import com.utilitytrail.app.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowWindowManagerImpl
import java.time.Duration

/** Picks up the real handle in its real window. The screen is 800 x 360 pixels. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w800dp-h360dp-land-mdpi")
class HandleDragTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val context = RuntimeEnvironment.getApplication()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val repository = FakeSidebarRepository()
    private val essentialKey = EssentialKey()
    private val overlay = SidebarOverlay(context, scope, dependencies(context), onUserAction = {})

    @After
    fun tearDown() {
        overlay.hide()
        scope.cancel()
    }

    @Test
    fun `follows the finger and glides to the nearest edge`() {
        overlay.show(repository.settings.value, inGame = true)

        val (x, y) = holdAndDrag(toX = 250f, toY = 200f)
        assertThat(x).isWithin(1f).of(250f)
        assertThat(y).isWithin(1f).of(200f)
        drop(250f, 200f)

        assertThat(repository.settings.value.side).isEqualTo(SidebarSide.Left)
        assertThat(params().x).isEqualTo(0)
        assertThat(center().second).isWithin(1f).of(200f)
    }

    @Test
    fun `stays where it is dropped when it may float`() {
        repository.settings.update { it.copy(freePlacement = true) }
        overlay.show(repository.settings.value, inGame = true)

        holdAndDrag(toX = 500f, toY = 120f)
        drop(500f, 120f)

        assertThat(center().first).isWithin(1f).of(500f)
        assertThat(center().second).isWithin(1f).of(120f)
        assertThat(repository.settings.value.floatingAt).isWithin(0.01f).of(500f / 800f)
    }

    @Test
    fun `can be caught again while it glides`() {
        overlay.show(repository.settings.value, inGame = true)
        holdAndDrag(toX = 300f, toY = 200f)
        touch(MotionEvent.ACTION_UP, 300f, 200f)
        pass(50)

        holdAndDrag(toX = 700f, toY = 100f)
        drop(700f, 100f)

        assertThat(repository.settings.value.side).isEqualTo(SidebarSide.Right)
        assertThat(center().second).isWithin(1f).of(100f)
    }

    @Test
    fun `hides the handle only while the key can replace it`() {
        overlay.show(SidebarSettings(essentialKey = true, hideHandle = true), inGame = true)
        assertThat(handle().visibility).isEqualTo(View.VISIBLE)

        essentialKey.setConnected(true)
        pass(50)
        assertThat(handle().visibility).isEqualTo(View.INVISIBLE)
        assertThat(params().alpha).isEqualTo(0f)
        assertThat(params().flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE).isNotEqualTo(0)

        essentialKey.setConnected(false)
        pass(50)
        assertThat(handle().visibility).isEqualTo(View.VISIBLE)
        assertThat(params().alpha).isEqualTo(1f)
    }

    @Test
    fun `hears the key only while the sidebar is there`() {
        assertThat(essentialKey.target).isNull()
        overlay.show(SidebarSettings(essentialKey = false), inGame = true)
        assertThat(essentialKey.target).isNull()
        overlay.show(SidebarSettings(essentialKey = true), inGame = true)
        assertThat(essentialKey.target).isNotNull()
        overlay.hide()
        assertThat(essentialKey.target).isNull()
    }

    private fun holdAndDrag(
        toX: Float,
        toY: Float,
    ): Pair<Float, Float> {
        val (x, y) = center()
        touch(MotionEvent.ACTION_DOWN, x, y)
        pass(ViewConfiguration.getLongPressTimeout() + 300L)
        touch(MotionEvent.ACTION_MOVE, toX, toY)
        return center()
    }

    private fun drop(
        x: Float,
        y: Float,
    ) {
        touch(MotionEvent.ACTION_UP, x, y)
        pass(1_000)
    }

    private fun touch(
        action: Int,
        x: Float,
        y: Float,
    ) {
        val now = SystemClock.uptimeMillis()
        val event = MotionEvent.obtain(now, now, action, x, y, 0)
        handle().dispatchTouchEvent(event)
        event.recycle()
    }

    private fun pass(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))

    private fun handle(): EdgeHandleView {
        val windows = Shadow.extract<ShadowWindowManagerImpl>(context.getSystemService(WindowManager::class.java))
        return windows.views.filterIsInstance<EdgeHandleView>().single()
    }

    private fun params() = handle().layoutParams as WindowManager.LayoutParams

    private fun center() = params().let { Pair(it.x + it.width / 2f, it.y + it.height / 2f) }

    private fun dependencies(context: Application): OverlayDependencies {
        val apps =
            object : AppsRepository {
                override suspend fun installedApps() = emptyList<InstalledApp>()

                override fun isGameByDefault(packageName: String) = false
            }
        val clips =
            object : ClipsRepository {
                override val clips: Flow<List<String>> = flowOf(emptyList())

                override suspend fun add(text: String) = Unit

                override suspend fun remove(text: String) = Unit
            }
        val frameRate =
            FrameRateMonitor(
                context,
                FrameRateAccess(context, SidebarPermissions(context)),
                DirectFrameRate(VisibleAppsMonitor(context), repository, apps),
            )
        return OverlayDependencies(
            apps = apps,
            sidebar = repository,
            clips = clips,
            controls = DeviceControls(context),
            performance = PerformanceMonitor(context, frameRate),
            launcher = FloatingAppLauncher(context),
            essentialKey = essentialKey,
        )
    }

    private class FakeSidebarRepository : SidebarRepository {
        override val settings = MutableStateFlow(SidebarSettings())

        override suspend fun update(transform: (SidebarSettings) -> SidebarSettings) = settings.update(transform)
    }
}
