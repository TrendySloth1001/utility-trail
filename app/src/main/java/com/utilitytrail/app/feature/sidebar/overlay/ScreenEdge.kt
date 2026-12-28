package com.utilitytrail.app.feature.sidebar.overlay

import androidx.compose.ui.geometry.Offset
import com.utilitytrail.app.core.model.SidebarSide

/** An edge the panel opens from. [inward] points into the screen, [along] down or to the right. */
enum class ScreenEdge(
    val inward: Offset,
    val along: Offset,
) {
    Left(Offset(1f, 0f), Offset(0f, 1f)),
    Right(Offset(-1f, 0f), Offset(0f, 1f)),
    Top(Offset(0f, 1f), Offset(1f, 0f)),
    Bottom(Offset(0f, -1f), Offset(1f, 0f)),
    ;

    val isSide: Boolean get() = this == Left || this == Right

    /** 1 if going [along] is clockwise as seen from the edge, otherwise -1. */
    val turn: Float get() = inward.x * along.y - inward.y * along.x

    companion object {
        fun of(side: SidebarSide): ScreenEdge = if (side == SidebarSide.Left) Left else Right
    }
}
