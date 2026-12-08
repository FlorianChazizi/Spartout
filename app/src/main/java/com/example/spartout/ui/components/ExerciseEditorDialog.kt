package com.example.spartout.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.spartout.data.Exercise
import com.example.spartout.data.MeasureType
import com.example.spartout.data.formatSeconds
import com.example.spartout.ui.theme.ExerciseColors

/**
 * Create or edit an exercise. The measure type can only be chosen when creating,
 * so existing sets never change meaning.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseEditorDialog(
    existing: Exercise?,
    takenNames: Set<String>,
    defaultColor: Color,
    onDismiss: () -> Unit,
    onSave: (name: String, type: MeasureType, color: Long, goal: Int?) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var type by rememberSaveable { mutableStateOf(existing?.type ?: MeasureType.REPS) }
    var color by rememberSaveable {
        mutableLongStateOf(existing?.color ?: (defaultColor.toArgb().toLong() and 0xFFFFFFFFL))
    }
    var goalText by rememberSaveable { mutableStateOf(existing?.dailyGoal?.toString() ?: "") }
    var showErrors by rememberSaveable { mutableStateOf(false) }

    val trimmed = name.trim()
    val nameError = when {
        trimmed.isEmpty() -> "Enter a name"
        trimmed.lowercase() in takenNames -> "You already have an exercise with this name"
        else -> null
    }
    val goal = goalText.toIntOrNull()?.takeIf { it > 0 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New exercise" else "Edit exercise") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Name") },
                    placeholder = { Text("Push-ups") },
                    singleLine = true,
                    isError = showErrors && nameError != null,
                    supportingText = if (showErrors && nameError != null) {
                        { Text(nameError) }
                    } else null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("How do you count it?", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == MeasureType.REPS,
                        onClick = { if (existing == null) type = MeasureType.REPS },
                        enabled = existing == null || type == MeasureType.REPS,
                        label = { Text("Reps (10 push-ups)") },
                    )
                    FilterChip(
                        selected = type == MeasureType.SECONDS,
                        onClick = { if (existing == null) type = MeasureType.SECONDS },
                        enabled = existing == null || type == MeasureType.SECONDS,
                        label = { Text("Time (plank)") },
                    )
                }

                OutlinedTextField(
                    value = goalText,
                    onValueChange = { goalText = it.filter(Char::isDigit).take(5) },
                    label = {
                        Text(if (type == MeasureType.REPS) "Daily goal (reps)" else "Daily goal (seconds)")
                    },
                    placeholder = { Text(if (type == MeasureType.REPS) "50" else "180") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = {
                        Text(
                            when {
                                goal == null -> "Optional. Leave empty for no goal."
                                type == MeasureType.SECONDS -> "${formatSeconds(goal)} a day"
                                else -> "$goal reps a day"
                            }
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Color", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExerciseColors.forEach { c ->
                        val argb = c.toArgb().toLong() and 0xFFFFFFFFL
                        val selected = argb == color
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { color = argb }
                                .then(
                                    if (selected) Modifier.border(
                                        3.dp, MaterialTheme.colorScheme.onSurface, CircleShape
                                    ) else Modifier
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            ColorDot(c, 36.dp)
                            if (selected) Icon(Icons.Filled.Check, null, tint = Color.White)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (nameError != null) showErrors = true else onSave(trimmed, type, color, goal)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
