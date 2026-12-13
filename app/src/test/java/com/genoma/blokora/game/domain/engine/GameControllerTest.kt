package com.genoma.blokora.game.domain.engine

import com.genoma.blokora.game.domain.engine.TestShapes.dot
import com.genoma.blokora.game.domain.engine.TestShapes.i2
import com.genoma.blokora.game.domain.engine.TestShapes.i3
import com.genoma.blokora.game.domain.engine.TestShapes.i3v
import com.genoma.blokora.game.domain.engine.TestShapes.l4
import com.genoma.blokora.game.domain.engine.TestShapes.o3
import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.GameState
import com.genoma.blokora.game.domain.model.Position
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameControllerTest {

    /** Deals the same tray every time, so tests know exactly which pieces arrive. */
    private fun fixedTray(vararg shapes: BlockShape) = TrayGenerator { shapes.toList() }

    private val controller = GameController(fixedTray(i3, i3v, l4))

    private fun state(board: GameBoard, vararg tray: BlockShape?) = GameState(board = board, tray = tray.toList())

    private fun placed(outcome: PlacementOutcome): MoveResult {
        assertTrue("Expected a placement, got $outcome", outcome is PlacementOutcome.Placed)
        return (outcome as PlacementOutcome.Placed).result
    }

    @Test
    fun `new game starts empty with a full tray`() {
        val game = controller.newGame()

        assertTrue(game.board.isCompletelyEmpty)
        assertEquals(listOf(i3, i3v, l4), game.tray)
        assertEquals(0, game.score)
        assertFalse(game.isGameOver)
    }

    @Test
    fun `valid placement fills the cells, empties the slot and scores the cells`() {
        val game = controller.newGame()

        val result = placed(controller.place(game, slot = 2, origin = Position(4, 3)))

        assertEquals(listOf(Position(4, 3), Position(5, 3), Position(6, 3), Position(6, 4)), result.placedCells)
        result.placedCells.forEach { assertEquals(l4.colorIndex, result.state.board[it]) }
        assertEquals(listOf(i3, i3v, null), result.state.tray)
        assertEquals(4, result.state.score)
        assertEquals(1, result.state.moves)
        assertTrue(result.clearedLines.isEmpty)
        assertFalse(result.trayRefilled)
    }

    @Test
    fun `invalid moves are rejected and change nothing`() {
        val board = GameBoard.empty().withCells(listOf(Position(0, 0)), 1)
        val game = state(board, i3, null, dot)

        assertEquals(PlacementOutcome.Rejected(RejectionReason.OUT_OF_BOUNDS), controller.place(game, 0, Position(0, 6)))
        assertEquals(PlacementOutcome.Rejected(RejectionReason.OVERLAP), controller.place(game, 2, Position(0, 0)))
        assertEquals(PlacementOutcome.Rejected(RejectionReason.EMPTY_SLOT), controller.place(game, 1, Position(3, 3)))
        assertEquals(PlacementOutcome.Rejected(RejectionReason.INVALID_SLOT), controller.place(game, 3, Position(3, 3)))
        assertEquals(
            PlacementOutcome.Rejected(RejectionReason.GAME_OVER),
            controller.place(game.copy(isGameOver = true), 0, Position(3, 3)),
        )
    }

    @Test
    fun `completing a row clears it and scores the line`() {
        val board = GameBoard.fromRows(
            "#######.",
            "........",
            "........",
            "........",
            "........",
            "........",
            "........",
            "........"
        )

        val result = placed(controller.place(state(board, dot, i3, i3), slot = 0, origin = Position(0, 7)))

        assertEquals(listOf(0), result.clearedLines.rows)
        assertTrue(result.state.board.isCompletelyEmpty)
        assertEquals(1, result.boardBeforeClear[0, 7])
        assertEquals(1 + 10, result.state.score)
        assertEquals(1, result.state.linesCleared)
    }

    @Test
    fun `completing a column clears it`() {
        val board = GameBoard.fromRows(
            "....#...",
            "....#...",
            "....#...",
            "....#...",
            "....#...",
            "........",
            "........",
            "........"
        )

        val result = placed(controller.place(state(board, i3v, i3, i3), slot = 0, origin = Position(5, 4)))

        assertEquals(listOf(4), result.clearedLines.cols)
        assertTrue(result.state.board.isCompletelyEmpty)
        assertEquals(3 + 10, result.state.score)
    }

    @Test
    fun `one piece completing a row and a column clears both and scores two lines`() {
        val board = GameBoard.fromRows(
            ".#######",
            "#.......",
            "#.......",
            "#.......",
            "#.......",
            "#.......",
            "#....3..",
            "#......."
        )

        val result = placed(controller.place(state(board, dot, i3, i3), slot = 0, origin = Position(0, 0)))

        assertEquals(listOf(0), result.clearedLines.rows)
        assertEquals(listOf(0), result.clearedLines.cols)
        assertEquals(GameBoard.empty().withCells(listOf(Position(6, 5)), 3), result.state.board)
        assertEquals(2, result.state.linesCleared)
        assertEquals(1 + 30, result.state.score) // 2 lines = 20 + 10 multi-line bonus
    }

    @Test
    fun `consecutive clearing moves build a combo and an idle move ends it`() {
        val board = GameBoard.fromRows(
            "#######.",
            "#######.",
            "........",
            "........",
            "........",
            "........",
            "........",
            "........"
        )
        var game = state(board, dot, dot, i2)

        val first = placed(controller.place(game, 0, Position(0, 7)))
        game = first.state
        assertEquals(1, game.comboStreak)
        assertEquals(11, first.score.total)

        val second = placed(controller.place(game, 1, Position(1, 7)))
        game = second.state
        assertEquals(2, game.comboStreak)
        assertEquals(1.5, second.score.comboMultiplier, 1e-9)
        assertEquals(1 + 15, second.score.total)

        val third = placed(controller.place(game, 2, Position(5, 0)))
        assertEquals(0, third.state.comboStreak)
        assertEquals(2, third.state.bestCombo)
        assertEquals(11 + 16 + 2, third.state.score)
    }

    @Test
    fun `using the last piece deals a new tray`() {
        val game = state(GameBoard.empty(), null, null, dot)

        val result = placed(controller.place(game, 2, Position(0, 0)))

        assertTrue(result.trayRefilled)
        assertEquals(listOf(i3, i3v, l4), result.state.tray)
    }

    @Test
    fun `game ends when the remaining pieces no longer fit`() {
        val board = TestBoards.onlyDotsFit()

        val result = placed(controller.place(state(board, dot, i2, null), slot = 0, origin = Position(0, 0)))

        assertTrue(result.isGameOver)
        assertNull(result.state.tray[0])
    }

    @Test
    fun `game continues while a remaining piece still fits`() {
        val board = TestBoards.onlyDotsFit()

        val result = placed(controller.place(state(board, dot, dot, i2), slot = 0, origin = Position(0, 0)))

        assertFalse(result.isGameOver)
        assertFalse(controller.isGameOver(result.state))
    }

    @Test
    fun `game ends when a freshly dealt tray cannot fit`() {
        val dealsBigSquares = GameController(fixedTray(o3, o3, o3))
        val board = TestBoards.onlyDotsFit()

        val result = placed(dealsBigSquares.place(state(board, dot, null, null), slot = 0, origin = Position(0, 0)))

        assertTrue(result.trayRefilled)
        assertTrue(result.isGameOver)
    }

    @Test
    fun `simulated games keep every rule consistent from start to game over`() {
        repeat(25) { seed ->
            val real = GameController(BlockGenerator(random = kotlin.random.Random(seed)))
            var game = real.newGame()
            var moves = 0

            while (!game.isGameOver && moves < 1_000) {
                // A simple player: the first piece that fits, at its first valid spot.
                val (slot, origin) = game.tray.withIndex().firstNotNullOfOrNull { (i, shape) ->
                    shape?.let { PlacementValidator.validOrigins(game.board, it).firstOrNull()?.let { o -> i to o } }
                } ?: throw AssertionError("seed $seed: no piece fits but the game is not over\n${game.board}")

                val result = placed(real.place(game, slot, origin))
                val next = result.state
                assertEquals(game.score + result.score.total, next.score)
                assertEquals(game.linesCleared + result.clearedLines.lineCount, next.linesCleared)
                assertTrue((0 until 8).none { next.board.isRowFull(it) || next.board.isColumnFull(it) })
                assertEquals(
                    game.board.filledCount + result.placedCells.size - result.clearedLines.cells(8).size,
                    next.board.filledCount,
                )
                game = next
                moves++
            }

            assertEquals(moves, game.moves)
            if (game.isGameOver) assertFalse(PlacementValidator.canPlaceAny(game.board, game.remainingPieces))
        }
    }
}
