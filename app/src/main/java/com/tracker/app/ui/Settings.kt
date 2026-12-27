package com.tracker.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.tracker.app.core.Calc
import com.tracker.app.core.ImportResult
import com.tracker.app.core.Importer
import com.tracker.app.data.Repo
import java.time.LocalDate

@Composable
fun SettingsScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val settings = Repo.data.settings
    var startWeight by remember { mutableStateOf(settings.startWeight?.let { Calc.fmt1(it) } ?: "") }
    var goalWeight by remember { mutableStateOf(settings.goalWeight?.let { Calc.fmt1(it) } ?: "") }
    var startDate by remember { mutableStateOf(settings.startDate?.toString() ?: "") }
    var margin by remember { mutableStateOf(settings.calorieMargin.toString()) }
    var message by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<ImportResult?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val stream = context.contentResolver.openInputStream(uri)
                if (stream == null) {
                    message = "That file could not be opened."
                } else {
                    pending = stream.use { Importer.read(it) }
                }
            } catch (e: Exception) {
                message = "That file could not be read as a tracker spreadsheet. Pick the .xlsx file."
            }
        }
    }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { it.write(Repo.exportText().toByteArray()) }
                message = "Backup saved."
            } catch (e: Exception) {
                message = "The backup could not be saved there."
            }
        }
    }

    var restoreText by remember { mutableStateOf<String?>(null) }
    val restorer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                restoreText = context.contentResolver.openInputStream(uri)?.use { String(it.readBytes()) }
            } catch (e: Exception) {
                message = "That file could not be opened."
            }
        }
    }
    val backup = restoreText
    if (backup != null) {
        AlertDialog(
            onDismissRequest = { restoreText = null },
            title = { Text("Restore this backup?") },
            text = { Text("This replaces everything in the app with the contents of the backup file.") },
            confirmButton = {
                TextButton(onClick = {
                    message = try {
                        Repo.restore(backup)
                        "Backup restored."
                    } catch (e: Exception) {
                        "That file is not a backup from this app. Nothing was changed."
                    }
                    restoreText = null
                }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { restoreText = null }) { Text("Cancel") } }
        )
    }

    val imp = pending
    if (imp != null) {
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Import this spreadsheet?") },
            text = {
                Text(
                    "Found ${imp.summary}.\n\nEntries are matched by date, so importing the same file again will not create duplicates. " +
                        "An imported entry replaces one already in the app for the same date."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    Repo.update { Importer.merge(it, imp) }
                    val s = Repo.data.settings
                    startWeight = s.startWeight?.let { Calc.fmt1(it) } ?: ""
                    goalWeight = s.goalWeight?.let { Calc.fmt1(it) } ?: ""
                    startDate = s.startDate?.toString() ?: ""
                    message = "Imported ${imp.summary}."
                    pending = null
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancel") } }
        )
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) { ScreenTitle("", "Settings") }
            QuietButton("Done", onClick = onClose)
        }
        if (message.isNotEmpty()) Panel(color = PaleGreen) { Small(message, DarkGreen) }

        Panel {
            Label("Your goal")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Field(startWeight, { startWeight = it }, "Start weight (lb)", Modifier.weight(1f), Keys.DECIMAL)
                Field(goalWeight, { goalWeight = it }, "Goal weight (lb)", Modifier.weight(1f), Keys.DECIMAL)
            }
            Field(startDate, { startDate = it }, "Start date (YYYY-MM-DD)", Modifier.fillMaxWidth())
            Field(margin, { margin = it.filter { c -> c.isDigit() }.take(4) }, "Calories counted as on plan (within)", Modifier.fillMaxWidth(), Keys.WHOLE)
            Small("A meal logged by calories counts as on plan when it is within this many calories of the planned meal. The start date also sets where your 7-day meal rotation begins.")
            PrimaryButton("Save settings", Modifier.fillMaxWidth()) {
                val parsedDate = try {
                    if (startDate.isBlank()) null else LocalDate.parse(startDate.trim())
                } catch (e: Exception) {
                    null
                }
                if (startDate.isNotBlank() && parsedDate == null) {
                    message = "The start date needs to look like 2026-10-22."
                } else {
                    Repo.update { d ->
                        d.copy(
                            settings = d.settings.copy(
                                startWeight = startWeight.trim().toDoubleOrNull(),
                                goalWeight = goalWeight.trim().toDoubleOrNull(),
                                startDate = parsedDate,
                                calorieMargin = margin.toIntOrNull() ?: 50
                            )
                        )
                    }
                    message = "Settings saved."
                }
            }
        }

        Panel {
            Label("Color theme")
            val chosen = Palettes.current.name
            for (p in Palettes.all) {
                val on = p.name == chosen
                Surface(
                    onClick = { Repo.update { d -> d.copy(settings = d.settings.copy(theme = p.name)) } },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = White,
                    contentColor = Ink,
                    border = BorderStroke(if (on) 2.dp else 1.5.dp, if (on) Green else Line)
                ) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (c in listOf(p.ground, p.accent, p.ink)) {
                            Box(Modifier.size(26.dp).clip(CircleShape).background(c).border(1.dp, Line, CircleShape))
                        }
                        Text(
                            p.name + if (p.dark) " (dark)" else "",
                            Modifier.weight(1f).padding(start = 6.dp),
                            fontSize = 15.sp,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (on) Text("Selected", color = Green, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Panel {
            Label("Import from spreadsheet")
            Small("Pick your Weight and Meal Tracker .xlsx file. The app reads the Dashboard, Daily Log, Meal Plan and Workouts sheets as they are and shows what it found before saving anything.")
            QuietButton("Choose spreadsheet", Modifier.fillMaxWidth()) {
                message = ""
                picker.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/octet-stream", "*/*"))
            }
        }

        Panel {
            Label("Backup")
            Small("Everything is stored only on this phone. Save a backup file now and then, and before uninstalling the app.")
            QuietButton("Save a backup file", Modifier.fillMaxWidth()) {
                saver.launch("weight-tracker-backup-${LocalDate.now()}.json")
            }
            QuietButton("Restore from a backup file", Modifier.fillMaxWidth()) {
                message = ""
                restorer.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
            }
        }
    }
}
