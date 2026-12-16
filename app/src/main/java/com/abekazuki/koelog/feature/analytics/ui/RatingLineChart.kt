package com.abekazuki.koelog.feature.analytics.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.abekazuki.koelog.core.model.RatingHistoryPoint
import java.time.format.DateTimeFormatter

private val chartDateFormatter = DateTimeFormatter.ofPattern("M/d")
private val resonanceColor = Color(0xFF2E7D6B)

/** 母音・子音の明瞭さと響きの日ごとの平均（1〜5）を3本の折れ線で表示する。 */
@Composable
fun RatingLineChart(
    points: List<RatingHistoryPoint>,
    modifier: Modifier = Modifier
) {
    val vowelColor = MaterialTheme.colorScheme.primary
    val consonantColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        ) {
            val pad = 8.dp.toPx()
            val plotWidth = size.width - pad * 2
            val plotHeight = size.height - pad * 2
            val count = points.size

            fun xAt(index: Int): Float =
                if (count == 1) size.width / 2f else pad + index * plotWidth / (count - 1)

            fun yAt(value: Double): Float =
                pad + plotHeight - ((value - 1.0) / 4.0 * plotHeight).toFloat()

            for (level in 1..5) {
                val y = yAt(level.toDouble())
                drawLine(gridColor, Offset(pad, y), Offset(size.width - pad, y), strokeWidth = 1.dp.toPx())
            }

            fun drawSeries(color: Color, selector: (RatingHistoryPoint) -> Double?) {
                val offsets = points.mapIndexedNotNull { index, point ->
                    selector(point)?.let { Offset(xAt(index), yAt(it)) }
                }
                offsets.zipWithNext().forEach { (from, to) ->
                    drawLine(color, from, to, strokeWidth = 2.dp.toPx())
                }
                offsets.forEach { drawCircle(color, radius = 3.dp.toPx(), center = it) }
            }

            drawSeries(vowelColor) { it.vowelClarity }
            drawSeries(consonantColor) { it.consonantClarity }
            drawSeries(resonanceColor) { it.resonance }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().date.format(chartDateFormatter),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = points.last().date.format(chartDateFormatter),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendItem(color = vowelColor, label = "母音")
            LegendItem(color = consonantColor, label = "子音")
            LegendItem(color = resonanceColor, label = "響き")
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall)
    }
}
