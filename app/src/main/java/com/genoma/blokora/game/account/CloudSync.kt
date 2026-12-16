package com.genoma.blokora.game.account

import com.genoma.blokora.game.data.GameRecord
import com.genoma.blokora.game.data.PlayerStats
import com.genoma.blokora.game.data.StatisticsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Keeps the stats on the phone and in the player's account in step. The phone's copy is what
 * the game reads, so it plays the same offline; while signed in, every finished game is also
 * added to the account, and the account's stats come down when the app starts.
 *
 * Totals are sent as additions and bests only ever go up, so playing on two phones adds up
 * instead of one phone overwriting the other.
 */
class CloudSync(
    private val cloud: CloudStore,
    private val local: StatisticsRepository,
    private val currentUserId: () -> String?,
    private val scope: CoroutineScope,
) {
    /** After signing in: a guest's scores join the account, then the account's come down. */
    suspend fun signedIn(profile: UserProfile) {
        val uid = profile.id
        cloud.saveProfile(uid, profile)
        val guest = local.stats.first()
        if (guest != PlayerStats()) {
            cloud.addGames(uid, guest.gamesPlayed, guest.totalLinesCleared)
            cloud.raiseBests(uid, guest.bestScore, guest.bestCombo)
        }
        pull(uid)
    }

    /** On app start: brings down scores from the player's other phones. */
    suspend fun refresh() {
        pull(currentUserId() ?: return)
    }

    fun gameRecorded(record: GameRecord, before: PlayerStats) {
        val uid = currentUserId() ?: return
        cloud.addGames(uid, games = 1, linesCleared = record.linesCleared)
        if (record.score > before.bestScore || record.bestCombo > before.bestCombo) {
            scope.launch {
                cloud.raiseBests(uid, maxOf(record.score, before.bestScore), maxOf(record.bestCombo, before.bestCombo))
            }
        }
    }

    fun statsReset() {
        cloud.resetStats(currentUserId() ?: return)
    }

    /** Deletes the player's cloud data; throws if it can't be done now. */
    suspend fun deleteCloudData(uid: String) = cloud.delete(uid)

    private suspend fun pull(uid: String) {
        val saved = cloud.loadStats(uid) ?: return
        val mine = local.stats.first()
        val merged = mine.maxWith(saved)
        if (merged != mine) local.replace(merged)
        if (merged.bestScore > saved.bestScore || merged.bestCombo > saved.bestCombo) {
            cloud.raiseBests(uid, merged.bestScore, merged.bestCombo)
        }
    }
}

/**
 * Field by field, the higher of two sets of stats. The account's totals include every phone's
 * games (and this phone's unsent ones), so the higher total is the up-to-date one.
 */
fun PlayerStats.maxWith(other: PlayerStats) = PlayerStats(
    bestScore = maxOf(bestScore, other.bestScore),
    gamesPlayed = maxOf(gamesPlayed, other.gamesPlayed),
    totalLinesCleared = maxOf(totalLinesCleared, other.totalLinesCleared),
    bestCombo = maxOf(bestCombo, other.bestCombo),
)

/** The stats the app uses: the phone's copy, with each change passed on to [sync]. */
class SyncedStatisticsRepository(
    private val local: StatisticsRepository,
    private val sync: CloudSync,
) : StatisticsRepository {

    override val stats: Flow<PlayerStats> = local.stats

    override suspend fun recordGame(record: GameRecord): PlayerStats =
        local.recordGame(record).also { before -> sync.gameRecorded(record, before) }

    override suspend fun replace(stats: PlayerStats) = local.replace(stats)

    /** Resets the stats here and in the account. */
    override suspend fun reset() {
        local.reset()
        sync.statsReset()
    }
}
