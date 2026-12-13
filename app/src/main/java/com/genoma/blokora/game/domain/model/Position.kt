package com.genoma.blokora.game.domain.model

/** A cell coordinate: [row] counts down from the top, [col] counts right from the left. */
data class Position(val row: Int, val col: Int) {
    operator fun plus(offset: Position): Position = Position(row + offset.row, col + offset.col)
}
