package com.carbonlift.app

import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.WorkoutExerciseItem
import com.carbonlift.app.data.model.WorkoutSet
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.data.repository.HevyCsvExporter
import com.carbonlift.app.data.repository.HevyCsvImporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class HevyCsvExporterTest {

    private fun sampleExercise(id: Long, name: String, type: ExerciseType = ExerciseType.WEIGHT_AND_REPS) =
        Exercise(
            id = id,
            name = name,
            equipment = Equipment.BARBELL,
            primaryMuscle = MuscleGroup.CHEST,
            exerciseType = type
        )

    @Test
    fun exportWorkouts_matchesHevyFormatHeaderAndQuoting() {
        val zone = ZoneId.of("UTC")
        val olderStart = LocalDateTime.of(2026, 11, 7, 6, 39).atZone(zone).toInstant().toEpochMilli()
        val newerStart = LocalDateTime.of(2026, 11, 20, 12, 23).atZone(zone).toInstant().toEpochMilli()
        val newerEnd = LocalDateTime.of(2026, 11, 20, 13, 6).atZone(zone).toInstant().toEpochMilli()

        val older = WorkoutWithExercises(
            id = 1L,
            name = "Morning \"Cardio\"",
            startedAtMillis = olderStart,
            endedAtMillis = olderStart + 3300_000L,
            durationSeconds = 3300,
            description = "Incline 12, speed 3.5",
            exercises = listOf(
                WorkoutExerciseItem(
                    id = 1L,
                    exercise = sampleExercise(1L, "Treadmill", ExerciseType.DISTANCE_AND_DURATION),
                    sortOrder = 0,
                    workoutNote = "Steady pace",
                    sets = listOf(
                        WorkoutSet(id = 1L, sortOrder = 0, distanceKm = 0.87, durationSeconds = 900, isCompleted = true),
                        WorkoutSet(id = 2L, sortOrder = 1, distanceKm = 0.25, durationSeconds = 300, isCompleted = false)
                    )
                )
            )
        )

        val newer = WorkoutWithExercises(
            id = 2L,
            name = "Upper A",
            startedAtMillis = newerStart,
            endedAtMillis = newerEnd,
            durationSeconds = 2580,
            description = "",
            exercises = listOf(
                WorkoutExerciseItem(
                    id = 2L,
                    exercise = sampleExercise(2L, "Bench Press (Barbell)"),
                    sortOrder = 0,
                    sets = listOf(
                        WorkoutSet(id = 3L, sortOrder = 0, setType = SetType.WARMUP, weightKg = 20.0, reps = 6, isCompleted = true),
                        WorkoutSet(id = 4L, sortOrder = 1, setType = SetType.NORMAL, weightKg = 62.5, reps = 8, rpe = 8.5, isCompleted = true)
                    )
                )
            )
        )

        val csv = HevyCsvExporter.exportWorkouts(listOf(older, newer), zone)
        val lines = csv.trimEnd('\n').split('\n')

        assertEquals(
            "\"title\",\"start_time\",\"end_time\",\"description\",\"exercise_title\",\"superset_id\",\"exercise_notes\",\"set_index\",\"set_type\",\"weight_kg\",\"reps\",\"distance_km\",\"duration_seconds\",\"rpe\"",
            lines[0]
        )
        // Newest workout first
        assertEquals(
            "\"Upper A\",\"20 Nov 2026, 12:23\",\"20 Nov 2026, 13:06\",\"\",\"Bench Press (Barbell)\",,\"\",0,\"warmup\",20,6,,,",
            lines[1]
        )
        assertEquals(
            "\"Upper A\",\"20 Nov 2026, 12:23\",\"20 Nov 2026, 13:06\",\"\",\"Bench Press (Barbell)\",,\"\",1,\"normal\",62.5,8,,,8.5",
            lines[2]
        )
        // Single-digit day formatting without leading 0, quotes escaped, uncompleted set skipped
        assertEquals(4, lines.size)
        assertEquals(
            "\"Morning \"\"Cardio\"\"\",\"7 Nov 2026, 06:39\",\"7 Nov 2026, 07:34\",\"Incline 12, speed 3.5\",\"Treadmill\",,\"Steady pace\",0,\"normal\",,,0.87,900,",
            lines[3]
        )
    }

    @Test
    fun exportThenImportRoundTripsCleanlyWithHevyCsvImporter() {
        val zone = ZoneId.of("UTC")
        val startMillis = LocalDateTime.of(2026, 12, 1, 9, 15).atZone(zone).toInstant().toEpochMilli()
        val endMillis = LocalDateTime.of(2026, 12, 1, 10, 5).atZone(zone).toInstant().toEpochMilli()

        val original = WorkoutWithExercises(
            id = 10L,
            name = "Push Day, Heavy",
            startedAtMillis = startMillis,
            endedAtMillis = endMillis,
            durationSeconds = 3000,
            description = "Felt strong\nPR attempt",
            exercises = listOf(
                WorkoutExerciseItem(
                    id = 100L,
                    exercise = sampleExercise(5L, "Bench Press (Barbell)"),
                    sortOrder = 0,
                    workoutNote = "Paused reps",
                    sets = listOf(
                        WorkoutSet(id = 1L, sortOrder = 0, setType = SetType.WARMUP, weightKg = 40.0, reps = 8, isCompleted = true),
                        WorkoutSet(id = 2L, sortOrder = 1, setType = SetType.NORMAL, weightKg = 80.0, reps = 5, isCompleted = true)
                    )
                ),
                WorkoutExerciseItem(
                    id = 101L,
                    exercise = sampleExercise(6L, "Bench Press (Barbell)"),
                    sortOrder = 1,
                    workoutNote = "Backoff",
                    sets = listOf(
                        WorkoutSet(id = 3L, sortOrder = 0, setType = SetType.NORMAL, weightKg = 60.0, reps = 10, isCompleted = true)
                    )
                )
            )
        )

        val csv = HevyCsvExporter.exportWorkouts(listOf(original), zone)
        assertTrue(HevyCsvImporter.looksLikeCsv(csv))

        val parsed = HevyCsvImporter.parseHevyCsv(csv, zone)
        assertEquals(1, parsed.size)
        val w = parsed.first()
        assertEquals("Push Day, Heavy", w.title)
        assertEquals(startMillis, w.startedAtMillis)
        assertEquals(endMillis, w.endedAtMillis)
        assertEquals("Felt strong\nPR attempt", w.description)
        assertEquals(2, w.exercises.size)
        assertEquals("Paused reps", w.exercises[0].notes)
        assertEquals(2, w.exercises[0].sets.size)
        assertEquals(SetType.WARMUP, w.exercises[0].sets[0].setType)
        assertEquals(40.0, w.exercises[0].sets[0].weightKg!!, 0.001)
        assertEquals("Backoff", w.exercises[1].notes)
        assertEquals(60.0, w.exercises[1].sets[0].weightKg!!, 0.001)
        assertEquals(10, w.exercises[1].sets[0].reps)
    }
}
