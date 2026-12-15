package com.genoma.blokora.game.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.genoma.blokora.game.BlokoraApplication
import com.genoma.blokora.game.data.PlayerStats
import com.genoma.blokora.game.data.SavedGameRepository
import com.genoma.blokora.game.data.StatisticsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val isLoading: Boolean = true,
    val stats: PlayerStats = PlayerStats(),
    /** True while there is an unfinished game: Play becomes Continue, and New game appears. */
    val hasSavedGame: Boolean = false,
)

class HomeViewModel(
    statistics: StatisticsRepository,
    savedGames: SavedGameRepository,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(statistics.stats, savedGames.hasSavedGame) { stats, saved ->
        HomeUiState(isLoading = false, stats = stats, hasSavedGame = saved)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BlokoraApplication).container
                HomeViewModel(container.statistics, container.savedGames)
            }
        }
    }
}
