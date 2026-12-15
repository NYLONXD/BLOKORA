package com.genoma.blokora.game.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.genoma.blokora.game.BlokoraApplication
import com.genoma.blokora.game.account.AccountState
import com.genoma.blokora.game.data.PlayerStats
import com.genoma.blokora.game.data.SavedGameRepository
import com.genoma.blokora.game.data.StatisticsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.io.File

data class HomeUiState(
    val isLoading: Boolean = true,
    val stats: PlayerStats = PlayerStats(),
    /** True while there is an unfinished game: Play becomes Continue, and New game appears. */
    val hasSavedGame: Boolean = false,
    /** Who is playing, for the avatar in the top bar; null while loading. */
    val account: AccountState? = null,
    val photoFile: File? = null,
)

class HomeViewModel(
    statistics: StatisticsRepository,
    savedGames: SavedGameRepository,
    account: Flow<AccountState>,
    photoFile: File?,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> =
        combine(statistics.stats, savedGames.hasSavedGame, account) { stats, saved, who ->
            HomeUiState(isLoading = false, stats = stats, hasSavedGame = saved, account = who, photoFile = photoFile)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BlokoraApplication).container
                HomeViewModel(container.statistics, container.savedGames, container.accounts.account, container.accounts.photoFile)
            }
        }
    }
}
