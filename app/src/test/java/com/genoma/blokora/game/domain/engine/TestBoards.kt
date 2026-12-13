package com.genoma.blokora.game.domain.engine

import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.domain.model.GameBoard

/** Shapes and boards shared by the engine tests. */
internal object TestShapes {
    val dot = BlockShape.fromPattern("dot", 1, "#")
    val i2 = BlockShape.fromPattern("i2", 1, "##")
    val i3 = BlockShape.fromPattern("i3", 1, "###")
    val i3v = BlockShape.fromPattern("i3v", 1, "#", "#", "#")
    val o2 = BlockShape.fromPattern("o2", 2, "##", "##")
    val o3 = BlockShape.fromPattern("o3", 2, "###", "###", "###")
    val l4 = BlockShape.fromPattern("l4", 4, "#.", "#.", "##")
}

internal object TestBoards {
    /**
     * Full except the cells where (row + col) is a multiple of 3. No two empty cells touch,
     * so only single dots fit, and every row and column keeps at least two gaps.
     */
    fun onlyDotsFit(): GameBoard = GameBoard.fromRows(
        *Array(8) { row -> String(CharArray(8) { col -> if ((row + col) % 3 == 0) '.' else '#' }) }
    )
}
