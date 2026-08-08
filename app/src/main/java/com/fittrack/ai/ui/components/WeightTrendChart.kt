package com.fittrack.ai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.fittrack.ai.data.local.entities.WeightEntryEntity

@Composable
fun WeightTrendChart(
    entries: List<WeightEntryEntity>,
    modifier: Modifier = Modifier.fillMaxWidth().height(180.dp)
) {
    if (entries.size < 2) {
        Box(modifier = modifier, contentAlignment = androidx.compose.ui.Alignment.Center) {
            Text("Log at least 2 weight entries to render trend graph", style = MaterialTheme.typography.bodySmall)
        }
        return
    }

    val sorted = entries.sortedBy { it.timestamp }
    val weights = sorted.map { it.weightKg }
    val minW = weights.minOrNull() ?: 60f
    val maxW = weights.maxOrNull() ?: 80f
    val rangeW = (maxW - minW).coerceAtLeast(1f)

    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)

    Canvas(modifier = modifier.padding(16.dp)) {
        val width = size.width
        val height = size.height
        val stepX = width / (sorted.size - 1).coerceAtLeast(1)

        // Draw background grid lines
        for (i in 0..4) {
            val y = height * (i / 4f)
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(width, y),
                strokeWidth = 1f
            )
        }

        val points = sorted.mapIndexed { idx, item ->
            val x = idx * stepX
            val normalizedY = (item.weightKg - minW) / rangeW
            val y = height - (normalizedY * height)
            Offset(x, y)
        }

        // Draw trend line
        val path = Path()
        points.forEachIndexed { i, pt ->
            if (i == 0) path.moveTo(pt.x, pt.y)
            else path.lineTo(pt.x, pt.y)
        }
        drawPath(path = path, color = lineColor, style = Stroke(width = 4.dp.toPx()))

        // Draw data dots
        points.forEach { pt ->
            drawCircle(color = lineColor, radius = 6.dp.toPx(), center = pt)
            drawCircle(color = Color.White, radius = 3.dp.toPx(), center = pt)
        }
    }
}
