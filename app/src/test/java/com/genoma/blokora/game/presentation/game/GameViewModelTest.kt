package com.genoma.blokora.game.presentation.game

import androidx.lifecycle.SavedStateHandle
import com.genoma.blokora.game.data.GameRecord
import com.genoma.blokora.game.data.PlayerStats
import com.genoma.blokora.game.domain.engine.GameController
import com.genoma.blokora.game.domain.engine.TestBoards
import com.genoma.blokora.game.domain.engine.TestShapes.dot
import com.genoma.blokora.game.domain.engine.TestShapes.i2
import com.genoma.blokora.game.domain.engine.TestShapes.o2
import com.genoma.blokora.game.domain.engine.TrayGenerator
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.GameState
import com.genoma.blokora.game.domain.model.Position
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModelTest {

    private val savedGames = FakeSavedGameRepository()
    private val stats = FakeStatisticsRepository(PlayerStats(bestScore = 100))
    private val preferences = FakeGamePreferences()
    private val feedback = RecordingFeedback()

    /** Always deals two 2×2 squares and a dot. */
    private val controller = GameController(TrayGenerator { listOf(o2, o2, dot) })

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(newGame: Boolean = false, handle: SavedStateHandle = SavedStateHandle(mapOf(GameViewModel.ARG_NEW_GAME to newGame))) =
        GameViewModel(handle, controller, savedGames, stats, preferences, feedback)

    private fun GameViewModel.drop(slot: Int, row: Float, col: Float): Boolean {
        assertTrue(onDragStart(slot))
        onDragMove(slot, row, col)
        return onDragEnd(slot)
    }

    @Test
    fun `starts and saves a new game when nothing is saved`() {
        val vm = viewModel()

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertTrue(state.board.isCompletelyEmpty)
        assertEquals(listOf(o2, o2, dot), state.tray)
        assertEquals(100, state.bestScore)
        assertNotNull(savedGames.saved.value)
    }

    @Test
    fun `continues the saved game`() {
        val board = GameBoard.empty().withCells(listOf(Position(7, 7)), 3)
        savedGames.saved.value = GameState(board = board, tray = listOf(dot, null, i2), score = 42, moves = 5)

        val state = viewModel().uiState.value

        assertEquals(board, state.board)
        assertEquals(42, state.score)
        assertEquals(listOf(dot, null, i2), state.tray)
    }

    @Test
    fun `new game argument abandons the saved game once, then resumes after recreation`() {
        savedGames.saved.value = GameState(board = GameBoard.empty(), tray = listOf(dot, dot, dot), score = 42, moves = 5)
        val handle = SavedStateHandle(mapOf(GameViewModel.ARG_NEW_GAME to true))

        val first = viewModel(handle = handle).uiState.value
        assertEquals(0, first.score)
        assertEquals(listOf(GameRecord(score = 42, linesCleared = 0, bestCombo = 0)), stats.records)

        // Same handle after process death: the flag was consumed, so the new game is resumed.
        savedGames.saved.value = savedGames.saved.value!!.copy(score = 7)
        assertEquals(7, viewModel(handle = handle).uiState.value.score)
    }

    @Test
    fun `dragging over the board shows where the piece lands and which lines it completes`() {
        val board = GameBoard.fromRows(
            "######..",
            "######..",
            "........",
            "........",
            "........",
            "........",
            "........",
            "........"
        )
        savedGames.saved.value = GameState(board = board, tray = listOf(o2, dot, dot))
        val vm = viewModel()

        vm.onDragStart(0)
        vm.onDragMove(0, row = 0.2f, col = 5.8f)

        val preview = vm.uiState.value.preview!!
        assertTrue(preview.isValid)
        assertEquals(Position(0, 6), preview.origin)
        assertEquals(listOf(0, 1), preview.completingRows)
        assertEquals(listOf("pickUp"), feedback.events)
    }

    @Test
    fun `dragging over occupied cells shows an invalid preview, and off the board shows none`() {
        savedGames.saved.value = GameState(board = TestBoards.onlyDotsFit(), tray = listOf(o2, dot, dot))
        val vm = viewModel()

        vm.onDragStart(0)
        vm.onDragMove(0, 3f, 3f)
        assertFalse(vm.uiState.value.preview!!.isValid)

        vm.onDragMove(0, -5f, 3f)
        assertNull(vm.uiState.value.preview)
    }

    @Test
    fun `dropping on a valid spot places the piece, scores it and saves`() {
        val vm = viewModel()

        assertTrue(vm.drop(slot = 0, row = 3.1f, col = 4.2f))

        val state = vm.uiState.value
        assertEquals(o2.colorIndex, state.board[3, 4])
        assertEquals(4, state.score)
        assertEquals(listOf(null, o2, dot), state.tray)
        assertEquals(4, state.lastMove!!.points)
        assertEquals(state.board, savedGames.saved.value!!.board)
        assertEquals(listOf("pickUp", "place"), feedback.events)
    }

    @Test
    fun `dropping on an invalid spot changes nothing and the piece goes back`() {
        savedGames.saved.value = GameState(board = TestBoards.onlyDotsFit(), tray = listOf(o2, dot, dot))
        val vm = viewModel()
        val before = vm.uiState.value

        assertFalse(vm.drop(slot = 0, row = 3f, col = 3f))

        assertEquals(before.board, vm.uiState.value.board)
        assertEquals(before.tray, vm.uiState.value.tray)
        assertNull(vm.uiState.value.draggingSlot)
        assertEquals("invalid", feedback.events.last())
    }

    @Test
    fun `nothing can be dragged while paused`() {
        val vm = viewModel()

        vm.pause()

        assertFalse(vm.onDragStart(0))
        vm.resume()
        assertTrue(vm.onDragStart(0))
    }

    @Test
    fun `game over records the game once and clears the saved game`() {
        savedGames.saved.value = GameState(board = TestBoards.onlyDotsFit(), tray = listOf(dot, i2, null), score = 150, moves = 30)
        val vm = viewModel()

        assertTrue(vm.drop(slot = 0, row = 0f, col = 0f))

        val summary = vm.uiState.value.gameOver!!
        assertEquals(151, summary.score)
        assertEquals(100, summary.previousBest)
        assertTrue(summary.isNewBest)
        assertEquals(51, summary.improvement)
        assertEquals(1, stats.records.size)
        assertNull(savedGames.saved.value)
        assertEquals("gameOver:true", feedback.events.last())
        assertFalse(vm.onDragStart(1))
    }

    @Test
    fun `a finished game can't be paused, and play again starts fresh without counting it twice`() {
        savedGames.saved.value = GameState(board = TestBoards.onlyDotsFit(), tray = listOf(dot, i2, null), score = 150, moves = 30)
        val vm = viewModel()
        vm.drop(slot = 0, row = 0f, col = 0f)

        vm.pause()
        assertFalse(vm.uiState.value.isPaused)

        vm.restart()

        val state = vm.uiState.value
        assertNull(state.gameOver)
        assertTrue(state.isInteractive)
        assertEquals(0, state.score)
        assertEquals(1, stats.records.size)
        assertTrue(vm.onDragStart(0))
    }

    @Test
    fun `restart from the pause menu resumes play on a new board`() {
        val vm = viewModel()
        vm.drop(slot = 0, row = 0f, col = 0f)
        vm.pause()

        vm.restart()

        assertFalse(vm.uiState.value.isPaused)
        assertTrue(vm.uiState.value.board.isCompletelyEmpty)
        assertTrue(vm.onDragStart(0))
    }

    @Test
    fun `restart counts the unfinished game and deals a new one`() {
        val vm = viewModel()
        vm.drop(slot = 0, row = 0f, col = 0f)

        vm.restart()

        assertEquals(listOf(GameRecord(score = 4, linesCleared = 0, bestCombo = 0)), stats.records)
        assertEquals(0, vm.uiState.value.score)
        assertTrue(vm.uiState.value.board.isCompletelyEmpty)
        assertEquals(0, savedGames.saved.value!!.moves)
    }

    @Test
    fun `sound toggle is saved to the settings`() {
        val vm = viewModel()

        vm.toggleSound()

        assertFalse(vm.uiState.value.soundEnabled)
        assertFalse(preferences.current.value.soundEnabled)
    }
}
