package com.genoma.blokora.game.data

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GamePreferencesTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val harness by lazy { DataStoreHarness(folder, "settings") }

    @After
    fun tearDown() = harness.close()

    @Test
    fun `defaults are sound on, haptics on, system theme`() = runBlocking {
        val preferences = DataStoreGamePreferences(harness.store)

        assertEquals(Settings(soundEnabled = true, hapticsEnabled = true, themeMode = ThemeMode.SYSTEM), preferences.settings.first())
    }

    @Test
    fun `every setting is saved and survives a restart`() = runBlocking {
        val preferences = DataStoreGamePreferences(harness.store)

        preferences.setSoundEnabled(false)
        preferences.setHapticsEnabled(false)
        preferences.setThemeMode(ThemeMode.DARK)

        val expected = Settings(soundEnabled = false, hapticsEnabled = false, themeMode = ThemeMode.DARK)
        assertEquals(expected, preferences.settings.first())
        assertEquals(expected, DataStoreGamePreferences(harness.reopen()).settings.first())
    }

    @Test
    fun `an unknown theme falls back to the system theme`() = runBlocking {
        harness.store.edit { it[stringPreferencesKey("theme_mode")] = "SEPIA" }

        assertEquals(ThemeMode.SYSTEM, DataStoreGamePreferences(harness.store).settings.first().themeMode)
    }
}
