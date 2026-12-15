package com.genoma.blokora.game.presentation.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.genoma.blokora.game.BlokoraApplication
import com.genoma.blokora.game.data.GamePreferences
import com.genoma.blokora.game.data.SavedGameRepository
import com.genoma.blokora.game.data.StatisticsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Where the app goes once the splash is done. */
enum class StartDestination { Home }

/**
 * Loads what the first screen needs while the splash is up (settings, statistics, the saved
 * game), so Home opens complete instead of filling in, then says where to go.
 */
class SplashViewModel(
    private val preferences: GamePreferences,
    private val statistics: StatisticsRepository,
    private val savedGames: SavedGameRepository,
) : ViewModel() {

    private val _destination = MutableStateFlow<StartDestination?>(null)

    /** Null while loading. */
    val destination: StateFlow<StartDestination?> = _destination.asStateFlow()

    init {
        viewModelScope.launch {
            preferences.settings.first()
            statistics.stats.first()
            savedGames.hasSavedGame.first()
            _destination.value = StartDestination.Home
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BlokoraApplication).container
                SplashViewModel(container.preferences, container.statistics, container.savedGames)
            }
        }
    }
}
