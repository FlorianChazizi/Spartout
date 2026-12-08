package com.example.spartout.data

import java.time.LocalDate

/** Everything stored on the phone, loaded in memory. Small enough for a personal tracker. */
data class AppData(
    val exercises: List<Exercise> = emptyList(),
    val sets: List<WorkoutSet> = emptyList(),
    val notes: Map<LocalDate, String> = emptyMap(),
) {
    val exercisesById: Map<Long, Exercise> by lazy { exercises.associateBy { it.id } }
    val setsByDay: Map<LocalDate, List<WorkoutSet>> by lazy { sets.groupBy { it.day } }

    fun setsOn(day: LocalDate): List<WorkoutSet> = setsByDay[day].orEmpty()

    /** Total reps or seconds per exercise on a given day. */
    fun totalsOn(day: LocalDate): Map<Long, Int> =
        setsOn(day).groupBy { it.exerciseId }.mapValues { (_, s) -> s.sumOf { it.value } }

    fun summaryOn(day: LocalDate): DaySummary {
        var reps = 0
        var seconds = 0
        val daySets = setsOn(day)
        daySets.forEach { set ->
            when (exercisesById[set.exerciseId]?.type) {
                MeasureType.REPS -> reps += set.value
                MeasureType.SECONDS -> seconds += set.value
                null -> Unit
            }
        }
        return DaySummary(
            reps = reps,
            seconds = seconds,
            sets = daySets.size,
            exercises = daySets.map { it.exerciseId }.distinct().size,
            sessionMinutes = if (daySets.size > 1) {
                ((daySets.last().timestamp - daySets.first().timestamp) / 60_000).toInt()
            } else 0,
        )
    }

    /** Goals for active exercises that have one, with what was done on [day]. */
    fun goalsOn(day: LocalDate): List<GoalProgress> {
        val totals = totalsOn(day)
        return exercises
            .filter { !it.archived && it.dailyGoal != null && it.dailyGoal > 0 }
            .map { GoalProgress(it, totals[it.id] ?: 0, it.dailyGoal!!) }
    }

    /** Days in a row with at least one set, ending today (or yesterday if today is still empty). */
    fun currentStreak(today: LocalDate): Int {
        var day = if (setsByDay.containsKey(today)) today else today.minusDays(1)
        var streak = 0
        while (setsByDay.containsKey(day)) {
            streak++
            day = day.minusDays(1)
        }
        return streak
    }

    fun bestStreak(): Int {
        val days = setsByDay.keys.sorted()
        var best = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in days) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            best = maxOf(best, run)
            prev = d
        }
        return best
    }

    /** Exercises whose best single set on [day] beats every set done before that day. */
    fun personalRecordsOn(day: LocalDate): Set<Long> {
        val todayBest = setsOn(day).groupBy { it.exerciseId }
            .mapValues { (_, s) -> s.maxOf { it.value } }
        return todayBest.filter { (exerciseId, best) ->
            val before = sets.filter { it.exerciseId == exerciseId && it.day < day }
            before.isNotEmpty() && best > before.maxOf { it.value }
        }.keys
    }

    fun bestSet(exerciseId: Long): Int? =
        sets.filter { it.exerciseId == exerciseId }.maxOfOrNull { it.value }

    /** Total for the exercise on the most recent day before [day] it was done, if any. */
    fun previousTotal(exerciseId: Long, day: LocalDate): Int? =
        sets.filter { it.exerciseId == exerciseId && it.day < day }
            .groupBy { it.day }
            .maxByOrNull { it.key }
            ?.value?.sumOf { it.value }

    /** Daily totals for one exercise over the last [days] days, oldest first. */
    fun dailySeries(exerciseId: Long, days: Int, today: LocalDate): List<Pair<LocalDate, Int>> {
        val byDay = sets.filter { it.exerciseId == exerciseId }
            .groupBy { it.day }
            .mapValues { (_, s) -> s.sumOf { it.value } }
        return (days - 1 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            d to (byDay[d] ?: 0)
        }
    }

    /** Number of sets per day for the 7 days ending [today], oldest first. */
    fun weekActivity(today: LocalDate): List<Pair<LocalDate, Int>> =
        (6 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            d to setsOn(d).size
        }
}

data class DaySummary(
    val reps: Int,
    val seconds: Int,
    val sets: Int,
    val exercises: Int,
    val sessionMinutes: Int,
)

data class GoalProgress(val exercise: Exercise, val done: Int, val goal: Int) {
    val fraction: Float get() = (done.toFloat() / goal).coerceIn(0f, 1f)
    val met: Boolean get() = done >= goal
}
