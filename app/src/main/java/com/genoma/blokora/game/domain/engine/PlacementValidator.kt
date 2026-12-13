package com.genoma.blokora.game.domain.engine

import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.Position

/** Why a placement is or isn't allowed. */
enum class PlacementCheck {
    VALID,

    /** At least one cell of the piece would fall outside the board. */
    OUT_OF_BOUNDS,

    /** Every cell is on the board, but at least one is already occupied. */
    OVERLAP,
}

/** Placement rules: a piece fits when every one of its cells lands on an empty board cell. */
object PlacementValidator {

    fun check(board: GameBoard, shape: BlockShape, origin: Position): PlacementCheck {
        val cells = shape.cellsAt(origin)
        if (cells.any { !board.isInside(it) }) return PlacementCheck.OUT_OF_BOUNDS
        if (cells.any { !board.isEmpty(it) }) return PlacementCheck.OVERLAP
        return PlacementCheck.VALID
    }

    fun canPlace(board: GameBoard, shape: BlockShape, origin: Position): Boolean =
        check(board, shape, origin) == PlacementCheck.VALID

    /** Every top-left origin where [shape] fits, in row-major order. */
    fun validOrigins(board: GameBoard, shape: BlockShape): List<Position> = buildList {
        for (row in 0..board.size - shape.height) {
            for (col in 0..board.size - shape.width) {
                val origin = Position(row, col)
                if (canPlace(board, shape, origin)) add(origin)
            }
        }
    }

    fun canPlaceAnywhere(board: GameBoard, shape: BlockShape): Boolean {
        for (row in 0..board.size - shape.height) {
            for (col in 0..board.size - shape.width) {
                if (canPlace(board, shape, Position(row, col))) return true
            }
        }
        return false
    }

    /** True when at least one of [shapes] fits somewhere; false for an empty list. */
    fun canPlaceAny(board: GameBoard, shapes: Collection<BlockShape>): Boolean =
        shapes.any { canPlaceAnywhere(board, it) }
}
