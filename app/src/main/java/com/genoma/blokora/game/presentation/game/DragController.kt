package com.genoma.blokora.game.presentation.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.util.lerp
import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.presentation.theme.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Runs one drag at a time, from picking a piece up in the tray to dropping or returning it.
 *
 * Finger offset: when picked up, the piece grows from tray size to board size and rises so
 * its bottom edge floats [liftCells] board cells above the fingertip. The thumb never hides
 * the piece, and where the piece is drawn is exactly what the board preview snaps to.
 *
 * Positions are root coordinates. Values used for drawing are Compose state read in the
 * draw phase, so moving the finger redraws the drag layer without recomposing anything.
 */
@Stable
class DragController(
    private val actions: GameActions,
    private val board: BoardGeometry,
    private val tray: TrayGeometry,
    private val scope: CoroutineScope,
    private val trayCellFraction: Float = TRAY_CELL_FRACTION,
    private val liftCells: Float = 1.1f,
) {
    private enum class Mode { Idle, Dragging, Returning }

    private var mode by mutableStateOf(Mode.Idle)

    /** Slot whose piece is in the air (dragged or flying back); its tray spot stays empty. */
    var activeSlot: Int? by mutableStateOf(null)
        private set

    var shape: BlockShape? by mutableStateOf(null)
        private set

    private var finger by mutableStateOf(Offset.Zero)
    private var grabOffset = Offset.Zero

    /** Pick-up progress: 0 = tray size where it sat, 1 = board size above the finger. */
    private val lift = Animatable(0f)

    private val returnProgress = Animatable(0f)
    private var returnFrom = Offset.Zero
    private var returnFromCell = 0f
    private var returnFromLift = 0f
    private var returnTo = Offset.Zero

    private var animation: Job? = null

    private val boardCell: Float get() = board.cellSize
    private val trayCell: Float get() = board.cellSize * trayCellFraction

    /** Size of one cell of the floating piece right now. */
    fun cellSize(): Float = when (mode) {
        Mode.Returning -> lerp(returnFromCell, trayCell, returnProgress.value)
        else -> lerp(trayCell, boardCell, lift.value)
    }

    /** Centre of the floating piece right now. */
    fun pieceCenter(): Offset = when (mode) {
        Mode.Returning -> lerp(returnFrom, returnTo, returnProgress.value)
        else -> finger + lerp(grabOffset, liftedOffset(), lift.value)
    }

    /** How high the piece floats, 0..1, for its shadow. */
    fun elevation(): Float = when (mode) {
        Mode.Returning -> returnFromLift * (1f - returnProgress.value)
        Mode.Dragging -> lift.value
        Mode.Idle -> 0f
    }

    /** A finger touched tray [slot]. Returns false if its piece can't be picked up now. */
    fun start(slot: Int, piece: BlockShape, fingerInRoot: Offset): Boolean {
        if (mode == Mode.Dragging || !board.isMeasured) return false
        if (mode == Mode.Returning) {
            // Another piece is still flying home: let it land instantly.
            animation?.cancel()
            reset()
        }
        if (!actions.onDragStart(slot)) return false
        activeSlot = slot
        shape = piece
        finger = fingerInRoot
        grabOffset = tray.slotCenters[slot] - fingerInRoot
        mode = Mode.Dragging
        animation = scope.launch {
            lift.snapTo(0f)
            lift.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium))
        }
        reportHover()
        return true
    }

    fun move(fingerInRoot: Offset) {
        if (mode != Mode.Dragging) return
        finger = fingerInRoot
        reportHover()
    }

    /** Finger lifted: place the piece, or fly it back to the tray. */
    fun end() {
        val slot = activeSlot ?: return
        if (mode != Mode.Dragging) return
        if (actions.onDragEnd(slot)) {
            animation?.cancel()
            reset()
        } else {
            flyBack(slot)
        }
    }

    /** Gesture interrupted (app left, system took the touch): put the piece back. */
    fun cancel() {
        val slot = activeSlot ?: return
        if (mode != Mode.Dragging) return
        actions.onDragCancel()
        flyBack(slot)
    }

    private fun reportHover() {
        val slot = activeSlot ?: return
        val piece = shape ?: return
        val left = finger.x - piece.width * boardCell / 2f
        val top = finger.y - piece.height * boardCell - liftCells * boardCell
        actions.onDragMove(slot, row = board.rowAt(top), col = board.colAt(left))
    }

    private fun flyBack(slot: Int) {
        animation?.cancel()
        returnFrom = pieceCenter()
        returnFromCell = cellSize()
        returnFromLift = lift.value
        returnTo = tray.slotCenters[slot]
        mode = Mode.Returning
        animation = scope.launch {
            returnProgress.snapTo(0f)
            returnProgress.animateTo(1f, tween(Motion.STANDARD, easing = FastOutSlowInEasing))
            reset()
        }
    }

    private fun liftedOffset(): Offset {
        val piece = shape ?: return Offset.Zero
        return Offset(0f, -(piece.height * boardCell / 2f + liftCells * boardCell))
    }

    private fun reset() {
        mode = Mode.Idle
        activeSlot = null
        shape = null
    }
}

private fun lerp(a: Offset, b: Offset, t: Float) = Offset(lerp(a.x, b.x, t), lerp(a.y, b.y, t))
