package com.utilitytrail.app.feature.sidebar.key

import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.feature.sidebar.SidebarPermissions
import com.utilitytrail.app.feature.sidebar.fps.FrameRateAccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class EssentialSpaceTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val context = RuntimeEnvironment.getApplication()
    private val packages = context.packageManager
    private val access = FakeAccess()
    private val space = EssentialSpace(context, access, FrameRateAccess(context, SidebarPermissions(context)))
    private val notes = SpaceCommand.PACKAGES[0]
    private val recorder = SpaceCommand.PACKAGES[1]
    private val apps = SpaceCommand.PACKAGES[2]

    @Test
    fun `turning it off puts every app back the way it was`() =
        runBlocking<Unit> {
            install(notes, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            install(recorder, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
            // The user had this one off already.
            install(apps, PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER)

            assertThat(space.setStopped(true)).isTrue()
            assertThat(space.isStopped.value).isTrue()
            assertThat(space.stoppedHere).isTrue()
            assertThat(access.ran.map { it.packageName }).containsExactly(notes, recorder)

            assertThat(space.setStopped(false)).isTrue()
            assertThat(stateOf(notes)).isEqualTo(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            assertThat(stateOf(recorder)).isEqualTo(PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
            assertThat(stateOf(apps)).isEqualTo(PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER)
            assertThat(space.stoppedHere).isFalse()
        }

    @Test
    fun `keeps the earlier state if bringing them back fails`() =
        runBlocking<Unit> {
            install(notes, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)
            space.setStopped(true)
            access.works = false

            assertThat(space.setStopped(false)).isFalse()
            assertThat(space.stoppedHere).isTrue()
            assertThat(space.isStopped.value).isTrue()
        }

    @Test
    fun `brings back apps that were stopped from a computer`() =
        runBlocking<Unit> {
            install(notes, PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER)

            assertThat(space.setStopped(false)).isTrue()
            assertThat(access.ran).containsExactly(SpaceCommand(notes, SpaceCommand.Change.Enable))
        }

    @Test
    fun `commands reach only Nothing's three apps`() {
        assertThat(SpaceCommand(notes, SpaceCommand.Change.Stop).arguments)
            .isEqualTo(listOf("pm", "disable-user", "--user", "0", "com.nothing.ntessentialspace"))
        assertThat(runCatching { SpaceCommand("com.example.other", SpaceCommand.Change.Stop) }.isFailure).isTrue()
    }

    @Test
    fun `leads through pairing, then only needs the switch`() {
        var started = 0
        var switched: Boolean? = null
        val state = mutableStateOf(EssentialSpaceState(isStopped = false))
        composeRule.setContent {
            UtilityTrailTheme {
                EssentialSpaceScreen(
                    state = state.value,
                    actions = EssentialSpaceActions({ switched = it }, { started++ }, {}, {}, {}, {}),
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithText("Start").performScrollTo().performClick()
        assertThat(started).isEqualTo(1)

        state.value = EssentialSpaceState(isStopped = false, step = PairingStep.WaitingForCode)
        composeRule.onNodeWithText("Stop Essential Space").assertIsNotEnabled()
        composeRule.onNodeWithText("Cancel").assertExists()

        state.value = EssentialSpaceState(isStopped = true, isPaired = true)
        composeRule.onNodeWithText("Start").assertDoesNotExist()
        composeRule.onNodeWithText("Stop Essential Space").performClick()
        assertThat(switched).isFalse()
    }

    private fun install(
        packageName: String,
        state: Int,
    ) {
        val info =
            PackageInfo().apply {
                this.packageName = packageName
                applicationInfo =
                    ApplicationInfo().apply {
                        this.packageName = packageName
                        enabled = true
                    }
            }
        shadowOf(packages).installPackage(info)
        packages.setApplicationEnabledSetting(packageName, state, 0)
    }

    private fun stateOf(packageName: String) = packages.getApplicationEnabledSetting(packageName)

    private inner class FakeAccess : OwnAccess {
        val ran = mutableListOf<SpaceCommand>()
        var works = true
        override val isSupported = true
        override val isPaired = MutableStateFlow(true)
        override val step = MutableStateFlow(PairingStep.Idle)

        override fun pairAndRun(commands: List<SpaceCommand>) = Unit

        override fun cancel() = Unit

        override suspend fun run(commands: List<SpaceCommand>): Boolean {
            if (!works) return false
            ran += commands
            commands.forEach {
                val state =
                    when (it.change) {
                        SpaceCommand.Change.Stop -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
                        SpaceCommand.Change.Enable -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        SpaceCommand.Change.Default -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                    }
                packages.setApplicationEnabledSetting(it.packageName, state, 0)
            }
            return true
        }

        override suspend fun forget() = Unit
    }
}
