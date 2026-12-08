package com.example.spartout.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.spartout.data.AppData
import com.example.spartout.data.MeasureType
import com.example.spartout.data.WorkoutSet
import com.example.spartout.data.format
import com.example.spartout.data.formatSeconds
import com.example.spartout.ui.components.ColorDot
import com.example.spartout.ui.components.EmptyState
import com.example.spartout.ui.components.PrBadge
import com.example.spartout.ui.components.SectionCard
import com.example.spartout.ui.components.StatTile
import com.example.spartout.ui.theme.SuccessGreen
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun DayDetailScreen(
    data: AppData,
    day: LocalDate,
    contentPadding: PaddingValues,
    onUpdateSet: (id: Long, value: Int) -> Unit,
    onDeleteSet: (id: Long) -> Unit,
    onSaveNote: (String) -> Unit,
) {
    val summary = remember(data, day) { data.summaryOn(day) }
    val prs = remember(data, day) { data.personalRecordsOn(day) }
    val byExercise = remember(data, day) { data.setsOn(day).groupBy { it.exerciseId } }
    var editing by remember { mutableStateOf<WorkoutSet?>(null) }
    var deleting by remember { mutableStateOf<WorkoutSet?>(null) }
    val timeFormat = remember { DateTimeFormatter.ofPattern("HH:mm") }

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
            SectionCard {
                Row {
                    StatTile("Reps", summary.reps.toString(), Modifier.weight(1f))
                    StatTile("Time", formatSeconds(summary.seconds), Modifier.weight(1f))
                    StatTile("Sets", summary.sets.toString(), Modifier.weight(1f))
                    StatTile(
                        "Session",
                        if (summary.sessionMinutes > 0) "${summary.sessionMinutes}m" else "–",
                        Modifier.weight(1f),
                    )
                }
            }
        }
        if (byExercise.isEmpty()) {
            item { EmptyState("No sets on this day", "Rest days count too.") }
        }
        items(byExercise.entries.toList(), key = { it.key }) { (exerciseId, sets) ->
            val exercise = data.exercisesById[exerciseId] ?: return@items
            val total = sets.sumOf { it.value }
            val previous = data.previousTotal(exerciseId, day)
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ColorDot(Color(exercise.color))
                    Spacer(Modifier.width(10.dp))
                    Text(exercise.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                    if (exerciseId in prs) {
                        Spacer(Modifier.width(8.dp))
                        PrBadge()
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        exercise.type.format(total) + if (exercise.type == MeasureType.REPS) " reps" else "",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                if (previous != null && previous != total) {
                    val diff = total - previous
                    Text(
                        (if (diff > 0) "▲ +" else "▼ −") + exercise.type.format(kotlin.math.abs(diff)) + " vs last time",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (diff > 0) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                sets.forEachIndexed { index, set ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { editing = set }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            Instant.ofEpochMilli(set.timestamp).atZone(ZoneId.systemDefault()).format(timeFormat),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(56.dp),
                        )
                        Text("Set ${index + 1}", modifier = Modifier.weight(1f))
                        Text(exercise.type.format(set.value), fontWeight = FontWeight.Medium)
                        IconButton(onClick = { deleting = set }, modifier = Modifier.size(40.dp)) {
                            Icon(
                                Icons.Filled.Delete, "Delete set",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
        item(key = "note-${day.toEpochDay()}") {
            NoteCard(data.notes[day].orEmpty(), onSaveNote)
        }
    }

    editing?.let { set ->
        val type = data.exercisesById[set.exerciseId]?.type ?: MeasureType.REPS
        EditSetDialog(
            initial = set.value,
            type = type,
            onDismiss = { editing = null },
            onSave = {
                onUpdateSet(set.id, it)
                editing = null
            },
        )
    }
    deleting?.let { set ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this set?") },
            text = { Text("This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSet(set.id)
                    deleting = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun NoteCard(saved: String, onSave: (String) -> Unit) {
    var text by rememberSaveable(saved) { mutableStateOf(saved) }
    SectionCard {
        Text("Note", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(500) },
            placeholder = { Text("How did it feel?") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
        )
        if (text.trim() != saved) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { onSave(text) }) { Text("Save note") }
            }
        }
    }
}

@Composable
private fun EditSetDialog(initial: Int, type: MeasureType, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial.toString()) }
    val value = text.toIntOrNull()?.takeIf { it > 0 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit set") },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter(Char::isDigit).take(5) },
                    label = { Text(if (type == MeasureType.REPS) "Reps" else "Seconds") },
                    singleLine = true,
                    isError = value == null,
                    supportingText = {
                        when {
                            value == null -> Text("Enter a number above 0")
                            type == MeasureType.SECONDS -> Text("= ${formatSeconds(value)}")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { value?.let(onSave) }, enabled = value != null) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
