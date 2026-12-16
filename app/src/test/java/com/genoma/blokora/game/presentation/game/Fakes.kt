package com.genoma.blokora.game.presentation.game

import com.genoma.blokora.game.data.GamePreferences
import com.genoma.blokora.game.data.GameRecord
import com.genoma.blokora.game.data.PlayerStats
import com.genoma.blokora.game.data.SavedGameRepository
import com.genoma.blokora.game.data.Settings
import com.genoma.blokora.game.data.StatisticsRepository
import com.genoma.blokora.game.data.ThemeMode
import com.genoma.blokora.game.domain.model.GameState
import com.genoma.blokora.game.feedback.GameFeedback
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeSavedGameRepository(initial: GameState? = null) : SavedGameRepository {
    val saved = MutableStateFlow(initial)
    var saveCount = 0
        private set

    override val hasSavedGame: Flow<Boolean> = saved.map { it != null && !it.isGameOver && it.moves > 0 }
    override suspend fun load(): GameState? = saved.value
    override suspend fun save(state: GameState) {
        saveCount++
        saved.value = state
    }

    override suspend fun clear() {
        saved.value = null
    }
}

class FakeStatisticsRepository(initial: PlayerStats = PlayerStats()) : StatisticsRepository {
    val current = MutableStateFlow(initial)
    val records = mutableListOf<GameRecord>()

    override val stats: Flow<PlayerStats> = current
    override suspend fun recordGame(record: GameRecord): PlayerStats {
        records += record
        val before = current.value
        current.value = PlayerStats(
            bestScore = maxOf(before.bestScore, record.score),
            gamesPlayed = before.gamesPlayed + 1,
            totalLinesCleared = before.totalLinesCleared + record.linesCleared,
            bestCombo = maxOf(before.bestCombo, record.bestCombo),
        )
        return before
    }

    override suspend fun replace(stats: PlayerStats) {
        current.value = stats
    }

    override suspend fun reset() {
        current.value = PlayerStats()
    }
}

class FakeGamePreferences(initial: Settings = Settings()) : GamePreferences {
    val current = MutableStateFlow(initial)
    override val settings: Flow<Settings> = current
    override suspend fun setSoundEnabled(enabled: Boolean) = current.update { it.copy(soundEnabled = enabled) }
    override suspend fun setHapticsEnabled(enabled: Boolean) = current.update { it.copy(hapticsEnabled = enabled) }
    override suspend fun setThemeMode(mode: ThemeMode) = current.update { it.copy(themeMode = mode) }
}

class RecordingFeedback : GameFeedback {
    val events = mutableListOf<String>()
    override fun pickUp() { events += "pickUp" }
    override fun place() { events += "place" }
    override fun clear(lines: Int, comboStreak: Int) { events += "clear:$lines:$comboStreak" }
    override fun invalidDrop() { events += "invalid" }
    override fun gameOver(newBest: Boolean) { events += "gameOver:$newBest" }
}
