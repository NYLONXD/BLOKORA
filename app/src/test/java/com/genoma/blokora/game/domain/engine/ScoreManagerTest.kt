package com.genoma.blokora.game.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class ScoreManagerTest {

    private val scores = ScoreManager()

    @Test
    fun `placing without clearing scores one point per cell`() {
        val score = scores.score(cellsPlaced = 4, linesCleared = 0, comboStreak = 0)

        assertEquals(4, score.total)
        assertEquals(0, score.clearPoints)
    }

    @Test
    fun `one line scores ten plus the placed cells`() {
        assertEquals(13, scores.score(cellsPlaced = 3, linesCleared = 1, comboStreak = 1).total)
    }

    @Test
    fun `clearing lines together earns a growing multi-line bonus`() {
        assertEquals(10, scores.score(0, linesCleared = 1, comboStreak = 1).clearPoints)
        assertEquals(30, scores.score(0, linesCleared = 2, comboStreak = 1).clearPoints)
        assertEquals(60, scores.score(0, linesCleared = 3, comboStreak = 1).clearPoints)
        assertEquals(100, scores.score(0, linesCleared = 4, comboStreak = 1).clearPoints)
    }

    @Test
    fun `combo multiplier grows by half per consecutive clear and is capped`() {
        assertEquals(1.0, scores.comboMultiplier(0), 1e-9)
        assertEquals(1.0, scores.comboMultiplier(1), 1e-9)
        assertEquals(1.5, scores.comboMultiplier(2), 1e-9)
        assertEquals(2.0, scores.comboMultiplier(3), 1e-9)
        assertEquals(4.0, scores.comboMultiplier(7), 1e-9)
        assertEquals(4.0, scores.comboMultiplier(50), 1e-9)
    }

    @Test
    fun `combo multiplies line points but not placement points`() {
        val score = scores.score(cellsPlaced = 5, linesCleared = 2, comboStreak = 3)

        assertEquals(5, score.placementPoints)
        assertEquals(60, score.clearPoints) // (20 + 10) × 2.0
        assertEquals(65, score.total)
    }

    @Test
    fun `combo multiplier is ignored when nothing is cleared`() {
        assertEquals(1.0, scores.score(cellsPlaced = 2, linesCleared = 0, comboStreak = 4).comboMultiplier, 1e-9)
    }

    @Test
    fun `combo streak grows on each clearing move`() {
        var combo = ComboState(streak = 0, movesSinceLastClear = 0)

        combo = scores.nextCombo(combo, linesCleared = 1)
        assertEquals(ComboState(1, 0), combo)
        combo = scores.nextCombo(combo, linesCleared = 2)
        assertEquals(ComboState(2, 0), combo)
    }

    @Test
    fun `combo streak ends on the first move that clears nothing by default`() {
        val combo = scores.nextCombo(ComboState(streak = 3, movesSinceLastClear = 0), linesCleared = 0)

        assertEquals(ComboState(0, 1), combo)
    }

    @Test
    fun `grace moves keep a combo alive for idle moves`() {
        val lenient = ScoreManager(ScoringConfig(comboGraceMoves = 1))
        var combo = ComboState(streak = 2, movesSinceLastClear = 0)

        combo = lenient.nextCombo(combo, linesCleared = 0)
        assertEquals(ComboState(2, 1), combo)
        assertEquals(ComboState(3, 0), lenient.nextCombo(combo, linesCleared = 1))

        combo = lenient.nextCombo(combo, linesCleared = 0)
        assertEquals(ComboState(0, 2), combo)
    }

    @Test
    fun `scoring values come from the config`() {
        val custom = ScoreManager(
            ScoringConfig(pointsPerCell = 2, pointsPerLine = 20, multiLineBonus = 5, comboStep = 1.0, maxComboMultiplier = 3.0)
        )

        val score = custom.score(cellsPlaced = 3, linesCleared = 2, comboStreak = 2)

        assertEquals(6, score.placementPoints)
        assertEquals(40, score.linePoints)
        assertEquals(5, score.multiLineBonus)
        assertEquals(2.0, score.comboMultiplier, 1e-9)
        assertEquals(96, score.total)
        assertEquals(3.0, custom.comboMultiplier(10), 1e-9)
    }

    @Test
    fun `odd multiplied totals round to whole points`() {
        val score = scores.score(cellsPlaced = 0, linesCleared = 1, comboStreak = 2) // 10 × 1.5

        assertEquals(15, score.total)
    }
}
