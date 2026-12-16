package com.genoma.blokora.game.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Lifetime statistics shown on the home screen. */
data class PlayerStats(
    val bestScore: Int = 0,
    val gamesPlayed: Int = 0,
    val totalLinesCleared: Int = 0,
    val bestCombo: Int = 0,
)

/** The result of one finished game. */
data class GameRecord(val score: Int, val linesCleared: Int, val bestCombo: Int)

interface StatisticsRepository {
    val stats: Flow<PlayerStats>

    /** Adds a finished game to the totals and returns the stats as they were before it. */
    suspend fun recordGame(record: GameRecord): PlayerStats

    /** Overwrites the stats, e.g. with the ones saved in the player's account. */
    suspend fun replace(stats: PlayerStats)

    suspend fun reset()
}

class DataStoreStatisticsRepository(private val dataStore: DataStore<Preferences>) : StatisticsRepository {

    override val stats: Flow<PlayerStats> = dataStore.safeData().map(::read).distinctUntilChanged()

    override suspend fun recordGame(record: GameRecord): PlayerStats {
        var before: PlayerStats? = null
        // Read and write in one transaction, so two quick records can't lose one another.
        val written = dataStore.safeEdit { prefs ->
            val current = read(prefs)
            before = current
            prefs[BEST_SCORE] = maxOf(current.bestScore, record.score)
            prefs[GAMES_PLAYED] = current.gamesPlayed + 1
            prefs[LINES_CLEARED] = current.totalLinesCleared + record.linesCleared
            prefs[BEST_COMBO] = maxOf(current.bestCombo, record.bestCombo)
        }
        return before.takeIf { written } ?: stats.first()
    }

    override suspend fun replace(stats: PlayerStats) {
        dataStore.safeEdit { prefs ->
            prefs[BEST_SCORE] = stats.bestScore
            prefs[GAMES_PLAYED] = stats.gamesPlayed
            prefs[LINES_CLEARED] = stats.totalLinesCleared
            prefs[BEST_COMBO] = stats.bestCombo
        }
    }

    override suspend fun reset() {
        dataStore.safeEdit { it.clear() }
    }

    private fun read(prefs: Preferences) = PlayerStats(
        bestScore = prefs[BEST_SCORE] ?: 0,
        gamesPlayed = prefs[GAMES_PLAYED] ?: 0,
        totalLinesCleared = prefs[LINES_CLEARED] ?: 0,
        bestCombo = prefs[BEST_COMBO] ?: 0,
    )

    private companion object {
        val BEST_SCORE = intPreferencesKey("best_score")
        val GAMES_PLAYED = intPreferencesKey("games_played")
        val LINES_CLEARED = intPreferencesKey("total_lines_cleared")
        val BEST_COMBO = intPreferencesKey("best_combo")
    }
}
