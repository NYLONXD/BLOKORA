package com.genoma.blokora.game.presentation.splash

import com.genoma.blokora.game.presentation.MainDispatcherRule
import com.genoma.blokora.game.presentation.game.FakeGamePreferences
import com.genoma.blokora.game.presentation.game.FakeSavedGameRepository
import com.genoma.blokora.game.presentation.game.FakeStatisticsRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SplashViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun `goes home once saved data has loaded`() {
        val vm = SplashViewModel(FakeGamePreferences(), FakeStatisticsRepository(), FakeSavedGameRepository())

        assertEquals(StartDestination.Home, vm.destination.value)
    }
}
