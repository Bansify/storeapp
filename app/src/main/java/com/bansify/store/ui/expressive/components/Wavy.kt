package com.bansify.store.ui.expressive.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bansify.store.ui.expressive.theme.ExpMotion
import kotlin.math.PI
import kotlin.math.sin

/**
 * Linear wavy progress — the signature Bansify Expressive loading bar.
 * A rounded track, a filled portion whose edge undulates, and a highlight wave
 * that travels while the job is still running.
 */
@Composable
fun WavyProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 10.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    animate: Boolean = true,
) {
    val target = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = ExpMotion.soft(),
        label = "wavy-progress",
    )
    val value = if (animate) animated else target

    val transition = rememberInfiniteTransition(label = "wavy-phase")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
        ),
        label = "phase",
    )

    Canvas(modifier) {
        val h = size.height
        val r = h / 2f
        drawRoundRect(
            color = trackColor,
            cornerRadius = CornerRadius(r, r),
        )
        val w = size.width * value
        if (w <= 0.5f) return@Canvas
        drawRoundRect(
            color = color,
            size = Size(w, h),
            cornerRadius = CornerRadius(r, r),
        )

        val clip = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = w,
                    bottom = h,
                    radiusX = r,
                    radiusY = r,
                ),
            )
        }
        clipPath(clip) {
            val wave = Path()
            val amplitude = h * 0.34f
            val wavelength = h * 2.2f
            var x = 0f
            wave.moveTo(0f, h / 2f)
            while (x <= w + 2f) {
                wave.lineTo(x, h / 2f + sin((x / wavelength) * (2f * PI.toFloat()) + phase) * amplitude)
                x += 2f
            }
            drawPath(
                path = wave,
                color = Color.White.copy(alpha = 0.30f),
                style = Stroke(width = h * 0.26f, cap = StrokeCap.Round),
            )
        }
    }
}

/** Circular wavy ring used for downloads and install progress. */
@Composable
fun WavyRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    strokeWidth: Dp = 5.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    center: (@Composable () -> Unit)? = null,
) {
    val target = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = ExpMotion.soft(),
        label = "wavy-ring",
    )
    val transition = rememberInfiniteTransition(label = "ring-spin")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
        ),
        label = "spin",
    )

    Box(modifier.size(size), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (animated > 0.001f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
            }
            if (animated < 0.999f) {
                val angle = Math.toRadians((spin - 90f).toDouble())
                val radius = (this.size.width - stroke) / 2f
                val cx = this.size.width / 2f + radius * kotlin.math.cos(angle).toFloat()
                val cy = this.size.height / 2f + radius * kotlin.math.sin(angle).toFloat()
                drawCircle(color = color.copy(alpha = 0.55f), radius = stroke * 0.42f, center = Offset(cx, cy))
            }
        }
        center?.invoke()
    }
}

/** Shimmering placeholder used by the loading skeletons. */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = com.bansify.store.ui.expressive.theme.ExpShapes.squircleSmall,
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
        ),
        label = "shift",
    )
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val highlight = MaterialTheme.colorScheme.surfaceContainerHighest
    Box(
        modifier.background(
            brush = Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(shift * 400f, 0f),
                end = Offset(shift * 400f + 300f, 300f),
            ),
            shape = shape,
        ),
    )
}
