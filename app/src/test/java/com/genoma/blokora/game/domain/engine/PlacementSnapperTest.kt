package com.genoma.blokora.game.domain.engine

import com.genoma.blokora.game.domain.engine.TestShapes.i3
import com.genoma.blokora.game.domain.engine.TestShapes.o2
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.Position
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlacementSnapperTest {

    private val empty = GameBoard.empty()

    @Test
    fun `snaps to the nearest cell`() {
        assertEquals(SnapResult(Position(2, 3), true), PlacementSnapper.resolve(empty, o2, 2.3f, 2.6f))
        assertEquals(SnapResult(Position(3, 3), true), PlacementSnapper.resolve(empty, o2, 2.5f, 3.4f))
    }

    @Test
    fun `slightly past an edge is pulled back onto the board`() {
        assertEquals(SnapResult(Position(0, 5), true), PlacementSnapper.resolve(empty, i3, -0.4f, 5.45f))
        assertEquals(SnapResult(Position(6, 6), true), PlacementSnapper.resolve(empty, o2, 6.4f, 6.6f))
    }

    @Test
    fun `nearest blocked spot falls back to a valid neighbour within reach`() {
        val board = GameBoard.empty().withCells(listOf(Position(4, 3)), 1)

        // Nearest origin (3, 3) would cover (4, 3); (3, 4) is free and 0.63 cells away.
        assertEquals(SnapResult(Position(3, 4), true), PlacementSnapper.resolve(board, o2, 3.3f, 3.45f))
    }

    @Test
    fun `no valid spot nearby reports the nearest spot as invalid`() {
        val board = GameBoard.empty().withCells(listOf(Position(3, 3)), 1)

        assertEquals(SnapResult(Position(3, 3), false), PlacementSnapper.resolve(board, o2, 3f, 3f))
    }

    @Test
    fun `a valid spot too far away is not used`() {
        val board = GameBoard.empty().withCells(listOf(Position(3, 4)), 1)

        assertEquals(
            SnapResult(Position(3, 3), false),
            PlacementSnapper.resolve(board, o2, 3.45f, 3.45f, magnetDistance = 0.3f),
        )
    }

    @Test
    fun `piece entirely off the board has no snap`() {
        assertNull(PlacementSnapper.resolve(empty, o2, -3f, 2f))
        assertNull(PlacementSnapper.resolve(empty, o2, 2f, 9f))
    }

    @Test
    fun `piece hanging off the board far enough is invalid, not dropped`() {
        assertEquals(SnapResult(Position(-1, 7), false), PlacementSnapper.resolve(empty, o2, -1f, 7f))
    }
}
