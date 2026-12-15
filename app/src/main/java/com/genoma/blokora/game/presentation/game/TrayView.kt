package com.genoma.blokora.game.presentation.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.genoma.blokora.game.R
import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.domain.model.GameState
import com.genoma.blokora.game.presentation.components.drawShape
import com.genoma.blokora.game.presentation.theme.BlokoraTheme

/** Tray pieces are drawn at this fraction of a board cell. */
const val TRAY_CELL_FRACTION = 0.5f

/** Tray slot positions in root coordinates, written on layout. */
class TrayGeometry {
    val slotOrigins: Array<Offset> = Array(GameState.TRAY_SIZE) { Offset.Zero }
    val slotCenters: Array<Offset> = Array(GameState.TRAY_SIZE) { Offset.Zero }
}

/**
 * The three pieces waiting to be placed. Each slot is a third of the tray's width and its
 * whole area accepts a drag, which keeps the touch targets large for one-handed play.
 *
 * @param slotModifier adds the drag gesture to a slot.
 * @param pieceAlpha visibility of each slot's piece, so the tray can fade pieces in when dealt.
 */
@Composable
fun TrayView(
    tray: List<BlockShape?>,
    draggingSlot: Int?,
    trayCellSize: Float,
    geometry: TrayGeometry,
    modifier: Modifier = Modifier,
    slotModifier: (slot: Int) -> Modifier = { Modifier },
    pieceScale: (slot: Int) -> Float = { 1f },
) {
    val colors = BlokoraTheme.colors
    Row(modifier = modifier) {
        tray.forEachIndexed { slot, shape ->
            val description = if (shape != null) {
                stringResource(R.string.tray_slot_piece, slot + 1, shape.size)
            } else {
                stringResource(R.string.tray_slot_empty, slot + 1)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .onGloballyPositioned {
                        val bounds = it.boundsInRoot()
                        geometry.slotOrigins[slot] = bounds.topLeft
                        geometry.slotCenters[slot] = bounds.center
                    }
                    .semantics { contentDescription = description }
                    .then(slotModifier(slot)),
            ) {
                if (shape != null && draggingSlot != slot) {
                    Canvas(Modifier.fillMaxSize()) {
                        val scale = pieceScale(slot)
                        if (scale <= 0f) return@Canvas
                        val cell = trayCellSize * scale
                        val topLeft = Offset(
                            x = (size.width - shape.width * cell) / 2f,
                            y = (size.height - shape.height * cell) / 2f,
                        )
                        drawShape(
                            shape = shape,
                            color = colors.block(shape.colorIndex),
                            topLeft = topLeft,
                            cellSize = cell,
                            alpha = scale.coerceIn(0f, 1f),
                            glow = colors.glow,
                        )
                    }
                }
            }
        }
    }
}
