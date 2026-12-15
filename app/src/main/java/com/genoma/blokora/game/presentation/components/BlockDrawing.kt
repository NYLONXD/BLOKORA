package com.genoma.blokora.game.presentation.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.presentation.theme.shade
import com.genoma.blokora.game.presentation.theme.tint

/** Gap between neighbouring cells, as a fraction of the cell size. */
const val CELL_GAP_FRACTION = 0.07f

/** Corner radius of a block, as a fraction of the block's size. */
private const val CORNER_FRACTION = 0.24f

/** Height of the darker bottom edge that gives blocks their depth. */
private const val BEVEL_FRACTION = 0.11f

/**
 * Draws one glossy block filling a cell of [cellSize] at [topLeft], as on the website: a dark
 * base, a bright face that fades from a light top-left to the full colour, a white highlight
 * streak, and (with [glow] > 0) a soft halo in the block's own colour. [scale] shrinks it
 * around its centre.
 */
fun DrawScope.drawBlock(
    color: Color,
    topLeft: Offset,
    cellSize: Float,
    alpha: Float = 1f,
    scale: Float = 1f,
    glow: Float = 0f,
) {
    if (alpha <= 0f || scale <= 0f) return
    val gap = cellSize * CELL_GAP_FRACTION
    val full = (cellSize - gap * 2) * scale
    val inset = (cellSize - full) / 2f
    val radius = full * CORNER_FRACTION

    translate(topLeft.x + inset, topLeft.y + inset) {
        if (glow > 0f) {
            // Two widening rings stand in for a blurred shadow, which a canvas can't draw cheaply.
            for ((spread, strength) in GlowRings) {
                val grow = full * spread
                drawRoundRect(
                    color = color,
                    topLeft = Offset(-grow, -grow),
                    size = Size(full + grow * 2, full + grow * 2),
                    cornerRadius = CornerRadius(radius + grow),
                    alpha = alpha * glow * strength,
                )
            }
        }
        drawRoundRect(color = color.shade(0.4f), size = Size(full, full), cornerRadius = CornerRadius(radius), alpha = alpha)
        drawRoundRect(
            brush = GlossCache.face(color, full),
            size = Size(full, full * (1f - BEVEL_FRACTION)),
            cornerRadius = CornerRadius(radius),
            alpha = alpha,
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(full * 0.15f, full * 0.11f),
            size = Size(full * 0.46f, full * 0.09f),
            cornerRadius = CornerRadius(full * 0.045f),
            alpha = alpha * 0.5f,
        )
    }
}

/** Spread (fraction of the block) and strength of each glow ring, outermost first. */
private val GlowRings = listOf(0.16f to 0.08f, 0.07f to 0.16f)

/**
 * The face gradient of each block colour and size, in the block's own coordinates. Blocks are
 * drawn many times a second while animating, so the gradients are made once and reused.
 */
private object GlossCache {
    private val brushes = HashMap<Long, Brush>()

    fun face(color: Color, size: Float): Brush {
        val key = (color.toArgb().toLong() shl 32) or size.toRawBits().toLong().and(0xFFFFFFFFL)
        return brushes.getOrPut(key) {
            // Cleared colours flash through many in-between shades: keep the cache small.
            if (brushes.size > 96) brushes.clear()
            Brush.linearGradient(
                0f to color.tint(0.38f),
                0.48f to color,
                1f to color.shade(0.06f),
                // The website's 160° CSS gradient: top-left towards bottom-right, mostly downward.
                start = Offset(size * 0.33f, 0f),
                end = Offset(size * 0.67f, size * (1f - BEVEL_FRACTION)),
            )
        }
    }
}

/** Draws an empty board cell: a faint tile with a fainter ring. */
fun DrawScope.drawEmptyCell(color: Color, topLeft: Offset, cellSize: Float, ring: Color = Color.Transparent) {
    val gap = cellSize * CELL_GAP_FRACTION
    val full = cellSize - gap * 2
    val origin = Offset(topLeft.x + gap, topLeft.y + gap)
    val radius = CornerRadius(full * CORNER_FRACTION)
    drawRoundRect(color = color, topLeft = origin, size = Size(full, full), cornerRadius = radius)
    if (ring.alpha > 0f) {
        val stroke = (cellSize * 0.02f).coerceAtLeast(1f)
        drawRoundRect(
            color = ring,
            topLeft = Offset(origin.x + stroke / 2, origin.y + stroke / 2),
            size = Size(full - stroke, full - stroke),
            cornerRadius = radius,
            style = Stroke(width = stroke),
        )
    }
}

/**
 * Draws a translucent ghost of a block, used for the placement preview: a tinted fill and,
 * when [outlined], a crisp inner ring in the same colour.
 */
fun DrawScope.drawGhostCell(color: Color, topLeft: Offset, cellSize: Float, alpha: Float, outlined: Boolean = false) {
    val gap = cellSize * CELL_GAP_FRACTION
    val full = cellSize - gap * 2
    val origin = Offset(topLeft.x + gap, topLeft.y + gap)
    val radius = CornerRadius(full * CORNER_FRACTION)
    drawRoundRect(color = color, topLeft = origin, size = Size(full, full), cornerRadius = radius, alpha = alpha)
    if (outlined) {
        val stroke = cellSize * 0.06f
        drawRoundRect(
            color = color,
            topLeft = Offset(origin.x + stroke / 2, origin.y + stroke / 2),
            size = Size(full - stroke, full - stroke),
            cornerRadius = radius,
            style = Stroke(width = stroke),
            alpha = 0.95f,
        )
    }
}

/** Draws a whole piece with its top-left corner at [topLeft]. */
fun DrawScope.drawShape(
    shape: BlockShape,
    color: Color,
    topLeft: Offset,
    cellSize: Float,
    alpha: Float = 1f,
    glow: Float = 0f,
) {
    for (cell in shape.cells) {
        drawBlock(
            color = color,
            topLeft = Offset(topLeft.x + cell.col * cellSize, topLeft.y + cell.row * cellSize),
            cellSize = cellSize,
            alpha = alpha,
            glow = glow,
        )
    }
}
