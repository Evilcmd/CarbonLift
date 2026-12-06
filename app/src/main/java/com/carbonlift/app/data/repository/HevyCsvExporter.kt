package com.carbonlift.app.data.repository

import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.WorkoutWithExercises
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object HevyCsvExporter {
    private const val HEADER =
        "\"title\",\"start_time\",\"end_time\",\"description\",\"exercise_title\",\"superset_id\",\"exercise_notes\",\"set_index\",\"set_type\",\"weight_kg\",\"reps\",\"distance_km\",\"duration_seconds\",\"rpe\""

    private val timestampFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH)

    fun exportWorkouts(
        workouts: List<WorkoutWithExercises>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val sb = StringBuilder()
        sb.append(HEADER).append('\n')

        val sortedWorkouts = workouts.sortedByDescending { it.startedAtMillis }
        for (workout in sortedWorkouts) {
            val endMillis = if (workout.endedAtMillis > workout.startedAtMillis) {
                workout.endedAtMillis
            } else {
                workout.startedAtMillis + workout.durationSeconds.coerceAtLeast(0) * 1000L
            }
            val startStr = formatTimestamp(workout.startedAtMillis, zoneId)
            val endStr = formatTimestamp(endMillis, zoneId)
            val titleQuoted = csvQuote(workout.name)
            val startQuoted = csvQuote(startStr)
            val endQuoted = csvQuote(endStr)
            val descQuoted = csvQuote(workout.description)

            val sortedExercises = workout.exercises.sortedBy { it.sortOrder }
            for (exItem in sortedExercises) {
                val completedSets = exItem.sets
                    .sortedBy { it.sortOrder }
                    .filter { it.isCompleted }
                if (completedSets.isEmpty()) continue

                val exerciseTitleQuoted = csvQuote(exItem.exercise.name)
                val exerciseNote = exItem.workoutNote.ifBlank { exItem.routineNoteSnapshot }
                val noteQuoted = csvQuote(exerciseNote)

                completedSets.forEachIndexed { setIndex, set ->
                    val setTypeStr = if (set.setType == SetType.WARMUP) "warmup" else "normal"
                    sb.append(titleQuoted).append(',')
                    sb.append(startQuoted).append(',')
                    sb.append(endQuoted).append(',')
                    sb.append(descQuoted).append(',')
                    sb.append(exerciseTitleQuoted).append(',')
                    sb.append(',') // superset_id
                    sb.append(noteQuoted).append(',')
                    sb.append(setIndex).append(',')
                    sb.append(csvQuote(setTypeStr)).append(',')
                    sb.append(set.weightKg?.let(::formatDecimal).orEmpty()).append(',')
                    sb.append(set.reps?.toString().orEmpty()).append(',')
                    sb.append(set.distanceKm?.let(::formatDecimal).orEmpty()).append(',')
                    sb.append(set.durationSeconds?.toString().orEmpty()).append(',')
                    sb.append(set.rpe?.let(::formatDecimal).orEmpty())
                    sb.append('\n')
                }
            }
        }
        return sb.toString()
    }

    private fun formatTimestamp(epochMillis: Long, zoneId: ZoneId): String =
        Instant.ofEpochMilli(epochMillis)
            .atZone(zoneId)
            .toLocalDateTime()
            .format(timestampFormatter)

    private fun csvQuote(value: String): String =
        "\"${value.replace("\"", "\"\"")}\""

    private fun formatDecimal(value: Double): String {
        val bd = BigDecimal.valueOf(value)
            .setScale(3, RoundingMode.HALF_UP)
            .stripTrailingZeros()
        return if (bd.compareTo(BigDecimal.ZERO) == 0) "0" else bd.toPlainString()
    }
}
