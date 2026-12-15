package com.genoma.blokora.game.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.genoma.blokora.game.BlokoraApplication
import com.genoma.blokora.game.account.AccountService
import com.genoma.blokora.game.account.AccountState
import com.genoma.blokora.game.account.CredentialUi
import com.genoma.blokora.game.account.GoogleSignInResult
import com.genoma.blokora.game.account.SignInProblem
import com.genoma.blokora.game.data.PlayerStats
import com.genoma.blokora.game.data.StatisticsRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class ProfileUiState(
    /** Null while loading. */
    val account: AccountState? = null,
    val stats: PlayerStats = PlayerStats(),
    val photoFile: File? = null,
    val isSigningIn: Boolean = false,
    val problem: SignInProblem? = null,
)

class ProfileViewModel(
    private val accounts: AccountService,
    statistics: StatisticsRepository,
) : ViewModel() {

    private val signIn = MutableStateFlow(SignInStatus())

    val uiState: StateFlow<ProfileUiState> = combine(accounts.account, statistics.stats, signIn) { account, stats, status ->
        ProfileUiState(
            account = account,
            stats = stats,
            photoFile = accounts.photoFile,
            isSigningIn = status.busy,
            problem = status.problem,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    private val _signedOut = Channel<Unit>(Channel.CONFLATED)

    /** Emits after signing out (or leaving guest mode): the app goes back to the login screen. */
    val signedOut: Flow<Unit> = _signedOut.receiveAsFlow()

    /** A guest signs in from their profile. */
    fun signInWithGoogle(ui: CredentialUi) {
        if (signIn.value.busy) return
        signIn.value = SignInStatus(busy = true)
        viewModelScope.launch {
            val result = try {
                accounts.signInWithGoogle(ui)
            } finally {
                signIn.update { it.copy(busy = false) }
            }
            if (result is GoogleSignInResult.Failed) signIn.update { it.copy(problem = result.problem) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            accounts.signOut()
            _signedOut.send(Unit)
        }
    }

    private data class SignInStatus(val busy: Boolean = false, val problem: SignInProblem? = null)

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BlokoraApplication).container
                ProfileViewModel(container.accounts, container.statistics)
            }
        }
    }
}
