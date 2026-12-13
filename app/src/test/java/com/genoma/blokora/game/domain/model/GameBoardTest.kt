package com.genoma.blokora.game.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GameBoardTest {

    @Test
    fun `empty board is 8 by 8 with no filled cells`() {
        val board = GameBoard.empty()

        assertEquals(8, board.size)
        assertEquals(0, board.filledCount)
        assertTrue(board.isCompletelyEmpty)
        for (row in 0 until 8) for (col in 0 until 8) assertTrue(board.isEmpty(row, col))
    }

    @Test
    fun `withCells returns a new board and leaves the original unchanged`() {
        val original = GameBoard.empty()

        val updated = original.withCells(listOf(Position(0, 0), Position(7, 7)), colorIndex = 3)

        assertTrue(original.isCompletelyEmpty)
        assertEquals(3, updated[0, 0])
        assertEquals(3, updated[Position(7, 7)])
        assertEquals(2, updated.filledCount)
    }

    @Test
    fun `withCells rejects positions outside the board`() {
        val board = GameBoard.empty()

        assertThrows(IllegalArgumentException::class.java) {
            board.withCells(listOf(Position(8, 0)), colorIndex = 1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            board.withCells(listOf(Position(0, -1)), colorIndex = 1)
        }
    }

    @Test
    fun `withCells rejects occupied and duplicate positions`() {
        val board = GameBoard.empty().withCells(listOf(Position(2, 2)), colorIndex = 1)

        assertThrows(IllegalArgumentException::class.java) {
            board.withCells(listOf(Position(2, 2)), colorIndex = 2)
        }
        assertThrows(IllegalArgumentException::class.java) {
            board.withCells(listOf(Position(3, 3), Position(3, 3)), colorIndex = 2)
        }
    }

    @Test
    fun `full rows and columns are detected`() {
        val board = GameBoard.fromRows(
            "########",
            "#.......",
            "#.......",
            "#.......",
            "#.......",
            "#.......",
            "#.......",
            "#......."
        )

        assertTrue(board.isRowFull(0))
        assertFalse(board.isRowFull(1))
        assertTrue(board.isColumnFull(0))
        assertFalse(board.isColumnFull(1))
    }

    @Test
    fun `withCleared empties a crossing row and column, each cell once`() {
        val board = GameBoard.fromRows(
            "########",
            "#2......",
            "#.......",
            "#.......",
            "#.......",
            "#.......",
            "#.......",
            "#......3"
        )

        val cleared = board.withCleared(rows = listOf(0), cols = listOf(0))

        assertEquals(
            GameBoard.fromRows(
                "........",
                ".2......",
                "........",
                "........",
                "........",
                "........",
                "........",
                ".......3"
            ),
            cleared
        )
        assertEquals(15, board.filledCount - cleared.filledCount)
    }

    @Test
    fun `withCleared with nothing to clear returns the same board`() {
        val board = GameBoard.empty().withCells(listOf(Position(1, 1)), colorIndex = 1)

        assertTrue(board === board.withCleared(emptyList(), emptyList()))
    }

    @Test
    fun `boards with the same cells are equal`() {
        val a = GameBoard.empty().withCells(listOf(Position(4, 4)), colorIndex = 2)
        val b = GameBoard.empty().withCells(listOf(Position(4, 4)), colorIndex = 2)
        val c = GameBoard.empty().withCells(listOf(Position(4, 4)), colorIndex = 5)

        assertEquals(a, b)
        assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, c)
    }

    @Test
    fun `cell array round trip restores the board and copies defensively`() {
        val board = GameBoard.fromRows(
            "1.......",
            ".2......",
            "..3.....",
            "...4....",
            "....5...",
            ".....6..",
            "........",
            "........"
        )

        val saved = board.toCellArray()
        val restored = GameBoard.fromCellArray(8, saved)
        saved[0] = 6

        assertEquals(board, restored)
        assertEquals(1, restored[0, 0])
    }

    @Test
    fun `reading outside the board fails loudly`() {
        val board = GameBoard.empty()

        assertFalse(board.isInside(-1, 0))
        assertFalse(board.isInside(0, 8))
        assertThrows(IllegalArgumentException::class.java) { board[8, 8] }
    }
}
