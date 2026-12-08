package com.example.spartout.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Seven small bars for the last week, today highlighted. */
@Composable
fun WeekBars(days: List<Pair<LocalDate, Int>>, today: LocalDate) {
    val max = (days.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)
    val primary = MaterialTheme.colorScheme.primary
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        days.forEach { (day, count) ->
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .height(48.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    val fraction = if (count == 0) 0.06f else count.toFloat() / max
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(fraction)
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                when {
                                    count == 0 -> MaterialTheme.colorScheme.outlineVariant
                                    day == today -> primary
                                    else -> primary.copy(alpha = 0.4f)
                                }
                            )
                    )
                }
                Text(
                    day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (day == today) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

/** Bar chart of daily totals with an optional dashed goal line. */
@Composable
fun DailyBarChart(
    points: List<Pair<LocalDate, Int>>,
    color: Color,
    goal: Int?,
    modifier: Modifier = Modifier,
) {
    val maxValue = maxOf(points.maxOfOrNull { it.second } ?: 0, goal ?: 0, 1)
    val grid = MaterialTheme.colorScheme.outlineVariant
    val goalColor = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier.fillMaxWidth()) {
        val count = points.size.coerceAtLeast(1)
        val slot = size.width / count
        val barWidth = (slot * 0.7f).coerceAtLeast(2f)
        for (i in 0..3) {
            val y = size.height * i / 3f
            drawLine(grid, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        points.forEachIndexed { i, (_, value) ->
            if (value > 0) {
                val h = size.height * value / maxValue
                drawRoundRect(
                    color = color,
                    topLeft = Offset(i * slot + (slot - barWidth) / 2, size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(barWidth / 3, barWidth / 3),
                )
            }
        }
        if (goal != null && goal > 0) {
            val y = size.height - size.height * goal / maxValue
            drawLine(
                goalColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 3f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)),
            )
        }
    }
}
