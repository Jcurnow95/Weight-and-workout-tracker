package com.tracker.app.core

import java.io.InputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

data class ImportResult(
    val weights: List<WeightEntry>,
    val meals: List<MealLog>,
    val plan: List<PlanDay>,
    val workouts: List<Workout>,
    val startDate: LocalDate?,
    val startWeight: Double?,
    val goalWeight: Double?
) {
    val summary: String
        get() {
            val lifting = workouts.count { it.type == WorkoutType.LIFTING }
            val cardio = workouts.size - lifting
            return "${weights.size} weigh-ins, ${meals.size} meal entries, " +
                "$lifting lifting sessions, $cardio runs or HIIT sessions" +
                if (plan.isNotEmpty()) ", ${plan.size}-day meal plan" else ""
        }
}

/** Reads the Weight & Meal Tracker workbook layout: Dashboard, Daily Log, Meal Plan and Workouts sheets. */
object Importer {
    private val datePatterns = listOf("M/d/yy", "M/d/yyyy", "yyyy-MM-dd").map { DateTimeFormatter.ofPattern(it) }

    fun read(input: InputStream): ImportResult {
        val sheets = Xlsx.read(input)
        fun find(name: String) = sheets.firstOrNull { it.name.trim().equals(name, ignoreCase = true) }

        var startDate: LocalDate? = null
        var startWeight: Double? = null
        var goalWeight: Double? = null
        find("Dashboard")?.let { s ->
            for (r in s.rowNumbers) {
                val cells = s.rows.getValue(r)
                for ((c, v) in cells) {
                    val label = (v as? String)?.trim()?.lowercase() ?: continue
                    val value = cells[c + 1] ?: continue
                    when {
                        label == "start date" -> startDate = toDate(value)
                        label.startsWith("start weight") -> startWeight = toDouble(value)
                        label.startsWith("goal weight") -> goalWeight = toDouble(value)
                    }
                }
            }
        }

        val weights = ArrayList<WeightEntry>()
        val meals = ArrayList<MealLog>()
        find("Daily Log")?.let { s ->
            val headerRow = s.rowNumbers.firstOrNull { str(s.cell(it, 0)).equals("Day", ignoreCase = true) }
            if (headerRow != null) {
                val header = s.rows.getValue(headerRow).mapValues { str(it.value).lowercase() }
                fun col(test: (String) -> Boolean): Int? = header.entries.filter { test(it.value) }.minByOrNull { it.key }?.key
                val dateCol = col { it == "date" }
                val weightCol = col { it.startsWith("weight") }
                val notesCol = col { it == "notes" }
                val slotCols = mapOf(
                    MealSlot.BREAKFAST to col { it.startsWith("breakfast") },
                    MealSlot.LUNCH to col { it == "lunch" },
                    MealSlot.SNACK to col { it == "snack" },
                    MealSlot.DINNER to col { it == "dinner" },
                    MealSlot.EVENING to col { it == "evening" }
                )
                for (r in s.rowNumbers.filter { it > headerRow }) {
                    val dayNo = toDouble(s.cell(r, 0)) ?: continue // skips the "Ex." example row
                    val date = dateCol?.let { toDate(s.cell(r, it)) }
                        ?: startDate?.plusDays(dayNo.toLong() - 1)
                        ?: continue
                    weightCol?.let { toDouble(s.cell(r, it)) }?.let { if (it > 0) weights.add(WeightEntry(date, it)) }
                    val note = notesCol?.let { str(s.cell(r, it)) } ?: ""
                    var first = true
                    for ((slot, c) in slotCols) {
                        val status = c?.let { toStatus(str(s.cell(r, it))) } ?: continue
                        meals.add(MealLog(date, slot, status, null, if (first) note else ""))
                        first = false
                    }
                }
            }
        }

        val plan = ArrayList<PlanDay>()
        find("Meal Plan")?.let { s ->
            val headerRow = s.rowNumbers.firstOrNull { str(s.cell(it, 0)).equals("Plan day", ignoreCase = true) }
            if (headerRow != null) {
                for (r in s.rowNumbers.filter { it > headerRow }) {
                    if (toDouble(s.cell(r, 0)) == null) continue
                    plan.add(PlanDay(str(s.cell(r, 1)), str(s.cell(r, 2)), str(s.cell(r, 3)), str(s.cell(r, 4))))
                }
            }
        }

        val workouts = ArrayList<Workout>()
        find("Workouts")?.let { s ->
            val headerRow = s.rowNumbers.firstOrNull {
                str(s.cell(it, 0)).equals("Date", ignoreCase = true) && str(s.cell(it, 1)).equals("Exercise", ignoreCase = true)
            }
            if (headerRow != null) {
                val header = s.rows.getValue(headerRow)
                // The cardio block starts at the second "Date" column.
                val cardio = header.entries.filter { it.key > 0 && str(it.value).equals("Date", ignoreCase = true) }.minByOrNull { it.key }?.key
                val liftSets = LinkedHashMap<LocalDate, MutableList<SetEntry>>()
                val liftNotes = HashMap<LocalDate, MutableList<String>>()
                var cardioCount = 0
                for (r in s.rowNumbers.filter { it > headerRow }) {
                    val liftNote = str(s.cell(r, 7))
                    val liftDate = toDate(s.cell(r, 0))
                    val exercise = str(s.cell(r, 1))
                    if (liftDate != null && exercise.isNotEmpty() && !liftNote.startsWith("Example", ignoreCase = true)) {
                        val reps = toDouble(s.cell(r, 3))?.roundToInt() ?: 0
                        val weight = toDouble(s.cell(r, 4)) ?: 0.0
                        val rest = toDouble(s.cell(r, 6))?.roundToInt()
                        liftSets.getOrPut(liftDate) { ArrayList() }.add(SetEntry(exercise, reps, weight, rest))
                        if (liftNote.isNotEmpty()) liftNotes.getOrPut(liftDate) { ArrayList() }.add(liftNote)
                    }
                    if (cardio != null) {
                        val date = toDate(s.cell(r, cardio))
                        val typeText = str(s.cell(r, cardio + 1))
                        val note = str(s.cell(r, cardio + 9))
                        if (date != null && typeText.isNotEmpty() && !note.startsWith("Example", ignoreCase = true)) {
                            val type = if (typeText.contains("hiit", ignoreCase = true)) WorkoutType.HIIT
                            else if (typeText.contains("run", ignoreCase = true)) WorkoutType.RUN
                            else WorkoutType.OTHER
                            cardioCount++
                            workouts.add(
                                Workout(
                                    id = "import-$date-${type.name}-$cardioCount",
                                    date = date,
                                    type = type,
                                    name = if (type == WorkoutType.OTHER) typeText else "",
                                    durationSec = toSeconds(s.cell(r, cardio + 2)),
                                    distanceMi = toDouble(s.cell(r, cardio + 3)),
                                    workSec = toDouble(s.cell(r, cardio + 5))?.roundToInt(),
                                    restSec = toDouble(s.cell(r, cardio + 6))?.roundToInt(),
                                    rounds = toDouble(s.cell(r, cardio + 7))?.roundToInt(),
                                    notes = note
                                )
                            )
                        }
                    }
                }
                for ((date, sets) in liftSets) {
                    workouts.add(
                        Workout(
                            id = "import-$date-LIFTING",
                            date = date,
                            type = WorkoutType.LIFTING,
                            sets = sets,
                            notes = liftNotes[date]?.distinct()?.joinToString("; ") ?: ""
                        )
                    )
                }
            }
        }

        return ImportResult(weights, meals, plan, workouts, startDate, startWeight, goalWeight)
    }

    /** Merges an import into existing data. Entries are matched by date, so importing twice adds nothing new. */
    fun merge(data: AppData, imp: ImportResult): AppData {
        val weightDates = imp.weights.map { it.date }.toSet()
        val mealKeys = imp.meals.map { it.date to it.slot }.toSet()
        val workoutIds = imp.workouts.map { it.id }.toSet()
        return data.copy(
            weights = (data.weights.filter { it.date !in weightDates } + imp.weights).sortedBy { it.date },
            meals = data.meals.filter { (it.date to it.slot) !in mealKeys } + imp.meals,
            plan = if (imp.plan.isNotEmpty()) imp.plan else data.plan,
            workouts = (data.workouts.filter { it.id !in workoutIds } + imp.workouts).sortedBy { it.date },
            settings = data.settings.copy(
                startDate = imp.startDate ?: data.settings.startDate,
                startWeight = imp.startWeight ?: data.settings.startWeight,
                goalWeight = imp.goalWeight ?: data.settings.goalWeight
            )
        )
    }

    private fun str(v: Any?): String = when (v) {
        null -> ""
        is Double -> if (v == Math.floor(v)) v.toLong().toString() else v.toString()
        else -> v.toString().trim()
    }

    private fun toDouble(v: Any?): Double? = when (v) {
        is Double -> v
        is String -> v.trim().replace(",", "").removePrefix("+").toDoubleOrNull()
        else -> null
    }

    private fun toDate(v: Any?): LocalDate? = when (v) {
        // Excel stores dates as days since 1899-12-30.
        is Double -> if (v > 20000 && v < 80000) LocalDate.of(1899, 12, 30).plusDays(v.toLong()) else null
        is String -> datePatterns.firstNotNullOfOrNull { p ->
            try {
                LocalDate.parse(v.trim(), p)
            } catch (e: Exception) {
                null
            }
        }
        else -> null
    }

    private fun toSeconds(v: Any?): Int? = when (v) {
        // Excel stores times as a fraction of a day.
        is Double -> if (v in 0.0..1.0) (v * 86400).roundToInt() else (v * 60).roundToInt()
        is String -> Calc.parseDuration(v)
        else -> null
    }

    private fun toStatus(text: String): MealStatus? = when (text.lowercase()) {
        "yes" -> MealStatus.YES
        "swapped" -> MealStatus.SWAPPED
        "skipped" -> MealStatus.SKIPPED
        "off plan" -> MealStatus.OFF_PLAN
        else -> null
    }
}
