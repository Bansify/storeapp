package com.bansify.store.ui.expressive.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bansify.store.ui.expressive.theme.ExpShapes

/**
 * A tiny pixel character that runs while a refresh is in flight.
 *
 * Deliberately dumb: two poses, 8 cells tall, drawn as squares on a Canvas so
 * it stays crisp at any density and needs no image assets.
 */
private val POSE_A = listOf(
    "..###..",
    ".#####.",
    ".#.#.#.",
    ".#####.",
    "..###..",
    ".#.#.#.",
    "#..#..#",
)

private val POSE_B = listOf(
    "..###..",
    ".#####.",
    ".#.#.#.",
    ".#####.",
    "..###..",
    "..#.#..",
    ".#...#.",
)

@Composable
fun PixelRunner(
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    color: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    val transition = rememberInfiniteTransition(label = "pixel-run")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = LinearEasing),
        ),
        label = "pose",
    )
    val pose = if (phase.toInt() % 2 == 0) POSE_A else POSE_B

    Canvas(modifier.size(size)) {
        val rows = pose.size
        val cols = pose.first().length
        val cell = kotlin.math.min(this.size.width / cols, this.size.height / rows)
        val xOffset = (this.size.width - cell * cols) / 2f
        val yOffset = (this.size.height - cell * rows) / 2f
        pose.forEachIndexed { row, line ->
            line.forEachIndexed { col, ch ->
                if (ch == '#') {
                    drawRect(
                        color = color,
                        topLeft = Offset(xOffset + col * cell, yOffset + row * cell),
                        size = Size(cell, cell),
                    )
                }
            }
        }
    }
}

/** The strip that sits under the top bar while the catalogue refreshes. */
@Composable
fun RefreshStrip(
    label: String = "Refreshing catalogue…",
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(ExpShapes.pill)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PixelRunner()
        Spacer(Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}
