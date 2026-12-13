package com.genoma.blokora.game.domain.engine

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Every number that shapes scoring, kept in one place so the game can be rebalanced
 * without touching the engine.
 *
 * With the defaults, one move scores:
 * - 1 point per placed cell;
 * - 10 points per cleared line, plus a multi-line bonus of 10 × (pairs of lines cleared
 *   together): 1 line = 10, 2 = 30, 3 = 60, 4 = 100;
 * - line points multiplied by the combo multiplier: ×1 for the first clearing move,
 *   then +0.5 for each further consecutive clearing move, capped at ×4.
 */
data class ScoringConfig(
    val pointsPerCell: Int = 1,
    val pointsPerLine: Int = 10,
    /** Added once for every pair of lines cleared by the same move. */
    val multiLineBonus: Int = 10,
    /** Multiplier gained by each consecutive clearing move after the first. */
    val comboStep: Double = 0.5,
    val maxComboMultiplier: Double = 4.0,
    /**
     * Moves that clear nothing allowed before a combo streak ends. 0 means the streak
     * ends on the first move that clears nothing.
     */
    val comboGraceMoves: Int = 0,
) {
    init {
        require(pointsPerCell >= 0 && pointsPerLine >= 0 && multiLineBonus >= 0) { "Points can't be negative" }
        require(comboStep >= 0.0 && maxComboMultiplier >= 1.0) { "Invalid combo multiplier settings" }
        require(comboGraceMoves >= 0) { "Grace moves can't be negative" }
    }
}

/** Combo counters after a move. */
data class ComboState(val streak: Int, val movesSinceLastClear: Int)

/** How the points of one move were earned. */
data class ScoreBreakdown(
    val placementPoints: Int,
    val linePoints: Int,
    val multiLineBonus: Int,
    val comboMultiplier: Double,
) {
    /** Line points after the combo multiplier, rounded to whole points. */
    val clearPoints: Int get() = ((linePoints + multiLineBonus) * comboMultiplier).roundToInt()

    val total: Int get() = placementPoints + clearPoints
}

class ScoreManager(val config: ScoringConfig = ScoringConfig()) {

    /** Updates the combo counters for a move that cleared [linesCleared] lines. */
    fun nextCombo(current: ComboState, linesCleared: Int): ComboState {
        if (linesCleared > 0) return ComboState(streak = current.streak + 1, movesSinceLastClear = 0)
        val idleMoves = current.movesSinceLastClear + 1
        val streak = if (idleMoves > config.comboGraceMoves) 0 else current.streak
        return ComboState(streak = streak, movesSinceLastClear = idleMoves)
    }

    /** Multiplier applied to line points while a combo streak of [streak] is running. */
    fun comboMultiplier(streak: Int): Double {
        if (streak <= 1) return 1.0
        return min(config.maxComboMultiplier, 1.0 + config.comboStep * (streak - 1))
    }

    /**
     * Scores one move.
     *
     * @param cellsPlaced cells of the placed piece.
     * @param linesCleared rows plus columns cleared by this move.
     * @param comboStreak the streak *including* this move (from [nextCombo]).
     */
    fun score(cellsPlaced: Int, linesCleared: Int, comboStreak: Int): ScoreBreakdown {
        require(cellsPlaced >= 0 && linesCleared >= 0 && comboStreak >= 0) { "Counts can't be negative" }
        val pairs = linesCleared * (linesCleared - 1) / 2
        return ScoreBreakdown(
            placementPoints = cellsPlaced * config.pointsPerCell,
            linePoints = linesCleared * config.pointsPerLine,
            multiLineBonus = pairs * config.multiLineBonus,
            comboMultiplier = if (linesCleared > 0) comboMultiplier(comboStreak) else 1.0,
        )
    }
}
