package com.genoma.blokora.game.presentation.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.Position
import com.genoma.blokora.game.presentation.components.drawBlock
import com.genoma.blokora.game.presentation.theme.BlokoraColors
import kotlin.math.hypot

// Timeline of one move, in milliseconds.
/** The placed piece settles from slightly lifted to flat. */
private const val POP = 180f

/** Completed lines start clearing once the piece has visibly landed... */
private const val CLEAR_START = 60f

/** ...in a ripple outward from the piece, the farthest cell starting this much later... */
private const val CLEAR_STAGGER = 140f

/** ...each cell flashing, shrinking and fading over this long. */
private const val CLEAR_CELL = 220f
private const val MOVE_END = CLEAR_START + CLEAR_STAGGER + CLEAR_CELL

/** When the game ends, blocks fade to grey row by row over this long. */
private const val GAME_OVER_SWEEP = 480

/**
 * The board's animations, drawn over it by [BoardView]: a placed piece settles into its
 * cells, completed lines flash and shrink away in a ripple from the piece, and when the
 * game ends the blocks fade to grey from top to bottom.
 *
 * Values are only read while drawing, so the animations redraw the board without
 * recomposing anything. None of them blocks input: a new move replaces the one playing.
 */
@Stable
class BoardEffects : BoardOverlay {

    private var move: MoveEvent? = null
    private var placed: Set<Position> = emptySet()
    private var clearDelays = FloatArray(0)

    /** Milliseconds into the current move's animation; [MOVE_END] when idle. */
    private val moveTime = Animatable(MOVE_END)
    private val gameOver = Animatable(0f)

    suspend fun play(event: MoveEvent) {
        move = event
        placed = event.placedCells.toSet()
        clearDelays = rippleDelays(event)
        moveTime.snapTo(0f)
        moveTime.animateTo(MOVE_END, tween(MOVE_END.toInt(), easing = LinearEasing))
    }

    /** Ends any move animation at once (new game, resumed game). */
    suspend fun stopMove() {
        moveTime.snapTo(MOVE_END)
    }

    suspend fun showGameOver() {
        gameOver.animateTo(1f, tween(GAME_OVER_SWEEP, easing = LinearEasing))
    }

    suspend fun hideGameOver() {
        gameOver.snapTo(0f)
    }

    override fun hidesCell(row: Int, col: Int): Boolean = moveTime.value < POP && Position(row, col) in placed

    override fun DrawScope.drawOver(board: GameBoard, colors: BlokoraColors, padding: Float, cell: Float) {
        val time = moveTime.value
        val event = move
        if (event != null && time < MOVE_END) {
            drawPlacement(board, event, colors, time, padding, cell)
            drawClear(event, colors, time, padding, cell)
        }
        val fade = gameOver.value
        if (fade > 0f) drawGameOver(board, colors, fade, padding, cell)
    }

    /** The cells of the placed piece that stay on the board, scaling from 1.1 to 1 with a slight bounce. */
    private fun DrawScope.drawPlacement(
        board: GameBoard,
        event: MoveEvent,
        colors: BlokoraColors,
        time: Float,
        padding: Float,
        cell: Float,
    ) {
        if (time >= POP) return
        val scale = 1f + 0.1f * (1f - EaseOutBack.transform(time / POP))
        val color = colors.block(event.colorIndex)
        for (position in event.placedCells) {
            if (board[position.row, position.col] == GameBoard.EMPTY) continue // cleared by this move
            drawBlock(color, cellTopLeft(position, padding, cell), cell, scale = scale, glow = colors.glow)
        }
    }

    /** Cleared cells, in the placed piece's colour as the preview showed them, flashing then shrinking away. */
    private fun DrawScope.drawClear(event: MoveEvent, colors: BlokoraColors, time: Float, padding: Float, cell: Float) {
        val color = colors.block(event.colorIndex)
        event.clearedCells.forEachIndexed { index, cleared ->
            val local = ((time - CLEAR_START - clearDelays[index]) / CLEAR_CELL).coerceIn(0f, 1f)
            if (local >= 1f) return@forEachIndexed
            val flash = if (local < 0.25f) local / 0.25f else (1f - local) / 0.75f
            val gone = FastOutLinearInEasing.transform(local)
            drawBlock(
                color = lerp(color, Color.White, 0.45f * flash),
                topLeft = cellTopLeft(cleared.position, padding, cell),
                cellSize = cell,
                alpha = 1f - gone,
                scale = 1f - 0.6f * gone,
                glow = colors.glow * (1f + flash),
            )
        }
    }

    /** Greys out the blocks, the top row first and the bottom row halfway through. */
    private fun DrawScope.drawGameOver(board: GameBoard, colors: BlokoraColors, fade: Float, padding: Float, cell: Float) {
        val lastRow = (board.size - 1).coerceAtLeast(1)
        for (row in 0 until board.size) {
            val start = row.toFloat() / lastRow * 0.5f
            val local = ((fade - start) / 0.5f).coerceIn(0f, 1f)
            if (local <= 0f) continue
            for (col in 0 until board.size) {
                if (board[row, col] == GameBoard.EMPTY) continue
                drawBlock(colors.textTertiary, cellTopLeft(Position(row, col), padding, cell), cell, alpha = 0.85f * local)
            }
        }
    }

    private fun cellTopLeft(position: Position, padding: Float, cell: Float) =
        Offset(padding + position.col * cell, padding + position.row * cell)

    /** Start delay of each cleared cell, growing with its distance from the placed piece. */
    private fun rippleDelays(event: MoveEvent): FloatArray {
        if (event.clearedCells.isEmpty() || event.placedCells.isEmpty()) return FloatArray(event.clearedCells.size)
        val centerRow = event.placedCells.map { it.row }.average()
        val centerCol = event.placedCells.map { it.col }.average()
        val distances = event.clearedCells.map {
            hypot(it.position.row - centerRow, it.position.col - centerCol).toFloat()
        }
        val farthest = distances.max().takeIf { it > 0f } ?: return FloatArray(distances.size)
        return FloatArray(distances.size) { distances[it] / farthest * CLEAR_STAGGER }
    }
}
