package com.zelton.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.zelton.designsystem.theme.ZeltonTheme
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Parameter slider with step snapping, unit formatting, and Honey-Gold track styling.
 */
@Composable
fun ZeltonSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    step: Float = 0f,
    unit: String = "",
    valueFormatter: ((Float) -> String)? = null,
    enabled: Boolean = true
) {
    val colors = ZeltonTheme.colors
    val clamped = value.coerceIn(valueRange.start, valueRange.endInclusive)
    val formattedValue = valueFormatter?.invoke(clamped) ?: formatSliderValue(clamped, step, unit)

    val stepsCount = if (step > 0f && valueRange.endInclusive > valueRange.start) {
        val raw = ((valueRange.endInclusive - valueRange.start) / step).roundToInt() - 1
        raw.coerceAtLeast(0)
    } else {
        0
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                stateDescription = "$label $formattedValue"
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary
            )
            Text(
                text = formattedValue,
                style = MaterialTheme.typography.labelSmall,
                color = colors.primaryAccent
            )
        }
        Slider(
            value = clamped,
            onValueChange = { next ->
                val snapped = snapSliderValue(next, valueRange, step)
                onValueChange(snapped)
            },
            valueRange = valueRange,
            steps = stepsCount,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = colors.primaryAccent,
                activeTrackColor = colors.primaryAccent,
                inactiveTrackColor = colors.border,
                activeTickColor = colors.onPrimaryAccent.copy(alpha = 0.6f),
                inactiveTickColor = colors.textMuted
            )
        )
    }
}

private fun snapSliderValue(
    raw: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float
): Float {
    val bounded = raw.coerceIn(range.start, range.endInclusive)
    if (step <= 0f) return bounded
    val steps = ((bounded - range.start) / step).roundToInt()
    return (range.start + steps * step).coerceIn(range.start, range.endInclusive)
}

private fun formatSliderValue(value: Float, step: Float, unit: String): String {
    val numeric = when {
        step >= 1f || step <= 0f && (value % 1f == 0f) -> value.roundToInt().toString()
        step > 0f && step < 0.1f -> String.format(Locale.US, "%.2f", value)
        else -> String.format(Locale.US, "%.1f", value)
    }
    return if (unit.isNotBlank()) "$numeric $unit" else numeric
}
