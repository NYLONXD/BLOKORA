package com.genoma.blokora.game.domain.model

/**
 * Everything needed to describe a game in progress. Immutable: the engine returns a new
 * state after every move.
 */
data class GameState(
    val board: GameBoard,
    /** Exactly [TRAY_SIZE] slots; a slot is `null` once its piece has been placed. */
    val tray: List<BlockShape?>,
    val score: Int = 0,
    /** Consecutive line-clearing moves; 0 when no combo is running. */
    val comboStreak: Int = 0,
    /** Moves since the last line clear, used to decide when a combo streak ends. */
    val movesSinceLastClear: Int = 0,
    /** Highest [comboStreak] reached in this game. */
    val bestCombo: Int = 0,
    /** Total lines (rows plus columns) cleared in this game. */
    val linesCleared: Int = 0,
    /** Pieces placed in this game. */
    val moves: Int = 0,
    val isGameOver: Boolean = false,
) {
    init {
        require(tray.size == TRAY_SIZE) { "The tray must have $TRAY_SIZE slots, got ${tray.size}" }
        require(score >= 0 && comboStreak >= 0 && movesSinceLastClear >= 0) { "Counters can't be negative" }
        require(bestCombo >= comboStreak) { "bestCombo ($bestCombo) is below the current streak ($comboStreak)" }
        require(linesCleared >= 0 && moves >= 0) { "Counters can't be negative" }
    }

    /** Pieces still waiting in the tray, in slot order. */
    val remainingPieces: List<BlockShape> get() = tray.filterNotNull()

    val isTrayEmpty: Boolean get() = tray.all { it == null }

    companion object {
        const val TRAY_SIZE = 3
    }
}
