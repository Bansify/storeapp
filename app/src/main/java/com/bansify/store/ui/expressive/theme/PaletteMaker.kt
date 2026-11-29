package com.bansify.store.ui.expressive.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs

/**
 * Palette maker: one seed colour in, a complete [PaletteSpec] out.
 *
 * The accent is the seed with its saturation floored, the tertiary is the seed
 * rotated 150° so the two never collapse into each other, and the four neutral
 * surfaces are low-saturation tints of the same hue. Everything else (all the
 * Material 3 containers, outlines and inverse colours) is derived by
 * [PaletteSpec.scheme], so a user-made palette behaves exactly like a preset.
 */
object PaletteMaker {

    const val CUSTOM_ID = "custom"

    fun fromSeed(seed: Color, name: String = "Custom"): PaletteSpec {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(seed.toArgb(), hsv)
        val hue = hsv[0]
        val sat = hsv[1]
        val value = hsv[2]

        fun tone(h: Float, s: Float, v: Float): Color = Color(
            android.graphics.Color.HSVToColor(
                floatArrayOf(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)),
            ),
        )

        // A near-grey seed still has to produce a usable accent.
        val accent = tone(hue, sat.coerceAtLeast(0.55f), value.coerceIn(0.48f, 0.92f))
        val tertiary = tone(hue + 150f, sat.coerceAtLeast(0.38f), value.coerceIn(0.50f, 0.90f))

        return PaletteSpec(
            id = CUSTOM_ID,
            name = name,
            accent = accent,
            tertiary = tertiary,
            lightBg = tone(hue, 0.10f, 0.98f),
            lightSurface = tone(hue, 0.03f, 1f),
            darkBg = tone(hue, 0.24f, 0.07f),
            darkSurface = tone(hue, 0.18f, 0.11f),
            blurb = "Your own seed colour",
        )
    }

    /** A readable label for a seed, e.g. "Teal · 178°". */
    fun describe(seed: Color): String {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(seed.toArgb(), hsv)
        val family = when {
            hsv[1] < 0.12f -> "Grey"
            hsv[0] < 15f || hsv[0] >= 345f -> "Red"
            hsv[0] < 45f -> "Amber"
            hsv[0] < 70f -> "Lime"
            hsv[0] < 160f -> "Green"
            hsv[0] < 200f -> "Teal"
            hsv[0] < 250f -> "Blue"
            hsv[0] < 290f -> "Indigo"
            hsv[0] < 330f -> "Purple"
            else -> "Rose"
        }
        return "$family · ${hsv[0].toInt()}°"
    }

    /** Seeds offered as starting points in the maker. */
    val starters: List<Color> = listOf(
        Color(0xFF0494F4), // Bansify blue
        Color(0xFF00BFA5), // teal
        Color(0xFF7C4DFF), // violet
        Color(0xFFFF6D00), // orange
        Color(0xFFD81B60), // rose
        Color(0xFF43A047), // green
        Color(0xFFFFC107), // amber
        Color(0xFF546E7A), // slate
    )

    /** True when [a] and [b] are close enough to be considered the same seed. */
    fun sameSeed(a: Color, b: Color): Boolean = abs(a.toArgb() - b.toArgb()) == 0
}
