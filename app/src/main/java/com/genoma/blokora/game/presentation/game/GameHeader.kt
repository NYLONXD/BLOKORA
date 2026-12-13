package com.genoma.blokora.game.presentation.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.genoma.blokora.game.R
import com.genoma.blokora.game.presentation.components.BlokoraIcon
import com.genoma.blokora.game.presentation.components.CircleIconButton
import com.genoma.blokora.game.presentation.components.Icon
import com.genoma.blokora.game.presentation.components.formatScore
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Spacing

/** Pause on the left, score in the middle, sound on the right. */
@Composable
fun GameHeader(
    score: Int,
    best: Int,
    soundEnabled: Boolean,
    onPause: () -> Unit,
    onToggleSound: () -> Unit,
    modifier: Modifier = Modifier,
    scoreText: @Composable (Int) -> Unit = { ScoreText(it) },
) {
    val colors = BlokoraTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        CircleIconButton(icon = BlokoraIcon.Pause, contentDescription = stringResource(R.string.pause), onClick = onPause)

        val scoreLabel = stringResource(R.string.score)
        val bestLabel = stringResource(R.string.best)
        Column(
            modifier = Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {
                    contentDescription = "$scoreLabel ${formatScore(score)}, $bestLabel ${formatScore(best)}"
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            scoreText(score)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(BlokoraIcon.Crown, contentDescription = null, tint = colors.highlight, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(Spacing.xxs))
                Text(text = formatScore(best), style = BlokoraTheme.type.label, color = colors.textSecondary)
            }
        }

        CircleIconButton(
            icon = if (soundEnabled) BlokoraIcon.SoundOn else BlokoraIcon.SoundOff,
            contentDescription = stringResource(if (soundEnabled) R.string.sound_on else R.string.sound_off),
            onClick = onToggleSound,
        )
    }
}

@Composable
fun ScoreText(score: Int, modifier: Modifier = Modifier) {
    Text(
        text = formatScore(score),
        style = BlokoraTheme.type.score,
        color = BlokoraTheme.colors.textPrimary,
        maxLines = 1,
        modifier = modifier,
    )
}
