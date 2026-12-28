package com.utilitytrail.app.feature.sidebar.key

import android.os.Build
import android.view.Surface
import com.utilitytrail.app.BuildConfig
import com.utilitytrail.app.core.model.SidebarSide
import com.utilitytrail.app.feature.sidebar.overlay.ScreenEdge

/** Where a phone has its Essential Key, with the phone held upright. */
data class KeyPlace(
    val phone: String,
    val side: SidebarSide,
    /** The middle of the key, from 0 (top of the screen) to 1 (bottom). */
    val height: Float,
    /** False if this is a guess the user should check. */
    val isMeasured: Boolean = true,
)

/** A point on an edge of the screen. [along] goes from 0 to 1, down or to the right. */
data class KeyAnchor(
    val edge: ScreenEdge,
    val along: Float,
)

/** Only on Nothing and CMF phones that have the key, and only in the edition that can listen for it. */
fun hasEssentialKey(
    maker: String = Build.MANUFACTURER,
    model: String = Build.MODEL,
): Boolean =
    BuildConfig.ESSENTIAL_KEY && (maker.equals("Nothing", true) || maker.equals("CMF", true)) &&
        model.uppercase() !in PhonesWithoutKey

/** A model released after this version gets a guess. */
fun essentialKeyPlace(model: String = Build.MODEL): KeyPlace =
    Places[model.uppercase()] ?: KeyPlace(model, SidebarSide.Left, height = 0.27f, isMeasured = false)

/** Which edge the key is at once the phone is turned. [rotation] is one of the [Surface] constants. */
fun KeyPlace.anchor(rotation: Int): KeyAnchor {
    val onRight = side == SidebarSide.Right
    return when (rotation) {
        Surface.ROTATION_90 -> KeyAnchor(if (onRight) ScreenEdge.Top else ScreenEdge.Bottom, height)
        Surface.ROTATION_180 -> KeyAnchor(if (onRight) ScreenEdge.Left else ScreenEdge.Right, 1 - height)
        Surface.ROTATION_270 -> KeyAnchor(if (onRight) ScreenEdge.Bottom else ScreenEdge.Top, 1 - height)
        else -> KeyAnchor(if (onRight) ScreenEdge.Right else ScreenEdge.Left, height)
    }
}

private val PhonesWithoutKey = setOf("A063", "A065", "AIN065", "A142", "A142P", "A015")

/**
 * Measured on Nothing's own product photos, taken straight from behind, and converted from the height of the body to that
 * of the screen.
 */
private val Places =
    mapOf(
        "A024" to KeyPlace("Phone (3)", SidebarSide.Right, height = 0.556f),
        "A059" to KeyPlace("Phone (3a)", SidebarSide.Right, height = 0.573f),
        "A059P" to KeyPlace("Phone (3a) Pro", SidebarSide.Right, height = 0.573f),
        "A001T" to KeyPlace("Phone (3a) Lite", SidebarSide.Right, height = 0.539f),
        // Shares its body with the Phone (3a) Lite.
        "A001" to KeyPlace("CMF Phone 2 Pro", SidebarSide.Right, height = 0.539f, isMeasured = false),
        "A069" to KeyPlace("Phone (4a)", SidebarSide.Left, height = 0.263f),
        "A069P" to KeyPlace("Phone (4a) Pro", SidebarSide.Left, height = 0.304f),
        // No straight photo of this side; the Phone (4a) is the closest.
        "A009P" to KeyPlace("Phone (4b)", SidebarSide.Left, height = 0.27f, isMeasured = false),
    )
