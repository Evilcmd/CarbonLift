package com.carbonlift.app

import com.carbonlift.app.data.model.Equipment
import com.carbonlift.app.data.model.Exercise
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.MuscleGroup
import com.carbonlift.app.ui.screens.exercise.resolveSelectedExercises
import com.carbonlift.app.ui.screens.exercise.toggleSelectedExerciseId
import org.junit.Assert.assertEquals
import org.junit.Test

class ExerciseBrowserTest {

    private fun sampleExercise(id: Long, name: String) = Exercise(
        id = id,
        name = name,
        equipment = Equipment.BARBELL,
        primaryMuscle = MuscleGroup.CHEST,
        exerciseType = ExerciseType.WEIGHT_AND_REPS
    )

    @Test
    fun toggleSelectedExerciseId_preservesPreviousSelectionsWhenAddingMore() {
        var selected = emptyList<Long>()
        selected = toggleSelectedExerciseId(selected, 10L)
        selected = toggleSelectedExerciseId(selected, 4L)
        selected = toggleSelectedExerciseId(selected, 22L)

        assertEquals(listOf(10L, 4L, 22L), selected)
    }

    @Test
    fun toggleSelectedExerciseId_deselectsOnlyTappedExercise() {
        val initial = listOf(10L, 4L, 22L)
        val afterToggle = toggleSelectedExerciseId(initial, 4L)

        assertEquals(listOf(10L, 22L), afterToggle)
    }

    @Test
    fun resolveSelectedExercises_returnsAllExercisesInSelectionOrder() {
        val all = listOf(
            sampleExercise(1L, "Arnold Press"),
            sampleExercise(4L, "Bench Press"),
            sampleExercise(10L, "Deadlift"),
            sampleExercise(22L, "Squat")
        )
        val selectedIds = listOf(22L, 4L, 999L, 10L)

        val resolved = resolveSelectedExercises(all, selectedIds)

        assertEquals(listOf(22L, 4L, 10L), resolved.map { it.id })
        assertEquals(listOf("Squat", "Bench Press", "Deadlift"), resolved.map { it.name })
    }
}
