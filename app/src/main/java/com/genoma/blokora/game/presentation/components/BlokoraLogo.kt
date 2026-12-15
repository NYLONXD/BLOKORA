package com.genoma.blokora.game.presentation.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.BrandAccent

// Two blocks plus a gap plus the lift fill the canvas exactly: 0.42 * 2 + 0.11 + 0.05 = 1.
private const val BLOCK = 0.42f
private const val GAP = 0.11f
private const val LIFT = 0.05f

/** Overshoots slightly before settling: the accent block "lands". */
private val LandingEasing = CubicBezierEasing(0.34f, 1.45f, 0.64f, 1f)

/**
 * The BLOKORA mark: three blocks in the text colour forming a corner, and one flame-orange
 * block being placed into the open slot, still lifted a touch as if held by a finger.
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
    accentColor: Color = BrandAccent,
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

/** The brand name as on the website: a small muted "GENOMA ×" over a wide-tracked "BLOKORA". */
@Composable
fun BlokoraWordmark(
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    size: TextUnit = BlokoraTheme.type.wordmark.fontSize,
    horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
) {
    val colors = BlokoraTheme.colors
    val style = BlokoraTheme.type.wordmark
    Column(modifier = modifier.alpha(alpha), horizontalAlignment = horizontalAlignment) {
        Text(
            text = "GENOMA ×",
            style = style.copy(fontSize = size * 0.42f, letterSpacing = 0.3.em),
            color = colors.textSecondary,
            maxLines = 1,
        )
        Spacer(Modifier.height(size.value.dp * 0.18f))
        Text(text = "BLOKORA", style = style.copy(fontSize = size), color = colors.textPrimary, maxLines = 1)
    }
}

/** Mark above wordmark, as used on the login screen. */
@Composable
fun BlokoraLogo(
    modifier: Modifier = Modifier,
    markSize: Dp = 72.dp,
    progress: Float = 1f,
    wordmarkAlpha: Float = 1f,
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = BRAND_NAME },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BlokoraMark(size = markSize, progress = progress)
        Spacer(Modifier.height(markSize * 0.32f))
        BlokoraWordmark(alpha = wordmarkAlpha)
    }
}

/** Mark beside a small wordmark, as in the website's header. */
@Composable
fun BlokoraLockup(modifier: Modifier = Modifier, markSize: Dp = 34.dp) {
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = BRAND_NAME },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BlokoraMark(size = markSize)
        Spacer(Modifier.width(markSize * 0.36f))
        BlokoraWordmark(size = 15.sp, horizontalAlignment = Alignment.Start)
    }
}

/** How the brand is read out by screen readers. */
const val BRAND_NAME = "GENOMA × BLOKORA"
