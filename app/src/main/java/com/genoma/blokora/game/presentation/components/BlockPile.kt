package com.genoma.blokora.game.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import com.genoma.blokora.game.presentation.theme.BlokoraTheme

/** Time between one row of the pile landing and the next. */
private const val ROW_STAGGER_MS = 110f

/** How long each block takes to fall into place. */
private const val FALL_MS = 520f

/**
 * A little pile of glossy blocks that drops into place, bottom row first, like the website's
 * block piles. [rows] are strings of colour digits (1–6), '.' for a gap. Decoration only.
 */
@Composable
fun BlockPile(rows: List<String>, cell: Dp, modifier: Modifier = Modifier, startDelayMs: Int = 0) {
    val colors = BlokoraTheme.colors
    val height = rows.size
    val width = rows.maxOf { it.length }
    val total = ROW_STAGGER_MS * height + FALL_MS + 80f
    val reduceMotion = rememberReduceMotion()
    val clock = remember { Animatable(if (reduceMotion) total else 0f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) clock.animateTo(total, tween(total.toInt(), delayMillis = startDelayMs, easing = LinearEasing))
    }
    Canvas(modifier.size(cell * width, cell * height)) {
        val c = size.width / width
        for ((r, row) in rows.withIndex()) {
            for ((col, ch) in row.withIndex()) {
                val colorIndex = ch.digitToIntOrNull() ?: continue
                // Bottom row first; columns jitter a little so the pile doesn't land as a slab.
                val delay = (height - 1 - r) * ROW_STAGGER_MS + ((col * 37) % 7) * 12f
                val local = ((clock.value - delay) / FALL_MS).coerceIn(0f, 1f)
                if (local <= 0f) continue
                val fall = (1f - EaseOutBack.transform(local)) * -c * (3f + r * 0.4f)
                drawBlock(
                    color = colors.block(colorIndex),
                    topLeft = Offset(col * c, r * c + fall),
                    cellSize = c,
                    alpha = (local * 3f).coerceAtMost(1f),
                    glow = colors.glow,
                )
            }
        }
    }
}
