package com.genoma.blokora.game.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StatisticsRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val harness by lazy { DataStoreHarness(folder, "statistics") }

    @After
    fun tearDown() = harness.close()

    @Test
    fun `starts at zero`() = runBlocking {
        val repository = DataStoreStatisticsRepository(harness.store)

        assertEquals(PlayerStats(), repository.stats.first())
    }

    @Test
    fun `recording a game adds it to the totals and returns the stats from before it`() = runBlocking {
        val repository = DataStoreStatisticsRepository(harness.store)

        val first = repository.recordGame(GameRecord(score = 420, linesCleared = 6, bestCombo = 2))
        val second = repository.recordGame(GameRecord(score = 180, linesCleared = 3, bestCombo = 4))

        assertEquals(PlayerStats(), first)
        assertEquals(PlayerStats(bestScore = 420, gamesPlayed = 1, totalLinesCleared = 6, bestCombo = 2), second)
        assertEquals(
            PlayerStats(bestScore = 420, gamesPlayed = 2, totalLinesCleared = 9, bestCombo = 4),
            repository.stats.first(),
        )
    }

    @Test
    fun `statistics survive a restart`() = runBlocking {
        DataStoreStatisticsRepository(harness.store).recordGame(GameRecord(score = 999, linesCleared = 12, bestCombo = 3))

        val restarted = DataStoreStatisticsRepository(harness.reopen())

        assertEquals(
            PlayerStats(bestScore = 999, gamesPlayed = 1, totalLinesCleared = 12, bestCombo = 3),
            restarted.stats.first(),
        )
    }

    @Test
    fun `reset sets everything back to zero, also after a restart`() = runBlocking {
        val repository = DataStoreStatisticsRepository(harness.store)
        repository.recordGame(GameRecord(score = 50, linesCleared = 1, bestCombo = 1))

        repository.reset()

        assertEquals(PlayerStats(), repository.stats.first())
        assertEquals(PlayerStats(), DataStoreStatisticsRepository(harness.reopen()).stats.first())
    }

    @Test
    fun `a corrupted file reads as empty statistics instead of failing`() = runBlocking {
        harness.close()
        harness.file.writeText("this is not a preferences file")

        val repository = DataStoreStatisticsRepository(harness.reopen())

        assertEquals(PlayerStats(), repository.stats.first())
        repository.recordGame(GameRecord(score = 10, linesCleared = 0, bestCombo = 0))
        assertEquals(10, repository.stats.first().bestScore)
    }
}
