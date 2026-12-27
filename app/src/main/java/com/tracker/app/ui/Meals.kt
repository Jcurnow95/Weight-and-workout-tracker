package com.tracker.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracker.app.core.Calc
import com.tracker.app.core.MealLog
import com.tracker.app.core.MealSlot
import com.tracker.app.core.MealStatus
import com.tracker.app.data.Repo
import java.time.LocalDate

@Composable
fun MealsScreen() {
    val data = Repo.data
    var dateText by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    val date = LocalDate.parse(dateText)
    var open by rememberSaveable(dateText) { mutableStateOf("") }

    val eaten = Calc.dayCalories(data, date)
    val planned = Calc.plannedDayCalories
    val logs = data.meals.filter { it.date == date }
    val onPlan = Calc.dayOnPlan(data, date)
    val byCalories = logs.count { it.calories != null && Calc.onPlan(it, data.settings.calorieMargin) }
    val toGo = MealSlot.values().size - logs.size

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenTitle(date.long(), "Meals")
        DateStepper(date) { dateText = it.toString() }

        Panel(color = Ink) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$eaten cal", Modifier.weight(1f), color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("of %,d planned".format(planned), color = PaleText, fontSize = 14.sp)
            }
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Muted)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth((eaten.toFloat() / planned).coerceIn(0f, 1f)).background(Mint))
            }
            val text = buildString {
                append("$onPlan ${if (onPlan == 1) "meal" else "meals"} on plan")
                if (byCalories > 0) append(" ($byCalories by calories)")
                append(" · $toGo to go")
            }
            Text(text, color = PaleText, fontSize = 13.sp)
        }

        for (slot in MealSlot.values()) {
            val log = Calc.mealLog(data, date, slot)
            val plannedName = Calc.plannedMeal(data, date, slot)
            val isOpen = open == slot.name
            Panel(border = if (isOpen) BorderStroke(1.5.dp, Green) else null) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Label(slot.label)
                        Small(listOf(plannedName, "${slot.defaultCal} cal").filter { it.isNotEmpty() }.joinToString(" · "))
                        if (log != null) Small(describe(log, data.settings.calorieMargin), if (Calc.onPlan(log, data.settings.calorieMargin)) Green else Muted)
                    }
                    QuietButton(if (isOpen) "Close" else if (log == null) "Log" else "Edit") { open = if (isOpen) "" else slot.name }
                }
                if (isOpen) MealEditor(date, slot, log) { open = "" }
            }
        }
    }
}

@Composable
private fun MealEditor(date: LocalDate, slot: MealSlot, log: MealLog?, onDone: () -> Unit) {
    var mode by remember(date, slot) { mutableStateOf(if (log?.calories != null) 1 else 0) }
    var calories by remember(date, slot) { mutableStateOf(log?.calories?.toString() ?: "") }
    var note by remember(date, slot) { mutableStateOf(log?.note ?: "") }
    val margin = Repo.data.settings.calorieMargin

    fun save(entry: MealLog?) {
        Repo.update { d ->
            val rest = d.meals.filter { !(it.date == date && it.slot == slot) }
            d.copy(meals = if (entry == null) rest else rest + entry)
        }
        onDone()
    }

    Segmented(listOf("Plan meal", "Calories instead"), mode, Modifier.fillMaxWidth()) { mode = it }
    if (mode == 0) {
        val statuses = MealStatus.values().toList()
        for (pair in statuses.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (st in pair) {
                    Chip(st.label, log?.calories == null && log?.status == st, Modifier.weight(1f)) {
                        save(MealLog(date, slot, st, null, log?.note ?: ""))
                    }
                }
            }
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Field(calories, { calories = it.filter { c -> c.isDigit() }.take(5) }, "Calories", Modifier.weight(1f), Keys.WHOLE)
            Field(note, { note = it }, "What was it?", Modifier.weight(1.6f))
        }
        val cal = calories.toIntOrNull()
        if (cal != null) {
            val diff = cal - slot.defaultCal
            val where = when {
                diff == 0 -> "Right on the plan."
                diff > 0 -> "$diff cal over the plan."
                else -> "${-diff} cal under the plan."
            }
            val counts = if (kotlin.math.abs(diff) <= margin) "Within $margin, so it counts as on plan." else "More than $margin off, so it does not count as on plan."
            Small("$where $counts")
        }
        PrimaryButton("Save calories", Modifier.fillMaxWidth(), enabled = cal != null) {
            save(MealLog(date, slot, null, cal, note.trim()))
        }
    }
    if (log != null) QuietButton("Clear this meal", Modifier.fillMaxWidth()) { save(null) }
}

private fun describe(log: MealLog, margin: Int): String {
    val cal = log.calories
    if (cal != null) {
        val what = if (log.note.isNotEmpty()) "${log.note}, " else ""
        return "Logged: $what$cal cal" + if (Calc.onPlan(log, margin)) " (on plan)" else ""
    }
    return "Logged: " + (log.status?.label ?: "")
}
