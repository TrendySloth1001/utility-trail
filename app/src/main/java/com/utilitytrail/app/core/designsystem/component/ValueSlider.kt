package com.utilitytrail.app.core.designsystem.component

import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** A slider whose value is owned by the caller. [label] is read out by screen readers. */
@Suppress("DEPRECATION") // The SliderState overload owns the value itself, which would duplicate the caller's state.
@Composable
fun ValueSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.semantics { contentDescription = label },
        valueRange = valueRange,
        onValueChangeFinished = onValueChangeFinished,
    )
}
