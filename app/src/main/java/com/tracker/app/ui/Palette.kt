package com.tracker.app.ui

import androidx.compose.ui.graphics.Color
import com.tracker.app.data.Repo

/**
 * One color theme. "card" is the surface cards sit on and the text color used on top of
 * accent and ink backgrounds; "ink" is the main text color and the background of the
 * highlighted panels. In a dark theme the two swap roles, so every pairing keeps its contrast.
 */
class Palette(
    val name: String,
    val dark: Boolean,
    val ground: Color,
    val card: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val line: Color,
    val soft: Color,
    /** Highlight on an ink panel. */
    val onInkAccent: Color,
    /** Body text on an ink panel. */
    val onInkText: Color,
    /** Tinted background for notices and the selected tab. */
    val tint: Color,
    /** Text on the tinted background. */
    val onTint: Color
)

object Palettes {
    val all: List<Palette> = listOf(
        Palette("Forest", false, Color(0xFFF4F6F3), Color(0xFFFFFFFF), Color(0xFF16201B), Color(0xFF55615A), Color(0xFF0F6B4F), Color(0xFFC9D1CB), Color(0xFFE6EAE6), Color(0xFF9FD8C2), Color(0xFFD5DDD8), Color(0xFFD3EDE3), Color(0xFF0A4A37)),
        Palette("Ocean", false, Color(0xFFF2F5F9), Color(0xFFFFFFFF), Color(0xFF131C2B), Color(0xFF525E70), Color(0xFF1557B0), Color(0xFFC5CEDB), Color(0xFFE3E8F0), Color(0xFF9CC4F5), Color(0xFFD4DBE6), Color(0xFFD6E6FA), Color(0xFF0D3C7D)),
        Palette("Sunset", false, Color(0xFFF9F4F0), Color(0xFFFFFFFF), Color(0xFF2A1A14), Color(0xFF6B5A52), Color(0xFFB4441A), Color(0xFFDDCFC6), Color(0xFFF0E5DE), Color(0xFFF5B896), Color(0xFFE8DAD2), Color(0xFFFBE3D5), Color(0xFF7D2E10)),
        Palette("Plum", false, Color(0xFFF6F3F8), Color(0xFFFFFFFF), Color(0xFF201728), Color(0xFF5F5669), Color(0xFF6D3FA0), Color(0xFFD3CADC), Color(0xFFEAE4F0), Color(0xFFC9ADEB), Color(0xFFDDD5E6), Color(0xFFE9DDF7), Color(0xFF4A2873)),
        Palette("Slate", false, Color(0xFFF3F4F5), Color(0xFFFFFFFF), Color(0xFF181B1F), Color(0xFF565C64), Color(0xFF2F3B4B), Color(0xFFCBD0D6), Color(0xFFE5E8EB), Color(0xFFB4C2D3), Color(0xFFD6DADF), Color(0xFFDEE4EB), Color(0xFF1E2733)),
        Palette("Night", true, Color(0xFF101412), Color(0xFF1B211E), Color(0xFFE7ECE8), Color(0xFFA3AEA7), Color(0xFF5FCFA5), Color(0xFF3A443E), Color(0xFF262E2A), Color(0xFF0F6B4F), Color(0xFF33403A), Color(0xFF1F3A30), Color(0xFF9FE3C6)),
        Palette("Midnight", true, Color(0xFF0E1320), Color(0xFF181F2E), Color(0xFFE6EAF2), Color(0xFFA2ABBD), Color(0xFF7FB2F5), Color(0xFF384258), Color(0xFF232B3D), Color(0xFF1557B0), Color(0xFF323B4E), Color(0xFF1C3050), Color(0xFFA9CCF8))
    )

    fun byName(name: String): Palette = all.firstOrNull { it.name == name } ?: all.first()

    /** The theme chosen in Settings. Reading it inside a screen redraws the screen when the theme changes. */
    val current: Palette get() = byName(Repo.data.settings.theme)
}
