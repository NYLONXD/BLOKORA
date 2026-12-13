package com.genoma.blokora.game.presentation.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.genoma.blokora.game.BlokoraApplication
import com.genoma.blokora.game.data.GamePreferences
import com.genoma.blokora.game.data.GameRecord
import com.genoma.blokora.game.data.SavedGameRepository
import com.genoma.blokora.game.data.StatisticsRepository
import com.genoma.blokora.game.domain.engine.GameController
import com.genoma.blokora.game.domain.engine.LineClearEngine
import com.genoma.blokora.game.domain.engine.MoveResult
import com.genoma.blokora.game.domain.engine.PlacementOutcome
import com.genoma.blokora.game.domain.engine.PlacementSnapper
import com.genoma.blokora.game.domain.engine.SnapResult
import com.genoma.blokora.game.domain.model.BlockShape
import com.genoma.blokora.game.domain.model.GameState
import com.genoma.blokora.game.domain.model.Position
import com.genoma.blokora.game.feedback.GameFeedback
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Screen state for a game. Game rules live in [GameController]; this class turns touch
 * events into moves, keeps the UI state, saves progress after every move and records
 * statistics when a game ends.
 */
class GameViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val controller: GameController,
    private val savedGames: SavedGameRepository,
    private val statistics: StatisticsRepository,
    private val preferences: GamePreferences,
    private val feedback: GameFeedback,
) : ViewModel(), GameActions {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    private var game: GameState? = null
    private var moveCounter = 0L
    private var saveJob: Job? = null

    /** True once the current game has been added to the statistics. */
    private var gameRecorded = false

    init {
        statistics.stats.map { it.bestScore }
            .onEach { best -> _uiState.update { it.copy(bestScore = best) } }
            .launchIn(viewModelScope)
        preferences.settings.map { it.soundEnabled }
            .onEach { enabled -> _uiState.update { it.copy(soundEnabled = enabled) } }
            .launchIn(viewModelScope)
        viewModelScope.launch { startOrResume() }
    }

    private suspend fun startOrResume() {
        val forceNewGame = savedStateHandle.get<Boolean>(ARG_NEW_GAME) == true
        // Consumed once: if the process is killed and restored, the game resumes instead of restarting.
        savedStateHandle[ARG_NEW_GAME] = false

        val saved = savedGames.load()?.takeUnless { it.isGameOver }
        if (saved != null && !forceNewGame) {
            show(saved, dealt = true, move = null)
            return
        }
        if (saved != null && saved.moves > 0) statistics.recordGame(saved.toRecord())
        startNewGame()
    }

    // ---- Dragging -------------------------------------------------------------------------

    /** Picks up the piece in [slot]. Returns false when it can't be dragged right now. */
    override fun onDragStart(slot: Int): Boolean {
        val state = _uiState.value
        if (!state.isInteractive || state.draggingSlot != null) return false
        // The last move can end the game a moment before the summary is ready.
        if (game?.isGameOver == true) return false
        if (game?.tray?.getOrNull(slot) == null) return false
        _uiState.update { it.copy(draggingSlot = slot, preview = null) }
        feedback.pickUp()
        return true
    }

    /**
     * Updates the preview while dragging. [row] and [col] give the piece's top-left corner in
     * board cells (fractional, may be outside the board).
     */
    override fun onDragMove(slot: Int, row: Float, col: Float) {
        val state = _uiState.value
        if (state.draggingSlot != slot) return
        val current = game ?: return
        val shape = current.tray.getOrNull(slot) ?: return
        val snap = PlacementSnapper.resolve(current.board, shape, row, col)
        val existing = state.preview
        if (snap != null && existing != null && existing.origin == snap.origin && existing.isValid == snap.isValid) return
        if (snap == null && existing == null) return
        _uiState.update { it.copy(preview = snap?.let { s -> buildPreview(current, slot, shape, s) }) }
    }

    /** Drops the dragged piece. Returns true if it was placed, false if it should fly back. */
    override fun onDragEnd(slot: Int): Boolean {
        val preview = _uiState.value.preview
        _uiState.update { it.copy(draggingSlot = null, preview = null) }
        if (preview == null || preview.slot != slot) return false
        if (!preview.isValid) {
            feedback.invalidDrop()
            return false
        }
        return place(slot, preview.origin)
    }

    override fun onDragCancel() {
        _uiState.update { it.copy(draggingSlot = null, preview = null) }
    }

    private fun buildPreview(state: GameState, slot: Int, shape: BlockShape, snap: SnapResult): PlacementPreview {
        val cells = shape.cellsAt(snap.origin).filter(state.board::isInside)
        if (!snap.isValid) {
            return PlacementPreview(slot, snap.origin, cells, shape.colorIndex, isValid = false)
        }
        val lines = LineClearEngine.findCompletedLines(state.board.withCells(cells, shape.colorIndex))
        return PlacementPreview(
            slot = slot,
            origin = snap.origin,
            cells = cells,
            colorIndex = shape.colorIndex,
            isValid = true,
            completingRows = lines.rows,
            completingCols = lines.cols,
        )
    }

    // ---- Moves ----------------------------------------------------------------------------

    private fun place(slot: Int, origin: Position): Boolean {
        val current = game ?: return false
        return when (val outcome = controller.place(current, slot, origin)) {
            is PlacementOutcome.Rejected -> {
                feedback.invalidDrop()
                false
            }

            is PlacementOutcome.Placed -> {
                onPlaced(outcome.result)
                true
            }
        }
    }

    private fun onPlaced(result: MoveResult) {
        val next = result.state
        val lines = result.clearedLines
        val event = MoveEvent(
            id = ++moveCounter,
            placedCells = result.placedCells,
            colorIndex = result.shape.colorIndex,
            clearedCells = lines.cells(next.board.size).map { ClearedCell(it, result.boardBeforeClear[it]) },
            clearedRows = lines.rows,
            clearedCols = lines.cols,
            points = result.score.total,
            linesCleared = lines.lineCount,
            comboStreak = next.comboStreak,
        )
        show(next, dealt = result.trayRefilled, move = event)

        if (lines.isEmpty) feedback.place() else feedback.clear(lines.lineCount, next.comboStreak)

        if (next.isGameOver) finishGame(next) else persist(next)
    }

    private fun finishGame(final: GameState) {
        if (gameRecorded) return
        gameRecorded = true
        saveJob?.cancel()
        viewModelScope.launch {
            savedGames.clear()
            val before = statistics.recordGame(final.toRecord())
            val summary = GameOverSummary(
                score = final.score,
                previousBest = before.bestScore,
                linesCleared = final.linesCleared,
                bestCombo = final.bestCombo,
                moves = final.moves,
            )
            feedback.gameOver(summary.isNewBest)
            _uiState.update { it.copy(gameOver = summary, draggingSlot = null, preview = null) }
        }
    }

    // ---- Game controls --------------------------------------------------------------------

    /** Starts a new game. An unfinished game with moves still counts towards the statistics. */
    override fun restart() {
        val abandoned = game?.takeIf { !it.isGameOver && it.moves > 0 && !gameRecorded }
        startNewGame()
        if (abandoned != null) viewModelScope.launch { statistics.recordGame(abandoned.toRecord()) }
    }

    override fun pause() {
        val state = _uiState.value
        if (state.isLoading || state.gameOver != null || game?.isGameOver == true) return
        _uiState.update { it.copy(isPaused = true, draggingSlot = null, preview = null) }
    }

    override fun resume() {
        _uiState.update { it.copy(isPaused = false) }
    }

    override fun toggleSound() {
        val enabled = !_uiState.value.soundEnabled
        _uiState.update { it.copy(soundEnabled = enabled) }
        viewModelScope.launch { preferences.setSoundEnabled(enabled) }
    }

    private fun startNewGame() {
        gameRecorded = false
        val fresh = controller.newGame()
        _uiState.update { it.copy(isPaused = false, gameOver = null, draggingSlot = null, preview = null) }
        show(fresh, dealt = true, move = null)
        persist(fresh)
    }

    private fun show(state: GameState, dealt: Boolean, move: MoveEvent?) {
        game = state
        _uiState.update {
            it.copy(
                isLoading = false,
                board = state.board,
                tray = state.tray,
                trayGeneration = if (dealt) it.trayGeneration + 1 else it.trayGeneration,
                score = state.score,
                comboStreak = state.comboStreak,
                lastMove = move,
            )
        }
    }

    private fun persist(state: GameState) {
        saveJob?.cancel()
        saveJob = viewModelScope.launch { savedGames.save(state) }
    }

    private fun GameState.toRecord() = GameRecord(score = score, linesCleared = linesCleared, bestCombo = bestCombo)

    companion object {
        /** Navigation argument: `true` to start a new game instead of continuing the saved one. */
        const val ARG_NEW_GAME = "newGame"

        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BlokoraApplication).container
                GameViewModel(
                    savedStateHandle = createSavedStateHandle(),
                    controller = container.newGameController(),
                    savedGames = container.savedGames,
                    statistics = container.statistics,
                    preferences = container.preferences,
                    feedback = container.feedback,
                )
            }
        }
    }
}
