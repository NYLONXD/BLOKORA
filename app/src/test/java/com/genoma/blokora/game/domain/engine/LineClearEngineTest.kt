package com.genoma.blokora.game.domain.engine

import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.Position
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LineClearEngineTest {

    @Test
    fun `nothing to clear on a board without full lines`() {
        val board = GameBoard.fromRows(
            "#######.",
            "#.......",
            "#.......",
            "#.......",
            "#.......",
            "#.......",
            "#.......",
            "........"
        )

        val lines = LineClearEngine.findCompletedLines(board)

        assertTrue(lines.isEmpty)
        assertEquals(board, LineClearEngine.clear(board, lines))
    }

    @Test
    fun `full row is cleared and other cells stay`() {
        val board = GameBoard.fromRows(
            "........",
            "........",
            "........",
            "12345612",
            "...3....",
            "........",
            "........",
            "........"
        )

        val lines = LineClearEngine.findCompletedLines(board)
        val cleared = LineClearEngine.clear(board, lines)

        assertEquals(listOf(3), lines.rows)
        assertTrue(lines.cols.isEmpty())
        assertEquals(1, cleared.filledCount)
        assertEquals(3, cleared[4, 3])
    }

    @Test
    fun `full column is cleared`() {
        val board = GameBoard.fromRows(
            ".....2..",
            ".....2..",
            ".....2..",
            ".....2..",
            ".....2#.",
            ".....2..",
            ".....2..",
            ".....2.."
        )

        val lines = LineClearEngine.findCompletedLines(board)
        val cleared = LineClearEngine.clear(board, lines)

        assertTrue(lines.rows.isEmpty())
        assertEquals(listOf(5), lines.cols)
        assertEquals(GameBoard.empty().withCells(listOf(Position(4, 6)), 1), cleared)
    }

    @Test
    fun `crossing row and column are both cleared and their shared cell counts once`() {
        val board = GameBoard.fromRows(
            "..#.....",
            "..#.....",
            "########",
            "..#.....",
            "..#.....",
            "..#.....",
            "..#..#..",
            "..#....."
        )

        val lines = LineClearEngine.findCompletedLines(board)
        val cleared = LineClearEngine.clear(board, lines)

        assertEquals(listOf(2), lines.rows)
        assertEquals(listOf(2), lines.cols)
        assertEquals(2, lines.lineCount)
        assertEquals(15, lines.cells(8).size)
        assertEquals(GameBoard.empty().withCells(listOf(Position(6, 5)), 1), cleared)
    }

    @Test
    fun `several rows and columns clear in the same move`() {
        val board = GameBoard.fromRows(
            "########",
            "########",
            "##......",
            "##......",
            "##......",
            "##......",
            "##......",
            "##......"
        )

        val lines = LineClearEngine.findCompletedLines(board)

        assertEquals(listOf(0, 1), lines.rows)
        assertEquals(listOf(0, 1), lines.cols)
        assertEquals(4, lines.lineCount)
        assertTrue(LineClearEngine.clear(board, lines).isCompletelyEmpty)
    }

    @Test
    fun `completely full board clears every line`() {
        val board = GameBoard.fromRows(*Array(8) { "########" })

        val lines = LineClearEngine.findCompletedLines(board)

        assertEquals(16, lines.lineCount)
        assertTrue(LineClearEngine.clear(board, lines).isCompletelyEmpty)
    }
}
