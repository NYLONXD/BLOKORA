package com.genoma.blokora.game.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import java.io.IOException

// One file per concern, so resetting statistics can never touch settings or the saved game.
// A corrupted file is replaced with defaults instead of failing every read.
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)
val Context.statisticsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "statistics",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)
val Context.savedGameDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "saved_game",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)
val Context.accountDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "account",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/** Reads fall back to defaults if the file can't be read, instead of crashing the app. */
internal fun DataStore<Preferences>.safeData(): Flow<Preferences> =
    data.catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }

/**
 * Writes like [edit], but a failed write (disk full, file locked) is skipped instead of
 * crashing the game. Returns whether the write went through.
 */
internal suspend fun DataStore<Preferences>.safeEdit(transform: suspend (MutablePreferences) -> Unit): Boolean =
    try {
        edit(transform)
        true
    } catch (_: IOException) {
        false
    }
