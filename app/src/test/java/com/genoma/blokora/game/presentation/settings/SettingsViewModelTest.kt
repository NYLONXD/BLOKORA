package com.genoma.blokora.game.presentation.settings

import com.genoma.blokora.game.account.AccountState
import com.genoma.blokora.game.data.PlayerStats
import com.genoma.blokora.game.data.ThemeMode
import com.genoma.blokora.game.presentation.MainDispatcherRule
import com.genoma.blokora.game.presentation.game.FakeGamePreferences
import com.genoma.blokora.game.presentation.game.FakeStatisticsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class SettingsViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val preferences = FakeGamePreferences()
    private val stats = FakeStatisticsRepository(PlayerStats(bestScore = 900, gamesPlayed = 7))
    // Created inside each test, once the rule has installed the test dispatcher.
    private val vm by lazy { SettingsViewModel(preferences, stats, flowOf(AccountState.Guest)) }

    @Test
    fun `toggles and theme are saved and shown`() = runTest(main.dispatcher) {
        backgroundScope.launch { vm.uiState.collect {} }

        vm.setSoundEnabled(false)
        vm.setHapticsEnabled(false)
        vm.setThemeMode(ThemeMode.DARK)

        val settings = vm.uiState.value.settings
        assertFalse(settings.soundEnabled)
        assertFalse(settings.hapticsEnabled)
        assertEquals(ThemeMode.DARK, settings.themeMode)
        assertEquals(settings, preferences.current.value)
    }

    @Test
    fun `reset clears the statistics and confirms it`() = runTest(main.dispatcher) {
        vm.resetStatistics()

        assertEquals(PlayerStats(), stats.current.value)
        assertEquals(SettingsMessage.StatisticsReset, vm.messages.first())
    }
}
