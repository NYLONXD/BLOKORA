package com.genoma.blokora.game.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.genoma.blokora.game.BlokoraApplication
import com.genoma.blokora.game.account.AccountService
import com.genoma.blokora.game.account.CredentialUi
import com.genoma.blokora.game.account.GoogleSignInResult
import com.genoma.blokora.game.account.SignInProblem
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    /** True while Google's picker is open or the profile is being saved. */
    val isBusy: Boolean = false,
    /** Why the last attempt failed; null when there's nothing to show. */
    val problem: SignInProblem? = null,
)

class LoginViewModel(private val accounts: AccountService) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _done = Channel<Unit>(Channel.CONFLATED)

    /** Emits once the player has signed in or chosen to play as a guest. */
    val done: Flow<Unit> = _done.receiveAsFlow()

    fun signInWithGoogle(ui: CredentialUi) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, problem = null) }
        viewModelScope.launch {
            val result = try {
                accounts.signInWithGoogle(ui)
            } finally {
                _uiState.update { it.copy(isBusy = false) }
            }
            when (result) {
                is GoogleSignInResult.Success -> _done.send(Unit)
                GoogleSignInResult.Cancelled -> Unit
                is GoogleSignInResult.Failed -> _uiState.update { it.copy(problem = result.problem) }
            }
        }
    }

    fun continueAsGuest() {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            accounts.continueAsGuest()
            _done.send(Unit)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BlokoraApplication).container
                LoginViewModel(container.accounts)
            }
        }
    }
}
