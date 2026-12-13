package com.genoma.blokora.game.domain.engine

import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.GameState
import com.genoma.blokora.game.domain.model.ShapeCatalog
import com.genoma.blokora.game.domain.model.WeightedShape
import kotlin.random.Random

/** Deals a fresh tray of pieces for the given board. */
fun interface TrayGenerator {
    fun nextTray(board: GameBoard): List<BlockShape>
}

/**
 * Deals weighted random pieces from a catalog.
 *
 * Fairness rule: when the board has room for any catalog piece at all, at least one piece
 * of every new tray fits. The tray is redrawn a few times first so the usual weights still
 * apply; if that fails, one piece is replaced by a weighted pick among the pieces that fit.
 */
class BlockGenerator(
    catalog: List<WeightedShape> = ShapeCatalog.classic,
    private val random: Random = Random.Default,
    private val traySize: Int = GameState.TRAY_SIZE,
    private val redrawAttempts: Int = 8,
) : TrayGenerator {

    private val catalog: List<WeightedShape> = catalog.toList()

    init {
        require(this.catalog.isNotEmpty()) { "The catalog needs at least one shape" }
        require(traySize > 0) { "Tray size must be positive" }
        require(redrawAttempts >= 1) { "Need at least one attempt" }
    }

    /** One weighted random piece. */
    fun nextShape(): BlockShape = pick(catalog)

    override fun nextTray(board: GameBoard): List<BlockShape> {
        var tray = List(traySize) { nextShape() }
        repeat(redrawAttempts - 1) {
            if (PlacementValidator.canPlaceAny(board, tray)) return tray
            tray = List(traySize) { nextShape() }
        }
        if (PlacementValidator.canPlaceAny(board, tray)) return tray

        val fitting = catalog.filter { PlacementValidator.canPlaceAnywhere(board, it.shape) }
        if (fitting.isEmpty()) return tray // Nothing in the catalog fits: the game is over anyway.
        val slot = random.nextInt(traySize)
        return tray.toMutableList().also { it[slot] = pick(fitting) }
    }

    private fun pick(options: List<WeightedShape>): BlockShape {
        val total = options.sumOf { it.weight }
        var roll = random.nextDouble() * total
        for (option in options) {
            roll -= option.weight
            if (roll < 0.0) return option.shape
        }
        return options.last().shape // Guards against floating-point rounding at the very end.
    }
}
