package com.tracker.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tracker.app.core.Calc
import com.tracker.app.core.WeightEntry
import com.tracker.app.core.WorkoutType
import com.tracker.app.data.Repo
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlin.math.ceil
import kotlin.math.floor

@Composable
fun ProgressScreen() {
    val data = Repo.data
    val today = LocalDate.now()
    var range by rememberSaveable { mutableStateOf(0) }
    val all = data.weights.sortedBy { it.date }
    val shown = if (range == 0) all else all.filter { it.date >= today.minusDays(30) }
    val start = Calc.startWeight(data)
    val now = all.lastOrNull()?.lb
    val goal = data.settings.goalWeight

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { ScreenTitle("", "Progress") }
            Segmented(listOf("All", "30 days"), range, Modifier.width(170.dp)) { range = it }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile("Start", start, false, Modifier.weight(1f))
            Tile("Now", now, true, Modifier.weight(1f))
            Tile("Goal", goal, false, Modifier.weight(1f))
        }

        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Weight, lb", Modifier.weight(1f), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (start != null && now != null) {
                    val d = start - now
                    Small(if (d >= 0) "Down ${Calc.fmt1(d)} lb" else "Up ${Calc.fmt1(-d)} lb", Green)
                }
            }
            if (shown.size < 2) {
                Small(if (all.isEmpty()) "Log your weight on the Today tab to start the chart." else "The chart appears once there are two weigh-ins in this range.")
            } else {
                WeightChart(shown)
                Row {
                    Text(shown.first().date.short(), Modifier.weight(1f), color = Muted, fontSize = 12.sp)
                    Text(shown.last().date.short(), color = Muted, fontSize = 12.sp)
                }
            }
            if (start != null && now != null && goal != null && start > goal) {
                val pct = ((start - now) / (start - goal) * 100).coerceIn(0.0, 100.0)
                Small("${pct.toInt()}% of the way to your goal · ${Calc.fmt1((now - goal).coerceAtLeast(0.0))} lb to go")
            }
        }

        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
        val week = data.workouts.filter { it.date >= weekStart && it.date <= today }
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("This week", Modifier.weight(1f), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Small("${week.size} ${if (week.size == 1) "workout" else "workouts"}")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0..6) {
                    val day = weekStart.plusDays(i.toLong())
                    val done = week.any { it.date == day }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val shape = RoundedCornerShape(10.dp)
                        var box = Modifier.fillMaxWidth().height(44.dp).clip(shape).background(if (done) Green else if (day > today) Ground else Soft)
                        if (day == today) box = box.border(2.dp, if (done) DarkGreen else Green, shape)
                        Box(box)
                        Text(
                            day.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() },
                            color = if (day == today) Ink else Muted,
                            fontSize = 12.sp,
                            fontWeight = if (day == today) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }
            Small("Filled days had a workout. The outlined day is today.")
        }

        val lifting = data.workouts.filter { it.type == WorkoutType.LIFTING }
        val runs = data.workouts.filter { it.type == WorkoutType.RUN }
        Panel {
            Label("Workout totals")
            StatRow("Lifting days", lifting.map { it.date }.distinct().size.toString())
            StatRow("Sets logged", lifting.sumOf { it.sets.size }.toString())
            StatRow("Total volume lifted", "%,d lb".format(lifting.sumOf { Calc.volume(it) }.toLong()))
            StatRow("Runs logged", runs.size.toString())
            StatRow("Miles run", Calc.fmt1(runs.sumOf { it.distanceMi ?: 0.0 }))
            StatRow("HIIT sessions", data.workouts.count { it.type == WorkoutType.HIIT }.toString())
        }

        if (all.isNotEmpty()) {
            Panel {
                Label("Recent weigh-ins")
                all.takeLast(8).reversed().forEachIndexed { i, w ->
                    if (i > 0) HorizontalDivider(color = Soft)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(w.date.short(), Modifier.weight(1f), color = Ink, fontSize = 15.sp)
                        Text("${Calc.fmt1(w.lb)} lb", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        QuietButton("Delete", Modifier.padding(start = 12.dp)) {
                            Repo.update { d -> d.copy(weights = d.weights.filter { it.date != w.date }) }
                        }
                    }
                }
            }
        }

        if (data.workouts.isNotEmpty()) {
            Panel {
                Label("Recent workouts")
                data.workouts.sortedByDescending { it.date }.take(8).forEachIndexed { i, w ->
                    if (i > 0) HorizontalDivider(color = Soft)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(Calc.summary(w), color = Ink, fontSize = 15.sp)
                            Small(w.date.short() + (w.effort?.let { " · $it" } ?: ""))
                        }
                        QuietButton("Delete", Modifier.padding(start = 12.dp)) {
                            Repo.update { d -> d.copy(workouts = d.workouts.filter { it.id != w.id }) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tile(label: String, value: Double?, strong: Boolean, modifier: Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(16.dp), color = if (strong) Green else White) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = if (strong) PaleGreen else Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(value?.let { Calc.fmt1(it) } ?: "Not set", color = if (strong) White else Ink, fontSize = if (value == null) 15.sp else 22.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row {
        Text(label, Modifier.weight(1f), color = Muted, fontSize = 14.sp)
        Text(value, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun WeightChart(points: List<WeightEntry>) {
    val lo = floor((points.minOf { it.lb } - 1) / 5.0) * 5.0
    val hi = ceil((points.maxOf { it.lb } + 1) / 5.0) * 5.0
    val span = (hi - lo).coerceAtLeast(5.0)
    val first = points.first().date
    val days = ChronoUnit.DAYS.between(first, points.last().date).coerceAtLeast(1)
    val steps = 3
    val lineColor = Green
    val gridColor = Soft
    val ringColor = White
    Row(Modifier.fillMaxWidth().height(170.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.height(170.dp), verticalArrangement = Arrangement.SpaceBetween) {
            for (i in 0..steps) {
                Text((hi - span * i / steps).toInt().toString(), color = Muted, fontSize = 11.sp)
            }
        }
        Canvas(Modifier.weight(1f).height(170.dp).padding(vertical = 7.dp)) {
            val w = size.width
            val h = size.height
            for (i in 0..steps) {
                val y = h * i / steps
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            }
            val pad = 6.dp.toPx()
            fun x(p: WeightEntry) = pad + (w - 2 * pad) * ChronoUnit.DAYS.between(first, p.date).toFloat() / days.toFloat()
            fun y(p: WeightEntry) = (h * (hi - p.lb) / span).toFloat()
            val path = Path()
            points.forEachIndexed { i, p -> if (i == 0) path.moveTo(x(p), y(p)) else path.lineTo(x(p), y(p)) }
            drawPath(path, lineColor, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            for (p in points) drawCircle(lineColor, radius = 3.dp.toPx(), center = Offset(x(p), y(p)))
            val last = points.last()
            drawCircle(ringColor, radius = 6.5.dp.toPx(), center = Offset(x(last), y(last)))
            drawCircle(lineColor, radius = 5.dp.toPx(), center = Offset(x(last), y(last)))
        }
    }
}
