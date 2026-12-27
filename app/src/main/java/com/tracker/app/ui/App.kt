package com.tracker.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tracker.app.core.Suggestion

private val tabs = listOf("Today", "Meals", "Progress", "Log")

@Composable
fun TrackerApp() {
    var tab by rememberSaveable { mutableStateOf(0) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var preset by remember { mutableStateOf<Suggestion?>(null) }

    val colors = lightColorScheme(
        primary = Green,
        onPrimary = White,
        background = Ground,
        onBackground = Ink,
        surface = White,
        onSurface = Ink,
        surfaceVariant = Soft,
        onSurfaceVariant = Muted,
        outline = Line
    )

    MaterialTheme(colorScheme = colors) {
        BackHandler(enabled = showSettings || tab != 0) {
            if (showSettings) showSettings = false else tab = 0
        }
        Scaffold(
            containerColor = Ground,
            bottomBar = {
                NavigationBar(containerColor = White) {
                    tabs.forEachIndexed { i, label ->
                        val on = tab == i && !showSettings
                        NavigationBarItem(
                            selected = on,
                            onClick = {
                                showSettings = false
                                tab = i
                            },
                            icon = { TabIcon(i, if (on) Green else Muted) },
                            label = { Text(label, fontSize = 12.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedTextColor = Green,
                                unselectedTextColor = Muted,
                                indicatorColor = PaleGreen
                            )
                        )
                    }
                }
            }
        ) { pad ->
            Box(Modifier.fillMaxSize().padding(pad)) {
                if (showSettings) {
                    SettingsScreen(onClose = { showSettings = false })
                } else when (tab) {
                    0 -> TodayScreen(
                        onStart = { s ->
                            preset = s
                            tab = 3
                        },
                        onLog = {
                            preset = null
                            tab = 3
                        },
                        onSettings = { showSettings = true }
                    )
                    1 -> MealsScreen()
                    2 -> ProgressScreen()
                    else -> LogScreen(preset = preset, onSaved = {
                        preset = null
                        tab = 0
                    })
                }
            }
        }
    }
}
