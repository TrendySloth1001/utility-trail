package com.utilitytrail.app.feature.sidebar.overlay.panel

import android.content.Context
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.utilitytrail.app.R
import com.utilitytrail.app.core.designsystem.theme.Spacing
import com.utilitytrail.app.core.designsystem.theme.numericSmall
import kotlinx.coroutines.delay

/** The tab's title, plus the time and battery level, which full-screen games hide. */
@Composable
internal fun PanelHeader(title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(bottom = Spacing.extraSmall),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Text(
            text = clockAndBattery(),
            style = MaterialTheme.typography.numericSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun clockAndBattery(): String {
    val context = LocalContext.current
    val text by produceState(initialValue = readClockAndBattery(context), context) {
        while (true) {
            delay(CLOCK_INTERVAL_MILLIS)
            value = readClockAndBattery(context)
        }
    }
    return text
}

private fun readClockAndBattery(context: Context): String {
    val time = DateFormat.getTimeFormat(context).format(System.currentTimeMillis())
    val battery =
        context
            .getSystemService(BatteryManager::class.java)
            .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    return clockAndBattery(time, battery) { context.getString(R.string.stat_percent, it) }
}

/** Leaves the battery out if the device doesn't report it, which Android signals with an impossible number. */
internal fun clockAndBattery(
    time: String,
    battery: Int,
    percent: (Int) -> String,
): String = if (battery in 0..100) "$time  ${percent(battery)}" else time

private const val CLOCK_INTERVAL_MILLIS = 5_000L
