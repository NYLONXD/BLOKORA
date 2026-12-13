package com.genoma.blokora.game.domain.engine

import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.Position
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Where a dragged piece would land, and whether it may. */
data class SnapResult(val origin: Position, val isValid: Boolean)

/**
 * Turns a dragged piece's continuous position into a grid origin.
 *
 * The piece snaps to the nearest cell. If that spot is blocked but a valid spot is within
 * [magnetDistance] cells, the piece snaps there instead, which makes dropping next to
 * other blocks and against the board edges forgiving without ever jumping far.
 */
object PlacementSnapper {

    const val DEFAULT_MAGNET_DISTANCE = 0.75f

    /**
     * @param row the piece's top edge, in cells from the board's top edge (may be fractional or negative).
     * @param col the piece's left edge, in cells from the board's left edge.
     * @return `null` when no cell of the piece would be over the board at all.
     */
    fun resolve(
        board: GameBoard,
        shape: BlockShape,
        row: Float,
        col: Float,
        magnetDistance: Float = DEFAULT_MAGNET_DISTANCE,
    ): SnapResult? {
        val nearest = Position(row.roundToInt(), col.roundToInt())
        if (shape.cellsAt(nearest).none(board::isInside)) return null
        if (PlacementValidator.canPlace(board, shape, nearest)) return SnapResult(nearest, isValid = true)

        val rows = listOf(floor(row).toInt(), ceil(row).toInt()).distinct()
        val cols = listOf(floor(col).toInt(), ceil(col).toInt()).distinct()
        val magnet = rows.flatMap { r -> cols.map { c -> Position(r, c) } }
            .filter { PlacementValidator.canPlace(board, shape, it) }
            .map { it to hypot(it.row - row, it.col - col) }
            .filter { (_, distance) -> distance <= magnetDistance }
            .minByOrNull { (_, distance) -> distance }
            ?.first

        return if (magnet != null) SnapResult(magnet, isValid = true) else SnapResult(nearest, isValid = false)
    }
}
