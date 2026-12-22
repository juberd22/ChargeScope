package com.chargescope.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.chargescope.app.domain.calculator.BatteryUnitConverter
import com.chargescope.app.domain.model.CurrentUnit
import com.chargescope.app.domain.model.GraphMetric
import com.chargescope.app.domain.model.GraphSample
import com.chargescope.app.domain.model.GraphTimeRange
import com.chargescope.app.domain.model.TemperatureUnit
import java.util.Locale

@Composable
fun LiveChargingGraphCard(
    samples: List<GraphSample>,
    selectedMetric: GraphMetric,
    selectedRange: GraphTimeRange,
    currentUnit: CurrentUnit,
    temperatureUnit: TemperatureUnit,
    onMetricSelected: (GraphMetric) -> Unit,
    onRangeSelected: (GraphTimeRange) -> Unit,
    modifier: Modifier = Modifier
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val zeroLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)

    val filteredPoints = remember(samples, selectedMetric, selectedRange, currentUnit, temperatureUnit) {
        val nowMs = samples.lastOrNull()?.timestampMs ?: System.currentTimeMillis()
        val cutoff = nowMs - selectedRange.durationMs
        samples
            .filter { it.timestampMs >= cutoff }
            .map { sample ->
                val rawValue: Double? = when (selectedMetric) {
                    GraphMetric.CURRENT -> sample.currentMa?.let { ma ->
                        if (currentUnit == CurrentUnit.AMPS) ma / 1_000.0 else ma
                    }
                    GraphMetric.POWER -> sample.powerWatts
                    GraphMetric.TEMPERATURE -> sample.temperatureCelsius?.let { c ->
                        if (temperatureUnit == TemperatureUnit.FAHRENHEIT) {
                            BatteryUnitConverter.celsiusToFahrenheit(c)
                        } else {
                            c
                        }
                    }
                }
                sample.timestampMs to rawValue?.takeIf { it.isFinite() }
            }
    }

    val validValues = remember(filteredPoints) {
        filteredPoints.mapNotNull { it.second }
    }

    val unitLabel = when (selectedMetric) {
        GraphMetric.CURRENT -> currentUnit.symbol
        GraphMetric.POWER -> "W"
        GraphMetric.TEMPERATURE -> temperatureUnit.symbol
    }

    val minVal = validValues.minOrNull()
    val maxVal = validValues.maxOrNull()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Graph",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (minVal != null && maxVal != null) {
                    val rangeText = formatRange(minVal, maxVal, selectedMetric, currentUnit, unitLabel)
                    Text(
                        text = rangeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Metric selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GraphMetric.entries.forEach { metric ->
                    FilterChip(
                        selected = metric == selectedMetric,
                        onClick = { onMetricSelected(metric) },
                        label = {
                            Text(
                                text = metric.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentAlignment = Alignment.Center
            ) {
                if (validValues.size < 2) {
                    Text(
                        text = if (validValues.isEmpty()) {
                            "No valid readings for ${selectedMetric.label.lowercase(Locale.US)} yet"
                        } else {
                            "Waiting for more live samples…"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val minBound = minVal!!
                    val maxBound = maxVal!!
                    val span = (maxBound - minBound).let { if (it < 0.001) 1.0 else it }
                    val paddedMin = minBound - span * 0.12
                    val paddedMax = maxBound + span * 0.12
                    val paddedSpan = (paddedMax - paddedMin).coerceAtLeast(0.001)

                    val startTime = filteredPoints.first().first
                    val endTime = filteredPoints.last().first
                    val timeSpan = (endTime - startTime).coerceAtLeast(1L).toFloat()

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val width = size.width
                        val height = size.height

                        // Subtle horizontal grid lines
                        val gridSteps = 3
                        for (i in 0..gridSteps) {
                            val y = height * (i.toFloat() / gridSteps.toFloat())
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // Zero baseline if visible inside chart bounds
                        if (paddedMin < 0.0 && paddedMax > 0.0) {
                            val zeroRatio = ((paddedMax - 0.0) / paddedSpan).toFloat()
                            val zeroY = zeroRatio * height
                            drawLine(
                                color = zeroLineColor,
                                start = Offset(0f, zeroY),
                                end = Offset(width, zeroY),
                                strokeWidth = 1.2.dp.toPx()
                            )
                        }

                        // Build segmented path so missing (null) samples create clean gaps
                        val path = Path()
                        var isSegmentStarted = false
                        var lastTimestamp = -1L

                        for ((timestamp, value) in filteredPoints) {
                            if (value == null) {
                                isSegmentStarted = false
                                lastTimestamp = timestamp
                                continue
                            }

                            val x = ((timestamp - startTime).toFloat() / timeSpan) * width
                            val y = (((paddedMax - value) / paddedSpan).toFloat()) * height

                            // Break line if there's an unexpectedly large gap (> 6 seconds)
                            val hasTimeGap = lastTimestamp > 0L && (timestamp - lastTimestamp) > 6_000L
                            if (!isSegmentStarted || hasTimeGap) {
                                path.moveTo(x, y)
                                isSegmentStarted = true
                            } else {
                                path.lineTo(x, y)
                            }
                            lastTimestamp = timestamp
                        }

                        drawPath(
                            path = path,
                            color = lineColor,
                            style = Stroke(
                                width = 2.4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Time range selector row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GraphTimeRange.entries.forEach { range ->
                    FilterChip(
                        selected = range == selectedRange,
                        onClick = { onRangeSelected(range) },
                        label = {
                            Text(
                                text = range.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                }
            }
        }
    }
}

private fun formatRange(
    minVal: Double,
    maxVal: Double,
    metric: GraphMetric,
    currentUnit: CurrentUnit,
    unitLabel: String
): String {
    val pattern = when (metric) {
        GraphMetric.CURRENT -> if (currentUnit == CurrentUnit.AMPS) "%.2f" else "%.0f"
        GraphMetric.POWER -> "%.2f"
        GraphMetric.TEMPERATURE -> "%.1f"
    }
    return String.format(Locale.US, "$pattern – $pattern %s", minVal, maxVal, unitLabel)
}
