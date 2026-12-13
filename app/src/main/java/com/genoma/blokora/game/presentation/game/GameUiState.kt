package com.genoma.blokora.game.presentation.game

import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.GameState
import com.genoma.blokora.game.domain.model.Position

/** Everything the game screen draws. Immutable; the ViewModel emits a new copy per change. */
data class GameUiState(
    val isLoading: Boolean = true,
    val board: GameBoard = GameBoard.empty(),
    val tray: List<BlockShape?> = List(GameState.TRAY_SIZE) { null },
    /** Increases each time a new tray is dealt, so the tray can animate the new pieces in. */
    val trayGeneration: Int = 0,
    val score: Int = 0,
    /** Best score saved before this game. */
    val bestScore: Int = 0,
    val comboStreak: Int = 0,
    val soundEnabled: Boolean = true,
    val isPaused: Boolean = false,
    /** Slot currently being dragged, if any. */
    val draggingSlot: Int? = null,
    val preview: PlacementPreview? = null,
    val lastMove: MoveEvent? = null,
    val gameOver: GameOverSummary? = null,
) {
    /** Best score including the game in progress, as shown in the header. */
    val displayBest: Int get() = maxOf(bestScore, score)

    val isInteractive: Boolean get() = !isLoading && !isPaused && gameOver == null
}

/** Where the dragged piece would land. Only cells over the board are listed. */
data class PlacementPreview(
    val slot: Int,
    val origin: Position,
    val cells: List<Position>,
    val colorIndex: Int,
    val isValid: Boolean,
    /** Rows and columns this drop would complete (empty unless valid). */
    val completingRows: List<Int> = emptyList(),
    val completingCols: List<Int> = emptyList(),
)

data class ClearedCell(val position: Position, val colorIndex: Int)

/** One accepted move, described for the animations that follow it. */
data class MoveEvent(
    val id: Long,
    val placedCells: List<Position>,
    val colorIndex: Int,
    val clearedCells: List<ClearedCell>,
    val clearedRows: List<Int>,
    val clearedCols: List<Int>,
    val points: Int,
    val linesCleared: Int,
    val comboStreak: Int,
)

data class GameOverSummary(
    val score: Int,
    val previousBest: Int,
    val linesCleared: Int,
    val bestCombo: Int,
    val moves: Int,
) {
    val isNewBest: Boolean get() = score > previousBest
    val bestScore: Int get() = maxOf(score, previousBest)

    /** Points above the previous best; 0 when the best wasn't beaten. */
    val improvement: Int get() = (score - previousBest).coerceAtLeast(0)

    /** Points still needed to reach the best; 0 when it was beaten. */
    val shortfall: Int get() = (previousBest - score).coerceAtLeast(0)
}
