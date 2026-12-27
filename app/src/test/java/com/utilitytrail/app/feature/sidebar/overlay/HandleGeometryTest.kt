package com.utilitytrail.app.feature.sidebar.overlay

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.google.common.truth.Truth.assertThat
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import org.junit.Test

class HandleGeometryTest {
    private val geometry = HandleGeometry(Size(2400f, 1080f), density = 3f)

    @Test
    fun `goes to the nearest edge by default`() {
        val dropped = geometry.drop(SidebarSettings(), Offset(900f, 500f))

        assertThat(dropped.side).isEqualTo(SidebarSide.Left)
        assertThat(dropped.floatingAt).isNull()
        assertThat(geometry.center(dropped).x).isEqualTo(0f)
        assertThat(geometry.center(dropped).y).isWithin(1f).of(500f)
    }

    @Test
    fun `stays where it is dropped when it may float`() {
        val dropped = geometry.drop(SidebarSettings(freePlacement = true), Offset(1500f, 700f))

        assertThat(dropped.side).isEqualTo(SidebarSide.Right)
        assertThat(geometry.center(dropped).x).isWithin(1f).of(1500f)
        assertThat(geometry.center(dropped).y).isWithin(1f).of(700f)
    }

    @Test
    fun `docks when dropped close to an edge`() {
        val dropped = geometry.drop(SidebarSettings(freePlacement = true), Offset(2350f, 700f))

        assertThat(dropped.floatingAt).isNull()
        assertThat(dropped.side).isEqualTo(SidebarSide.Right)
    }

    @Test
    fun `never leaves the screen`() {
        val dropped = geometry.drop(SidebarSettings(freePlacement = true), Offset(1200f, 5000f))
        val bottom = geometry.center(dropped).y + geometry.size(dropped).height / 2

        assertThat(bottom).isAtMost(1080f)
    }
}
