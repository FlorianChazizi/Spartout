package com.example.spartout.data

import java.time.LocalDate

/** How an exercise is counted: whole repetitions (push-ups) or seconds held (plank). */
enum class MeasureType { REPS, SECONDS }

data class Exercise(
    val id: Long,
    val name: String,
    val type: MeasureType,
    val color: Long,
    /** Daily target in reps or seconds; null means no goal. */
    val dailyGoal: Int?,
    val archived: Boolean,
)

data class WorkoutSet(
    val id: Long,
    val exerciseId: Long,
    /** Reps or seconds, depending on the exercise's [MeasureType]. */
    val value: Int,
    val timestamp: Long,
    val day: LocalDate,
)

fun MeasureType.format(value: Int): String = when (this) {
    MeasureType.REPS -> value.toString()
    MeasureType.SECONDS -> formatSeconds(value)
}

fun MeasureType.unit(value: Int): String = when (this) {
    MeasureType.REPS -> if (value == 1) "rep" else "reps"
    MeasureType.SECONDS -> ""
}

fun formatSeconds(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}
