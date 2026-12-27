package com.tracker.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracker.app.core.Calc
import com.tracker.app.core.SetEntry
import com.tracker.app.core.Suggester
import com.tracker.app.core.Suggestion
import com.tracker.app.core.Workout
import com.tracker.app.core.WorkoutType
import com.tracker.app.data.Repo
import java.time.LocalDate
import java.util.UUID

private data class SetDraft(val reps: String = "", val weight: String = "", val rest: String = "")
private data class ExerciseDraft(val name: String = "", val sets: List<SetDraft> = listOf(SetDraft()))

/** Starts the lifting form from the last session of the suggested kind, so loads are already filled in. */
private fun prefill(preset: Suggestion?): List<ExerciseDraft> {
    if (preset == null || preset.type != WorkoutType.LIFTING) return listOf(ExerciseDraft())
    val today = LocalDate.now()
    val last = Repo.data.workouts
        .filter { it.date < today && it.type == WorkoutType.LIFTING && Suggester.keysOf(it).contains(preset.key) }
        .maxByOrNull { it.date } ?: return listOf(ExerciseDraft())
    val drafts = last.sets.groupBy { it.exercise }.map { (name, sets) ->
        ExerciseDraft(name, sets.map { SetDraft(it.reps.toString(), Calc.fmtWeight(it.weightLb), it.restSec?.toString() ?: "") })
    }
    return if (drafts.isEmpty()) listOf(ExerciseDraft()) else drafts
}

@Composable
fun LogScreen(preset: Suggestion?, onSaved: () -> Unit) {
    val types = WorkoutType.values().toList()
    var type by remember(preset) { mutableStateOf(preset?.type ?: WorkoutType.LIFTING) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var exercises by remember(preset) { mutableStateOf(prefill(preset)) }
    var runTime by remember { mutableStateOf("") }
    var runDist by remember { mutableStateOf("") }
    var hiitWork by remember { mutableStateOf("") }
    var hiitRest by remember { mutableStateOf("") }
    var hiitRounds by remember { mutableStateOf("") }
    var otherName by remember { mutableStateOf("") }
    var otherMin by remember { mutableStateOf("") }
    var showEffort by remember { mutableStateOf(true) }
    var showHr by remember { mutableStateOf(false) }
    var showCal by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(true) }
    var effort by remember { mutableStateOf("") }
    var hr by remember { mutableStateOf("") }
    var burned by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    fun digits(s: String, max: Int = 4) = s.filter { it.isDigit() }.take(max)
    fun decimal(s: String) = s.filter { it.isDigit() || it == '.' }.take(7)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenTitle(date.long(), "Log workout")
        DateStepper(date) { date = it }
        Segmented(types.map { it.label }, types.indexOf(type), Modifier.fillMaxWidth()) { type = types[it] }

        when (type) {
            WorkoutType.LIFTING -> {
                if (preset != null && preset.type == WorkoutType.LIFTING && exercises.any { it.name.isNotEmpty() }) {
                    Small("Filled in from your last ${preset.title.lowercase()} session. Change anything you did differently.")
                }
                exercises.forEachIndexed { ei, ex ->
                    fun change(f: (ExerciseDraft) -> ExerciseDraft) {
                        exercises = exercises.mapIndexed { i, e -> if (i == ei) f(e) else e }
                    }
                    Panel {
                        Field(ex.name, { v -> change { it.copy(name = v) } }, "Exercise", Modifier.fillMaxWidth())
                        ex.sets.forEachIndexed { si, s ->
                            fun changeSet(f: (SetDraft) -> SetDraft) = change { e ->
                                e.copy(sets = e.sets.mapIndexed { i, old -> if (i == si) f(old) else old })
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${si + 1}", Modifier.width(18.dp), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Field(s.reps, { v -> changeSet { it.copy(reps = digits(v, 3)) } }, "Reps", Modifier.weight(1f), Keys.WHOLE)
                                Field(s.weight, { v -> changeSet { it.copy(weight = decimal(v)) } }, "Lb", Modifier.weight(1f), Keys.DECIMAL)
                                Field(s.rest, { v -> changeSet { it.copy(rest = digits(v)) } }, "Rest s", Modifier.weight(1f), Keys.WHOLE)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuietButton("Add set") { change { e -> e.copy(sets = e.sets + (e.sets.lastOrNull() ?: SetDraft())) } }
                            if (ex.sets.size > 1) QuietButton("Remove set") { change { e -> e.copy(sets = e.sets.dropLast(1)) } }
                        }
                        val volume = ex.sets.sumOf { (it.reps.toIntOrNull() ?: 0) * (it.weight.toDoubleOrNull() ?: 0.0) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Small("Volume %,d lb".format(volume.toLong()))
                            if (exercises.size > 1) {
                                Text("", Modifier.weight(1f))
                                QuietButton("Remove exercise") { exercises = exercises.filterIndexed { i, _ -> i != ei } }
                            }
                        }
                    }
                }
                QuietButton("Add exercise", Modifier.fillMaxWidth()) { exercises = exercises + ExerciseDraft() }
            }
            WorkoutType.RUN -> Panel {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field(runTime, { runTime = it.filter { c -> c.isDigit() || c == ':' }.take(8) }, "Time (min:sec)", Modifier.weight(1f))
                    Field(runDist, { runDist = decimal(it) }, "Distance (mi)", Modifier.weight(1f), Keys.DECIMAL)
                }
                val sec = Calc.parseDuration(runTime)
                val dist = runDist.toDoubleOrNull()
                Small(
                    if (sec != null && dist != null && dist > 0) "Pace ${Calc.clock((sec / dist).toInt())} per mile"
                    else "Enter time and distance and the pace is worked out for you. For 32 minutes 15 seconds, type 32:15."
                )
            }
            WorkoutType.HIIT -> Panel {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field(hiitWork, { hiitWork = digits(it) }, "Work s", Modifier.weight(1f), Keys.WHOLE)
                    Field(hiitRest, { hiitRest = digits(it) }, "Rest s", Modifier.weight(1f), Keys.WHOLE)
                    Field(hiitRounds, { hiitRounds = digits(it, 3) }, "Rounds", Modifier.weight(1f), Keys.WHOLE)
                }
                val w = hiitWork.toIntOrNull()
                val r = hiitRest.toIntOrNull() ?: 0
                val n = hiitRounds.toIntOrNull()
                Small(
                    if (w != null && n != null) "Work time ${Calc.clock(w * n)} · total ${Calc.clock((w + r) * n)}"
                    else "Enter the work and rest seconds and the number of rounds."
                )
            }
            WorkoutType.OTHER -> Panel {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Field(otherName, { otherName = it }, "Activity", Modifier.weight(1.6f))
                    Field(otherMin, { otherMin = digits(it) }, "Minutes", Modifier.weight(1f), Keys.WHOLE)
                }
            }
        }

        Label("More detail")
        Small("Optional. Tap to add or remove.")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Effort", showEffort, Modifier.weight(1f)) { showEffort = !showEffort }
            Chip("Heart rate", showHr, Modifier.weight(1.3f)) { showHr = !showHr }
            Chip("Calories", showCal, Modifier.weight(1.1f)) { showCal = !showCal }
            Chip("Notes", showNotes, Modifier.weight(1f)) { showNotes = !showNotes }
        }
        if (showEffort) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (e in listOf("Easy", "Moderate", "Hard")) {
                    Chip(e, effort == e, Modifier.weight(1f)) { effort = if (effort == e) "" else e }
                }
            }
        }
        if (showHr || showCal) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (showHr) Field(hr, { hr = digits(it, 3) }, "Avg heart rate", Modifier.weight(1f), Keys.WHOLE)
                if (showCal) Field(burned, { burned = digits(it, 5) }, "Calories burned", Modifier.weight(1f), Keys.WHOLE)
            }
        }
        if (showNotes) Field(notes, { notes = it }, "Notes", Modifier.fillMaxWidth(), singleLine = false)

        PrimaryButton("Save workout", Modifier.fillMaxWidth()) {
            val sets = if (type != WorkoutType.LIFTING) emptyList() else exercises.flatMap { ex ->
                ex.sets.mapNotNull { s ->
                    val reps = s.reps.toIntOrNull()
                    if (ex.name.isBlank() || reps == null) null
                    else SetEntry(ex.name.trim(), reps, s.weight.toDoubleOrNull() ?: 0.0, s.rest.toIntOrNull())
                }
            }
            val workout = Workout(
                id = UUID.randomUUID().toString(),
                date = date,
                type = type,
                sets = sets,
                name = if (type == WorkoutType.OTHER) otherName.trim() else "",
                durationSec = when (type) {
                    WorkoutType.RUN -> Calc.parseDuration(runTime)
                    WorkoutType.OTHER -> otherMin.toIntOrNull()?.let { it * 60 }
                    else -> null
                },
                distanceMi = if (type == WorkoutType.RUN) runDist.toDoubleOrNull() else null,
                workSec = if (type == WorkoutType.HIIT) hiitWork.toIntOrNull() else null,
                restSec = if (type == WorkoutType.HIIT) hiitRest.toIntOrNull() else null,
                rounds = if (type == WorkoutType.HIIT) hiitRounds.toIntOrNull() else null,
                effort = if (showEffort && effort.isNotEmpty()) effort else null,
                avgHr = if (showHr) hr.toIntOrNull() else null,
                caloriesBurned = if (showCal) burned.toIntOrNull() else null,
                notes = if (showNotes) notes.trim() else ""
            )
            Repo.update { d -> d.copy(workouts = (d.workouts + workout).sortedBy { it.date }) }
            onSaved()
        }
        Small("Only the type is required. Everything you log feeds tomorrow's suggestion.")
    }
}
