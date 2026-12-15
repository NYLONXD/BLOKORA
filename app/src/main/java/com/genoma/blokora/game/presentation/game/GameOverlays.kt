package com.genoma.blokora.game.presentation.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.genoma.blokora.game.R
import com.genoma.blokora.game.presentation.components.BlokoraIcon
import com.genoma.blokora.game.presentation.components.Icon
import com.genoma.blokora.game.presentation.components.PrimaryButton
import com.genoma.blokora.game.presentation.components.SecondaryButton
import com.genoma.blokora.game.presentation.components.formatScore
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Motion
import com.genoma.blokora.game.presentation.theme.Radius
import com.genoma.blokora.game.presentation.theme.Spacing

/** How long the final board stays in view before the game-over card comes in. */
private const val GAME_OVER_DELAY = 520

/** The pause menu, shown over the game while [visible]. */
@Composable
fun PauseOverlay(
    visible: Boolean,
    score: Int,
    best: Int,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHome: () -> Unit,
) {
    Overlay(visible = visible, enterDelay = 0) {
        val colors = BlokoraTheme.colors
        Text(
            text = stringResource(R.string.paused),
            style = BlokoraTheme.type.headline,
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(Spacing.xs))
        Text(
            text = stringResource(R.string.pause_summary, formatScore(score), formatScore(best)),
            style = BlokoraTheme.type.bodySmall,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Spacing.lg))
        PrimaryButton(
            text = stringResource(R.string.resume),
            onClick = onResume,
            icon = BlokoraIcon.Play,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Spacing.sm))
        SecondaryButton(
            text = stringResource(R.string.restart),
            onClick = onRestart,
            icon = BlokoraIcon.Restart,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Spacing.sm))
        SecondaryButton(
            text = stringResource(R.string.home),
            onClick = onHome,
            icon = BlokoraIcon.Home,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * The end-of-game card. It comes in a moment after the last move so the final board can be
 * seen first, and keeps showing the last summary while it fades out.
 */
@Composable
fun GameOverOverlay(
    summary: GameOverSummary?,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
) {
    val shown = rememberLastNonNull(summary)
    Overlay(visible = summary != null, enterDelay = GAME_OVER_DELAY) {
        if (shown != null) GameOverContent(shown, onPlayAgain, onHome)
    }
}

@Composable
private fun ColumnScope.GameOverContent(summary: GameOverSummary, onPlayAgain: () -> Unit, onHome: () -> Unit) {
    val colors = BlokoraTheme.colors
    val type = BlokoraTheme.type

    Text(
        text = stringResource(R.string.game_over),
        style = type.title,
        color = colors.textSecondary,
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(Spacing.lg))
    Text(
        text = stringResource(R.string.final_score).uppercase(),
        style = type.label,
        color = colors.textSecondary,
    )
    Text(
        text = formatScore(summary.score),
        style = type.score.copy(fontSize = 56.sp, lineHeight = 64.sp),
        color = colors.textPrimary,
        maxLines = 1,
    )
    Spacer(Modifier.height(Spacing.xs))
    BestBadge(summary)
    val detail = when {
        summary.isNewBest && summary.previousBest > 0 ->
            stringResource(R.string.improved_by, formatScore(summary.improvement))
        summary.isNewBest -> null
        summary.shortfall == 0 -> stringResource(R.string.matched_best)
        else -> stringResource(R.string.to_beat_best, formatScore(summary.shortfall))
    }
    if (detail != null) {
        Spacer(Modifier.height(Spacing.xs))
        Text(text = detail, style = type.bodySmall, color = colors.textSecondary, textAlign = TextAlign.Center)
    }

    Spacer(Modifier.height(Spacing.lg))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Radius.tile)
            .background(colors.surfaceMuted)
            .padding(vertical = Spacing.sm),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        SummaryStat(stringResource(R.string.lines), summary.linesCleared, Modifier.weight(1f))
        SummaryStat(stringResource(R.string.best_combo), summary.bestCombo, Modifier.weight(1f))
        SummaryStat(stringResource(R.string.moves), summary.moves, Modifier.weight(1f))
    }

    Spacer(Modifier.height(Spacing.lg))
    PrimaryButton(
        text = stringResource(R.string.play_again),
        onClick = onPlayAgain,
        icon = BlokoraIcon.Restart,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(Spacing.sm))
    SecondaryButton(
        text = stringResource(R.string.home),
        onClick = onHome,
        icon = BlokoraIcon.Home,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** "New best!" in the accent colour, or the best score to aim for. */
@Composable
private fun BestBadge(summary: GameOverSummary) {
    val colors = BlokoraTheme.colors
    val tint = if (summary.isNewBest) colors.highlight else colors.textSecondary
    val text = if (summary.isNewBest) {
        stringResource(R.string.new_best)
    } else {
        stringResource(R.string.best_value, formatScore(summary.bestScore))
    }
    Row(
        modifier = Modifier
            .clip(Radius.pill)
            .background(tint.copy(alpha = 0.12f))
            .padding(horizontal = Spacing.sm, vertical = Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(BlokoraIcon.Crown, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text = text, style = BlokoraTheme.type.label.copy(letterSpacing = 0.04.sp), color = tint)
    }
}

@Composable
private fun SummaryStat(label: String, value: Int, modifier: Modifier = Modifier) {
    val colors = BlokoraTheme.colors
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = formatScore(value), style = BlokoraTheme.type.number, color = colors.textPrimary, maxLines = 1)
        Text(
            text = label,
            style = BlokoraTheme.type.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * A scrim that dims the game and takes every touch, with a card centred on it. The scrim
 * fades in and the card grows in with a slight overshoot, both after [enterDelay] ms.
 */
@Composable
private fun Overlay(visible: Boolean, enterDelay: Int, content: @Composable ColumnScope.() -> Unit) {
    val colors = BlokoraTheme.colors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(Motion.STANDARD, delayMillis = enterDelay)),
        exit = fadeOut(tween(Motion.QUICK)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.scrim)
                .pointerInput(Unit) { detectTapGestures { } },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(Spacing.lg)
                    .widthIn(max = 380.dp)
                    .fillMaxWidth()
                    .animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.88f,
                            animationSpec = tween(Motion.EMPHASIS, delayMillis = enterDelay, easing = EaseOutBack),
                        ) + fadeIn(tween(Motion.STANDARD, delayMillis = enterDelay)),
                        exit = scaleOut(targetScale = 0.96f, animationSpec = tween(Motion.QUICK)) +
                            fadeOut(tween(Motion.QUICK)),
                    )
                    .shadow(24.dp, Radius.card, ambientColor = colors.shadow, spotColor = colors.shadow)
                    .clip(Radius.card)
                    .background(colors.surface)
                    .border(1.dp, colors.outline, Radius.card)
                    .padding(horizontal = Spacing.lg, vertical = Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}

private class Holder<T>(var value: T)

/** [value] while it is non-null, then the last non-null value it had. */
@Composable
internal fun <T : Any> rememberLastNonNull(value: T?): T? {
    val holder = remember { Holder(value) }
    if (value != null) holder.value = value
    return holder.value
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun GameOverPreview() {
    BlokoraTheme {
        Box(Modifier.fillMaxSize().background(BlokoraTheme.colors.background)) {
            GameOverOverlay(
                summary = GameOverSummary(score = 5240, previousBest = 4860, linesCleared = 38, bestCombo = 4, moves = 61),
                onPlayAgain = {},
                onHome = {},
            )
        }
    }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun PausePreview() {
    BlokoraTheme(darkTheme = true) {
        Box(Modifier.fillMaxSize().background(BlokoraTheme.colors.background)) {
            PauseOverlay(visible = true, score = 1240, best = 4860, onResume = {}, onRestart = {}, onHome = {})
        }
    }
}
