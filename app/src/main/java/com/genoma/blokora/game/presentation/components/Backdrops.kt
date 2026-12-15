package com.genoma.blokora.game.presentation.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Rainbow
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * True when the player has turned animations off in the system settings. Decorative motion
 * (backdrops, falling pieces) then holds still.
 */
@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** Seconds since this composable appeared, updated every frame (or held at 0 when [running] is false). */
@Composable
fun rememberFrameSeconds(running: Boolean = true): State<Float> {
    val seconds = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        val start = withFrameNanos { it } - (seconds.floatValue * 1e9f).toLong()
        while (true) withFrameNanos { seconds.floatValue = (it - start) / 1e9f }
    }
    return seconds
}

/**
 * The website hero's backdrop: a grid of faint lines drifting slowly down, with a few tiles
 * lighting up in rainbow colours and fading again. It fades out towards the bottom.
 * Drawn on one canvas from the frame clock, so it never recomposes.
 */
@Composable
fun TileGridBackdrop(
    modifier: Modifier = Modifier,
    cell: Dp = 52.dp,
    speed: Dp = 10.dp,
) {
    val colors = BlokoraTheme.colors
    val time = rememberFrameSeconds(running = !rememberReduceMotion())
    val line = if (colors.isDark) Color(0xFF16161C) else Color(0x12000000)
    val tileAlpha = if (colors.isDark) 0.28f else 0.2f
    Canvas(modifier) {
        val t = time.value
        val c = cell.toPx()
        val scroll = t * speed.toPx()
        val offset = scroll % c
        val firstRow = floor(scroll / c).toInt()
        val left = (size.width % c) / 2f - c
        val cols = (size.width / c).toInt() + 2
        val rows = (size.height / c).toInt() + 2
        val stroke = 1.dp.toPx()

        for (col in 0..cols) {
            val x = left + col * c
            drawLine(line, Offset(x, 0f), Offset(x, size.height), stroke)
        }
        for (row in 0..rows) {
            val y = offset + (row - 1) * c
            drawLine(line, Offset(0f, y), Offset(size.width, y), stroke)
        }

        val inset = c * 0.12f
        for (row in 0..rows) {
            val worldRow = row - firstRow
            for (col in 0..cols) {
                val h = hash(col, worldRow)
                if (h % 7 != 0) continue
                val phase = ((h ushr 8) and 1023) / 1023f
                val wave = sin((t * 0.45f + phase) * 2f * PI.toFloat())
                val glow = ((wave - 0.55f) / 0.45f).coerceIn(0f, 1f)
                if (glow <= 0f) continue
                val color = Rainbow[((h ushr 4) and 0xFFFF) % (Rainbow.size - 1)]
                drawRoundRect(
                    color = color,
                    topLeft = Offset(left + col * c + inset, offset + (row - 1) * c + inset),
                    size = Size(c - inset * 2, c - inset * 2),
                    cornerRadius = CornerRadius(c * 0.18f),
                    alpha = tileAlpha * glow,
                )
            }
        }
        drawRect(Brush.verticalGradient(0.45f to Color.Transparent, 1f to colors.background))
    }
}

/** A cheap, well-mixed hash of a grid position. */
private fun hash(x: Int, y: Int): Int {
    var h = x * 374761393 + y * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    return (h xor (h ushr 16)) and 0x7FFFFFFF
}

/** One tumbling piece: horizontal position (fraction of width), block size, depth 0 (far) to 1 (near). */
private class Drop(
    val shape: BlockShape,
    val x: Float,
    val cell: Dp,
    val depth: Float,
    val duration: Float,
    val delay: Float,
    val spin: Float,
)

private val Rain = listOf(
    Drop(BlockShape.fromPattern("rain", 2, "##", "##"), 0.03f, 26.dp, 1f, 11f, 0f, 50f),
    Drop(BlockShape.fromPattern("rain", 1, "####"), 0.15f, 14.dp, 0.2f, 17f, 4f, -90f),
    Drop(BlockShape.fromPattern("rain", 5, "###", ".#."), 0.27f, 18.dp, 0.45f, 14f, 7f, 120f),
    Drop(BlockShape.fromPattern("rain", 6, ".##", "##."), 0.41f, 12.dp, 0.15f, 19f, 1.5f, -60f),
    Drop(BlockShape.fromPattern("rain", 4, "#.", "#.", "##"), 0.50f, 22.dp, 0.8f, 12f, 9f, 80f),
    Drop(BlockShape.fromPattern("rain", 3, "#.", "##"), 0.61f, 14.dp, 0.25f, 16f, 3f, -140f),
    Drop(BlockShape.fromPattern("rain", 1, "#"), 0.70f, 20.dp, 0.6f, 10f, 5.5f, 200f),
    Drop(BlockShape.fromPattern("rain", 4, "###"), 0.79f, 13.dp, 0.2f, 18f, 10f, 90f),
    Drop(BlockShape.fromPattern("rain", 6, "##.", ".##"), 0.86f, 24.dp, 0.9f, 13f, 2f, -70f),
)

/**
 * The website's falling pieces: glossy pieces tumbling down at a few depths, nearer ones
 * bigger, brighter and faster. Decoration only.
 */
@Composable
fun FallingPieces(modifier: Modifier = Modifier) {
    val colors = BlokoraTheme.colors
    val reduceMotion = rememberReduceMotion()
    val time = rememberFrameSeconds(running = !reduceMotion)
    Canvas(modifier) {
        val t = time.value
        for (drop in Rain) {
            val cell = drop.cell.toPx()
            val w = drop.shape.width * cell
            val h = drop.shape.height * cell
            // Still pictures stagger the pieces down the screen; moving ones wait for their delay.
            val progress = if (reduceMotion) {
                (drop.delay / 10f + drop.x) % 1f
            } else {
                val elapsed = t - drop.delay
                if (elapsed < 0f) continue
                (elapsed / drop.duration) % 1f
            }
            val travel = size.height * 1.5f
            val y = -size.height * 0.25f + progress * travel - h / 2f
            val x = drop.x * size.width
            rotate(degrees = drop.spin * progress, pivot = Offset(x + w / 2f, y + h / 2f)) {
                drawShape(
                    shape = drop.shape,
                    color = colors.block(drop.shape.colorIndex),
                    topLeft = Offset(x, y),
                    cellSize = cell,
                    alpha = 0.25f + drop.depth * 0.6f,
                    glow = colors.glow * drop.depth,
                )
            }
        }
    }
}

/**
 * Text filled with the slowly drifting rainbow, as in the website's "Watch it clear." headline.
 * The gradient moves in the draw phase only.
 */
@Composable
fun RainbowText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    periodMillis: Int = 6000,
) {
    val shift = rememberInfiniteTransition(label = "rainbowText").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMillis, easing = LinearEasing), RepeatMode.Restart),
        label = "rainbowShift",
    )
    Text(
        text = text,
        style = style,
        color = Color.White,
        textAlign = textAlign,
        modifier = modifier
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                val span = size.width * 1.6f
                val start = -shift.value * span
                drawRect(
                    brush = Brush.linearGradient(
                        colors = Rainbow,
                        start = Offset(start, 0f),
                        end = Offset(start + span, size.height * 0.4f),
                        tileMode = TileMode.Repeated,
                    ),
                    blendMode = BlendMode.SrcIn,
                )
            },
    )
}
