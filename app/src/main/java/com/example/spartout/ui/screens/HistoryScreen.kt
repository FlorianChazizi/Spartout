package com.example.spartout.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.spartout.data.AppData
import com.example.spartout.data.formatSeconds
import com.example.spartout.ui.components.ColorDot
import com.example.spartout.ui.components.EmptyState
import com.example.spartout.ui.components.SectionCard
import com.example.spartout.ui.components.StatTile
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HistoryScreen(
    data: AppData,
    today: LocalDate,
    contentPadding: PaddingValues,
    onOpenDay: (LocalDate) -> Unit,
) {
    var monthText by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val month = YearMonth.parse(monthText)
    val activeDays = remember(data, month) {
        data.setsByDay.keys.filter { YearMonth.from(it) == month }.sortedDescending()
    }
    val bestStreak = remember(data) { data.bestStreak() }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("History", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        }
        item {
            SectionCard {
                Row {
                    StatTile("Workout days", data.setsByDay.size.toString(), Modifier.weight(1f))
                    StatTile("Best streak", "$bestStreak", Modifier.weight(1f))
                    StatTile("Total sets", data.sets.size.toString(), Modifier.weight(1f))
                }
            }
        }
        item {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { monthText = month.minusMonths(1).toString() }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month")
                    }
                    Text(
                        month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.SemiBold,
                    )
                    IconButton(
                        onClick = { monthText = month.plusMonths(1).toString() },
                        enabled = month < YearMonth.from(today),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month")
                    }
                }
                Spacer(Modifier.height(8.dp))
                MonthHeatmap(data, month, today, onOpenDay)
            }
        }
        if (activeDays.isEmpty()) {
            item {
                EmptyState(
                    title = "No workouts this month",
                    body = "Days you train show up here. Tap one to see every set.",
                )
            }
        }
        items(activeDays, key = { it.toEpochDay() }) { day ->
            DayRow(data, day, today, onClick = { onOpenDay(day) })
        }
    }
}

@Composable
private fun MonthHeatmap(
    data: AppData,
    month: YearMonth,
    today: LocalDate,
    onOpenDay: (LocalDate) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.outlineVariant
    val counts = (1..month.lengthOfMonth()).associateWith { data.setsOn(month.atDay(it)).size }
    val max = (counts.values.maxOrNull() ?: 0).coerceAtLeast(1)
    val leading = month.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value
    val cells: List<Int?> = List(leading) { null } + (1..month.lengthOfMonth()).toList()

    Row {
        DayOfWeek.entries.forEach {
            Text(
                it.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    cells.chunked(7).forEach { week ->
        Row(Modifier.padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0 until 7).forEach { i ->
                val dayNum = week.getOrNull(i)
                Box(Modifier.weight(1f).aspectRatio(1f)) {
                    if (dayNum != null) {
                        val day = month.atDay(dayNum)
                        val count = counts[dayNum] ?: 0
                        val level = if (count == 0) 0f else 0.3f + 0.7f * count / max
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (count == 0) empty.copy(alpha = 0.5f) else primary.copy(alpha = level))
                                .then(
                                    if (day == today) Modifier.border(
                                        2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(8.dp)
                                    ) else Modifier
                                )
                                .clickable(enabled = count > 0) { onOpenDay(day) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "$dayNum",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    count > 0 && level > 0.6f -> Color.White
                                    day > today -> MaterialTheme.colorScheme.outline
                                    else -> MaterialTheme.colorScheme.onSurface
                                },
                            )
                        }
                    }
                }
            }
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("less ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        listOf(empty.copy(alpha = 0.5f), primary.copy(alpha = 0.35f), primary.copy(alpha = 0.65f), primary).forEach {
            Box(Modifier.padding(horizontal = 2.dp).size(10.dp).clip(RoundedCornerShape(2.dp)).background(it))
        }
        Text(" more", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DayRow(data: AppData, day: LocalDate, today: LocalDate, onClick: () -> Unit) {
    val summary = data.summaryOn(day)
    val exerciseColors = data.setsOn(day).map { it.exerciseId }.distinct()
        .mapNotNull { data.exercisesById[it] }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    when (day) {
                        today -> "Today"
                        today.minusDays(1) -> "Yesterday"
                        else -> day.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
                    },
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    buildList {
                        add(if (summary.exercises == 1) "1 exercise" else "${summary.exercises} exercises")
                        if (summary.reps > 0) add("${summary.reps} reps")
                        if (summary.seconds > 0) add(formatSeconds(summary.seconds))
                    }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                exerciseColors.take(5).forEach { ColorDot(Color(it.color), 10.dp) }
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
