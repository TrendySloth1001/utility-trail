package com.utilitytrail.app.feature.sidebar.overlay.panel

import android.os.SystemClock
import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.component.Sparkline
import com.utilitytrail.app.core.designsystem.theme.Sizes
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.designsystem.theme.numeric
import com.utilitytrail.app.core.designsystem.theme.numericSmall
import com.utilitytrail.app.feature.sidebar.stats.FrameRateSummary
import com.utilitytrail.app.feature.sidebar.stats.HeatLevel
import com.utilitytrail.app.feature.sidebar.stats.PerformanceMonitor
import com.utilitytrail.app.feature.sidebar.stats.PerformanceSample
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/** Collecting [stats] is what makes the app measure, so this only does so while it is shown. */
@Composable
internal fun StatsTab(
    stats: StateFlow<List<PerformanceSample>>,
    sessionStartedAt: Long?,
) {
    val samples by stats.collectAsState()
    val latest = samples.lastOrNull() ?: return

    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        val frameRate = FrameRateSummary.of(samples)
        val temperature = latest.batteryTemperature
        if (frameRate != null) {
            MainStat(
                value =
                    latest.frameRate?.let { stringResource(R.string.stat_fps, it.roundToInt()) }
                        ?: stringResource(R.string.stat_unknown),
                note = stringResource(R.string.stat_fps_summary, frameRate.low, frameRate.average),
                graph = samples.mapNotNull { sample -> sample.frameRate?.let { it / sample.refreshRateHz } },
            )
        } else if (temperature != null) {
            // Heat is what slows games down, so it leads when there is no frame rate.
            MainStat(
                value = stringResource(R.string.stat_degrees, temperature),
                note =
                    latest.heat?.let { stringResource(R.string.stat_heat_note, stringResource(it.label)) }
                        ?: stringResource(R.string.stat_heat),
                graph = samples.mapNotNull { it.batteryTemperature }.map(::heatShare),
            )
        }
        if (frameRate != null && temperature != null) {
            StatRow(
                label = stringResource(R.string.stat_heat),
                note = latest.heat?.let { stringResource(it.label) },
                value = stringResource(R.string.stat_degrees, temperature),
                graph = samples.mapNotNull { it.batteryTemperature }.map(::heatShare),
            )
        }
        latest.cpuSpeed?.let { speed ->
            StatRow(
                label = stringResource(R.string.stat_cpu),
                value = percent(speed),
                graph = samples.mapNotNull { it.cpuSpeed },
            )
        }
        StatRow(
            label = stringResource(R.string.stat_memory),
            note =
                stringResource(
                    R.string.stat_memory_free,
                    Formatter.formatShortFileSize(LocalContext.current, latest.memoryFreeBytes),
                ),
            value = percent(latest.memoryUsed),
            graph = samples.map { it.memoryUsed },
        )
        Details(latest = latest, sessionStartedAt = sessionStartedAt)
    }
}

/** The one number to look at first. */
@Composable
private fun MainStat(
    value: String,
    note: String,
    graph: List<Float>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.extraSmall)) {
        Text(text = value, style = MaterialTheme.typography.displaySmall)
        Text(
            text = note,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Sparkline(
            values = graph,
            capacity = PerformanceMonitor.HISTORY_SIZE,
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.small).height(Sizes.sparklineLarge),
        )
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    graph: List<Float>,
    note: String? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            if (note != null) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Sparkline(
            values = graph,
            capacity = SMALL_GRAPH_SIZE,
            modifier = Modifier.size(width = Sizes.sparklineWidth, height = Sizes.sparklineSmall),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.numeric,
            textAlign = TextAlign.End,
            modifier = Modifier.size(width = Sizes.statValueWidth, height = Sizes.sparklineSmall),
        )
    }
}

@Composable
private fun Details(
    latest: PerformanceSample,
    sessionStartedAt: Long?,
) {
    val context = LocalContext.current
    val details =
        listOfNotNull(
            stringResource(R.string.stat_screen) to stringResource(R.string.stat_hertz, latest.refreshRateHz),
            latest.batteryPercent?.let { stringResource(R.string.stat_battery) to percent(it / 100f) },
            latest.downloadBytesPerSecond?.let {
                stringResource(R.string.stat_download) to
                    stringResource(R.string.stat_per_second, Formatter.formatShortFileSize(context, it))
            },
            sessionStartedAt?.let { stringResource(R.string.stat_session) to elapsedTime(it) },
        )
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        details.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                pair.forEach { (label, value) ->
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(text = value, style = MaterialTheme.typography.numeric)
                    }
                }
            }
        }
    }
}

/** Always-on stats in a corner of the screen. */
@Composable
fun Hud(
    stats: StateFlow<List<PerformanceSample>>,
    timerStartedAt: Long?,
) {
    val samples by stats.collectAsState()
    val sample = samples.lastOrNull() ?: return
    val values =
        listOfNotNull(
            sample.frameRate?.let { stringResource(R.string.stat_fps, it.roundToInt()) }
                ?: stringResource(R.string.stat_hertz, sample.refreshRateHz),
            sample.batteryTemperature?.let { stringResource(R.string.stat_degrees, it) },
            sample.cpuSpeed?.let { stringResource(R.string.hud_cpu, percent(it)) },
            stringResource(R.string.hud_memory, percent(sample.memoryUsed)),
            timerStartedAt?.let { elapsedTime(it) },
        )
    Row(
        modifier =
            Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.scrim)
                .padding(horizontal = Spacing.medium, vertical = Spacing.extraSmall),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        values.forEachIndexed { index, value ->
            Text(
                text = value,
                style = MaterialTheme.typography.numericSmall,
                color =
                    if (index == 0) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        }
    }
}

/** Counts up once a second, only while shown. [startedAt] is in elapsed realtime. */
@Composable
internal fun elapsedTime(startedAt: Long): String {
    val seconds by produceState(initialValue = secondsSince(startedAt), startedAt) {
        while (true) {
            value = secondsSince(startedAt)
            delay(1000)
        }
    }
    return DateUtils.formatElapsedTime(seconds)
}

private fun secondsSince(startedAt: Long): Long = (SystemClock.elapsedRealtime() - startedAt) / 1000

@Composable
private fun percent(share: Float): String = stringResource(R.string.stat_percent, (share * 100).toInt())

/** Maps the range batteries normally live in, 25 to 50 degrees, onto the graph. */
private fun heatShare(degrees: Float): Float = (degrees - 25f) / 25f

private const val SMALL_GRAPH_SIZE = 30

private val HeatLevel.label: Int
    get() =
        when (this) {
            HeatLevel.Cool -> R.string.heat_cool
            HeatLevel.Warm -> R.string.heat_warm
            HeatLevel.Hot -> R.string.heat_hot
        }
