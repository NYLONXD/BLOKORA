package com.genoma.blokora.game.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.genoma.blokora.game.domain.model.GameState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Keeps the unfinished game, so it survives leaving the app and the app being killed. */
interface SavedGameRepository {
    /** True while there is an unfinished game to continue. */
    val hasSavedGame: Flow<Boolean>

    suspend fun load(): GameState?
    suspend fun save(state: GameState)
    suspend fun clear()
}

class DataStoreSavedGameRepository(
    private val dataStore: DataStore<Preferences>,
    private val codec: GameStateCodec = GameStateCodec(),
) : SavedGameRepository {

    override val hasSavedGame: Flow<Boolean> = dataStore.safeData()
        .map { prefs -> prefs[GAME]?.let(codec::decode)?.let { !it.isGameOver && it.moves > 0 } ?: false }
        .distinctUntilChanged()

    override suspend fun load(): GameState? = dataStore.safeData().first()[GAME]?.let(codec::decode)

    override suspend fun save(state: GameState) {
        val encoded = codec.encode(state)
        dataStore.edit { it[GAME] = encoded }
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(GAME) }
    }

    private companion object {
        val GAME = stringPreferencesKey("game")
    }
}
