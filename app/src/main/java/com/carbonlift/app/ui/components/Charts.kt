package com.carbonlift.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.data.model.RadarCategory
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import kotlin.math.cos
import kotlin.math.sin

data class BarChartEntry(
    val label: String,
    val value: Float
)

data class LineChartPoint(
    val label: String,
    val value: Float
)

@Composable
fun WeeklyBarChart(
    entries: List<BarChartEntry>,
    yAxisFormatter: (Float) -> String,
    modifier: Modifier = Modifier
) {
    val colors = LocalCarbonLiftColors.current
    val maxVal = (entries.maxOfOrNull { it.value } ?: 0f).coerceAtLeast(1f)

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Y-axis labels
            Column(
                modifier = Modifier
                    .height(125.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(yAxisFormatter(maxVal), color = colors.textTertiary, fontSize = 10.sp)
                Text(yAxisFormatter(maxVal * 0.5f), color = colors.textTertiary, fontSize = 10.sp)
                Text(yAxisFormatter(0f), color = colors.textTertiary, fontSize = 10.sp)
            }

            // Bars + Gridlines
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(125.dp)
            ) {
                val steps = 3
                for (i in 0..steps) {
                    val y = size.height * (i / steps.toFloat())
                    drawLine(
                        color = colors.divider,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                }
                if (entries.isNotEmpty()) {
                    val slotWidth = size.width / entries.size
                    val barWidth = (slotWidth * 0.56f).coerceAtMost(28.dp.toPx())
                    entries.forEachIndexed { idx, entry ->
                        val ratio = (entry.value / maxVal).coerceIn(0f, 1f)
                        val barH = size.height * ratio
                        if (barH > 0f) {
                            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                            drawRoundRect(
                                color = colors.primaryBlue,
                                topLeft = Offset(left, size.height - barH),
                                size = Size(barWidth, barH),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }
                }
            }
        }

        // X-axis sparse labels
        if (entries.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 42.dp, top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val indices = if (entries.size <= 4) {
                    entries.indices.toList()
                } else {
                    listOf(0, entries.size / 3, (entries.size * 2) / 3, entries.lastIndex).distinct()
                }
                indices.forEach { i ->
                    Text(entries[i].label, color = colors.textTertiary, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun SmoothLineChart(
    points: List<LineChartPoint>,
    yAxisFormatter: (Float) -> String,
    modifier: Modifier = Modifier
) {
    val colors = LocalCarbonLiftColors.current
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(150.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("No data yet", color = colors.textTertiary, fontSize = 14.sp)
        }
        return
    }

    val minRaw = points.minOf { it.value }
    val maxRaw = points.maxOf { it.value }
    val span = (maxRaw - minRaw).let { if (it < 0.001f) (maxRaw * 0.2f).coerceAtLeast(1f) else it }
    val minY = (minRaw - span * 0.1f).coerceAtLeast(0f)
    val maxY = maxRaw + span * 0.1f
    val yRange = (maxY - minY).coerceAtLeast(0.01f)

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(125.dp)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(yAxisFormatter(maxY), color = colors.textTertiary, fontSize = 10.sp)
                Text(yAxisFormatter((maxY + minY) / 2f), color = colors.textTertiary, fontSize = 10.sp)
                Text(yAxisFormatter(minY), color = colors.textTertiary, fontSize = 10.sp)
            }

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(125.dp)
            ) {
                for (i in 0..2) {
                    val y = size.height * (i / 2f)
                    drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }

                val coords = points.mapIndexed { idx, pt ->
                    val x = if (points.size == 1) size.width / 2f
                    else size.width * (idx / (points.size - 1).toFloat())
                    val y = size.height - ((pt.value - minY) / yRange) * size.height
                    Offset(x, y)
                }

                if (coords.size >= 2) {
                    val path = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            lineTo(coords[i].x, coords[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = colors.primaryBlue,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                coords.forEach { pt ->
                    drawCircle(colors.primaryBlue, radius = 4.dp.toPx(), center = pt)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 40.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.first().label, color = colors.textTertiary, fontSize = 10.sp)
            if (points.size > 2) {
                Text(points[points.size / 2].label, color = colors.textTertiary, fontSize = 10.sp)
            }
            if (points.size > 1) {
                Text(points.last().label, color = colors.textTertiary, fontSize = 10.sp)
            }
        }
    }
}

/**
 * 6-axis hexagonal muscle distribution radar chart matching Page 23.
 */
@Composable
fun MuscleRadarChart(
    currentValues: Map<RadarCategory, Float>,
    previousValues: Map<RadarCategory, Float>,
    modifier: Modifier = Modifier
) {
    val colors = LocalCarbonLiftColors.current
    val axes = listOf(
        RadarCategory.CHEST,
        RadarCategory.CORE,
        RadarCategory.SHOULDERS,
        RadarCategory.ARMS,
        RadarCategory.LEGS,
        RadarCategory.BACK
    )
    val maxAxisVal = maxOf(
        currentValues.values.maxOrNull() ?: 0f,
        previousValues.values.maxOrNull() ?: 0f,
        1f
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(250.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (minOf(size.width, size.height) * 0.34f)
            val rings = 5

            fun vertexAt(axisIdx: Int, scale: Float): Offset {
                val angleRad = Math.toRadians(-60.0 + axisIdx * 60.0)
                return Offset(
                    x = center.x + (radius * scale * cos(angleRad)).toFloat(),
                    y = center.y + (radius * scale * sin(angleRad)).toFloat()
                )
            }

            // Concentric hex grid
            for (r in 1..rings) {
                val scale = r / rings.toFloat()
                val path = Path().apply {
                    val first = vertexAt(0, scale)
                    moveTo(first.x, first.y)
                    for (i in 1 until 6) {
                        val p = vertexAt(i, scale)
                        lineTo(p.x, p.y)
                    }
                    close()
                }
                drawPath(path, colors.divider, style = Stroke(width = 1.dp.toPx()))
            }

            // Spokes
            for (i in 0 until 6) {
                drawLine(colors.divider, center, vertexAt(i, 1f), strokeWidth = 1.dp.toPx())
            }

            fun drawPolygon(map: Map<RadarCategory, Float>, strokeColor: Color, fillColor: Color) {
                val path = Path().apply {
                    axes.forEachIndexed { idx, cat ->
                        val ratio = ((map[cat] ?: 0f) / maxAxisVal).coerceIn(0.05f, 1f)
                        val pt = vertexAt(idx, ratio)
                        if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                    close()
                }
                drawPath(path, fillColor)
                drawPath(path, strokeColor, style = Stroke(width = 2.dp.toPx()))
            }

            drawPolygon(previousValues, Color(0xFF71757E), Color(0x3371757E))
            drawPolygon(currentValues, colors.primaryBlue, colors.primaryBlue.copy(alpha = 0.35f))
        }

        // Axis labels positioned around hexagon
        Box(modifier = Modifier.fillMaxSize()) {
            Text("Back", color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 66.dp, top = 8.dp))
            Text("Chest", color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 62.dp, top = 8.dp))
            Text("Core", color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 18.dp))
            Text("Legs", color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 18.dp))
            Text("Arms", color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 66.dp, bottom = 8.dp))
            Text("Shoulders", color = colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 44.dp, bottom = 8.dp))
        }
    }
}
