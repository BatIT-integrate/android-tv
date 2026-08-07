package app.universalmedia.androidtv.ui

import androidx.compose.ui.graphics.Color
import app.universalmedia.androidtv.model.ManifestColors

data class PortalColors(
    val background: Color,
    val surface: Color,
    val text: Color,
    val mutedText: Color,
    val accent: Color,
    val focus: Color,
)

fun ManifestColors.toPortalColors(): PortalColors = PortalColors(
    background = parseColor(background, Color(0xFF101418)),
    surface = parseColor(surface, Color(0xFF1B2229)),
    text = parseColor(text, Color(0xFFF4F7FA)),
    mutedText = parseColor(mutedText, Color(0xFFA9B4BF)),
    accent = parseColor(accent, Color(0xFF2FBF71)),
    focus = parseColor(focus, Color(0xFFF2C94C)),
)

private fun parseColor(value: String?, fallback: Color): Color {
    if (value.isNullOrBlank()) return fallback
    return runCatching {
        val normalized = value.removePrefix("#")
        val argb = when (normalized.length) {
            6 -> "FF$normalized"
            8 -> normalized
            else -> return fallback
        }
        Color(argb.toLong(16))
    }.getOrDefault(fallback)
}
