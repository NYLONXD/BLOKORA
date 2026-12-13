package com.genoma.blokora.game.presentation.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.genoma.blokora.game.presentation.theme.BlokoraTheme

// Two blocks plus a gap plus the lift fill the canvas exactly: 0.42 * 2 + 0.11 + 0.05 = 1.
private const val BLOCK = 0.42f
private const val GAP = 0.11f
private const val LIFT = 0.05f

/** Overshoots slightly before settling: the accent block "lands". */
private val LandingEasing = CubicBezierEasing(0.34f, 1.45f, 0.64f, 1f)

/**
 * The BLOKORA mark: three ink blocks forming a corner, and one warm block being placed into
 * the open slot, still lifted a touch as if held by a finger.
 *
 * [progress] runs the intro animation from 0 (nothing drawn) to 1 (the finished mark):
 * the ink blocks pop in one after another, then the warm block drops into place.
 */
@Composable
fun BlokoraMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    progress: Float = 1f,
    inkColor: Color = BlokoraTheme.colors.textPrimary,
    accentColor: Color = BlokoraTheme.colors.highlight,
) {
    Canvas(modifier = modifier.size(size)) { drawMark(progress, inkColor, accentColor) }
}

private fun window(progress: Float, start: Float, end: Float): Float =
    ((progress - start) / (end - start)).coerceIn(0f, 1f)

private fun DrawScope.drawMark(progress: Float, ink: Color, accent: Color) {
    val s = size.minDimension
    val block = s * BLOCK
    val step = s * (BLOCK + GAP)
    val radius = CornerRadius(block * 0.24f)

    val top = s * LIFT
    val inkCells = listOf(Offset(0f, top), Offset(0f, top + step), Offset(step, top + step))
    inkCells.forEachIndexed { i, cell ->
        val t = FastOutSlowInEasing.transform(window(progress, i * 0.14f, i * 0.14f + 0.36f))
        if (t <= 0f) return@forEachIndexed
        val scaled = block * (0.55f + 0.45f * t)
        val inset = (block - scaled) / 2f
        drawRoundRect(
            color = ink,
            topLeft = Offset(cell.x + inset, cell.y + inset),
            size = Size(scaled, scaled),
            cornerRadius = CornerRadius(radius.x * scaled / block),
            alpha = t,
        )
    }

    val drop = window(progress, 0.5f, 1f)
    if (drop > 0f) {
        val landed = LandingEasing.transform(drop)
        val restingY = 0f
        val startY = -s * 0.55f
        val y = startY + (restingY - startY) * landed
        drawRoundRect(
            color = accent,
            topLeft = Offset(step + s * LIFT, y),
            size = Size(block, block),
            cornerRadius = radius,
            alpha = window(progress, 0.5f, 0.62f),
        )
    }
}

/** The BLOKORA name set in wide-tracked capitals. */
@Composable
fun BlokoraWordmark(modifier: Modifier = Modifier, alpha: Float = 1f) {
    Text(
        text = "BLOKORA",
        style = BlokoraTheme.type.wordmark,
        color = BlokoraTheme.colors.textPrimary,
        modifier = modifier.alpha(alpha),
    )
}

/** Mark above wordmark, as used on the splash and home screens. */
@Composable
fun BlokoraLogo(
    modifier: Modifier = Modifier,
    markSize: Dp = 72.dp,
    progress: Float = 1f,
    wordmarkAlpha: Float = 1f,
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = "BLOKORA" },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BlokoraMark(size = markSize, progress = progress)
        Spacer(Modifier.height(markSize * 0.36f))
        BlokoraWordmark(alpha = wordmarkAlpha)
    }
}
