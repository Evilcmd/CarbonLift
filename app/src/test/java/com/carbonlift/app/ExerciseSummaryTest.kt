package com.carbonlift.app

import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WorkoutSet
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.ui.screens.exercise.SummaryMetric
import com.carbonlift.app.ui.screens.exercise.buildChartSessionEntries
import com.carbonlift.app.ui.screens.exercise.resolveActiveChartEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ExerciseSummaryTest {

    @Test
    fun buildAndResolveChartEntries_distinguishesMultipleWorkoutsOnSameDate() {
        val zone = ZoneId.systemDefault()
        val nov12 = LocalDateTime.of(2026, 11, 12, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val dec4Morning = LocalDateTime.of(2026, 12, 4, 8, 0).atZone(zone).toInstant().toEpochMilli()
        val dec4Evening = LocalDateTime.of(2026, 12, 4, 19, 0).atZone(zone).toInstant().toEpochMilli()

        val sessions = listOf(
            WorkoutWithExercises(id = 101L, name = "Nov 12", startedAtMillis = nov12, endedAtMillis = nov12, durationSeconds = 60) to
                listOf(WorkoutSet(id = 1L, sortOrder = 0, reps = 1, isCompleted = true)),
            WorkoutWithExercises(id = 202L, name = "Dec 4 AM", startedAtMillis = dec4Morning, endedAtMillis = dec4Morning, durationSeconds = 60) to
                listOf(WorkoutSet(id = 2L, sortOrder = 0, reps = 2, isCompleted = true)),
            // Skipped session (no completed sets) to verify positional alignment doesn't drift
            WorkoutWithExercises(id = 999L, name = "Dec 4 Empty", startedAtMillis = dec4Morning + 1000L, endedAtMillis = dec4Morning + 1000L, durationSeconds = 60) to
                emptyList(),
            WorkoutWithExercises(id = 303L, name = "Dec 4 PM", startedAtMillis = dec4Evening, endedAtMillis = dec4Evening, durationSeconds = 60) to
                listOf(WorkoutSet(id = 4L, sortOrder = 0, reps = 3, isCompleted = true))
        )

        val entries = buildChartSessionEntries(
            sessions = sessions,
            exerciseType = ExerciseType.BODYWEIGHT_REPS,
            metric = SummaryMetric.MAX_REPS,
            preferences = UserPreferences()
        )

        assertEquals(3, entries.size)
        assertEquals(listOf(101L, 202L, 303L), entries.map { it.workoutId })
        assertEquals(entries[1].point.label, entries[2].point.label) // Same date label

        // Default (no point tapped) opens the latest workout
        assertEquals(303L, resolveActiveChartEntry(entries, null)?.workoutId)
        // Index 0 opens Nov 12 workout
        assertEquals(101L, resolveActiveChartEntry(entries, 0)?.workoutId)
        // Index 1 opens the FIRST Dec 4 workout specifically (not the second one on the same date)
        assertEquals(202L, resolveActiveChartEntry(entries, 1)?.workoutId)
        // Index 2 opens the SECOND Dec 4 workout specifically
        assertEquals(303L, resolveActiveChartEntry(entries, 2)?.workoutId)
        // Empty returns null
        assertNull(resolveActiveChartEntry(emptyList(), null))
    }
}
