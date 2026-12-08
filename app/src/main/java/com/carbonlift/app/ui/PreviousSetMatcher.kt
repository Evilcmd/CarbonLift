package com.carbonlift.app.ui

import com.carbonlift.app.data.model.ActiveExerciseUiState
import com.carbonlift.app.data.model.ActiveSetUiState
import com.carbonlift.app.data.model.ExerciseType
import com.carbonlift.app.data.model.SetType
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WorkoutSet
import java.util.UUID

/**
 * Matches each entry in [targetSetTypes] to the corresponding previous set of the same [SetType]
 * by its 0-based ordinal within that set type (never cross-matching e.g. WARMUP onto NORMAL).
 */
internal fun matchPreviousSetsByType(
    targetSetTypes: List<SetType>,
    previousSets: List<WorkoutSet>
): List<WorkoutSet?> {
    if (targetSetTypes.isEmpty() || previousSets.isEmpty()) {
        return List(targetSetTypes.size) { null }
    }
    val previousByType = previousSets.groupBy { it.setType }
    val seenCounts = mutableMapOf<SetType, Int>()
    return targetSetTypes.map { type ->
        val ordinal = seenCounts[type] ?: 0
        seenCounts[type] = ordinal + 1
        previousByType[type]?.getOrNull(ordinal)
    }
}

/**
 * Returns the [ordinalWithinType]-th (0-based) set in [previousSets] matching [targetSetType].
 */
internal fun matchPreviousSetForOrdinal(
    targetSetType: SetType,
    ordinalWithinType: Int,
    previousSets: List<WorkoutSet>
): WorkoutSet? {
    if (ordinalWithinType < 0 || previousSets.isEmpty()) return null
    var seen = 0
    for (set in previousSets) {
        if (set.setType == targetSetType) {
            if (seen == ordinalWithinType) return set
            seen++
        }
    }
    return null
}

internal fun formatPreviousText(
    exerciseType: ExerciseType,
    previousSet: WorkoutSet?,
    prefs: UserPreferences
): String = previousSet?.let {
    UnitFormatter.formatSetSummary(exerciseType, it, prefs.weightUnit, prefs.distanceUnit)
} ?: "-"

internal fun ActiveSetUiState.withPrefilledInputs(
    weightKg: Double?,
    reps: Int?,
    durationSeconds: Int?,
    distanceKm: Double?,
    prefs: UserPreferences
): ActiveSetUiState = copy(
    weightInput = weightKg?.let {
        UnitFormatter.formatNumber(UnitFormatter.kgToDisplay(it, prefs.weightUnit))
    } ?: "",
    repsInput = reps?.toString() ?: "",
    durationSecondsInput = durationSeconds,
    distanceInput = distanceKm?.let {
        UnitFormatter.formatNumber(UnitFormatter.kmToDisplay(it, prefs.distanceUnit))
    } ?: ""
)

/**
 * Re-aligns `previousText` (and unedited, uncompleted preloaded values when a set's type or
 * matched previous set changed) against [previousSets] by `(setType, ordinalWithinType)`.
 */
internal fun resyncSetsWithPreviousByType(
    sets: List<ActiveSetUiState>,
    previousSets: List<WorkoutSet>,
    exerciseType: ExerciseType,
    prefs: UserPreferences,
    previousMatchedByLocalId: Map<String, WorkoutSet?> = emptyMap(),
    changedSetLocalId: String? = null
): List<ActiveSetUiState> {
    val newMatches = matchPreviousSetsByType(sets.map { it.setType }, previousSets)
    return sets.mapIndexed { idx, set ->
        val newPrev = newMatches[idx]
        val updatedPrevText = formatPreviousText(exerciseType, newPrev, prefs)
        val matchedChanged = set.localId in previousMatchedByLocalId &&
            previousMatchedByLocalId[set.localId] != newPrev
        val shouldRefreshPreload = !set.isCompleted &&
            !set.hasCustomInputs &&
            (set.localId == changedSetLocalId || matchedChanged)

        if (shouldRefreshPreload) {
            set.withPrefilledInputs(
                weightKg = newPrev?.weightKg,
                reps = newPrev?.reps,
                durationSeconds = newPrev?.durationSeconds,
                distanceKm = newPrev?.distanceKm,
                prefs = prefs
            ).copy(previousText = updatedPrevText)
        } else {
            set.copy(previousText = updatedPrevText)
        }
    }
}

internal fun appendSetToActiveExercise(
    ex: ActiveExerciseUiState,
    prefs: UserPreferences,
    setType: SetType = SetType.NORMAL
): ActiveExerciseUiState {
    val ordinal = ex.sets.count { it.setType == setType }
    val prevSet = matchPreviousSetForOrdinal(setType, ordinal, ex.previousSets)
    val newSet = if (prevSet != null) {
        ActiveSetUiState(
            localId = UUID.randomUUID().toString(),
            setType = setType,
            previousText = formatPreviousText(ex.exercise.exerciseType, prevSet, prefs)
        ).withPrefilledInputs(
            weightKg = prevSet.weightKg,
            reps = prevSet.reps,
            durationSeconds = prevSet.durationSeconds,
            distanceKm = prevSet.distanceKm,
            prefs = prefs
        )
    } else {
        val lastSameType = ex.sets.lastOrNull { it.setType == setType }
        ActiveSetUiState(
            localId = UUID.randomUUID().toString(),
            setType = setType,
            previousText = "-",
            weightInput = lastSameType?.weightInput ?: "",
            repsInput = lastSameType?.repsInput ?: "",
            durationSecondsInput = lastSameType?.durationSecondsInput,
            distanceInput = lastSameType?.distanceInput ?: ""
        )
    }
    return ex.copy(sets = ex.sets + newSet)
}

internal fun applyTransformToActiveExercise(
    ex: ActiveExerciseUiState,
    setLocalId: String,
    prefs: UserPreferences,
    transform: (ActiveSetUiState) -> ActiveSetUiState
): ActiveExerciseUiState {
    var setTypeChanged = false
    val previousMatches = matchPreviousSetsByType(ex.sets.map { it.setType }, ex.previousSets)
    val previousMatchedByLocalId = ex.sets.indices.associate { idx ->
        ex.sets[idx].localId to previousMatches[idx]
    }
    val updatedSets = ex.sets.map { s ->
        if (s.localId != setLocalId) {
            s
        } else {
            val transformed = transform(s)
            if (transformed.setType != s.setType) {
                setTypeChanged = true
                transformed
            } else {
                val inputsChanged = transformed.weightInput != s.weightInput ||
                    transformed.repsInput != s.repsInput ||
                    transformed.durationSecondsInput != s.durationSecondsInput ||
                    transformed.distanceInput != s.distanceInput
                if (inputsChanged) transformed.copy(hasCustomInputs = true) else transformed
            }
        }
    }
    val finalSets = if (setTypeChanged) {
        resyncSetsWithPreviousByType(
            sets = updatedSets,
            previousSets = ex.previousSets,
            exerciseType = ex.exercise.exerciseType,
            prefs = prefs,
            previousMatchedByLocalId = previousMatchedByLocalId,
            changedSetLocalId = setLocalId
        )
    } else {
        updatedSets
    }
    return ex.copy(sets = finalSets)
}

internal fun removeSetFromActiveExercise(
    ex: ActiveExerciseUiState,
    setLocalId: String,
    prefs: UserPreferences
): ActiveExerciseUiState {
    val previousMatches = matchPreviousSetsByType(ex.sets.map { it.setType }, ex.previousSets)
    val previousMatchedByLocalId = ex.sets.indices.associate { idx ->
        ex.sets[idx].localId to previousMatches[idx]
    }
    val remainingSets = ex.sets.filterNot { it.localId == setLocalId }
    val syncedSets = resyncSetsWithPreviousByType(
        sets = remainingSets,
        previousSets = ex.previousSets,
        exerciseType = ex.exercise.exerciseType,
        prefs = prefs,
        previousMatchedByLocalId = previousMatchedByLocalId
    )
    return ex.copy(sets = syncedSets)
}
