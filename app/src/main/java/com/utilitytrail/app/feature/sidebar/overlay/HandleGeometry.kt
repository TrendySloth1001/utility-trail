package com.utilitytrail.app.feature.sidebar.overlay

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.utilitytrail.app.core.model.SidebarSettings
import com.utilitytrail.app.core.model.SidebarSide
import com.utilitytrail.app.feature.sidebar.key.KeyAnchor

/** Where the handle is on a screen of the given size, in pixels. */
internal class HandleGeometry(
    private val screen: Size,
    private val density: Float,
) {
    /** At an edge the handle is a slim strip. Anywhere else it is a round button. */
    fun size(
        settings: SidebarSettings,
        floating: Boolean = settings.floatingAt != null,
    ): Size {
        val scale = settings.handleSize.scale * density
        return if (floating) {
            Size(EdgeHandleView.FLOATING * scale, EdgeHandleView.FLOATING * scale)
        } else {
            Size(EdgeHandleView.WIDTH * density, EdgeHandleView.HEIGHT * scale)
        }
    }

    /** The middle of the handle. At an edge this is a point on that edge. */
    fun center(settings: SidebarSettings): Offset {
        val height = size(settings).height
        val x = settings.floatingAt ?: if (settings.side == SidebarSide.Left) 0f else 1f
        return Offset(x * screen.width, settings.position * (screen.height - height) + height / 2)
    }

    /** The settings after letting go of the handle at [center]. It goes to an edge unless it may stay anywhere. */
    fun drop(
        settings: SidebarSettings,
        center: Offset,
    ): SidebarSettings {
        val snap = SNAP_DISTANCE * density
        val staysPut = settings.freePlacement && center.x > snap && center.x < screen.width - snap
        val dropped =
            settings.copy(
                side = if (center.x < screen.width / 2) SidebarSide.Left else SidebarSide.Right,
                floatingAt = if (staysPut) center.x / screen.width else null,
            )
        val height = size(dropped).height
        return dropped.copy(position = ((center.y - height / 2) / (screen.height - height)).coerceIn(0f, 1f))
    }

    /** The settings that open a panel at [anchor], as if the handle were there. */
    fun movedTo(
        settings: SidebarSettings,
        anchor: KeyAnchor,
    ): SidebarSettings {
        if (!anchor.edge.isSide) {
            return settings.copy(
                side = if (anchor.along < 0.5f) SidebarSide.Left else SidebarSide.Right,
                floatingAt = anchor.along,
                position = if (anchor.edge == ScreenEdge.Top) 0f else 1f,
            )
        }
        val docked =
            settings.copy(
                side = if (anchor.edge == ScreenEdge.Left) SidebarSide.Left else SidebarSide.Right,
                floatingAt = null,
            )
        val height = size(docked).height
        val position = (anchor.along * screen.height - height / 2) / (screen.height - height)
        return docked.copy(position = position.coerceIn(0f, 1f))
    }

    private companion object {
        /** In dp. Closer to an edge than this, the handle docks there. */
        const val SNAP_DISTANCE = 44
    }
}
