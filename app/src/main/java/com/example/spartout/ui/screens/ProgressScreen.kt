package com.example.spartout.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.spartout.data.AppData
import com.example.spartout.data.Exercise
import com.example.spartout.data.MeasureType
import com.example.spartout.data.format
import com.example.spartout.ui.components.DailyBarChart
import com.example.spartout.ui.components.SectionCard
import com.example.spartout.ui.components.StatTile
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun ProgressScreen(
    data: AppData,
    exercise: Exercise,
    today: LocalDate,
    contentPadding: PaddingValues,
    onEdit: () -> Unit,
    onArchive: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    var range by rememberSaveable { mutableIntStateOf(30) }
    var confirmDelete by remember { mutableStateOf(false) }
    val series = remember(data, exercise.id, range, today) { data.dailySeries(exercise.id, range, today) }
    val allSets = remember(data, exercise.id) { data.sets.filter { it.exerciseId == exercise.id } }
    val activeDays = allSets.map { it.day }.distinct().size
    val total = allSets.sumOf { it.value }
    val inRange = series.filter { it.second > 0 }
    val goal = exercise.dailyGoal
    val goalDays = if (goal != null) inRange.count { it.second >= goal } else 0
    val color = Color(exercise.color)
    val suffix = if (exercise.type == MeasureType.REPS) " reps" else ""
    val dateFormat = remember { DateTimeFormatter.ofPattern("d MMM") }

    Column(
        Modifier
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp, end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 16.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(7, 30, 90).forEach { days ->
                    FilterChip(
                        selected = range == days,
                        onClick = { range = days },
                        label = { Text("$days days") },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            DailyBarChart(series, color, goal, Modifier.height(200.dp))
            Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text(
                    series.first().first.format(dateFormat),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "Today",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (goal != null) {
                Text(
                    "Dashed line: daily goal ${exercise.type.format(goal)}$suffix",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        SectionCard {
            Text("Last $range days", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row {
                StatTile("Days trained", "${inRange.size}", Modifier.weight(1f))
                StatTile(
                    "Daily average",
                    if (inRange.isEmpty()) "–" else exercise.type.format(inRange.sumOf { it.second } / inRange.size),
                    Modifier.weight(1f),
                )
                if (goal != null) StatTile("Goal hit", "$goalDays days", Modifier.weight(1f))
            }
        }

        SectionCard {
            Text("All time", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Row {
                StatTile("Best set", data.bestSet(exercise.id)?.let { exercise.type.format(it) } ?: "–", Modifier.weight(1f))
                StatTile("Total", exercise.type.format(total), Modifier.weight(1f))
                StatTile("Days", "$activeDays", Modifier.weight(1f))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Text("Edit") }
            OutlinedButton(onClick = { onArchive(!exercise.archived) }, modifier = Modifier.weight(1f)) {
                Text(if (exercise.archived) "Unarchive" else "Archive")
            }
            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f)) {
                Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        }
        Text(
            "Archive hides it from logging but keeps its history.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete ${exercise.name}?") },
            text = {
                Text("This deletes the exercise and all ${allSets.size} of its sets. This can't be undone. To keep the history, archive it instead.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}
