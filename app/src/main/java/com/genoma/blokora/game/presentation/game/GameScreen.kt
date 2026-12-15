package com.genoma.blokora.game.presentation.game

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.ShapeCatalog
import com.genoma.blokora.game.presentation.theme.BlokoraTheme
import com.genoma.blokora.game.presentation.theme.Spacing

@Composable
fun GameRoute(
    onHome: () -> Unit,
    viewModel: GameViewModel = viewModel(factory = GameViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    GameScreen(state = state, actions = viewModel, onHome = onHome)
}

/** Sizes of the game screen's parts for the space available. */
private data class GameLayout(val board: Dp, val tray: Dp) {
    companion object {
        private val HorizontalPadding = 20.dp
        private val Header = 96.dp
        private val FeedbackStrip = 40.dp
        private val BoardToTray = 20.dp
        private val BottomMargin = 20.dp
        private val MaxBoard = 560.dp
        private const val TRAY_RATIO = 0.36f

        /** The biggest square board that fits with the header and tray, capped for tablets. */
        fun of(width: Dp, height: Dp): GameLayout {
            val byWidth = width - HorizontalPadding * 2
            val byHeight = (height - Header - FeedbackStrip - BoardToTray - BottomMargin) / (1f + TRAY_RATIO)
            val board = min(min(byWidth, byHeight), MaxBoard).coerceAtLeast(200.dp)
            return GameLayout(board = board, tray = board * TRAY_RATIO)
        }
    }
}

@Composable
fun GameScreen(
    state: GameUiState,
    actions: GameActions,
    onHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BlokoraTheme.colors
    val boardGeometry = remember { BoardGeometry() }
    val trayGeometry = remember { TrayGeometry() }
    val scope = rememberCoroutineScope()
    val drag = remember(actions) { DragController(actions, boardGeometry, trayGeometry, scope) }
    val overlayShown = state.isPaused || state.gameOver != null

    val effects = remember { BoardEffects() }
    LaunchedEffect(state.lastMove) {
        val move = state.lastMove
        if (move == null) effects.stopMove() else effects.play(move)
    }
    val isOver = state.gameOver != null
    LaunchedEffect(isOver) { if (isOver) effects.showGameOver() else effects.hideGameOver() }

    val deal = remember { TrayDeal() }
    deal.expect(state.trayGeneration)
    LaunchedEffect(state.trayGeneration) {
        if (state.trayGeneration > 0) deal.deal(state.trayGeneration)
    }

    // Leaving the app pauses the game, so it never runs on unseen.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { actions.pause() }
    // Back pauses a running game, closes the pause menu, and leaves a finished game.
    BackHandler(enabled = !state.isLoading) {
        when {
            state.gameOver != null -> onHome()
            state.isPaused -> actions.resume()
            else -> actions.pause()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                // Hidden from screen readers while a menu covers it.
                .then(if (overlayShown) Modifier.clearAndSetSemantics { } else Modifier),
        ) {
            val layout = GameLayout.of(maxWidth, maxHeight)
            val trayCellPx = with(LocalDensity.current) { (layout.board / 8).toPx() } * TRAY_CELL_FRACTION

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GameHeader(
                    score = state.score,
                    best = state.displayBest,
                    soundEnabled = state.soundEnabled,
                    onPause = actions::pause,
                    onToggleSound = actions::toggleSound,
                    scoreText = { AnimatedScoreText(it, animate = state.lastMove != null) },
                    modifier = Modifier
                        .width(layout.board + 8.dp)
                        .padding(top = Spacing.sm),
                )
                Spacer(Modifier.weight(1f))
                MoveFeedback(
                    lastMove = state.lastMove,
                    modifier = Modifier
                        .width(layout.board)
                        .height(40.dp),
                )
                BoardView(
                    board = state.board,
                    preview = state.preview,
                    geometry = boardGeometry,
                    overlay = effects,
                    modifier = Modifier.size(layout.board),
                )
                Spacer(Modifier.height(20.dp))
                TrayView(
                    tray = state.tray,
                    draggingSlot = drag.activeSlot,
                    trayCellSize = trayCellPx,
                    geometry = trayGeometry,
                    modifier = Modifier
                        .width(layout.board)
                        .height(layout.tray),
                    pieceScale = deal::scale,
                    slotModifier = { slot ->
                        Modifier.dragSource(slot, state.tray[slot], drag) { trayGeometry.slotOrigins[slot] }
                    },
                )
                Spacer(Modifier.weight(0.6f))
                Spacer(Modifier.height(20.dp))
            }
        }
        DragLayer(drag, blocked = state.preview?.isValid == false)
        PauseOverlay(
            visible = state.isPaused && state.gameOver == null,
            score = state.score,
            best = state.displayBest,
            onResume = actions::resume,
            onRestart = actions::restart,
            onHome = onHome,
        )
        GameOverOverlay(summary = state.gameOver, onPlayAgain = actions::restart, onHome = onHome)
    }
}

@Preview(widthDp = 393, heightDp = 852)
@Composable
private fun GameScreenPreview() {
    val shapes = ShapeCatalog.classic.map { it.shape }
    val board = GameBoard.fromRows(
        "........",
        "........",
        "..11....",
        "..11.3..",
        "22..433.",
        "22.444..",
        "5555.6..",
        "5555.66.",
    )
    BlokoraTheme {
        GameScreen(
            state = GameUiState(
                isLoading = false,
                board = board,
                tray = listOf<BlockShape?>(shapes[6], shapes[20], shapes[3]),
                score = 1240,
                bestScore = 4860,
            ),
            actions = GameActions.None,
            onHome = {},
        )
    }
}
