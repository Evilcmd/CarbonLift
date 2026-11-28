package com.carbonlift.app.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class ExerciseType(
    val displayName: String,
    val example: String,
    val hasWeight: Boolean,
    val hasReps: Boolean,
    val hasDuration: Boolean,
    val hasDistance: Boolean,
    val weightPrefix: String = ""
) {
    WEIGHT_AND_REPS(
        displayName = "Weight & Reps",
        example = "Example: Bench Press, Dumbbell Curls",
        hasWeight = true,
        hasReps = true,
        hasDuration = false,
        hasDistance = false
    ),
    BODYWEIGHT_REPS(
        displayName = "Bodyweight Reps",
        example = "Example: Pullups, Sit ups, Burpees",
        hasWeight = false,
        hasReps = true,
        hasDuration = false,
        hasDistance = false
    ),
    WEIGHTED_BODYWEIGHT(
        displayName = "Weighted Bodyweight",
        example = "Example: Weighted Pull Ups, Weighted Dips",
        hasWeight = true,
        hasReps = true,
        hasDuration = false,
        hasDistance = false,
        weightPrefix = "+"
    ),
    ASSISTED_BODYWEIGHT(
        displayName = "Assisted Bodyweight",
        example = "Example: Assisted Pullups, Assisted Dips",
        hasWeight = true,
        hasReps = true,
        hasDuration = false,
        hasDistance = false,
        weightPrefix = "-"
    ),
    DURATION(
        displayName = "Duration",
        example = "Example: Planks, Yoga, Stretching",
        hasWeight = false,
        hasReps = false,
        hasDuration = true,
        hasDistance = false
    ),
    DURATION_AND_WEIGHT(
        displayName = "Duration & Weight",
        example = "Example: Weighted Plank, Wall Sit",
        hasWeight = true,
        hasReps = false,
        hasDuration = true,
        hasDistance = false
    ),
    DISTANCE_AND_DURATION(
        displayName = "Distance & Duration",
        example = "Example: Running, Cycling, Rowing",
        hasWeight = false,
        hasReps = false,
        hasDuration = true,
        hasDistance = true
    ),
    WEIGHT_AND_DISTANCE(
        displayName = "Weight & Distance",
        example = "Example: Farmers Walk, Suitcase Carry",
        hasWeight = true,
        hasReps = false,
        hasDuration = false,
        hasDistance = true
    )
}

@Serializable
enum class Equipment(val displayName: String) {
    NONE("None"),
    BARBELL("Barbell"),
    DUMBBELL("Dumbbell"),
    KETTLEBELL("Kettlebell"),
    MACHINE("Machine"),
    CABLE_MACHINE("Cable Machine"),
    PLATE("Plate"),
    RESISTANCE_BAND("Resistance Band"),
    SUSPENSION_BAND("Suspension Band"),
    OTHER("Other")
}

@Serializable
enum class RadarCategory(val displayName: String) {
    BACK("Back"),
    CHEST("Chest"),
    CORE("Core"),
    SHOULDERS("Shoulders"),
    ARMS("Arms"),
    LEGS("Legs")
}

@Serializable
enum class MuscleGroup(
    val displayName: String,
    val isUpperBody: Boolean,
    val radarCategory: RadarCategory?
) {
    ABDOMINALS("Abdominals", true, RadarCategory.CORE),
    ABDUCTORS("Abductors", false, RadarCategory.LEGS),
    ADDUCTORS("Adductors", false, RadarCategory.LEGS),
    BICEPS("Biceps", true, RadarCategory.ARMS),
    CALVES("Calves", false, RadarCategory.LEGS),
    CARDIO("Cardio", false, null),
    CHEST("Chest", true, RadarCategory.CHEST),
    FOREARMS("Forearms", true, RadarCategory.ARMS),
    FULL_BODY("Full Body", true, null),
    GLUTES("Glutes", false, RadarCategory.LEGS),
    HAMSTRINGS("Hamstrings", false, RadarCategory.LEGS),
    LATS("Lats", true, RadarCategory.BACK),
    LOWER_BACK("Lower Back", true, RadarCategory.BACK),
    NECK("Neck", true, RadarCategory.SHOULDERS),
    QUADRICEPS("Quadriceps", false, RadarCategory.LEGS),
    SHOULDERS("Shoulders", true, RadarCategory.SHOULDERS),
    TRAPS("Traps", true, RadarCategory.BACK),
    TRICEPS("Triceps", true, RadarCategory.ARMS),
    UPPER_BACK("Upper Back", true, RadarCategory.BACK),
    OTHER("Other", false, null)
}

@Serializable
enum class SetType(val badge: String, val label: String) {
    WARMUP("W", "Warm Up Set"),
    NORMAL("1", "Normal Set")
}

@Serializable
enum class WeightUnit(val label: String) {
    KG("kg"),
    LBS("lbs")
}

@Serializable
enum class DistanceUnit(val shortLabel: String, val fullLabel: String) {
    KM("km", "kilometers"),
    MILES("mi", "miles")
}

@Serializable
enum class MeasurementUnit(val label: String) {
    CM("cm"),
    IN("in")
}

@Serializable
enum class AppTheme(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System Default")
}

@Serializable
enum class PreviousWorkoutMode(val label: String) {
    ANY_WORKOUT("Default (Any Workout)"),
    SAME_ROUTINE("Same Routine Only")
}

@Serializable
enum class TimerSound(val label: String) {
    DEFAULT("Default"),
    BEEP("Beep"),
    BELL("Gym Bell"),
    CHIME("Chime")
}

@Serializable
enum class SoundVolume(val label: String, val gain: Int) {
    OFF("Off", 0),
    LOW("Low", 35),
    MEDIUM("Medium", 70),
    HIGH("High", 100)
}
