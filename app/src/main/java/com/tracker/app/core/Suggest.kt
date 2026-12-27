package com.tracker.app.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Suggestion(val key: String, val title: String, val reason: String, val detail: String, val type: WorkoutType?)

object Suggester {
    private val upperWords = listOf("bench", "press", "row", "curl", "pull", "push", "chest", "shoulder", "tricep", "bicep", "lat", "fly", "dip", "chin")
    private val lowerWords = listOf("squat", "deadlift", "lunge", "leg", "calf", "glute", "hip", "step", "hamstring", "quad")

    private val order = listOf("upper", "lower", "run", "hiit")
    private val titles = mapOf(
        "upper" to "Upper body strength",
        "lower" to "Lower body strength",
        "run" to "Run",
        "hiit" to "HIIT session",
        "rest" to "Rest day or easy walk"
    )
    private val phrases = mapOf(
        "upper" to "upper body",
        "lower" to "legs",
        "run" to "a run",
        "hiit" to "HIIT"
    )

    /** Which suggestion keys a logged workout counts towards. */
    fun keysOf(w: Workout): Set<String> = when (w.type) {
        WorkoutType.RUN -> setOf("run")
        WorkoutType.HIIT -> setOf("hiit")
        WorkoutType.OTHER -> emptySet()
        WorkoutType.LIFTING -> {
            var upper = 0
            var lower = 0
            for (name in w.sets.map { it.exercise.lowercase() }.distinct()) {
                // "leg press" is a leg exercise, so check the lower-body words first
                if (lowerWords.any { name.contains(it) }) lower++
                else if (upperWords.any { name.contains(it) }) upper++
            }
            when {
                upper == 0 && lower == 0 -> setOf("upper", "lower")
                upper > 0 && lower > 0 && upper == lower -> setOf("upper", "lower")
                upper >= lower -> setOf("upper")
                else -> setOf("lower")
            }
        }
    }

    private fun describe(ws: List<Workout>): String {
        val w = ws.first()
        return when (w.type) {
            WorkoutType.RUN -> "ran"
            WorkoutType.HIIT -> "did HIIT"
            WorkoutType.OTHER -> "did " + w.name.ifBlank { "an activity" }.lowercase()
            WorkoutType.LIFTING -> {
                val k = keysOf(w)
                when {
                    k.size == 2 -> "lifted"
                    k.contains("upper") -> "trained upper body"
                    else -> "trained legs"
                }
            }
        }
    }

    /** Suggestions for [today], best first. "Suggest another" walks down this list. */
    fun ranked(workouts: List<Workout>, today: LocalDate): List<Suggestion> {
        val past = workouts.filter { it.date < today }
        val byDate = past.groupBy { it.date }
        val yesterday = byDate[today.minusDays(1)]
        val dayBefore = byDate[today.minusDays(2)]

        var streak = 0
        while (byDate.containsKey(today.minusDays((streak + 1).toLong()))) streak++

        val lastDone = HashMap<String, LocalDate>()
        for (w in past) for (k in keysOf(w)) {
            val cur = lastDone[k]
            if (cur == null || w.date > cur) lastDone[k] = w.date
        }
        fun since(k: String): Long = lastDone[k]?.let { ChronoUnit.DAYS.between(it, today) } ?: 9999L

        val recent = ArrayList<String>()
        if (yesterday != null) recent.add("you ${describe(yesterday)} yesterday")
        if (dayBefore != null) recent.add("${describe(dayBefore)} the day before")
        val recentText = if (recent.isEmpty()) "" else recent.joinToString(" and ").replaceFirstChar { it.uppercase() } + ", so "

        val sorted = order.sortedWith(compareByDescending<String> { since(it) }.thenBy { order.indexOf(it) })
        val list = ArrayList<Suggestion>()
        for (k in sorted) {
            val days = since(k)
            val reason = when {
                past.isEmpty() -> "No workouts logged yet. This is a good place to start."
                days >= 9999L -> recentText + "try ${phrases[k]}: you have not logged it yet."
                else -> recentText + "${phrases[k]} is a good pick: last done $days ${if (days == 1L) "day" else "days"} ago."
            }.replaceFirstChar { it.uppercase() }
            val type = when (k) {
                "run" -> WorkoutType.RUN
                "hiit" -> WorkoutType.HIIT
                else -> WorkoutType.LIFTING
            }
            list.add(Suggestion(k, titles.getValue(k), reason, detailFor(k, past), type))
        }

        val hardTwo = yesterday != null && dayBefore != null &&
            yesterday.any { it.effort == "Hard" } && dayBefore.any { it.effort == "Hard" }
        val doneToday = workouts.any { it.date == today }
        val rest = when {
            doneToday -> Suggestion("rest", "Done for today", "You already logged a workout today. Recover, or add an easy walk.", "", null)
            streak >= 5 -> Suggestion("rest", titles.getValue("rest"), "You have trained $streak days in a row. A rest day helps you recover.", "", null)
            hardTwo -> Suggestion("rest", titles.getValue("rest"), "The last two days were both hard. Go easy today.", "", null)
            else -> null
        }
        if (rest != null) list.add(0, rest)
        else list.add(Suggestion("rest", titles.getValue("rest"), "Taking a day off is fine. A 20-minute walk still counts.", "", null))
        return list
    }

    private fun detailFor(key: String, past: List<Workout>): String {
        val last = past.filter { keysOf(it).contains(key) }.maxByOrNull { it.date } ?: return ""
        return when (key) {
            "run" -> {
                val parts = ArrayList<String>()
                last.distanceMi?.let { parts.add("${Calc.fmt1(it)} mi") }
                Calc.paceSecPerMile(last)?.let { parts.add("${Calc.clock(it)} /mi") }
                if (parts.isEmpty()) "" else "Last run: " + parts.joinToString(" at ") + "."
            }
            "hiit" ->
                if (last.workSec != null && last.restSec != null && last.rounds != null)
                    "Last time: ${last.workSec}s on, ${last.restSec}s off, ${last.rounds} rounds."
                else ""
            else -> last.sets.groupBy { it.exercise }.entries.take(4).joinToString("\n") { (name, sets) ->
                val top = sets.maxWith(compareBy<SetEntry> { it.weightLb }.thenBy { it.reps })
                val next = if (top.reps >= 10) "${Calc.fmtWeight(top.weightLb + 5)} lb × 8"
                else "${Calc.fmtWeight(top.weightLb)} lb × ${top.reps + 1}"
                "$name: last ${Calc.fmtWeight(top.weightLb)} lb × ${top.reps}, try $next"
            }
        }
    }
}
