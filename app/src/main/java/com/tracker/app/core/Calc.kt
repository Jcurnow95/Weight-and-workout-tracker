package com.tracker.app.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

object Calc {
    val plannedDayCalories: Int = MealSlot.values().sumOf { it.defaultCal }

    fun weightOn(data: AppData, date: LocalDate): Double? =
        data.weights.firstOrNull { it.date == date }?.lb

    fun latestWeight(data: AppData): WeightEntry? = data.weights.maxByOrNull { it.date }

    fun previousWeight(data: AppData, before: LocalDate): WeightEntry? =
        data.weights.filter { it.date < before }.maxByOrNull { it.date }

    fun startWeight(data: AppData): Double? =
        data.settings.startWeight ?: data.weights.minByOrNull { it.date }?.lb

    /** The planned meal name for a date and slot, from the 7-day rotation. */
    fun plannedMeal(data: AppData, date: LocalDate, slot: MealSlot): String {
        if (slot == MealSlot.BREAKFAST) return data.settings.breakfastName
        if (data.plan.isEmpty()) return ""
        val start = data.settings.startDate ?: data.weights.minByOrNull { it.date }?.date ?: date
        val idx = Math.floorMod(ChronoUnit.DAYS.between(start, date), data.plan.size.toLong()).toInt()
        val day = data.plan[idx]
        return when (slot) {
            MealSlot.LUNCH -> day.lunch
            MealSlot.SNACK -> day.snack
            MealSlot.DINNER -> day.dinner
            MealSlot.EVENING -> day.evening
            MealSlot.BREAKFAST -> data.settings.breakfastName
        }
    }

    fun mealLog(data: AppData, date: LocalDate, slot: MealSlot): MealLog? =
        data.meals.firstOrNull { it.date == date && it.slot == slot }

    /** On plan: ate or swapped the plan meal, or entered calories within the margin of the planned amount. */
    fun onPlan(log: MealLog, margin: Int): Boolean {
        if (log.calories != null) return abs(log.calories - log.slot.defaultCal) <= margin
        return log.status == MealStatus.YES || log.status == MealStatus.SWAPPED
    }

    fun caloriesOf(log: MealLog): Int = when {
        log.calories != null -> log.calories
        log.status == MealStatus.YES || log.status == MealStatus.SWAPPED -> log.slot.defaultCal
        else -> 0
    }

    fun dayCalories(data: AppData, date: LocalDate): Int =
        data.meals.filter { it.date == date }.sumOf { caloriesOf(it) }

    fun dayOnPlan(data: AppData, date: LocalDate): Int =
        data.meals.count { it.date == date && onPlan(it, data.settings.calorieMargin) }

    fun volume(w: Workout): Double = w.sets.sumOf { it.reps * it.weightLb }

    fun paceSecPerMile(w: Workout): Int? {
        val d = w.distanceMi ?: return null
        val t = w.durationSec ?: return null
        if (d <= 0.0 || t <= 0) return null
        return (t / d).roundToInt()
    }

    fun hiitWorkSec(w: Workout): Int? {
        val a = w.workSec ?: return null
        val r = w.rounds ?: return null
        return a * r
    }

    fun clock(totalSec: Int): String {
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    }

    /** Parses "h:mm:ss", "mm:ss" or plain minutes into seconds. */
    fun parseDuration(text: String): Int? {
        val t = text.trim()
        if (t.isEmpty()) return null
        val parts = t.split(":")
        val nums = parts.map { it.trim().toDoubleOrNull() ?: return null }
        val sec = when (nums.size) {
            1 -> nums[0] * 60
            2 -> nums[0] * 60 + nums[1]
            3 -> nums[0] * 3600 + nums[1] * 60 + nums[2]
            else -> return null
        }
        return sec.roundToInt()
    }

    fun fmt1(v: Double): String = "%.1f".format(v)

    fun fmtWeight(v: Double): String =
        if (v == Math.floor(v)) v.toLong().toString() else "%.1f".format(v)

    fun summary(w: Workout): String = when (w.type) {
        WorkoutType.LIFTING -> {
            val ex = w.sets.map { it.exercise }.distinct()
            val names = if (ex.isEmpty()) "Lifting" else ex.take(2).joinToString(", ") + if (ex.size > 2) " +${ex.size - 2}" else ""
            "$names · ${w.sets.size} sets"
        }
        WorkoutType.RUN -> listOfNotNull(
            "Run",
            w.distanceMi?.let { "${fmt1(it)} mi" },
            w.durationSec?.let { clock(it) }
        ).joinToString(" · ")
        WorkoutType.HIIT -> listOfNotNull(
            "HIIT",
            if (w.workSec != null && w.restSec != null && w.rounds != null) "${w.workSec}s on / ${w.restSec}s off × ${w.rounds}" else null,
            if (w.workSec == null) w.durationSec?.let { clock(it) } else null
        ).joinToString(" · ")
        WorkoutType.OTHER -> listOfNotNull(
            w.name.ifBlank { "Activity" },
            w.durationSec?.let { "${it / 60} min" }
        ).joinToString(" · ")
    }
}
