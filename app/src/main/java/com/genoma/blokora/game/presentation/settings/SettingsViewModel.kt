package com.genoma.blokora.game.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.genoma.blokora.game.BlokoraApplication
import com.genoma.blokora.game.account.AccountState
import com.genoma.blokora.game.data.GamePreferences
import com.genoma.blokora.game.data.Settings
import com.genoma.blokora.game.data.StatisticsRepository
import com.genoma.blokora.game.data.ThemeMode
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isLoading: Boolean = true,
    val settings: Settings = Settings(),
    /** Who is playing, for the account row; null while loading. */
    val account: AccountState? = null,
)

/** One-off messages for the settings screen. */
enum class SettingsMessage { StatisticsReset }

class SettingsViewModel(
    private val preferences: GamePreferences,
    private val statistics: StatisticsRepository,
    account: Flow<AccountState>,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(preferences.settings, account) { settings, who ->
        SettingsUiState(isLoading = false, settings = settings, account = who)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    private val _messages = Channel<SettingsMessage>(Channel.BUFFERED)
    val messages: Flow<SettingsMessage> = _messages.receiveAsFlow()

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setSoundEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setHapticsEnabled(enabled) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    /** Clears best score and totals. Settings and the saved game are kept. */
    fun resetStatistics() {
        viewModelScope.launch {
            statistics.reset()
            _messages.send(SettingsMessage.StatisticsReset)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as BlokoraApplication).container
                SettingsViewModel(container.preferences, container.statistics, container.accounts.account)
            }
        }
    }
}
