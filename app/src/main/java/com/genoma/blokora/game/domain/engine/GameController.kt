package com.genoma.blokora.game.domain.engine

import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.GameState
import com.genoma.blokora.game.domain.model.Position

/** Why a move was refused. The state is unchanged when a move is rejected. */
enum class RejectionReason { GAME_OVER, INVALID_SLOT, EMPTY_SLOT, OUT_OF_BOUNDS, OVERLAP }

/** Everything that happened in one accepted move; the UI uses it to drive animations. */
data class MoveResult(
    val previous: GameState,
    val state: GameState,
    val slot: Int,
    val shape: BlockShape,
    val origin: Position,
    /** Board cells the piece was written to. */
    val placedCells: List<Position>,
    /** The board after placing the piece but before clearing lines (holds the cleared colours). */
    val boardBeforeClear: GameBoard,
    val clearedLines: LineClear,
    val score: ScoreBreakdown,
    /** True when the tray was empty after this move and a new set of pieces was dealt. */
    val trayRefilled: Boolean,
) {
    val isGameOver: Boolean get() = state.isGameOver
}

sealed interface PlacementOutcome {
    data class Placed(val result: MoveResult) : PlacementOutcome
    data class Rejected(val reason: RejectionReason) : PlacementOutcome
}

/**
 * Runs the game rules. Stateless: every call takes a [GameState] and returns a new one,
 * so the same controller can serve any number of games and is trivial to test.
 *
 * A move runs in a fixed order: validate → place → find completed lines → clear them →
 * score → refill the tray if it is empty → check whether any remaining piece still fits.
 */
class GameController(
    private val trayGenerator: TrayGenerator,
    private val scoreManager: ScoreManager = ScoreManager(),
    private val boardSize: Int = GameBoard.DEFAULT_SIZE,
) {

    fun newGame(): GameState {
        val board = GameBoard.empty(boardSize)
        return GameState(board = board, tray = trayGenerator.nextTray(board))
    }

    /** Places the piece in tray [slot] with its top-left corner on [origin]. */
    fun place(state: GameState, slot: Int, origin: Position): PlacementOutcome {
        if (state.isGameOver) return rejected(RejectionReason.GAME_OVER)
        if (slot !in state.tray.indices) return rejected(RejectionReason.INVALID_SLOT)
        val shape = state.tray[slot] ?: return rejected(RejectionReason.EMPTY_SLOT)

        when (PlacementValidator.check(state.board, shape, origin)) {
            PlacementCheck.OUT_OF_BOUNDS -> return rejected(RejectionReason.OUT_OF_BOUNDS)
            PlacementCheck.OVERLAP -> return rejected(RejectionReason.OVERLAP)
            PlacementCheck.VALID -> Unit
        }

        val placedCells = shape.cellsAt(origin)
        val boardWithPiece = state.board.withCells(placedCells, shape.colorIndex)
        val lines = LineClearEngine.findCompletedLines(boardWithPiece)
        val clearedBoard = LineClearEngine.clear(boardWithPiece, lines)

        val combo = scoreManager.nextCombo(
            current = ComboState(state.comboStreak, state.movesSinceLastClear),
            linesCleared = lines.lineCount,
        )
        val score = scoreManager.score(
            cellsPlaced = placedCells.size,
            linesCleared = lines.lineCount,
            comboStreak = combo.streak,
        )

        val trayAfterMove = state.tray.toMutableList().also { it[slot] = null }
        val refill = trayAfterMove.all { it == null }
        val tray = if (refill) trayGenerator.nextTray(clearedBoard) else trayAfterMove

        val isGameOver = !PlacementValidator.canPlaceAny(clearedBoard, tray.filterNotNull())

        val next = state.copy(
            board = clearedBoard,
            tray = tray,
            score = state.score + score.total,
            comboStreak = combo.streak,
            movesSinceLastClear = combo.movesSinceLastClear,
            bestCombo = maxOf(state.bestCombo, combo.streak),
            linesCleared = state.linesCleared + lines.lineCount,
            moves = state.moves + 1,
            isGameOver = isGameOver,
        )

        return PlacementOutcome.Placed(
            MoveResult(
                previous = state,
                state = next,
                slot = slot,
                shape = shape,
                origin = origin,
                placedCells = placedCells,
                boardBeforeClear = boardWithPiece,
                clearedLines = lines,
                score = score,
                trayRefilled = refill,
            )
        )
    }

    /** True when none of the pieces left in the tray fit anywhere on the board. */
    fun isGameOver(state: GameState): Boolean =
        !PlacementValidator.canPlaceAny(state.board, state.remainingPieces)

    private fun rejected(reason: RejectionReason) = PlacementOutcome.Rejected(reason)
}
