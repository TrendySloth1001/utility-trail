package com.utilitytrail.app.feature.sidebar.key

import android.os.Looper
import android.view.Surface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.model.KeyAction
import com.utilitytrail.app.core.model.KeyGesture
import com.utilitytrail.app.core.model.KeyMap
import com.utilitytrail.app.core.model.KeyTask
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import com.utilitytrail.app.feature.sidebar.overlay.HandleGeometry
import com.utilitytrail.app.feature.sidebar.overlay.ScreenEdge
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.time.Duration

@RunWith(AndroidJUnit4::class)
class EssentialKeyTest {
    private val done = mutableListOf<KeyAction>()
    private val target =
        object : KeyTarget {
            override var keyMap = KeyMap.WhileOpen

            override fun run(task: KeyTask) {
                done += task.action
            }
        }
    private val key = EssentialKey().apply { target = this@EssentialKeyTest.target }

    @Test
    fun `reacts right away when nothing else could follow`() {
        target.keyMap = KeyMap.WhileClosed

        assertThat(down()).isTrue()
        assertThat(done).containsExactly(KeyAction.OpenSidebar)
        assertThat(key.onKey(isDown = true, isRepeat = true)).isTrue()
        assertThat(up()).isTrue()
        pass(1_000)

        assertThat(done).containsExactly(KeyAction.OpenSidebar)
    }

    @Test
    fun `leaves the key alone without a sidebar or anything to do`() {
        key.target = null
        assertThat(down()).isFalse()

        key.target = target
        target.keyMap = KeyMap()
        assertThat(down()).isFalse()
    }

    @Test
    fun `suggested setup moves on, opens on hold and closes on two presses`() {
        press()
        assertThat(done).containsExactly(KeyAction.NextApp) // Without a wait.
        pass(1_000)
        assertThat(done).containsExactly(KeyAction.NextApp)

        done.clear()
        down()
        pass(450)
        assertThat(done).containsExactly(KeyAction.OpenSelected)
        up()
        pass(1_000)
        assertThat(done).containsExactly(KeyAction.OpenSelected)

        done.clear()
        press()
        pass(100)
        press()
        pass(1_000)
        assertThat(done).containsExactly(KeyAction.NextApp, KeyAction.CloseSidebar).inOrder()
    }

    @Test
    fun `tells one, two and three presses apart`() {
        target.keyMap =
            KeyMap(
                KeyGesture.Press to KeyAction.Mute,
                KeyGesture.PressTwice to KeyAction.Flashlight,
                KeyGesture.PressThrice to KeyAction.Screenshot,
            )
        listOf(KeyAction.Mute, KeyAction.Flashlight, KeyAction.Screenshot).forEachIndexed { index, action ->
            done.clear()
            repeat(index + 1) {
                press()
                pass(100)
            }
            pass(1_000)
            assertThat(done).containsExactly(action)
        }
    }

    @Test
    fun `finishes a series with the actions it began with`() {
        target.keyMap =
            KeyMap(KeyGesture.Press to KeyAction.OpenSidebar, KeyGesture.PressTwice to KeyAction.Screenshot)
        press()
        target.keyMap = KeyMap.WhileOpen
        pass(100)
        press()
        pass(1_000)
        assertThat(done).containsExactly(KeyAction.Screenshot)
    }

    @Test
    fun `stored actions survive, and unknown ones are left out`() {
        val map = KeyMap.WhileOpen.with(KeyGesture.PressThrice, KeyTask(KeyAction.OpenApp, "com.example.maps"))
        assertThat(KeyMap.decode(map.encode())[KeyGesture.PressThrice].app).isEqualTo("com.example.maps")
        assertThat(KeyMap.decode(map.encode()).encode()).isEqualTo(map.encode())

        val newer = KeyMap.decode("press=teleport;hold=flashlight;wave=mute;")
        assertThat(newer.isUsed(KeyGesture.Press)).isFalse()
        assertThat(newer[KeyGesture.Hold].action).isEqualTo(KeyAction.Flashlight)
    }

    @Test
    fun `follows the button as the phone turns`() {
        val right = KeyPlace("", SidebarSide.Right, height = 0.75f)
        assertThat(right.anchor(Surface.ROTATION_0)).isEqualTo(KeyAnchor(ScreenEdge.Right, 0.75f))
        assertThat(right.anchor(Surface.ROTATION_90)).isEqualTo(KeyAnchor(ScreenEdge.Top, 0.75f))
        assertThat(right.anchor(Surface.ROTATION_270)).isEqualTo(KeyAnchor(ScreenEdge.Bottom, 0.25f))

        val left = KeyPlace("", SidebarSide.Left, height = 0.25f)
        assertThat(left.anchor(Surface.ROTATION_0)).isEqualTo(KeyAnchor(ScreenEdge.Left, 0.25f))
        assertThat(left.anchor(Surface.ROTATION_90)).isEqualTo(KeyAnchor(ScreenEdge.Bottom, 0.25f))
        assertThat(left.anchor(Surface.ROTATION_270)).isEqualTo(KeyAnchor(ScreenEdge.Top, 0.75f))
    }

    @Test
    fun `puts the panel level with the button, whatever the handle looks like`() {
        val geometry = HandleGeometry(Size(1260f, 2800f), density = 3f)
        val floating = SidebarSettings(freePlacement = true, floatingAt = 0.2f, position = 0.9f)

        val moved = geometry.movedTo(floating, KeyAnchor(ScreenEdge.Right, 0.556f))

        assertThat(moved.floatingAt).isNull()
        assertThat((geometry.center(moved) - Offset(1260f, 0.556f * 2800)).getDistance()).isLessThan(1f)
    }

    @Test
    fun `knows which phones have the button, and where`() {
        assertThat(hasEssentialKey("Nothing", "A024")).isTrue()
        assertThat(hasEssentialKey("Nothing", "A065")).isFalse()
        assertThat(hasEssentialKey("Google", "Pixel 9")).isFalse()
        assertThat(essentialKeyPlace("A024").side).isEqualTo(SidebarSide.Right)
        assertThat(essentialKeyPlace("A069P").side).isEqualTo(SidebarSide.Left)
        assertThat(essentialKeyPlace("A999").isMeasured).isFalse()
    }

    private fun down() = key.onKey(isDown = true, isRepeat = false)

    private fun up() = key.onKey(isDown = false, isRepeat = false)

    private fun press() {
        down()
        up()
    }

    private fun pass(millis: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))
}
