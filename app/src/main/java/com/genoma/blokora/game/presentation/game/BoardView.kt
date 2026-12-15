package com.genoma.blokora.game.presentation.game

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.genoma.blokora.game.R
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.presentation.components.drawBlock
import com.genoma.blokora.game.presentation.components.drawEmptyCell
import com.genoma.blokora.game.presentation.components.drawGhostCell
import com.genoma.blokora.game.presentation.theme.BlokoraColors
import com.genoma.blokora.game.presentation.theme.BlokoraTheme

/** Padding between the board's edge and its grid, as a fraction of the board width. */
const val BOARD_PADDING_FRACTION = 0.025f

/**
 * Where the board's grid sits on screen, in root coordinates. Written on layout and read
 * by the drag gesture to turn a finger position into board cells.
 */
class BoardGeometry {
    var gridOrigin: Offset = Offset.Zero
        internal set
    var cellSize: Float = 0f
        internal set

    val isMeasured: Boolean get() = cellSize > 0f

    /** Fractional board row at a root-coordinate y. */
    fun rowAt(y: Float): Float = (y - gridOrigin.y) / cellSize

    /** Fractional board column at a root-coordinate x. */
    fun colAt(x: Float): Float = (x - gridOrigin.x) / cellSize
}

/**
 * The 8×8 board, drawn on a single canvas: background, empty cells, placed blocks, and the
 * drag preview. Cells in lines the preview would complete take the dragged piece's colour,
 * so the player can see what will clear before letting go.
 */
@Composable
fun BoardView(
    board: GameBoard,
    preview: PlacementPreview?,
    geometry: BoardGeometry,
    modifier: Modifier = Modifier,
    overlay: BoardOverlay = BoardOverlay.None,
) {
    val colors = BlokoraTheme.colors
    val description = stringResource(R.string.board_description, board.filledCount)
    Canvas(
        modifier = modifier
            .semantics { contentDescription = description }
            .onGloballyPositioned { coordinates ->
                val padding = coordinates.size.width * BOARD_PADDING_FRACTION
                geometry.gridOrigin = coordinates.positionInRoot() + Offset(padding, padding)
                geometry.cellSize = (coordinates.size.width - padding * 2) / board.size
            },
    ) {
        val padding = size.width * BOARD_PADDING_FRACTION
        val cell = (size.width - padding * 2) / board.size
        val corner = CornerRadius(size.width * 0.045f)
        drawRoundRect(colors.boardBackground, cornerRadius = corner)
        val ring = 1.dp.toPx()
        drawRoundRect(
            color = colors.outline,
            topLeft = Offset(ring / 2, ring / 2),
            size = Size(size.width - ring, size.height - ring),
            cornerRadius = corner,
            style = Stroke(ring),
        )

        val highlightColor = preview?.takeIf { it.isValid }?.let { colors.block(it.colorIndex) }
        val rows = preview?.completingRows.orEmpty()
        val cols = preview?.completingCols.orEmpty()

        for (row in 0 until board.size) {
            for (col in 0 until board.size) {
                val topLeft = Offset(padding + col * cell, padding + row * cell)
                val value = board[row, col]
                if (value == GameBoard.EMPTY || overlay.hidesCell(row, col)) {
                    drawEmptyCell(colors.cellEmpty, topLeft, cell, colors.cellRing)
                    continue
                }
                val inCompletingLine = highlightColor != null && (row in rows || col in cols)
                drawBlock(if (inCompletingLine) highlightColor!! else colors.block(value), topLeft, cell, glow = colors.glow)
            }
        }

        if (preview != null) {
            val ghostColor = if (preview.isValid) colors.block(preview.colorIndex) else colors.invalid
            for (position in preview.cells) {
                val topLeft = Offset(padding + position.col * cell, padding + position.row * cell)
                if (preview.isValid) {
                    drawGhostCell(ghostColor, topLeft, cell, alpha = 0.35f, outlined = true)
                } else {
                    drawGhostCell(ghostColor, topLeft, cell, alpha = 0.2f, outlined = true)
                }
            }
        }

        with(overlay) { drawOver(board, colors, padding, cell) }
    }
}

/**
 * Extra drawing on top of the board (animations). Kept separate so the board itself stays a
 * plain function of the game state.
 */
interface BoardOverlay {
    /** True to draw the cell as empty (e.g. while a placement animation draws it instead). */
    fun hidesCell(row: Int, col: Int): Boolean = false

    fun DrawScope.drawOver(board: GameBoard, colors: BlokoraColors, padding: Float, cell: Float) = Unit

    object None : BoardOverlay
}
