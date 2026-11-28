package com.carbonlift.app

import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.data.model.PrBadge
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.WeightUnit
import com.carbonlift.app.data.model.WorkoutExerciseItem
import com.carbonlift.app.data.model.WorkoutSet
import com.carbonlift.app.data.model.WorkoutWithExercises
import com.carbonlift.app.data.repository.MutablePrState
import com.carbonlift.app.data.repository.computePrBadges
import com.carbonlift.app.data.repository.evaluateAndAdvancePrs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutCalculationsTest {

    @Test
    fun unitConversionsRoundTripAccurately() {
        val kg = 100.0
        val lbs = UnitFormatter.kgToDisplay(kg, WeightUnit.LBS)
        assertEquals(220.46, lbs, 0.05)
        val backToKg = UnitFormatter.displayToKg(lbs, WeightUnit.LBS)
        assertEquals(kg, backToKg, 0.01)
    }

    @Test
    fun workoutVolumeExcludesWarmupAndUncompletedSets() {
        val bench = Exercise(
            id = 1L,
            name = "Bench Press",
            equipment = Equipment.BARBELL,
            primaryMuscle = MuscleGroup.CHEST,
            exerciseType = ExerciseType.WEIGHT_AND_REPS
        )
        val workout = WorkoutWithExercises(
            id = 1L,
            name = "Push",
            startedAtMillis = 1_000_000L,
            endedAtMillis = 2_000_000L,
            durationSeconds = 1800,
            exercises = listOf(
                WorkoutExerciseItem(
                    exercise = bench,
                    sortOrder = 0,
                    sets = listOf(
                        WorkoutSet(sortOrder = 0, setType = SetType.WARMUP, weightKg = 40.0, reps = 10, isCompleted = true),
                        WorkoutSet(sortOrder = 1, setType = SetType.NORMAL, weightKg = 80.0, reps = 5, isCompleted = true),
                        WorkoutSet(sortOrder = 2, setType = SetType.NORMAL, weightKg = 80.0, reps = 5, isCompleted = false)
                    )
                )
            )
        )
        // Warmup included in completed volume (40*10 + 80*5 = 800), uncompleted excluded
        assertEquals(800.0, workout.totalVolumeKg, 0.001)
        assertEquals(2, workout.totalCompletedSets)
    }

    @Test
    fun prDetectionAwardsBadgesOnlyToNormalCompletedSets() {
        val warmup = WorkoutSet(sortOrder = 0, setType = SetType.WARMUP, weightKg = 120.0, reps = 5, isCompleted = true)
        val warmupPrs = computePrBadges(
            type = ExerciseType.WEIGHT_AND_REPS,
            set = warmup,
            bestWeight = 100.0,
            best1Rm = 110.0,
            bestSetVol = 500.0,
            bestReps = 10,
            bestDuration = 0,
            bestDistance = 0.0,
            hasPriorHistory = true
        )
        assertTrue(warmupPrs.isEmpty())

        val normal = WorkoutSet(sortOrder = 1, setType = SetType.NORMAL, weightKg = 110.0, reps = 6, isCompleted = true)
        val normalPrs = computePrBadges(
            type = ExerciseType.WEIGHT_AND_REPS,
            set = normal,
            bestWeight = 100.0,
            best1Rm = 115.0,
            bestSetVol = 500.0,
            bestReps = 10,
            bestDuration = 0,
            bestDistance = 0.0,
            hasPriorHistory = true
        )
        assertTrue(PrBadge.HEAVIEST_WEIGHT in normalPrs)
        assertTrue(PrBadge.BEST_1RM in normalPrs)
        assertTrue(PrBadge.BEST_SET_VOLUME in normalPrs)
    }

    @Test
    fun epley1RmFormulaMatchesStandard() {
        assertEquals(100.0, UnitFormatter.calculateEpley1Rm(100.0, 1), 0.01)
        assertEquals(120.0, UnitFormatter.calculateEpley1Rm(100.0, 6), 0.01)
    }

    @Test
    fun onlyFirstSetEarnsTiedWeightWhileSecondEarnsNew1RmAndVolume() {
        val state = MutablePrState()
        val set1 = WorkoutSet(sortOrder = 0, setType = SetType.NORMAL, weightKg = 1.0, reps = 1, isCompleted = true)
        val set2 = WorkoutSet(sortOrder = 1, setType = SetType.NORMAL, weightKg = 1.0, reps = 2, isCompleted = true)

        val badges1 = evaluateAndAdvancePrs(ExerciseType.WEIGHTED_BODYWEIGHT, set1, state)
        val badges2 = evaluateAndAdvancePrs(ExerciseType.WEIGHTED_BODYWEIGHT, set2, state)

        assertTrue(PrBadge.HEAVIEST_WEIGHT in badges1)
        assertTrue(PrBadge.BEST_1RM in badges1)
        assertTrue(PrBadge.BEST_SET_VOLUME in badges1)

        // Second set ties weight (+1kg), so MUST NOT get HEAVIEST_WEIGHT again,
        // while beating 1RM (1.07kg > 1.0kg) and Set Volume (2 > 1).
        assertFalse(PrBadge.HEAVIEST_WEIGHT in badges2)
        assertTrue(PrBadge.BEST_1RM in badges2)
        assertTrue(PrBadge.BEST_SET_VOLUME in badges2)
    }

    @Test
    fun everyExerciseTypeSupportsAtLeastTwoAchievementsIncluding1RmEquivalent() {
        val samples = mapOf(
            ExerciseType.WEIGHT_AND_REPS to WorkoutSet(sortOrder = 0, weightKg = 60.0, reps = 8, isCompleted = true),
            ExerciseType.BODYWEIGHT_REPS to WorkoutSet(sortOrder = 0, reps = 12, isCompleted = true),
            ExerciseType.WEIGHTED_BODYWEIGHT to WorkoutSet(sortOrder = 0, weightKg = 10.0, reps = 6, isCompleted = true),
            ExerciseType.ASSISTED_BODYWEIGHT to WorkoutSet(sortOrder = 0, weightKg = 20.0, reps = 8, isCompleted = true),
            ExerciseType.DURATION to WorkoutSet(sortOrder = 0, durationSeconds = 60, isCompleted = true),
            ExerciseType.DURATION_AND_WEIGHT to WorkoutSet(sortOrder = 0, weightKg = 20.0, durationSeconds = 45, isCompleted = true),
            ExerciseType.DISTANCE_AND_DURATION to WorkoutSet(sortOrder = 0, distanceKm = 2.0, durationSeconds = 600, isCompleted = true),
            ExerciseType.WEIGHT_AND_DISTANCE to WorkoutSet(sortOrder = 0, weightKg = 30.0, distanceKm = 0.2, isCompleted = true)
        )
        for ((type, set) in samples) {
            val badges = evaluateAndAdvancePrs(type, set, MutablePrState())
            assertTrue("Expected >= 2 badges for $type, got $badges", badges.size >= 2)
        }
    }
}
