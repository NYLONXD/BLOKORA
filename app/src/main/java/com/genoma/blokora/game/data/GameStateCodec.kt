package com.genoma.blokora.game.data

import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.GameState
import com.genoma.blokora.game.domain.model.ShapeCatalog

/**
 * Turns a [GameState] into one compact line of text and back, so an unfinished game can be
 * saved without a serialization library.
 *
 * Format (version 1): `v1;size;cells;tray;score;combo;idle;bestCombo;lines;moves;over`,
 * where cells are comma-separated colour indexes and tray slots are `|`-separated shape ids
 * (empty for a used slot).
 */
class GameStateCodec(shapes: List<BlockShape> = ShapeCatalog.classic.map { it.shape }) {

    private val shapesById: Map<String, BlockShape> = shapes.associateBy { it.id }

    fun encode(state: GameState): String = listOf(
        VERSION,
        state.board.size.toString(),
        state.board.toCellArray().joinToString(","),
        state.tray.joinToString("|") { it?.id.orEmpty() },
        state.score.toString(),
        state.comboStreak.toString(),
        state.movesSinceLastClear.toString(),
        state.bestCombo.toString(),
        state.linesCleared.toString(),
        state.moves.toString(),
        if (state.isGameOver) "1" else "0",
    ).joinToString(";")

    /** Returns `null` for anything it can't fully understand, so a bad save is never half-loaded. */
    fun decode(text: String): GameState? = runCatching {
        val parts = text.split(";")
        if (parts.size != 11 || parts[0] != VERSION) return null
        val size = parts[1].toInt()
        val cells = parts[2].split(",").map { it.toInt() }.toIntArray()
        val tray = parts[3].split("|").map { id -> if (id.isEmpty()) null else shapesById.getValue(id) }
        GameState(
            board = GameBoard.fromCellArray(size, cells),
            tray = tray,
            score = parts[4].toInt(),
            comboStreak = parts[5].toInt(),
            movesSinceLastClear = parts[6].toInt(),
            bestCombo = parts[7].toInt(),
            linesCleared = parts[8].toInt(),
            moves = parts[9].toInt(),
            isGameOver = parts[10] == "1",
        )
    }.getOrNull()

    private companion object {
        const val VERSION = "v1"
    }
}
