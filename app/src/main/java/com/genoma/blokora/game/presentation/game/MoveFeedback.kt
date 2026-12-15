package com.genoma.blokora.game.presentation.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.genoma.blokora.game.R
import com.genoma.blokora.game.domain.model.GameState
import com.genoma.blokora.game.presentation.components.formatScore
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Motion
import com.genoma.blokora.game.presentation.theme.Radius
import com.genoma.blokora.game.presentation.theme.Spacing
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** How long a clear's label stays fully visible. */
private const val LABEL_HOLD = 700L

/**
 * The strip above the board: after a move that clears lines it shows what happened
 * ("Double!"), the points it earned, and the combo once one is running. The label pops up,
 * holds for a moment and fades. It is a live region, so screen readers announce it.
 */
@Composable
fun MoveFeedback(lastMove: MoveEvent?, modifier: Modifier = Modifier) {
    // The last move that cleared something; a plain move afterwards doesn't cut its label short.
    val clear = rememberLastNonNull(lastMove?.takeIf { it.linesCleared > 0 })
    val alpha = remember { Animatable(0f) }
    val rise = remember { Animatable(1f) }

    LaunchedEffect(clear?.id) {
        if (clear == null) return@LaunchedEffect
        alpha.snapTo(0f)
        rise.snapTo(1f)
        coroutineScope {
            launch { alpha.animateTo(1f, tween(Motion.QUICK)) }
            rise.animateTo(0f, tween(Motion.STANDARD + 60, easing = EaseOutBack))
        }
        delay(LABEL_HOLD)
        alpha.animateTo(0f, tween(Motion.STANDARD, easing = FastOutSlowInEasing))
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (clear != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .graphicsLayer {
                        this.alpha = alpha.value
                        val r = rise.value
                        translationY = r * 10.dp.toPx()
                        scaleX = 1f - 0.12f * r
                        scaleY = 1f - 0.12f * r
                    }
                    .semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                ClearLabel(clear)
            }
        }
    }
}

@Composable
private fun ClearLabel(event: MoveEvent) {
    val colors = BlokoraTheme.colors
    val type = BlokoraTheme.type
    val title = when (event.linesCleared) {
        1 -> R.string.lines_cleared_one
        2 -> R.string.lines_cleared_two
        3 -> R.string.lines_cleared_three
        else -> R.string.lines_cleared_many
    }
    Text(text = stringResource(title), style = type.title, color = colors.textPrimary, maxLines = 1)
    Spacer(Modifier.width(Spacing.xs))
    Text(
        text = stringResource(R.string.points_gained, formatScore(event.points)),
        style = type.number,
        color = colors.highlight,
        maxLines = 1,
    )
    if (event.comboStreak >= 2) {
        Spacer(Modifier.width(Spacing.xs))
        // The website's combo chip: white pixel type on candy pink.
        Text(
            text = stringResource(R.string.combo, event.comboStreak),
            style = type.pixel,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier
                .clip(Radius.pill)
                .background(colors.combo)
                .padding(horizontal = Spacing.xs, vertical = 4.dp),
        )
    }
}

/**
 * The score in the header, counting up to each new value. It jumps straight to the value
 * when [animate] is false (a loaded or new game) or when the score goes down.
 */
@Composable
fun AnimatedScoreText(score: Int, animate: Boolean, modifier: Modifier = Modifier) {
    val shown = remember { Animatable(score.toFloat()) }
    LaunchedEffect(score) {
        if (!animate || score < shown.value) {
            shown.snapTo(score.toFloat())
        } else {
            shown.animateTo(score.toFloat(), tween(Motion.EMPHASIS - 40, easing = FastOutSlowInEasing))
        }
    }
    ScoreText(shown.value.roundToInt(), modifier)
}

/**
 * Deals new tray pieces in: each one grows from nothing with a small overshoot, one slot
 * after the other. [scale] is read while drawing the tray.
 */
@Stable
class TrayDeal {
    private val scales = Array(GameState.TRAY_SIZE) { Animatable(1f) }

    /** The latest tray generation the screen shows, and the one whose deal has started. */
    private var latest = 0
    private val started = mutableIntStateOf(0)

    /** Called while composing, so a new tray stays hidden until its deal begins. */
    fun expect(generation: Int) {
        latest = generation
    }

    fun scale(slot: Int): Float {
        val value = scales[slot].value
        return if (started.intValue != latest) 0f else value
    }

    suspend fun deal(generation: Int) = coroutineScope {
        scales.forEach { it.snapTo(0f) }
        started.intValue = generation
        scales.forEachIndexed { slot, scale ->
            launch {
                delay(slot * 55L)
                scale.animateTo(1f, tween(Motion.EMPHASIS - 40, easing = EaseOutBack))
            }
        }
    }
}
