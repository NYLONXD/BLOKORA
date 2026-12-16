package com.genoma.blokora.game.account

import android.util.Log
import com.genoma.blokora.game.data.PlayerStats
import com.google.firebase.FirebaseException
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

/**
 * The player's data in the cloud: one document per signed-in player, holding their profile
 * and lifetime stats. Writes made offline are kept and sent once the phone is back online.
 */
interface CloudStore {
    /** The player's saved stats, or null if there are none yet or they can't be read now. */
    suspend fun loadStats(uid: String): PlayerStats?

    /** Name, email and photo, so the data can be told apart in the console. */
    fun saveProfile(uid: String, profile: UserProfile)

    /** Adds games to the totals. Additions from several phones add up instead of overwriting. */
    fun addGames(uid: String, games: Int, linesCleared: Int)

    /** Raises the saved best score and combo to these if they're higher. Needs a connection. */
    suspend fun raiseBests(uid: String, bestScore: Int, bestCombo: Int)

    fun resetStats(uid: String)

    /** Deletes everything stored for the player. Needs a connection; throws if it fails. */
    suspend fun delete(uid: String)

    /** For builds without a Firebase project: nothing leaves the phone. */
    object None : CloudStore {
        override suspend fun loadStats(uid: String): PlayerStats? = null
        override fun saveProfile(uid: String, profile: UserProfile) = Unit
        override fun addGames(uid: String, games: Int, linesCleared: Int) = Unit
        override suspend fun raiseBests(uid: String, bestScore: Int, bestCombo: Int) = Unit
        override fun resetStats(uid: String) = Unit
        override suspend fun delete(uid: String) = Unit
    }
}

/**
 * [CloudStore] on Cloud Firestore, in `users/{uid}`. The security rules in `firestore.rules`
 * let each player read and write only their own document.
 */
class FirestoreCloudStore(private val firestore: FirebaseFirestore) : CloudStore {

    override suspend fun loadStats(uid: String): PlayerStats? = try {
        // Offline this answers from the phone's copy, which includes writes not yet sent.
        withTimeout(TIMEOUT_MS) { doc(uid).get().await() }.takeIf { it.exists() }?.toStats()
    } catch (e: FirebaseException) {
        Log.w(TAG, "Couldn't load stats", e)
        null
    } catch (_: TimeoutCancellationException) {
        null
    }

    override fun saveProfile(uid: String, profile: UserProfile) {
        doc(uid).set(
            mapOf(
                NAME to profile.name,
                EMAIL to profile.email,
                PHOTO_URL to profile.photoUrl,
                CREATED_AT to profile.signedInAt,
                LAST_SIGN_IN_AT to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        ).logFailure("save the profile")
    }

    override fun addGames(uid: String, games: Int, linesCleared: Int) {
        if (games <= 0 && linesCleared <= 0) return
        doc(uid).set(
            mapOf(
                GAMES_PLAYED to FieldValue.increment(games.toLong()),
                LINES_CLEARED to FieldValue.increment(linesCleared.toLong()),
                UPDATED_AT to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        ).logFailure("add games")
    }

    override suspend fun raiseBests(uid: String, bestScore: Int, bestCombo: Int) {
        val ref = doc(uid)
        try {
            withTimeout(TIMEOUT_MS) {
                // Read and write together, so a better score from another phone is never lowered.
                firestore.runTransaction { transaction ->
                    val saved = transaction.get(ref).toStats()
                    if (bestScore > saved.bestScore || bestCombo > saved.bestCombo) {
                        transaction.set(
                            ref,
                            mapOf(
                                BEST_SCORE to maxOf(bestScore, saved.bestScore),
                                BEST_COMBO to maxOf(bestCombo, saved.bestCombo),
                                UPDATED_AT to FieldValue.serverTimestamp(),
                            ),
                            SetOptions.merge(),
                        )
                    }
                    null
                }.await()
            }
        } catch (e: FirebaseException) {
            // Offline, most likely. The next sync tries again.
            Log.w(TAG, "Couldn't save the bests", e)
        } catch (_: TimeoutCancellationException) {
            Log.w(TAG, "Timed out saving the bests")
        }
    }

    override fun resetStats(uid: String) {
        doc(uid).set(
            mapOf(
                BEST_SCORE to 0,
                GAMES_PLAYED to 0,
                LINES_CLEARED to 0,
                BEST_COMBO to 0,
                UPDATED_AT to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        ).logFailure("reset the stats")
    }

    override suspend fun delete(uid: String) {
        // Wait for the server: once the account is gone, a queued delete could never be sent.
        withTimeoutOrNull(TIMEOUT_MS) { doc(uid).delete().await() }
            ?: throw IOException("No answer from Firestore")
    }

    private fun doc(uid: String): DocumentReference = firestore.collection(USERS).document(uid)

    private fun DocumentSnapshot.toStats() = PlayerStats(
        bestScore = getLong(BEST_SCORE)?.toInt() ?: 0,
        gamesPlayed = getLong(GAMES_PLAYED)?.toInt() ?: 0,
        totalLinesCleared = getLong(LINES_CLEARED)?.toInt() ?: 0,
        bestCombo = getLong(BEST_COMBO)?.toInt() ?: 0,
    )

    private fun com.google.android.gms.tasks.Task<*>.logFailure(what: String) {
        addOnFailureListener { Log.w(TAG, "Couldn't $what", it) }
    }

    private companion object {
        const val TAG = "CloudStore"
        const val TIMEOUT_MS = 15_000L

        const val USERS = "users"
        const val NAME = "name"
        const val EMAIL = "email"
        const val PHOTO_URL = "photoUrl"
        const val CREATED_AT = "createdAt"
        const val LAST_SIGN_IN_AT = "lastSignInAt"
        const val UPDATED_AT = "updatedAt"
        const val BEST_SCORE = "bestScore"
        const val GAMES_PLAYED = "gamesPlayed"
        const val LINES_CLEARED = "totalLinesCleared"
        const val BEST_COMBO = "bestCombo"
    }
}
