package com.tracker.app.ui

import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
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
        surfaceContainerLowest = White,
        surfaceContainerLow = White,
        surfaceContainer = White,
        surfaceContainerHigh = White,
        surfaceContainerHighest = Soft,
        surfaceVariant = Soft,
        onSurfaceVariant = Muted,
        outline = Line
    )

    // Status and navigation bar icons need to be light on a dark theme and dark on a light one.
    val dark = Palettes.current.dark
    val activity = LocalContext.current as? ComponentActivity
    LaunchedEffect(dark) {
        val style = if (dark) SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        else SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        activity?.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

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
