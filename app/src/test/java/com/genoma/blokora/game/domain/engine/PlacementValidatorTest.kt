package com.genoma.blokora.game.domain.engine

import com.genoma.blokora.game.domain.engine.TestShapes.dot
import com.genoma.blokora.game.domain.engine.TestShapes.i2
import com.genoma.blokora.game.domain.engine.TestShapes.i3
import com.genoma.blokora.game.domain.engine.TestShapes.l4
import com.genoma.blokora.game.domain.engine.TestShapes.o2
import com.genoma.blokora.game.domain.engine.TestShapes.o3
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.Position
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacementValidatorTest {

    private val empty = GameBoard.empty()

    @Test
    fun `piece fits on an empty board, including flush against every edge`() {
        assertEquals(PlacementCheck.VALID, PlacementValidator.check(empty, l4, Position(0, 0)))
        assertEquals(PlacementCheck.VALID, PlacementValidator.check(empty, l4, Position(5, 6)))
        assertTrue(PlacementValidator.canPlace(empty, o3, Position(5, 5)))
    }

    @Test
    fun `piece fits next to occupied cells without touching them`() {
        val board = GameBoard.fromRows(
            "##......",
            "##......",
            "........",
            "........",
            "........",
            "........",
            "........",
            "........"
        )

        assertTrue(PlacementValidator.canPlace(board, o2, Position(0, 2)))
        assertTrue(PlacementValidator.canPlace(board, o2, Position(2, 0)))
    }

    @Test
    fun `piece past the right or bottom edge is out of bounds`() {
        assertEquals(PlacementCheck.OUT_OF_BOUNDS, PlacementValidator.check(empty, i3, Position(0, 6)))
        assertEquals(PlacementCheck.OUT_OF_BOUNDS, PlacementValidator.check(empty, l4, Position(6, 0)))
        assertEquals(PlacementCheck.OUT_OF_BOUNDS, PlacementValidator.check(empty, o3, Position(6, 6)))
    }

    @Test
    fun `piece past the top or left edge is out of bounds`() {
        assertEquals(PlacementCheck.OUT_OF_BOUNDS, PlacementValidator.check(empty, dot, Position(-1, 0)))
        assertEquals(PlacementCheck.OUT_OF_BOUNDS, PlacementValidator.check(empty, dot, Position(0, -1)))
        assertEquals(PlacementCheck.OUT_OF_BOUNDS, PlacementValidator.check(empty, o2, Position(8, 8)))
    }

    @Test
    fun `piece covering an occupied cell overlaps`() {
        val board = GameBoard.empty().withCells(listOf(Position(3, 4)), colorIndex = 1)

        assertEquals(PlacementCheck.OVERLAP, PlacementValidator.check(board, i3, Position(3, 2)))
        assertEquals(PlacementCheck.OVERLAP, PlacementValidator.check(board, dot, Position(3, 4)))
        assertFalse(PlacementValidator.canPlace(board, o2, Position(2, 3)))
    }

    @Test
    fun `out of bounds is reported before overlap`() {
        val board = GameBoard.empty().withCells(listOf(Position(0, 7)), colorIndex = 1)

        assertEquals(PlacementCheck.OUT_OF_BOUNDS, PlacementValidator.check(board, i2, Position(0, 7)))
    }

    @Test
    fun `valid origins on an empty board cover every in-bounds position`() {
        assertEquals(64, PlacementValidator.validOrigins(empty, dot).size)
        assertEquals(8 * 6, PlacementValidator.validOrigins(empty, i3).size)
        assertEquals(6 * 6, PlacementValidator.validOrigins(empty, o3).size)
    }

    @Test
    fun `valid origins skip blocked positions`() {
        val board = TestBoards.onlyDotsFit()
        val expected = (0 until 8).flatMap { row ->
            (0 until 8).filter { col -> (row + col) % 3 == 0 }.map { col -> Position(row, col) }
        }

        assertEquals(expected, PlacementValidator.validOrigins(board, dot))
        assertTrue(PlacementValidator.validOrigins(board, i2).isEmpty())
    }

    @Test
    fun `fit search across several pieces`() {
        val board = TestBoards.onlyDotsFit()

        assertTrue(PlacementValidator.canPlaceAnywhere(board, dot))
        assertFalse(PlacementValidator.canPlaceAnywhere(board, i2))
        assertTrue(PlacementValidator.canPlaceAny(board, listOf(o3, i2, dot)))
        assertFalse(PlacementValidator.canPlaceAny(board, listOf(o3, i2)))
        assertFalse(PlacementValidator.canPlaceAny(board, emptyList()))
    }
}
