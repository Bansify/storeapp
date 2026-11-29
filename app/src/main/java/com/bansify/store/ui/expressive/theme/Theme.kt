package com.bansify.store.ui.expressive.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bansify.store.data.settings.ThemeMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ── Shapes ──────────────────────────────────────────────────────────────────

/**
 * A closed polar shape: `radius(t) = size/2 * f(t)` for t in 0..2π.
 * One sampler drives the squircle, the clover, the blob and the star, so the
 * whole app shares a single shape language without shipping polygon assets.
 */
class PolarShape(
    private val samples: Int = 96,
    private val radiusAt: (Float) -> Float,
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = cx
        val ry = cy
        var t = 0f
        val step = (2.0 * PI / samples).toFloat()
        var first = true
        while (t <= (2.0 * PI).toFloat() + step / 2f) {
            val r = radiusAt(t)
            val x = cx + rx * r * cos(t)
            val y = cy + ry * r * sin(t)
            if (first) {
                path.moveTo(x, y)
                first = false
            } else {
                path.lineTo(x, y)
            }
            t += step
        }
        path.close()
        return Outline.Generic(path)
    }
}

/** Superellipse — the Material "squircle" silhouette. */
class SquircleShape(private val exponent: Float = 3.2f) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path()
        val a = size.width / 2f
        val b = size.height / 2f
        val steps = 128
        var i = 0
        while (i <= steps) {
            val t = (2.0 * PI * i / steps)
            val ct = cos(t).toFloat()
            val st = sin(t).toFloat()
            val x = a + a * Math.signum(ct) * Math.pow(kotlin.math.abs(ct).toDouble(), (2.0 / exponent)).toFloat()
            val y = b + b * Math.signum(st) * Math.pow(kotlin.math.abs(st).toDouble(), (2.0 / exponent)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            i++
        }
        path.close()
        return Outline.Generic(path)
    }
}

object ExpShapes {
    val squircle: Shape = SquircleShape()
    val squircleSmall: Shape = SquircleShape(exponent = 2.6f)
    val clover: Shape = PolarShape { t -> 0.74f + 0.26f * cos(4f * t) }
    val blob: Shape = PolarShape { t -> 0.84f + 0.16f * cos(3f * t + 0.6f) }
    val burst: Shape = PolarShape(samples = 144) { t -> 0.80f + 0.20f * cos(6f * t) }

    val card: Shape = RoundedCornerShape(30.dp)
    val sheet: Shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
    val pill: Shape = RoundedCornerShape(percent = 50)
    val chip: Shape = RoundedCornerShape(14.dp)
    val tile: Shape = RoundedCornerShape(22.dp)

    val materialShapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(30.dp),
        extraLarge = RoundedCornerShape(38.dp),
    )
}

// ── Motion ──────────────────────────────────────────────────────────────────

object ExpMotion {
    /** Fast, slightly overshooting — used for taps and shape swaps. */
    fun <T> springy(): androidx.compose.animation.core.SpringSpec<T> =
        spring(dampingRatio = 0.62f, stiffness = 620f)

    fun <T> soft(): androidx.compose.animation.core.SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 320f)

    fun <T> slow(): androidx.compose.animation.core.SpringSpec<T> =
        spring(dampingRatio = 0.85f, stiffness = 160f)

    val emphasized: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}

// ── Typography ──────────────────────────────────────────────────────────────

private fun style(
    size: Int,
    weight: FontWeight,
    lineHeight: Int,
    tracking: Double = -0.2,
) = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = tracking.sp,
)

val ExpTypography = Typography(
    displayLarge = style(56, FontWeight.Bold, 60, -1.6),
    displayMedium = style(46, FontWeight.Bold, 50, -1.2),
    displaySmall = style(38, FontWeight.Bold, 44, -1.0),
    headlineLarge = style(32, FontWeight.SemiBold, 38, -0.7),
    headlineMedium = style(28, FontWeight.SemiBold, 34, -0.5),
    headlineSmall = style(24, FontWeight.SemiBold, 30, -0.4),
    titleLarge = style(21, FontWeight.SemiBold, 27, -0.3),
    titleMedium = style(17, FontWeight.SemiBold, 23, -0.1),
    titleSmall = style(15, FontWeight.Medium, 20, 0.0),
    bodyLarge = style(16, FontWeight.Normal, 24, 0.0),
    bodyMedium = style(14, FontWeight.Normal, 21, 0.1),
    bodySmall = style(12, FontWeight.Normal, 17, 0.2),
    labelLarge = style(14, FontWeight.SemiBold, 18, 0.1),
    labelMedium = style(12, FontWeight.SemiBold, 16, 0.3),
    labelSmall = style(11, FontWeight.Medium, 14, 0.4),
)

// ── Extra colours the M3 scheme has no slot for ─────────────────────────────

@Immutable
data class ExpColors(
    val mode: UiMode,
    val palette: PaletteSpec,
    val success: Color,
    val warning: Color,
    val star: Color,
    val heroGradient: List<Color>,
    val accentGlow: Color,
)

private val LocalExpColors = staticCompositionLocalOf<ExpColors> {
    error("BansifyExpressiveTheme is missing above this composable")
}

object Exp {
    val colors: ExpColors
        @Composable @ReadOnlyComposable get() = LocalExpColors.current
}

@Composable
fun BansifyExpressiveTheme(
    themeMode: ThemeMode = ThemeMode.System,
    paletteId: String = BansifyPalettes.Blue.id,
    oled: Boolean = false,
    dusk: Boolean = false,
    customPalette: PaletteSpec? = null,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        ThemeMode.System -> systemDark
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val mode = when {
        dark && oled -> UiMode.Oled
        dark && dusk -> UiMode.Dusk
        dark -> UiMode.Dark
        else -> UiMode.Light
    }
    val palette = if (paletteId == PaletteMaker.CUSTOM_ID && customPalette != null) {
        customPalette
    } else {
        BansifyPalettes.byId(paletteId)
    }
    val scheme = palette.scheme(mode)

    val extras = ExpColors(
        mode = mode,
        palette = palette,
        success = if (dark) Color(0xFF4ADE80) else Color(0xFF11845B),
        warning = if (dark) Color(0xFFFFC15E) else Color(0xFFB26B00),
        star = Color(0xFFFFC107),
        heroGradient = listOf(
            scheme.primaryContainer,
            androidx.compose.ui.graphics.lerp(scheme.primaryContainer, scheme.surface, 0.55f),
            scheme.surface,
        ),
        accentGlow = scheme.primary.copy(alpha = 0.22f),
    )

    CompositionLocalProvider(LocalExpColors provides extras) {
        MaterialTheme(
            colorScheme = scheme,
            typography = ExpTypography,
            shapes = ExpShapes.materialShapes,
            content = content,
        )
    }
}
