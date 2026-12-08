package com.example.spartout.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.spartout.data.AppData
import com.example.spartout.data.Exercise
import com.example.spartout.data.MeasureType
import com.example.spartout.data.format
import com.example.spartout.ui.components.ColorDot
import com.example.spartout.ui.components.EmptyState

@Composable
fun ExercisesScreen(
    data: AppData,
    contentPadding: PaddingValues,
    onOpen: (Exercise) -> Unit,
    onCreate: () -> Unit,
) {
    val active = data.exercises.filter { !it.archived }
    val archived = data.exercises.filter { it.archived }
    var showArchived by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text("Exercises", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        }
        if (active.isEmpty()) {
            item {
                EmptyState(
                    title = "Your exercise list is empty",
                    body = "Create the exercises you do. Push-ups are counted in reps, plank in seconds.",
                    actionLabel = "New exercise",
                    onAction = onCreate,
                )
            }
        }
        items(active, key = { it.id }) { ExerciseRow(data, it) { onOpen(it) } }
        if (archived.isNotEmpty()) {
            item {
                TextButton(onClick = { showArchived = !showArchived }) {
                    Text(if (showArchived) "Hide archived (${archived.size})" else "Show archived (${archived.size})")
                }
            }
            if (showArchived) {
                items(archived, key = { it.id }) { ExerciseRow(data, it) { onOpen(it) } }
            }
        }
    }
}

@Composable
private fun ExerciseRow(data: AppData, exercise: Exercise, onClick: () -> Unit) {
    val best = data.bestSet(exercise.id)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            ColorDot(Color(exercise.color), 16.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    exercise.name,
                    fontWeight = FontWeight.SemiBold,
                    color = if (exercise.archived) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    buildList {
                        add(if (exercise.type == MeasureType.REPS) "Reps" else "Time")
                        exercise.dailyGoal?.let {
                            add("Goal ${exercise.type.format(it)}${if (exercise.type == MeasureType.REPS) " reps" else ""}/day")
                        }
                        best?.let { add("Best set ${exercise.type.format(it)}") }
                    }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
