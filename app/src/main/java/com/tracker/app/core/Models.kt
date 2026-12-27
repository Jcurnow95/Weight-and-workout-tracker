package com.tracker.app.core

import java.time.LocalDate

data class WeightEntry(val date: LocalDate, val lb: Double)

enum class MealSlot(val label: String, val defaultCal: Int) {
    BREAKFAST("Breakfast", 180),
    LUNCH("Lunch", 450),
    SNACK("Snack", 170),
    DINNER("Dinner", 500),
    EVENING("Evening", 150)
}

enum class MealStatus(val label: String) {
    YES("Yes"), SWAPPED("Swapped"), SKIPPED("Skipped"), OFF_PLAN("Off plan")
}

/** A meal is logged either with a status (ate the plan meal, swapped, ...) or with calories. */
data class MealLog(
    val date: LocalDate,
    val slot: MealSlot,
    val status: MealStatus? = null,
    val calories: Int? = null,
    val note: String = ""
)

data class PlanDay(val lunch: String, val snack: String, val dinner: String, val evening: String)

enum class WorkoutType(val label: String) {
    LIFTING("Lifting"), RUN("Run"), HIIT("HIIT"), OTHER("Other")
}

data class SetEntry(val exercise: String, val reps: Int, val weightLb: Double, val restSec: Int? = null)

data class Workout(
    val id: String,
    val date: LocalDate,
    val type: WorkoutType,
    val sets: List<SetEntry> = emptyList(),
    val name: String = "",
    val durationSec: Int? = null,
    val distanceMi: Double? = null,
    val workSec: Int? = null,
    val restSec: Int? = null,
    val rounds: Int? = null,
    val effort: String? = null,
    val avgHr: Int? = null,
    val caloriesBurned: Int? = null,
    val notes: String = ""
)

data class Settings(
    val startDate: LocalDate? = null,
    val startWeight: Double? = null,
    val goalWeight: Double? = null,
    val calorieMargin: Int = 50,
    val breakfastName: String = "Protein shake",
    val theme: String = "Forest"
)

data class AppData(
    val weights: List<WeightEntry> = emptyList(),
    val meals: List<MealLog> = emptyList(),
    val plan: List<PlanDay> = emptyList(),
    val workouts: List<Workout> = emptyList(),
    val settings: Settings = Settings()
)
