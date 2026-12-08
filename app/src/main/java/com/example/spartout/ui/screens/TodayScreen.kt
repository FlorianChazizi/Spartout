package com.example.spartout.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.spartout.data.AppData
import com.example.spartout.data.Exercise
import com.example.spartout.data.MeasureType
import com.example.spartout.data.format
import com.example.spartout.data.formatSeconds
import com.example.spartout.ui.components.ColorDot
import com.example.spartout.ui.components.EmptyState
import com.example.spartout.ui.components.GoalBar
import com.example.spartout.ui.components.PrBadge
import com.example.spartout.ui.components.ProgressRing
import com.example.spartout.ui.components.SectionCard
import com.example.spartout.ui.components.SetChip
import com.example.spartout.ui.components.StatTile
import com.example.spartout.ui.components.StreakPill
import com.example.spartout.ui.components.WeekBars
import com.example.spartout.ui.theme.PrGold
import com.example.spartout.ui.theme.SuccessGreen
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    data: AppData,
    today: LocalDate,
    contentPadding: PaddingValues,
    onLog: (exerciseId: Long?) -> Unit,
    onCreateExercise: () -> Unit,
) {
    val summary = remember(data, today) { data.summaryOn(today) }
    val goals = remember(data, today) { data.goalsOn(today) }
    val prs = remember(data, today) { data.personalRecordsOn(today) }
    val streak = remember(data, today) { data.currentStreak(today) }
    val totals = remember(data, today) { data.totalsOn(today) }
    val setsByExercise = remember(data, today) { data.setsOn(today).groupBy { it.exerciseId } }

    // Done today first (in order of first set), then remaining goal exercises
    val cards: List<Exercise> = remember(data, today) {
        val done = setsByExercise.keys.mapNotNull { data.exercisesById[it] }
        val pending = goals.map { it.exercise }.filter { it.id !in setsByExercise }
        done + pending
    }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text("Today", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                }
                if (streak > 0) StreakPill(streak)
            }
        }

        if (data.exercises.none { !it.archived }) {
            item {
                EmptyState(
                    title = "Create your first exercise",
                    body = "Add the exercises you do, like push-ups or plank. Choose reps or time, and set a daily goal.",
                    actionLabel = "New exercise",
                    onAction = onCreateExercise,
                )
            }
            return@LazyColumn
        }

        item { HeroCard(goals.size, goals.count { it.met }, goals, summary.reps, summary.seconds, summary.sets, prs.size) }

        if (cards.isEmpty()) {
            item {
                SectionCard {
                    Text("Nothing logged yet today", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Tap \"Log a set\" to start. Set a daily goal on an exercise to see it here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        items(cards, key = { it.id }) { exercise ->
            ExerciseTodayCard(
                exercise = exercise,
                total = totals[exercise.id] ?: 0,
                setValues = setsByExercise[exercise.id].orEmpty().map { it.value },
                isPr = exercise.id in prs,
                onClick = { onLog(exercise.id) },
            )
        }

        item {
            SectionCard {
                Text(
                    "This week",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                WeekBars(remember(data, today) { data.weekActivity(today) }, today)
            }
        }
    }
}

@Composable
private fun HeroCard(
    goalCount: Int,
    goalsMet: Int,
    goals: List<com.example.spartout.data.GoalProgress>,
    reps: Int,
    seconds: Int,
    sets: Int,
    prs: Int,
) {
    val fraction = if (goals.isEmpty()) 0f else goals.map { it.fraction }.average().toFloat()
    val allMet = goalCount > 0 && goalsMet == goalCount
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(
                fraction = fraction,
                size = 120.dp,
                strokeWidth = 12.dp,
                color = if (allMet) SuccessGreen else MaterialTheme.colorScheme.primary,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (goalCount == 0) {
                        Text("No goals", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "set one",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text("${(fraction * 100).toInt()}%", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "$goalsMet of $goalCount goals",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row {
                    StatTile("Reps", reps.toString(), Modifier.weight(1f))
                    StatTile("Time", formatSeconds(seconds), Modifier.weight(1f))
                }
                Row {
                    StatTile("Sets", sets.toString(), Modifier.weight(1f))
                    StatTile("PRs", prs.toString(), Modifier.weight(1f), valueColor = if (prs > 0) PrGold else null)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseTodayCard(
    exercise: Exercise,
    total: Int,
    setValues: List<Int>,
    isPr: Boolean,
    onClick: () -> Unit,
) {
    val color = Color(exercise.color)
    val goal = exercise.dailyGoal
    val met = goal != null && total >= goal
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorDot(color)
                Spacer(Modifier.width(10.dp))
                Text(exercise.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                if (isPr) {
                    Spacer(Modifier.width(8.dp))
                    PrBadge()
                }
                Spacer(Modifier.weight(1f))
                if (met) {
                    Icon(Icons.Filled.Check, null, tint = SuccessGreen, modifier = Modifier.padding(end = 4.dp))
                }
                Text(
                    buildString {
                        append(exercise.type.format(total))
                        if (goal != null) append(" / ${exercise.type.format(goal)}")
                        if (exercise.type == MeasureType.REPS) append(" reps")
                    },
                    color = if (met) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (met) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
            if (goal != null) {
                Spacer(Modifier.height(10.dp))
                GoalBar(total.toFloat() / goal, if (met) SuccessGreen else color)
            }
            if (setValues.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    setValues.forEach { SetChip(exercise.type.format(it)) }
                }
            } else {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tap to log your first set",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
