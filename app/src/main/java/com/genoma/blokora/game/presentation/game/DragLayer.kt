package com.genoma.blokora.game.presentation.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.presentation.components.drawGhostCell
import com.genoma.blokora.game.presentation.components.drawShape
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import kotlinx.coroutines.CancellationException

private class RootOffset {
    var value = Offset.Zero
}

/**
 * Draws the piece being dragged (or flying back), above the board and tray. While it hovers
 * over a spot where it can't go ([blocked]), it turns translucent so the red outline of the
 * board preview shows through.
 */
@Composable
fun DragLayer(controller: DragController, blocked: Boolean, modifier: Modifier = Modifier) {
    val shape = controller.shape ?: return
    val colors = BlokoraTheme.colors
    val origin = remember { RootOffset() }
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { origin.value = it.positionInRoot() },
    ) {
        val cell = controller.cellSize()
        val center = controller.pieceCenter() - origin.value
        val topLeft = Offset(center.x - shape.width * cell / 2f, center.y - shape.height * cell / 2f)

        val elevation = if (blocked) 0f else controller.elevation()
        if (elevation > 0f) {
            val drop = Offset(cell * 0.06f, cell * 0.22f * elevation)
            for (c in shape.cells) {
                drawGhostCell(
                    color = colors.shadow,
                    topLeft = topLeft + drop + Offset(c.col * cell, c.row * cell),
                    cellSize = cell,
                    alpha = 0.55f * elevation,
                )
            }
        }
        drawShape(
            shape = shape,
            color = colors.block(shape.colorIndex),
            topLeft = topLeft,
            cellSize = cell,
            alpha = if (blocked) 0.45f else 1f,
            glow = if (blocked) 0f else colors.glow,
        )
    }
}

/**
 * Makes a tray slot a drag source. The piece is picked up on touch-down (no slop), follows
 * the finger, and is dropped when the finger lifts.
 *
 * @param slotOrigin the slot's top-left corner in root coordinates.
 */
fun Modifier.dragSource(
    slot: Int,
    shape: BlockShape?,
    controller: DragController,
    slotOrigin: () -> Offset,
): Modifier {
    if (shape == null) return this
    return pointerInput(slot, shape, controller) {
        awaitEachGesture {
            val down = awaitFirstDown()
            if (!controller.start(slot, shape, slotOrigin() + down.position)) return@awaitEachGesture
            down.consume()
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null) {
                        controller.cancel()
                        break
                    }
                    if (!change.pressed) {
                        change.consume()
                        controller.end()
                        break
                    }
                    if (change.positionChanged()) {
                        change.consume()
                        controller.move(slotOrigin() + change.position)
                    }
                }
            } catch (cancelled: CancellationException) {
                controller.cancel()
                throw cancelled
            }
        }
    }
}
