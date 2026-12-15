package com.genoma.blokora.game.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.genoma.blokora.game.R
import com.genoma.blokora.game.data.PlayerStats
import com.genoma.blokora.game.presentation.components.AvatarButton
import com.genoma.blokora.game.presentation.components.BlockPile
import com.genoma.blokora.game.presentation.components.BlokoraCard
import com.genoma.blokora.game.presentation.components.BlokoraIcon
import com.genoma.blokora.game.presentation.components.BlokoraLockup
import com.genoma.blokora.game.presentation.components.CircleIconButton
import com.genoma.blokora.game.presentation.components.Icon
import com.genoma.blokora.game.presentation.components.PixelTag
import com.genoma.blokora.game.presentation.components.PrimaryButton
import com.genoma.blokora.game.presentation.components.RainbowText
import com.genoma.blokora.game.presentation.components.SecondaryButton
import com.genoma.blokora.game.presentation.components.StatTile
import com.genoma.blokora.game.presentation.components.TileGridBackdrop
import com.genoma.blokora.game.presentation.components.contentWidth
import com.genoma.blokora.game.presentation.components.dropIn
import com.genoma.blokora.game.presentation.components.formatScore
import com.genoma.blokora.game.presentation.components.rememberEntrance
import com.genoma.blokora.game.presentation.components.topGlow
import com.genoma.blokora.game.presentation.theme.Aqua
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Bolt
import com.genoma.blokora.game.presentation.theme.Mint
import com.genoma.blokora.game.presentation.theme.Radius
import com.genoma.blokora.game.presentation.theme.Spacing

@Composable
fun HomeRoute(
    onPlay: () -> Unit,
    onNewGame: () -> Unit,
    onSettings: () -> Unit,
    onProfile: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(state = state, onPlay = onPlay, onNewGame = onNewGame, onSettings = onSettings, onProfile = onProfile)
}

/** The pile in the best-score card: the website's "Take BLOKORA with you" tower. */
private val Tower = listOf("..4.", ".44.", ".25.", "2255", "1336", "1366")

/**
 * Home: the brand, the website's headline, the best score, Play (or Continue and New game),
 * lifetime stats and the coming Daily Challenge, over the drifting tile grid.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onPlay: () -> Unit,
    onNewGame: () -> Unit,
    onSettings: () -> Unit,
    onProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BlokoraTheme.colors
    val type = BlokoraTheme.type
    val entrance = rememberEntrance(items = 8)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        TileGridBackdrop(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.6f),
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .contentWidth()
                    .padding(top = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BlokoraLockup()
                Spacer(Modifier.weight(1f))
                AvatarButton(account = state.account, photoFile = state.photoFile, onClick = onProfile)
                Spacer(Modifier.width(Spacing.xs))
                CircleIconButton(
                    icon = BlokoraIcon.Settings,
                    contentDescription = stringResource(R.string.settings),
                    onClick = onSettings,
                )
            }

            Spacer(Modifier.height(Spacing.xl))
            Column(Modifier.contentWidth()) {
                PixelTag(
                    text = stringResource(R.string.home_tag),
                    dot = Mint,
                    background = colors.surface,
                    modifier = Modifier.dropIn(entrance, 0),
                )
                Spacer(Modifier.height(Spacing.md))
                Text(
                    text = stringResource(R.string.hero_line_one),
                    style = type.display,
                    color = colors.textPrimary,
                    modifier = Modifier
                        .dropIn(entrance, 1, distance = 40.dp)
                        .semantics { heading() },
                )
                RainbowText(
                    text = stringResource(R.string.hero_line_two),
                    style = type.display,
                    modifier = Modifier.dropIn(entrance, 2, distance = 40.dp),
                )
                Spacer(Modifier.height(Spacing.sm))
                Text(
                    text = stringResource(if (state.hasSavedGame) R.string.home_tagline_returning else R.string.home_tagline),
                    style = type.body,
                    color = colors.textSecondary,
                    modifier = Modifier.dropIn(entrance, 3),
                )
            }

            Spacer(Modifier.height(Spacing.lg))
            BestScoreCard(
                best = state.stats.bestScore,
                modifier = Modifier
                    .contentWidth()
                    .dropIn(entrance, 4),
            )

            Spacer(Modifier.height(Spacing.lg))
            Column(
                modifier = Modifier
                    .contentWidth()
                    .dropIn(entrance, 5),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                PrimaryButton(
                    text = stringResource(if (state.hasSavedGame) R.string.continue_game else R.string.play),
                    onClick = onPlay,
                    icon = BlokoraIcon.Play,
                    enabled = !state.isLoading,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (state.hasSavedGame) {
                    SecondaryButton(
                        text = stringResource(R.string.new_game),
                        onClick = onNewGame,
                        icon = BlokoraIcon.Restart,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(Spacing.lg))
            StatsRow(
                stats = state.stats,
                modifier = Modifier
                    .contentWidth()
                    .dropIn(entrance, 6),
            )

            Spacer(Modifier.height(Spacing.sm))
            DailyChallengeCard(
                Modifier
                    .contentWidth()
                    .dropIn(entrance, 7),
            )
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

@Composable
private fun BestScoreCard(best: Int, modifier: Modifier = Modifier) {
    val colors = BlokoraTheme.colors
    val type = BlokoraTheme.type
    val label = stringResource(R.string.best_score)
    BlokoraCard(
        modifier = modifier
            .clip(Radius.card)
            .topGlow(colors.highlight, strength = if (colors.isDark) 0.16f else 0.1f)
            .semantics(mergeDescendants = true) { contentDescription = "$label ${formatScore(best)}" },
        padding = Spacing.lg,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(BlokoraIcon.Crown, contentDescription = null, tint = colors.highlight, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text = label.uppercase(), style = type.label, color = colors.highlight)
                }
                Spacer(Modifier.height(Spacing.xs))
                Text(
                    text = formatScore(best),
                    style = type.score.copy(fontSize = 44.sp),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (best == 0) {
                    Text(
                        text = stringResource(R.string.best_score_none),
                        style = type.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.width(Spacing.md))
            Box(Modifier.clearAndSetSemantics { }) {
                BlockPile(rows = Tower, cell = 15.dp, startDelayMs = 280)
            }
        }
    }
}

@Composable
private fun StatsRow(stats: PlayerStats, modifier: Modifier = Modifier) {
    val colors = BlokoraTheme.colors
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        StatTile(
            label = stringResource(R.string.games_played),
            value = formatScore(stats.gamesPlayed),
            valueColor = Mint,
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.lines_cleared),
            value = formatScore(stats.totalLinesCleared),
            valueColor = Bolt,
            modifier = Modifier.weight(1f),
        )
        StatTile(
            label = stringResource(R.string.best_combo),
            value = if (stats.bestCombo > 0) stringResource(R.string.combo_value, stats.bestCombo) else "–",
            valueColor = colors.combo,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Shown greyed out with a "Coming soon" tag until daily boards exist. */
@Composable
private fun DailyChallengeCard(modifier: Modifier = Modifier) {
    val colors = BlokoraTheme.colors
    val type = BlokoraTheme.type
    val title = stringResource(R.string.daily_challenge)
    val soon = stringResource(R.string.coming_soon)
    BlokoraCard(
        modifier = modifier.clearAndSetSemantics { contentDescription = "$title, $soon" },
        padding = Spacing.md,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(Radius.tile)
                    .background(colors.surfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Icon(BlokoraIcon.Calendar, contentDescription = null, tint = Aqua)
            }
            Spacer(Modifier.width(Spacing.sm))
            Column(
                Modifier
                    .weight(1f)
                    .alpha(0.75f),
            ) {
                Text(text = title, style = type.title.copy(fontSize = 15.sp), color = colors.textPrimary)
                Text(text = stringResource(R.string.daily_challenge_description), style = type.bodySmall, color = colors.textSecondary)
            }
            Spacer(Modifier.width(Spacing.xs))
            PixelTag(text = soon, color = colors.textSecondary)
        }
    }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun HomePreview() {
    BlokoraTheme(darkTheme = true) {
        HomeScreen(
            state = HomeUiState(
                isLoading = false,
                stats = PlayerStats(bestScore = 12480, gamesPlayed = 37, totalLinesCleared = 412, bestCombo = 4),
                hasSavedGame = true,
            ),
            onPlay = {},
            onNewGame = {},
            onSettings = {},
            onProfile = {},
        )
    }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun HomeLightPreview() {
    BlokoraTheme(darkTheme = false) {
        HomeScreen(state = HomeUiState(isLoading = false), onPlay = {}, onNewGame = {}, onSettings = {}, onProfile = {})
    }
}
