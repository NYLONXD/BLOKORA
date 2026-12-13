package com.genoma.blokora.game.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GameStateTest {

    private val dot = BlockShape.fromPattern("dot", 1, "#")
    private val line = BlockShape.fromPattern("i2", 1, "##")

    @Test
    fun `remaining pieces skip used slots and keep slot order`() {
        val state = GameState(board = GameBoard.empty(), tray = listOf(dot, null, line))

        assertEquals(listOf(dot, line), state.remainingPieces)
        assertFalse(state.isTrayEmpty)
    }

    @Test
    fun `tray with every slot used is empty`() {
        val state = GameState(board = GameBoard.empty(), tray = listOf(null, null, null))

        assertTrue(state.isTrayEmpty)
        assertTrue(state.remainingPieces.isEmpty())
    }

    @Test
    fun `tray must have exactly three slots`() {
        assertThrows(IllegalArgumentException::class.java) {
            GameState(board = GameBoard.empty(), tray = listOf(dot, line))
        }
    }

    @Test
    fun `counters cannot be inconsistent`() {
        assertThrows(IllegalArgumentException::class.java) {
            GameState(board = GameBoard.empty(), tray = listOf(dot, dot, dot), score = -1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            GameState(board = GameBoard.empty(), tray = listOf(dot, dot, dot), comboStreak = 3, bestCombo = 2)
        }
    }

    @Test
    fun `copy produces an updated state without touching the original`() {
        val start = GameState(board = GameBoard.empty(), tray = listOf(dot, line, dot))

        val next = start.copy(score = 10, moves = 1, tray = listOf(null, line, dot))

        assertEquals(0, start.score)
        assertEquals(dot, start.tray[0])
        assertEquals(10, next.score)
        assertEquals(null, next.tray[0])
    }
}
