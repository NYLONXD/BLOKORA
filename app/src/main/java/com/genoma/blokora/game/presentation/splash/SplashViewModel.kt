package com.genoma.blokora.game.presentation.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.genoma.blokora.game.BlokoraApplication
import com.genoma.blokora.game.account.AccountState
import com.genoma.blokora.game.data.GamePreferences
import com.genoma.blokora.game.data.SavedGameRepository
import com.genoma.blokora.game.data.StatisticsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Where the app goes once the splash is done. */
enum class StartDestination {
    /** First launch, or signed out: sign in or play as a guest. */
    Login,
    Home,
}

/**
 * Loads what the first screen needs while the splash is up (who is playing, settings,
 * statistics, the saved game), so the next screen opens complete instead of filling in,
 * then says where to go: Login until the player has signed in or chosen to play as a guest.
 */
class SplashViewModel(
    private val account: Flow<AccountState>,
    private val preferences: GamePreferences,
    private val statistics: StatisticsRepository,
    private val savedGames: SavedGameRepository,
) : ViewModel() {

    private val _destination = MutableStateFlow<StartDestination?>(null)

    /** Null while loading. */
    val destination: StateFlow<StartDestination?> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            val who = account.first()
            preferences.settings.first()
            statistics.stats.first()
            savedGames.hasSavedGame.first()
            _destination.value = if (who == AccountState.Undecided) StartDestination.Login else StartDestination.Home
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BlokoraApplication).container
                SplashViewModel(container.accounts.account, container.preferences, container.statistics, container.savedGames)
            }
        }
    }
}
