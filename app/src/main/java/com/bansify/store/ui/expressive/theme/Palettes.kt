package com.bansify.store.ui.expressive.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Bansify Store · Expressive palette set.
 *
 * Every palette is described by four seeds (accent, tertiary, and the two
 * neutral backgrounds). The full Material 3 tonal scheme is derived from those
 * seeds with [lerp], so a palette never has to ship 30 hand-picked colours and
 * every palette stays internally consistent in light, dark, dusk and OLED.
 *
 * Clean-room implementation: the tonal math here is our own.
 */
enum class UiMode { Light, Dark, Dusk, Oled }

data class PaletteSpec(
    val id: String,
    val name: String,
    val accent: Color,
    val tertiary: Color,
    val lightBg: Color = Color(0xFFF6F7FB),
    val lightSurface: Color = Color(0xFFFFFFFF),
    val darkBg: Color = Color(0xFF0D1014),
    val darkSurface: Color = Color(0xFF15191F),
    val blurb: String = "",
)

object BansifyPalettes {

    val Blue = PaletteSpec(
        id = "blue",
        name = "Bansify Blue",
        accent = Color(0xFF0494F4),
        tertiary = Color(0xFF00BFA5),
        blurb = "Default · the launcher blue",
    )

    val Indigo = PaletteSpec(
        id = "indigo",
        name = "Indigo Night",
        accent = Color(0xFF5B5BD6),
        tertiary = Color(0xFFC8F751),
        darkBg = Color(0xFF0B0C14),
        darkSurface = Color(0xFF141527),
        blurb = "Deep violet with a lime spark",
    )

    val Lime = PaletteSpec(
        id = "lime",
        name = "Acid Lime",
        accent = Color(0xFF6D9E00),
        tertiary = Color(0xFFB5179E),
        blurb = "High-contrast green",
    )

    val Mint = PaletteSpec(
        id = "mint",
        name = "Mint",
        accent = Color(0xFF00A97F),
        tertiary = Color(0xFF3D5AFE),
        blurb = "Calm, fresh, low glare",
    )

    val Ocean = PaletteSpec(
        id = "ocean",
        name = "Ocean",
        accent = Color(0xFF0077B6),
        tertiary = Color(0xFFEF476F),
        blurb = "Cool water blue",
    )

    val Sunset = PaletteSpec(
        id = "sunset",
        name = "Sunset",
        accent = Color(0xFFE8590C),
        tertiary = Color(0xFF7048E8),
        blurb = "Warm orange, evening tint",
    )

    val Grape = PaletteSpec(
        id = "grape",
        name = "Grape",
        accent = Color(0xFF8E24AA),
        tertiary = Color(0xFFFFB300),
        blurb = "Bold purple",
    )

    val Amber = PaletteSpec(
        id = "amber",
        name = "Amber",
        accent = Color(0xFFB27B00),
        tertiary = Color(0xFF00897B),
        blurb = "Golden, paper-like",
    )

    val Rose = PaletteSpec(
        id = "rose",
        name = "Rose",
        accent = Color(0xFFD6336C),
        tertiary = Color(0xFF1E88E5),
        blurb = "Soft pink accent",
    )

    val Graphite = PaletteSpec(
        id = "graphite",
        name = "Graphite",
        accent = Color(0xFF546E7A),
        tertiary = Color(0xFFFF7043),
        blurb = "Neutral, almost monochrome",
    )

    val all: List<PaletteSpec> = listOf(
        Blue, Indigo, Lime, Mint, Ocean, Sunset, Grape, Amber, Rose, Graphite,
    )

    fun byId(id: String?): PaletteSpec = all.firstOrNull { it.id == id } ?: Blue
}

// ── Derived scheme ──────────────────────────────────────────────────────────

private val DarkInk = Color(0xFFE9EDF4)
private val DarkMuted = Color(0xFF9BA6B6)
private val LightInk = Color(0xFF10151B)
private val LightMuted = Color(0xFF5B6675)
private val DangerLight = Color(0xFFC62828)
private val DangerDark = Color(0xFFFF7A7A)

/** Black or white, whichever reads better on [this] colour. */
internal fun Color.readableInk(): Color =
    if (luminance() > 0.55f) Color(0xFF10151B) else Color.White

/** Builds the full Material 3 scheme for one palette in one UI mode. */
fun PaletteSpec.scheme(mode: UiMode): ColorScheme {
    val isDark = mode != UiMode.Light

    val bg = when (mode) {
        UiMode.Light -> lightBg
        UiMode.Dark -> darkBg
        UiMode.Dusk -> lerp(darkBg, Color(0xFF1B1410), 0.55f)
        UiMode.Oled -> Color.Black
    }
    val surface = when (mode) {
        UiMode.Light -> lightSurface
        UiMode.Dark -> darkSurface
        UiMode.Dusk -> lerp(darkSurface, Color(0xFF241B15), 0.55f)
        UiMode.Oled -> Color(0xFF090909)
    }

    val ink = if (isDark) DarkInk else LightInk
    val muted = if (isDark) DarkMuted else LightMuted
    val outline = if (isDark) lerp(surface, ink, 0.22f) else lerp(surface, ink, 0.14f)
    val containerLow = if (isDark) lerp(surface, ink, 0.06f) else lerp(surface, bg, 0.9f)
    val containerHigh = if (isDark) lerp(surface, ink, 0.12f) else lerp(surface, ink, 0.05f)

    val accent = if (isDark) lerp(accent, Color.White, 0.22f) else accent
    val tertiary = if (isDark) lerp(tertiary, Color.White, 0.18f) else tertiary

    val accentContainer = lerp(surface, accent, if (isDark) 0.30f else 0.13f)
    val tertiaryContainer = lerp(surface, tertiary, if (isDark) 0.28f else 0.12f)

    val onAccent = accent.readableInk()
    val onAccentContainer = if (isDark) lerp(accent, Color.White, 0.72f) else lerp(accent, Color.Black, 0.45f)
    val onTertiary = tertiary.readableInk()
    val onTertiaryContainer = if (isDark) lerp(tertiary, Color.White, 0.72f) else lerp(tertiary, Color.Black, 0.45f)

    val danger = if (isDark) DangerDark else DangerLight

    val base = if (isDark) darkColorScheme() else lightColorScheme()

    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentContainer,
        onPrimaryContainer = onAccentContainer,
        inversePrimary = lerp(accent, Color.White, 0.35f),
        secondary = tertiary,
        onSecondary = onTertiary,
        secondaryContainer = tertiaryContainer,
        onSecondaryContainer = onTertiaryContainer,
        tertiary = lerp(accent, tertiary, 0.5f),
        onTertiary = onAccent,
        tertiaryContainer = lerp(accentContainer, tertiaryContainer, 0.5f),
        onTertiaryContainer = onAccentContainer,
        background = bg,
        onBackground = ink,
        surface = surface,
        onSurface = ink,
        surfaceVariant = containerHigh,
        onSurfaceVariant = muted,
        surfaceTint = accent,
        surfaceBright = lerp(surface, ink, 0.10f),
        surfaceDim = if (isDark) lerp(bg, Color.Black, 0.25f) else lerp(surface, ink, 0.08f),
        surfaceContainerLowest = if (isDark) lerp(bg, Color.Black, 0.4f) else Color.White,
        surfaceContainerLow = containerLow,
        surfaceContainer = lerp(surface, ink, if (isDark) 0.09f else 0.03f),
        surfaceContainerHigh = containerHigh,
        surfaceContainerHighest = lerp(surface, ink, if (isDark) 0.16f else 0.07f),
        outline = outline,
        outlineVariant = lerp(surface, outline, 0.55f),
        error = danger,
        onError = if (isDark) Color(0xFF3A0A0A) else Color.White,
        errorContainer = lerp(surface, danger, if (isDark) 0.30f else 0.13f),
        onErrorContainer = if (isDark) lerp(danger, Color.White, 0.7f) else lerp(danger, Color.Black, 0.4f),
        inverseSurface = if (isDark) DarkInk else Color(0xFF2A2F38),
        inverseOnSurface = if (isDark) Color(0xFF14171C) else Color(0xFFF2F4F8),
        scrim = Color.Black,
    )
}
