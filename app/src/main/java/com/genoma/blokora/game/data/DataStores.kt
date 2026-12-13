package com.genoma.blokora.game.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import java.io.IOException

// One file per concern, so resetting statistics can never touch settings or the saved game.
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")
val Context.statisticsDataStore: DataStore<Preferences> by preferencesDataStore(name = "statistics")
val Context.savedGameDataStore: DataStore<Preferences> by preferencesDataStore(name = "saved_game")

/** Reads fall back to defaults if the file can't be read, instead of crashing the app. */
internal fun DataStore<Preferences>.safeData(): Flow<Preferences> =
    data.catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
