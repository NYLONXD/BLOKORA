package com.genoma.blokora.game.presentation.login

import com.genoma.blokora.game.account.accountService
import com.genoma.blokora.game.account.AccountState
import com.genoma.blokora.game.account.FakeAccountRepository
import com.genoma.blokora.game.account.FakeGoogleAuth
import com.genoma.blokora.game.account.FakeProfilePhotos
import com.genoma.blokora.game.account.GoogleSignInResult
import com.genoma.blokora.game.account.NoUi
import com.genoma.blokora.game.account.SignInProblem
import com.genoma.blokora.game.account.profile
import com.genoma.blokora.game.presentation.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule
    val main = MainDispatcherRule()

    private val repository = FakeAccountRepository()
    private val google = FakeGoogleAuth(GoogleSignInResult.Cancelled)

    private fun viewModel(scope: CoroutineScope) =
        LoginViewModel(accountService(repository, google, FakeProfilePhotos(), scope))

    @Test
    fun `signing in finishes the login`() = runTest(main.dispatcher) {
        google.result = GoogleSignInResult.Success(profile(photoUrl = null))
        val vm = viewModel(backgroundScope)

        vm.signInWithGoogle(NoUi)

        vm.done.first()
        assertFalse(vm.uiState.value.isBusy)
        assertEquals(AccountState.SignedIn(profile(photoUrl = null)), repository.current.value)
    }

    @Test
    fun `a failure is shown and the player can try again`() = runTest(main.dispatcher) {
        google.result = GoogleSignInResult.Failed(SignInProblem.NoAccount)
        val vm = viewModel(backgroundScope)

        vm.signInWithGoogle(NoUi)
        assertEquals(SignInProblem.NoAccount, vm.uiState.value.problem)
        assertFalse(vm.uiState.value.isBusy)

        google.result = GoogleSignInResult.Cancelled
        vm.signInWithGoogle(NoUi)
        assertNull(vm.uiState.value.problem)
        assertEquals(2, google.signIns)
    }

    @Test
    fun `cancelling shows nothing and stays on the login`() = runTest(main.dispatcher) {
        val vm = viewModel(backgroundScope)

        vm.signInWithGoogle(NoUi)

        assertEquals(LoginUiState(), vm.uiState.value)
        assertEquals(AccountState.Undecided, repository.current.value)
    }

    @Test
    fun `playing as a guest finishes the login`() = runTest(main.dispatcher) {
        val vm = viewModel(backgroundScope)

        vm.continueAsGuest()

        vm.done.first()
        assertEquals(AccountState.Guest, repository.current.value)
    }
}
