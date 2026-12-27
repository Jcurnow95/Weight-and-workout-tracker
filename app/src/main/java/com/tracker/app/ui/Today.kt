package com.tracker.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import com.tracker.app.core.Suggester
import com.tracker.app.core.Suggestion
import com.tracker.app.core.WeightEntry
import com.tracker.app.data.Repo
import java.time.LocalDate
import kotlin.math.abs

@Composable
fun TodayScreen(onStart: (Suggestion) -> Unit, onLog: () -> Unit, onSettings: () -> Unit) {
    val data = Repo.data
    val today = LocalDate.now()
    val todayWeight = Calc.weightOn(data, today)
    val previous = Calc.previousWeight(data, today)
    var weightText by remember(todayWeight) { mutableStateOf(todayWeight?.let { Calc.fmt1(it) } ?: "") }
    val entered = weightText.trim().toDoubleOrNull()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) { ScreenTitle(today.long(), "Today") }
            QuietButton("Settings", onClick = onSettings)
        }

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Morning weight", Modifier.weight(1f), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (previous != null) {
                    val whenText = if (previous.date == today.minusDays(1)) "Yesterday" else previous.date.short()
                    Small("$whenText ${Calc.fmt1(previous.lb)} lb")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Field(weightText, { weightText = it }, "Weight (lb)", Modifier.weight(1f), Keys.DECIMAL)
                PrimaryButton(
                    if (todayWeight != null && entered == todayWeight) "Saved" else "Save",
                    enabled = entered != null && entered > 0 && entered != todayWeight
                ) {
                    val v = entered ?: return@PrimaryButton
                    Repo.update { d ->
                        d.copy(weights = (d.weights.filter { it.date != today } + WeightEntry(today, v)).sortedBy { it.date })
                    }
                }
            }
            if (todayWeight != null) {
                val parts = ArrayList<String>()
                if (previous != null) parts.add(change(todayWeight - previous.lb) + " since " + (if (previous.date == today.minusDays(1)) "yesterday" else previous.date.short()))
                Calc.startWeight(data)?.let { if (it != todayWeight) parts.add(change(todayWeight - it) + " since start") }
                if (parts.isNotEmpty()) Small(parts.joinToString(" · "), Green)
            } else {
                Small("No weigh-in yet today.")
            }
        }

        val suggestions = remember(data.workouts, today) { Suggester.ranked(data.workouts, today) }
        var pick by remember(data.workouts) { mutableStateOf(0) }
        val s = suggestions[pick % suggestions.size]
        Panel(color = Ink) {
            Text("SUGGESTED FOR TODAY", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp)
            Text(s.title, color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(s.reason, color = PaleText, fontSize = 14.sp, lineHeight = 20.sp)
            if (s.detail.isNotEmpty()) Text(s.detail, color = White, fontSize = 14.sp, lineHeight = 20.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (s.type != null) {
                    QuietButton("Start workout", Modifier.weight(1f)) { onStart(s) }
                }
                Surface(
                    onClick = { pick = (pick + 1) % suggestions.size },
                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Ink,
                    contentColor = White,
                    border = BorderStroke(1.5.dp, PaleText)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Suggest another", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Recent activity", Modifier.weight(1f), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            QuietButton("Log activity", onClick = onLog)
        }
        val recent = data.workouts.sortedByDescending { it.date }.take(3)
        if (recent.isEmpty()) {
            Panel {
                Small("No workouts logged yet. Log one, or import your spreadsheet in Settings.")
            }
        } else {
            Panel {
                recent.forEachIndexed { i, w ->
                    if (i > 0) HorizontalDivider(color = Soft)
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(Calc.summary(w), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        Small(if (w.date == today) "Today" else w.date.long())
                    }
                }
            }
        }
    }
}

private fun change(delta: Double): String = when {
    abs(delta) < 0.05 -> "No change"
    delta < 0 -> "Down ${Calc.fmt1(-delta)} lb"
    else -> "Up ${Calc.fmt1(delta)} lb"
}
