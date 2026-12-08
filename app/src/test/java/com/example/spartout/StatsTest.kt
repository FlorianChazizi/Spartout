package com.example.spartout

import com.example.spartout.data.AppData
import com.example.spartout.data.Exercise
import com.example.spartout.data.MeasureType
import com.example.spartout.data.WorkoutSet
import com.example.spartout.data.formatSeconds
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StatsTest {
    private val today = LocalDate.of(2026, 11, 2)
    private val pushUps = Exercise(1, "Push-ups", MeasureType.REPS, 0xFFE52521, 50, false)
    private val plank = Exercise(2, "Plank", MeasureType.SECONDS, 0xFF7F77DD, 180, false)
    private var nextId = 1L

    private fun set(ex: Exercise, value: Int, daysAgo: Long) =
        WorkoutSet(nextId++, ex.id, value, nextId * 1000, today.minusDays(daysAgo))

    @Test
    fun streakCountsConsecutiveDaysIncludingToday() {
        val data = AppData(
            listOf(pushUps),
            listOf(set(pushUps, 10, 0), set(pushUps, 10, 1), set(pushUps, 10, 2), set(pushUps, 10, 4)),
        )
        assertEquals(3, data.currentStreak(today))
        assertEquals(3, data.bestStreak())
    }

    @Test
    fun streakStillAliveWhenTodayIsEmpty() {
        val data = AppData(listOf(pushUps), listOf(set(pushUps, 10, 1), set(pushUps, 10, 2)))
        assertEquals(2, data.currentStreak(today))
    }

    @Test
    fun goalsAddUpSetsAndCapAtOne() {
        val data = AppData(
            listOf(pushUps, plank),
            listOf(set(pushUps, 30, 0), set(pushUps, 30, 0), set(plank, 90, 0)),
        )
        val goals = data.goalsOn(today).associateBy { it.exercise.id }
        assertEquals(60, goals.getValue(1).done)
        assertEquals(true, goals.getValue(1).met)
        assertEquals(1f, goals.getValue(1).fraction)
        assertEquals(0.5f, goals.getValue(2).fraction)
    }

    @Test
    fun personalRecordNeedsEarlierHistoryAndAHigherSet() {
        val first = AppData(listOf(pushUps), listOf(set(pushUps, 20, 0)))
        assertEquals(emptySet<Long>(), first.personalRecordsOn(today))
        val beaten = AppData(listOf(pushUps), listOf(set(pushUps, 20, 1), set(pushUps, 21, 0)))
        assertEquals(setOf(1L), beaten.personalRecordsOn(today))
    }

    @Test
    fun summarySplitsRepsAndSeconds() {
        val data = AppData(listOf(pushUps, plank), listOf(set(pushUps, 15, 0), set(plank, 60, 0)))
        val s = data.summaryOn(today)
        assertEquals(15, s.reps)
        assertEquals(60, s.seconds)
        assertEquals(2, s.sets)
    }

    @Test
    fun secondsFormat() {
        assertEquals("0:45", formatSeconds(45))
        assertEquals("3:00", formatSeconds(180))
        assertEquals("1:01:05", formatSeconds(3665))
    }
}
