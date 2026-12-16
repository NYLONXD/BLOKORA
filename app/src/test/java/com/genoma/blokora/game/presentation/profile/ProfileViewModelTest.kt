package com.genoma.blokora.game.presentation.profile

import com.genoma.blokora.game.account.accountService
import com.genoma.blokora.game.account.AccountState
import com.genoma.blokora.game.account.FakeAccountRepository
import com.genoma.blokora.game.account.FakeGoogleAuth
import com.genoma.blokora.game.account.FakeProfilePhotos
import com.genoma.blokora.game.account.GoogleSignInResult
import com.genoma.blokora.game.account.NoUi
import com.genoma.blokora.game.account.SignInProblem
import com.genoma.blokora.game.account.profile
import com.genoma.blokora.game.data.PlayerStats
import com.genoma.blokora.game.presentation.MainDispatcherRule
import com.genoma.blokora.game.presentation.game.FakeStatisticsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ProfileViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeAccountRepository(AccountState.SignedIn(profile()))
    private val google = FakeGoogleAuth(GoogleSignInResult.Cancelled, signedInAs = profile().id)
    private val stats = FakeStatisticsRepository(PlayerStats(bestScore = 640, gamesPlayed = 9))

    private fun viewModel(scope: CoroutineScope) =
        ProfileViewModel(accountService(repository, google, FakeProfilePhotos(), scope, stats), stats)

    @Test
    fun `shows the profile and the stats`() = runTest(main.dispatcher) {
        val vm = viewModel(backgroundScope)
        backgroundScope.launch { vm.uiState.collect {} }

        val state = vm.uiState.value
        assertEquals(AccountState.SignedIn(profile()), state.account)
        assertEquals(640, state.stats.bestScore)
    }

    @Test
    fun `signing out takes the account's stats off the phone and leaves the profile`() = runTest(main.dispatcher) {
        val vm = viewModel(backgroundScope)

        vm.signOut()

        vm.signedOut.first()
        assertEquals(AccountState.Undecided, repository.current.value)
        assertEquals(1, google.signOuts)
        assertEquals(PlayerStats(), stats.current.value)
    }

    @Test
    fun `a guest can sign in from the profile`() = runTest(main.dispatcher) {
        repository.current.value = AccountState.Guest
        val vm = viewModel(backgroundScope)
        backgroundScope.launch { vm.uiState.collect {} }

        google.result = GoogleSignInResult.Failed(SignInProblem.Interrupted)
        vm.signInWithGoogle(NoUi)
        assertEquals(SignInProblem.Interrupted, vm.uiState.value.problem)

        google.result = GoogleSignInResult.Success(profile(name = "Guest Now", photoUrl = null))
        vm.signInWithGoogle(NoUi)
        assertEquals(AccountState.SignedIn(profile(name = "Guest Now", photoUrl = null)), vm.uiState.value.account)
        assertEquals(null, vm.uiState.value.problem)
    }
}
