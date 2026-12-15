package com.genoma.blokora.game.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Delay between one item's entrance and the next. */
private const val STAGGER_MS = 70f

/** How long one item takes to drop into place. */
private const val ITEM_MS = 460f

/**
 * A screen's entrance: items drop in from slightly above, one after another, settling with a
 * small overshoot, like the website's headline. Returns the milliseconds since the screen
 * appeared; pass it to [Modifier.dropIn]. With animations turned off everything is in place at once.
 */
@Composable
fun rememberEntrance(items: Int): State<Float> {
    val total = STAGGER_MS * items + ITEM_MS
    val reduceMotion = rememberReduceMotion()
    val clock = remember { Animatable(if (reduceMotion) total else 0f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) clock.animateTo(total, tween(total.toInt(), easing = LinearEasing))
    }
    return clock.asState()
}

/** The [order]th item of an entrance made with [rememberEntrance]. Read while drawing only. */
fun Modifier.dropIn(entrance: State<Float>, order: Int, distance: Dp = 22.dp): Modifier = graphicsLayer {
    val local = ((entrance.value - order * STAGGER_MS) / ITEM_MS).coerceIn(0f, 1f)
    alpha = (local * 2.5f).coerceAtMost(1f)
    translationY = (1f - EaseOutBack.transform(local)) * -distance.toPx()
}
