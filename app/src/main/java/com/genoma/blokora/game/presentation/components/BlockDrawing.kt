package com.genoma.blokora.game.presentation.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.presentation.theme.shade
import com.genoma.blokora.game.presentation.theme.tint

/** Gap between neighbouring cells, as a fraction of the cell size. */
const val CELL_GAP_FRACTION = 0.07f

/** Corner radius of a block, as a fraction of the cell size. */
private const val CORNER_FRACTION = 0.2f

/** Height of the darker bottom edge that gives blocks their depth. */
private const val BEVEL_FRACTION = 0.09f

/**
 * Draws one solid block filling a cell of [cellSize] at [topLeft]: a rounded tile with a
 * slightly darker bottom edge and a faint top sheen. [scale] shrinks it around its centre.
 */
fun DrawScope.drawBlock(
    color: Color,
    topLeft: Offset,
    cellSize: Float,
    alpha: Float = 1f,
    scale: Float = 1f,
) {
    if (alpha <= 0f || scale <= 0f) return
    val gap = cellSize * CELL_GAP_FRACTION
    val full = (cellSize - gap * 2) * scale
    val inset = (cellSize - full) / 2f
    val origin = Offset(topLeft.x + inset, topLeft.y + inset)
    val radius = CornerRadius(full * CORNER_FRACTION)
    val bevel = full * BEVEL_FRACTION

    drawRoundRect(color = color.shade(0.22f), topLeft = origin, size = Size(full, full), cornerRadius = radius, alpha = alpha)
    drawRoundRect(color = color, topLeft = origin, size = Size(full, full - bevel), cornerRadius = radius, alpha = alpha)
    drawRoundRect(
        color = color.tint(0.35f),
        topLeft = Offset(origin.x + full * 0.18f, origin.y + full * 0.1f),
        size = Size(full * 0.64f, full * 0.08f),
        cornerRadius = CornerRadius(full * 0.04f),
        alpha = alpha * 0.32f,
    )
}

/** Draws an empty board cell. */
fun DrawScope.drawEmptyCell(color: Color, topLeft: Offset, cellSize: Float) {
    val gap = cellSize * CELL_GAP_FRACTION
    val full = cellSize - gap * 2
    drawRoundRect(
        color = color,
        topLeft = Offset(topLeft.x + gap, topLeft.y + gap),
        size = Size(full, full),
        cornerRadius = CornerRadius(full * CORNER_FRACTION),
    )
}

/** Draws a translucent ghost of a block, used for the placement preview. */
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
            alpha = 0.9f,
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
) {
    for (cell in shape.cells) {
        drawBlock(
            color = color,
            topLeft = Offset(topLeft.x + cell.col * cellSize, topLeft.y + cell.row * cellSize),
            cellSize = cellSize,
            alpha = alpha,
        )
    }
}
