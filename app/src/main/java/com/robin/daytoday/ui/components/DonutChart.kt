package com.robin.daytoday.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

data class DonutSlice(
    val value: Float,
    val color: Color
)

/**
 * Lightweight donut chart drawn with the Compose canvas. Avoids pulling a charting
 * dependency for a single visual, and the whole thing is a few dozen lines.
 */
@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    centerTitle: String,
    centerValue: String,
    modifier: Modifier = Modifier,
    diameter: Dp = 150.dp,
    stroke: Dp = 24.dp,
    gapDegrees: Float = 1.5f
) {
    val total = slices.sumOf { it.value.toDouble() }.toFloat()
    val background = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = stroke.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)
            val strokeStyle = Stroke(width = strokePx)

            if (total <= 0f || slices.isEmpty()) {
                drawArc(
                    color = background,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = strokeStyle
                )
                return@Canvas
            }

            var startAngle = -90f
            val sweepTotal = 360f
            slices.forEach { slice ->
                val rawSweep = (slice.value / total) * sweepTotal
                // Keep a hairline gap between slices, but never below zero.
                val sweep = if (slices.size > 1) (rawSweep - gapDegrees).coerceAtLeast(0f) else 360f
                drawArc(
                    color = slice.color,
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = strokeStyle
                )
                startAngle += rawSweep
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerValue,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
