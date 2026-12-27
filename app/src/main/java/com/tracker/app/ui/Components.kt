package com.tracker.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// These names date from the first (green) theme. They now follow the theme chosen in Settings:
// "Green" is the accent color and "White" is the card surface, whatever the theme.
val Ground: Color get() = Palettes.current.ground
val Ink: Color get() = Palettes.current.ink
val Muted: Color get() = Palettes.current.muted
val Green: Color get() = Palettes.current.accent
val Line: Color get() = Palettes.current.line
val Soft: Color get() = Palettes.current.soft
val Mint: Color get() = Palettes.current.onInkAccent
val PaleText: Color get() = Palettes.current.onInkText
val PaleGreen: Color get() = Palettes.current.tint
val DarkGreen: Color get() = Palettes.current.onTint
val White: Color get() = Palettes.current.card

private val longDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d")
private val shortDate: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")

fun LocalDate.long(): String = format(longDate)
fun LocalDate.short(): String = format(shortDate)

@Composable
fun ScreenTitle(overline: String, title: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (overline.isNotEmpty()) Text(overline, color = Muted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(title, color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    color: Color = White,
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = color, border = border) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
fun Label(text: String) {
    Text(text, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
fun Small(text: String, color: Color = Muted) {
    Text(text, color = color, fontSize = 13.sp, lineHeight = 18.sp)
}

/** A pill button that is dark when selected. */
@Composable
fun Chip(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Ink else White,
        contentColor = if (selected) White else Ink,
        border = BorderStroke(1.5.dp, if (selected) Ink else Line)
    ) {
        Box(Modifier.padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A row of options where exactly one is selected. */
@Composable
fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).background(Soft).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { i, label ->
            Surface(
                onClick = { onSelect(i) },
                modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                shape = RoundedCornerShape(10.dp),
                color = if (i == selected) White else Color.Transparent,
                contentColor = Ink
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun PrimaryButton(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 52.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (enabled) Green else Line,
        contentColor = White
    ) {
        Box(Modifier.padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
            Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
fun QuietButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(12.dp),
        color = White,
        contentColor = Ink,
        border = BorderStroke(1.5.dp, Line)
    ) {
        Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

enum class Keys { TEXT, WHOLE, DECIMAL }

@Composable
fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keys: Keys = Keys.TEXT,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = when (keys) {
                Keys.TEXT -> KeyboardType.Text
                Keys.WHOLE -> KeyboardType.Number
                Keys.DECIMAL -> KeyboardType.Decimal
            }
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = White,
            unfocusedContainerColor = White,
            focusedBorderColor = Green,
            unfocusedBorderColor = Line,
            focusedLabelColor = Green,
            unfocusedLabelColor = Muted,
            cursorColor = Green
        )
    )
}

/** Steps a date back and forward one day at a time, never past today. */
@Composable
fun DateStepper(date: LocalDate, onChange: (LocalDate) -> Unit) {
    val today = LocalDate.now()
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuietButton("Earlier") { onChange(date.minusDays(1)) }
        Text(
            if (date == today) "Today" else date.short(),
            modifier = Modifier.weight(1f),
            color = Ink,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (date < today) QuietButton("Later") { onChange(date.plusDays(1)) }
    }
}

@Composable
fun TabIcon(index: Int, color: Color) {
    Canvas(Modifier.size(24.dp)) {
        val u = size.width / 24f
        val w = 2f * u
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), strokeWidth = w, cap = StrokeCap.Round)
        when (index) {
            0 -> { // house
                line(3f, 11f, 12f, 3f); line(12f, 3f, 21f, 11f)
                line(5f, 10f, 5f, 20f); line(5f, 20f, 19f, 20f); line(19f, 20f, 19f, 10f)
            }
            1 -> { // fork and knife
                line(7f, 3f, 7f, 10f); line(11f, 3f, 11f, 10f); line(7f, 10f, 11f, 10f); line(9f, 10f, 9f, 21f)
                line(17f, 3f, 17f, 21f); line(17f, 3f, 14.5f, 9f); line(14.5f, 9f, 17f, 12f)
            }
            2 -> { // rising line
                line(3f, 17f, 9f, 11f); line(9f, 11f, 13f, 15f); line(13f, 15f, 21f, 6f); line(3f, 21f, 21f, 21f)
            }
            else -> { // plus
                line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f)
            }
        }
    }
}
