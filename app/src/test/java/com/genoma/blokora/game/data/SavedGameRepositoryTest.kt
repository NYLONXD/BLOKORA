package com.genoma.blokora.game.data

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.genoma.blokora.game.domain.model.GameBoard
import com.genoma.blokora.game.domain.model.GameState
import com.genoma.blokora.game.domain.model.ShapeCatalog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SavedGameRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val harness by lazy { DataStoreHarness(folder, "saved_game") }

    private val shapes = ShapeCatalog.classic.map { it.shape }
    private val inProgress = GameState(
        board = GameBoard.fromRows(
            "11......",
            "11......",
            "........",
            "...2....",
            "...2....",
            "........",
            "........",
            "......33",
        ),
        tray = listOf(shapes[0], null, shapes[5]),
        score = 312,
        comboStreak = 2,
        bestCombo = 3,
        linesCleared = 7,
        moves = 18,
    )

    @After
    fun tearDown() = harness.close()

    @Test
    fun `nothing is saved at first`() = runBlocking {
        val repository = DataStoreSavedGameRepository(harness.store)

        assertNull(repository.load())
        assertFalse(repository.hasSavedGame.first())
    }

    @Test
    fun `a saved game comes back exactly, also after a restart`() = runBlocking {
        DataStoreSavedGameRepository(harness.store).save(inProgress)

        val restarted = DataStoreSavedGameRepository(harness.reopen())

        assertEquals(inProgress, restarted.load())
        assertTrue(restarted.hasSavedGame.first())
    }

    @Test
    fun `a fresh or finished game is not offered to continue`() = runBlocking {
        val repository = DataStoreSavedGameRepository(harness.store)

        repository.save(inProgress.copy(moves = 0))
        assertFalse(repository.hasSavedGame.first())

        repository.save(inProgress.copy(isGameOver = true))
        assertFalse(repository.hasSavedGame.first())
    }

    @Test
    fun `clear removes the saved game`() = runBlocking {
        val repository = DataStoreSavedGameRepository(harness.store)
        repository.save(inProgress)

        repository.clear()

        assertNull(repository.load())
        assertFalse(repository.hasSavedGame.first())
    }

    @Test
    fun `an unreadable save is ignored`() = runBlocking {
        harness.store.edit { it[stringPreferencesKey("game")] = "v1;8;garbage" }
        val repository = DataStoreSavedGameRepository(harness.store)

        assertNull(repository.load())
        assertFalse(repository.hasSavedGame.first())
    }
}
