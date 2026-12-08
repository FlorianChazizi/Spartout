package com.example.spartout.ui.components

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.spartout.data.Exercise
import com.example.spartout.data.MeasureType
import com.example.spartout.data.formatSeconds
import kotlinx.coroutines.delay

/** Bottom sheet to log one set: a counter for reps, a stopwatch for timed exercises. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogSetSheet(
    exercises: List<Exercise>,
    initialExerciseId: Long?,
    onDismiss: () -> Unit,
    onSave: (exerciseId: Long, value: Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedId by rememberSaveable {
        mutableStateOf(initialExerciseId ?: exercises.firstOrNull()?.id)
    }
    val selected = exercises.firstOrNull { it.id == selectedId }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Log a set", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(exercises, key = { it.id }) { exercise ->
                    ExercisePill(exercise, exercise.id == selectedId) { selectedId = exercise.id }
                }
            }
            if (selected != null) {
                // Keyed so switching exercise resets the input
                androidx.compose.runtime.key(selected.id) {
                    when (selected.type) {
                        MeasureType.REPS -> RepsInput(selected) { onSave(selected.id, it) }
                        MeasureType.SECONDS -> TimerInput(selected) { onSave(selected.id, it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExercisePill(exercise: Exercise, selected: Boolean, onClick: () -> Unit) {
    val color = Color(exercise.color)
    Surface(
        shape = CircleShape,
        color = if (selected) color.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (selected) BorderStroke(1.5.dp, color) else null,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ColorDot(color, 10.dp)
            Text(exercise.name, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

@Composable
private fun RepsInput(exercise: Exercise, onSave: (Int) -> Unit) {
    var reps by rememberSaveable { mutableIntStateOf(10) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            RoundStepButton("−") { reps = (reps - 1).coerceAtLeast(1) }
            Text(
                reps.toString(),
                fontSize = 64.sp,
                fontWeight = FontWeight.Bold,
                color = Color(exercise.color),
            )
            RoundStepButton("+") { reps += 1 }
        }
        Text("reps", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15, 20, 25).forEach { n ->
                OutlinedButton(
                    onClick = { reps = n },
                    contentPadding = ButtonDefaults.TextButtonContentPadding,
                ) { Text("$n") }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = { onSave(reps) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Save $reps reps", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun RoundStepButton(label: String, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        shape = CircleShape,
        modifier = Modifier.size(56.dp),
        contentPadding = ButtonDefaults.TextButtonContentPadding,
    ) { Text(label, fontSize = 26.sp) }
}

/** Stopwatch: tap start, tap stop, the seconds are saved. Manual entry as a fallback. */
@Composable
private fun TimerInput(exercise: Exercise, onSave: (Int) -> Unit) {
    // Uses elapsedRealtime so the time stays correct if the screen rotates
    var startedAt by rememberSaveable { mutableLongStateOf(0L) }
    var accumulatedMs by rememberSaveable { mutableLongStateOf(0L) }
    var running by rememberSaveable { mutableStateOf(false) }
    var nowMs by rememberSaveable { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var manual by rememberSaveable { mutableStateOf(false) }
    var manualText by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(running) {
        while (running) {
            nowMs = SystemClock.elapsedRealtime()
            delay(100)
        }
    }
    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    val elapsedMs = accumulatedMs + if (running) nowMs - startedAt else 0L
    val elapsedSeconds = (elapsedMs / 1000).toInt()
    val color = Color(exercise.color)

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        if (!manual) {
            ProgressRing(
                fraction = if (exercise.dailyGoal != null && exercise.dailyGoal > 0) {
                    elapsedSeconds.toFloat() / exercise.dailyGoal
                } else (elapsedMs % 60_000) / 60_000f,
                size = 200.dp,
                strokeWidth = 12.dp,
                color = color,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        formatSeconds(elapsedSeconds),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        ".${(elapsedMs % 1000) / 100}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                if (running) {
                    Button(
                        onClick = {
                            val now = SystemClock.elapsedRealtime()
                            accumulatedMs += now - startedAt
                            nowMs = now
                            running = false
                        },
                        modifier = Modifier.weight(1f).height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) { Text("Stop", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                } else {
                    if (elapsedMs > 0) {
                        OutlinedButton(
                            onClick = { accumulatedMs = 0L },
                            modifier = Modifier.weight(1f).height(56.dp),
                            shape = RoundedCornerShape(16.dp),
                        ) { Text("Reset") }
                    }
                    Button(
                        onClick = {
                            startedAt = SystemClock.elapsedRealtime()
                            nowMs = startedAt
                            running = true
                        },
                        modifier = Modifier.weight(1f).height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            if (elapsedMs > 0) "Resume" else "Start",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            if (!running && elapsedSeconds > 0) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSave(elapsedSeconds) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = color),
                ) { Text("Save ${formatSeconds(elapsedSeconds)}", fontWeight = FontWeight.SemiBold) }
            }
            TextButton(onClick = { manual = true }, enabled = !running) { Text("Enter seconds manually") }
        } else {
            val seconds = manualText.toIntOrNull() ?: 0
            OutlinedTextField(
                value = manualText,
                onValueChange = { manualText = it.filter(Char::isDigit).take(5) },
                label = { Text("Seconds") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                supportingText = { if (seconds > 0) Text("= ${formatSeconds(seconds)}") },
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { onSave(seconds) },
                enabled = seconds > 0,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Save", fontWeight = FontWeight.SemiBold) }
            TextButton(onClick = { manual = false }) { Text("Use the timer") }
        }
    }
}
