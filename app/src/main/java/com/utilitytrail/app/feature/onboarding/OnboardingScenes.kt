package com.utilitytrail.app.feature.onboarding

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.LevelSlider
import com.utilitytrail.app.core.designsystem.component.Sparkline
import com.utilitytrail.app.core.designsystem.component.ToggleChip
import com.utilitytrail.app.core.designsystem.theme.Palette
import com.utilitytrail.app.core.designsystem.theme.UtilityTrailTheme
import com.utilitytrail.app.core.designsystem.theme.numeric
import com.utilitytrail.app.feature.sidebar.overlay.ScreenEdge
import com.utilitytrail.app.feature.sidebar.overlay.panel.ArcGeometry

/**
 * A tilted phone with one part of its screen lifted out.
 *
 * Laid out as if the phone were always [PhoneWidth] wide and then scaled to [width], so it looks the same on every
 * screen and font size. Purely a picture: screen readers skip it.
 */
@Composable
internal fun OnboardingScene(
    page: OnboardingPage,
    width: Dp,
    /** Whether this page is the one being shown. */
    active: Boolean,
    /** How far the page is swiped away, in pages. */
    offset: () -> Float,
    modifier: Modifier = Modifier,
) {
    val real = LocalDensity.current
    val shown by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 260f),
        label = "scene",
    )
    CompositionLocalProvider(LocalDensity provides Density(real.density * (width / PhoneWidth), fontScale = 1f)) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier =
                modifier.clearAndSetSemantics {}.graphicsLayer {
                    rotationZ = page.tilt + offset() * 7f
                    translationX = offset() * -size.width * 0.12f
                },
        ) {
            Phone {
                when (page) {
                    OnboardingPage.Privacy -> PrivacyList()
                    else -> GameScene(Modifier.fillMaxSize())
                }
                if (page == OnboardingPage.Apps) {
                    DemoArc(center = Offset(226f, 304f), radius = 84f, shown = shown, floating = false)
                }
            }
            // Moves more than the phone, which lifts it off the screen.
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier =
                    Modifier.graphicsLayer {
                        translationX = offset() * -size.width * 0.3f
                        scaleX = 0.88f + 0.12f * shown
                        scaleY = scaleX
                    },
            ) {
                when (page) {
                    OnboardingPage.Apps -> AppsScene()
                    OnboardingPage.Anywhere -> AnywhereScene(shown)
                    OnboardingPage.Controls -> ControlsScene()
                    OnboardingPage.Stats -> StatsScene()
                    OnboardingPage.Privacy -> PrivacyScene()
                }
            }
        }
    }
}

@Composable
internal fun Phone(content: @Composable () -> Unit) {
    val outer = RoundedCornerShape(38.dp)
    Box(
        modifier =
            Modifier
                .size(PhoneWidth, PhoneHeight)
                .shadow(24.dp, outer)
                .background(Palette.Gray600, outer)
                .padding(1.dp)
                .background(Palette.Black, outer)
                .padding(7.dp)
                .clip(RoundedCornerShape(31.dp)),
    ) {
        content()
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 9.dp)
                .size(9.dp)
                .background(Palette.Black, CircleShape),
        )
    }
}

/** A chat in a floating window. */
@Composable
private fun AppsScene() {
    Box(Modifier.size(PhoneWidth, PhoneHeight)) {
        LiftedCard(top = 44.dp, width = 226.dp, modifier = Modifier.absoluteOffset(x = (-12).dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WindowButton(R.drawable.ic_minimize)
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(28.dp, 4.dp).background(MaterialTheme.colorScheme.outlineVariant, CircleShape))
                Spacer(Modifier.weight(1f))
                WindowButton(R.drawable.ic_close)
            }
            Bubble(stringResource(R.string.demo_chat_1), mine = false)
            Bubble(stringResource(R.string.demo_chat_2), mine = true)
        }
    }
}

@Composable
private fun WindowButton(
    @DrawableRes icon: Int,
) {
    Icon(
        painter = painterResource(icon),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .size(22.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
                .padding(5.dp),
    )
}

@Composable
private fun ColumnScope.Bubble(
    text: String,
    mine: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (mine) colors.onPrimary else colors.onSurface,
        modifier =
            Modifier
                .align(if (mine) Alignment.End else Alignment.Start)
                .background(if (mine) colors.primary else colors.surfaceContainerHigh, MaterialTheme.shapes.medium)
                .padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

/** The handle on its way from the edge to the middle, where the arc opens around it. */
@Composable
private fun AnywhereScene(shown: Float) {
    Box(Modifier.size(PhoneWidth, PhoneHeight)) {
        Canvas(Modifier.fillMaxSize()) {
            val from = Offset(226f, 96f)
            val to = Offset(140f, 226f)
            val bend = Offset(232f, 190f)
            for (step in 0..TRAIL_DOTS) {
                val at = step / TRAIL_DOTS.toFloat()
                if (at > shown) break
                val point = from * ((1 - at) * (1 - at)) + bend * (2 * at * (1 - at)) + to * (at * at)
                drawCircle(
                    Color.White,
                    2.2.dp.toPx(),
                    Offset(point.x.dp.toPx(), point.y.dp.toPx()),
                    alpha =
                        0.3f + 0.7f * at,
                )
            }
            drawRoundRect(
                color = Color.White,
                alpha = 0.55f,
                topLeft = Offset(225.dp.toPx(), 62.dp.toPx()),
                size = Size(4.dp.toPx(), 56.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
        }
        DemoArc(center = Offset(150f, 240f), radius = 104f, shown = shown, floating = true)
    }
}

/** Drawn like the real arc, with made-up apps. */
@Composable
internal fun DemoArc(
    center: Offset,
    radius: Float,
    shown: Float,
    floating: Boolean,
) {
    val tile = radius * 0.5f
    val geometry = ArcGeometry(count = DemoApps.size, radius = radius, tile = tile)
    Box(Modifier.fillMaxSize()) {
        DemoApps.forEachIndexed { index, (icon, color) ->
            val at = center + geometry.position(geometry.angle(index, 0f) * shown, ScreenEdge.Right, radius * shown)
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = Color.White,
                modifier =
                    Modifier
                        .absoluteOffset((at.x - tile / 2).dp, (at.y - tile / 2).dp)
                        .size(tile.dp)
                        .shadow(6.dp, CircleShape)
                        .background(color, CircleShape)
                        .padding((tile * 0.24f).dp),
            )
        }
        val hub = radius * 0.8f
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .absoluteOffset((center.x - hub / 2).dp, (center.y - hub / 2).dp)
                    .size(hub.dp)
                    .shadow(8.dp, CircleShape)
                    .background(Palette.Gray900, CircleShape)
                    .border(2.dp, Color.White, CircleShape),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_expand),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.absoluteOffset(x = if (floating) 0.dp else (-hub / 5).dp).size((hub * 0.27f).dp),
            )
        }
    }
}

@Composable
private fun ControlsScene() {
    LiftedCard(top = 64.dp) {
        LevelSlider(icon = R.drawable.ic_volume, label = "", value = 0.62f, onValueChange = {
        }, modifier = Modifier.fillMaxWidth())
        LevelSlider(icon = R.drawable.ic_brightness, label = "", value = 0.4f, onValueChange = {
        }, modifier = Modifier.fillMaxWidth())
        DemoChips(R.drawable.ic_timer to R.string.control_timer, R.drawable.ic_awake to R.string.control_awake_short)
        DemoChips(
            R.drawable.ic_do_not_disturb to R.string.control_dnd_short,
            R.drawable.ic_flashlight to R.string.control_flashlight_short,
            on = 1,
        )
    }
}

@Composable
private fun DemoChips(
    vararg chips: Pair<Int, Int>,
    on: Int = 0,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        chips.forEachIndexed { index, (icon, label) ->
            ToggleChip(
                icon = icon,
                label = stringResource(label),
                on = index == on,
                onChange = {},
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StatsScene() {
    LiftedCard(top = 60.dp) {
        Text(
            text = stringResource(R.string.stat_heat),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = stringResource(R.string.stat_degrees, 36.4f), style = MaterialTheme.typography.displaySmall)
        Sparkline(values = DemoHeat, capacity = DemoHeat.size, modifier = Modifier.fillMaxWidth().height(44.dp))
        DemoStat(R.string.stat_cpu, DemoCpu, stringResource(R.string.stat_percent, 47))
        DemoStat(R.string.stat_memory, DemoMemory, stringResource(R.string.stat_percent, 62))
    }
}

@Composable
private fun DemoStat(
    @StringRes label: Int,
    values: List<Float>,
    value: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Sparkline(values = values, capacity = values.size, modifier = Modifier.size(56.dp, 18.dp))
        Text(text = value, style = MaterialTheme.typography.numeric)
    }
}

@Composable
private fun PrivacyScene() {
    LiftedCard(top = 54.dp) {
        Text(
            text = stringResource(R.string.demo_data_sent),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = stringResource(R.string.demo_zero_bytes), style = MaterialTheme.typography.displayMedium)
        Text(
            text = stringResource(R.string.demo_data_sent_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PrivacyList() {
    UtilityTrailTheme(darkTheme = false) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(start = 20.dp, end = 20.dp, top = 232.dp),
        ) {
            listOf(
                R.string.privacy_no_internet,
                R.string.privacy_no_account,
                R.string.privacy_no_ads,
                R.string.privacy_no_tracking,
            ).forEach { line ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp).background(Palette.Red, CircleShape).padding(5.dp),
                    )
                    Text(
                        text = stringResource(line),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** Wider than the phone, so it reads as lifted off its screen. */
@Composable
internal fun LiftedCard(
    top: Dp,
    modifier: Modifier = Modifier,
    width: Dp = 268.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    UtilityTrailTheme(darkTheme = false) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = Color.White,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 18.dp,
            modifier = modifier.padding(top = top).requiredWidth(width),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }
    }
}

internal val PhoneWidth = 240.dp
internal val PhoneHeight = 540.dp
private const val TRAIL_DOTS = 14
private val DemoApps =
    listOf(
        R.drawable.ic_demo_chat to Color(0xFF23C45E),
        R.drawable.ic_demo_camera to Color(0xFFE8467C),
        R.drawable.ic_demo_music to Color(0xFFFF7A2F),
    )
private val DemoHeat =
    listOf(
        0.2f,
        0.2f,
        0.23f,
        0.22f,
        0.28f,
        0.32f,
        0.3f,
        0.38f,
        0.45f,
        0.43f,
        0.52f,
        0.6f,
        0.58f,
        0.68f,
        0.76f,
        0.75f,
        0.84f,
    )
private val DemoCpu = listOf(0.4f, 0.6f, 0.45f, 0.8f, 0.5f, 0.65f, 0.35f, 0.55f, 0.85f, 0.6f, 0.45f, 0.65f, 0.5f)
private val DemoMemory = listOf(0.55f, 0.56f, 0.6f, 0.58f, 0.62f, 0.61f, 0.65f, 0.63f, 0.62f)
