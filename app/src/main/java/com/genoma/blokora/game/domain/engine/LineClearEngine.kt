package com.genoma.blokora.game.domain.engine

import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.Position

/** Rows and columns that are completely filled and will be cleared together. */
data class LineClear(val rows: List<Int>, val cols: List<Int>) {

    /** Number of cleared lines: a crossing row and column count as two. */
    val lineCount: Int get() = rows.size + cols.size

    val isEmpty: Boolean get() = rows.isEmpty() && cols.isEmpty()

    /** Distinct cells emptied by this clear; a crossing cell appears once. */
    fun cells(boardSize: Int): Set<Position> = buildSet {
        for (row in rows) for (col in 0 until boardSize) add(Position(row, col))
        for (col in cols) for (row in 0 until boardSize) add(Position(row, col))
    }

    companion object {
        val NONE = LineClear(emptyList(), emptyList())
    }
}

/**
 * Finds and clears completed lines.
 *
 * All full rows and columns are found on the board first, and only then cleared in one
 * pass. Clearing a row before checking the columns would break any column that crosses it,
 * so simultaneous row + column clears would be missed.
 */
object LineClearEngine {

    fun findCompletedLines(board: GameBoard): LineClear {
        val rows = (0 until board.size).filter(board::isRowFull)
        val cols = (0 until board.size).filter(board::isColumnFull)
        return if (rows.isEmpty() && cols.isEmpty()) LineClear.NONE else LineClear(rows, cols)
    }

    fun clear(board: GameBoard, lines: LineClear): GameBoard =
        board.withCleared(lines.rows, lines.cols)
}
