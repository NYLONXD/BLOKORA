package com.genoma.blokora.game.presentation.home

import com.genoma.blokora.game.account.AccountState
import com.genoma.blokora.game.data.PlayerStats
import com.genoma.blokora.game.domain.engine.TestShapes.dot
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.GameState
import com.genoma.blokora.game.presentation.MainDispatcherRule
import com.genoma.blokora.game.presentation.game.FakeSavedGameRepository
import com.genoma.blokora.game.presentation.game.FakeStatisticsRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val stats = FakeStatisticsRepository(PlayerStats(bestScore = 480, gamesPlayed = 3, totalLinesCleared = 12, bestCombo = 2))
    private val savedGames = FakeSavedGameRepository()

    @Test
    fun `shows the lifetime stats`() = runTest(main.dispatcher) {
        val vm = HomeViewModel(stats, savedGames, flowOf(AccountState.Guest), photoFile = null)
        backgroundScope.launch { vm.uiState.collect {} }

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(480, state.stats.bestScore)
        assertEquals(3, state.stats.gamesPlayed)
    }

    @Test
    fun `offers Continue only while a started game is saved`() = runTest(main.dispatcher) {
        val vm = HomeViewModel(stats, savedGames, flowOf(AccountState.Guest), photoFile = null)
        backgroundScope.launch { vm.uiState.collect {} }
        assertFalse(vm.uiState.value.hasSavedGame)

        savedGames.saved.value = GameState(board = GameBoard.empty(), tray = listOf(dot, null, null), moves = 4)
        assertTrue(vm.uiState.value.hasSavedGame)

        savedGames.saved.value = null
        assertFalse(vm.uiState.value.hasSavedGame)
    }

    @Test
    fun `follows stats as they change`() = runTest(main.dispatcher) {
        val vm = HomeViewModel(stats, savedGames, flowOf(AccountState.Guest), photoFile = null)
        backgroundScope.launch { vm.uiState.collect {} }

        stats.reset()

        assertEquals(PlayerStats(), vm.uiState.value.stats)
    }
}
