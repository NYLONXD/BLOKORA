package com.genoma.blokora.game.presentation.splash

import com.genoma.blokora.game.account.AccountState
import com.genoma.blokora.game.account.profile
import com.genoma.blokora.game.presentation.MainDispatcherRule
import com.genoma.blokora.game.presentation.game.FakeGamePreferences
import com.genoma.blokora.game.presentation.game.FakeSavedGameRepository
import com.genoma.blokora.game.presentation.game.FakeStatisticsRepository
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SplashViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private fun destinationFor(account: AccountState): StartDestination? =
        SplashViewModel(flowOf(account), FakeGamePreferences(), FakeStatisticsRepository(), FakeSavedGameRepository())
            .destination.value

    @Test
    fun `first launch goes to the login`() {
        assertEquals(StartDestination.Login, destinationFor(AccountState.Undecided))
    }

    @Test
    fun `guests and signed-in players go home`() {
        assertEquals(StartDestination.Home, destinationFor(AccountState.Guest))
        assertEquals(StartDestination.Home, destinationFor(AccountState.SignedIn(profile())))
    }
}
