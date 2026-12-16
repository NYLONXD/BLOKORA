package com.genoma.blokora.game.account

import android.util.Log
import com.genoma.blokora.game.data.StatisticsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File

/** How deleting an account went. */
sealed interface DeleteAccountResult {
    data object Deleted : DeleteAccountResult

    /** The player closed the account picker that confirms the deletion. */
    data object Cancelled : DeleteAccountResult

    data class Failed(val problem: SignInProblem) : DeleteAccountResult
}

/**
 * Signing in with Google (through Firebase), playing as a guest, signing out and deleting the
 * account. A successful sign-in is saved at once; the profile photo and the cloud sync then run
 * in the background on [scope], so the player isn't kept waiting and a slow connection never
 * blocks the game.
 *
 * @param localStats the stats on the phone, without cloud sync.
 */
class AccountService(
    private val repository: AccountRepository,
    private val google: GoogleAuthClient,
    private val sync: CloudSync,
    private val localStats: StatisticsRepository,
    private val photos: ProfilePhotos,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    /**
     * Who is playing. Firebase keeps its own record of the signed-in user; if that has gone
     * (the account was deleted elsewhere, or the app's data was copied to a new phone), the
     * player is asked to sign in again.
     */
    val account: Flow<AccountState> = repository.account.map { state ->
        if (state is AccountState.SignedIn && google.currentUserId != state.profile.id) AccountState.Undecided else state
    }

    /** Where the signed-in player's photo is kept, once it has downloaded. */
    val photoFile: File get() = photos.file

    /** On app start: tidies a lost sign-in, then brings the account's stats down. */
    fun start() {
        scope.launch {
            val state = repository.account.first()
            if (state is AccountState.SignedIn && google.currentUserId != state.profile.id) {
                photos.clear()
                repository.clear()
            } else {
                sync.refresh()
            }
        }
    }

    suspend fun signInWithGoogle(ui: CredentialUi): GoogleSignInResult {
        val result = google.signIn(ui, clock())
        if (result is GoogleSignInResult.Success) {
            val profile = result.profile
            photos.clear()
            repository.saveSignedIn(profile)
            scope.launch { sync.signedIn(profile) }
            val url = profile.photoUrl
            if (url != null) {
                scope.launch {
                    if (photos.save(url)) repository.savePhotoSaved(clock())
                }
            }
        }
        return result
    }

    suspend fun continueAsGuest() {
        repository.saveGuest()
    }

    /**
     * Signs out, or stops being a guest. A signed-in player's stats are in their account, so
     * they leave the phone with them and come back when they sign in again; a guest's stay, to
     * join the account they sign in with next. The saved game stays either way.
     */
    suspend fun signOut() {
        val wasSignedIn = repository.account.first() is AccountState.SignedIn
        google.signOut()
        photos.clear()
        if (wasSignedIn) localStats.reset()
        repository.clear()
    }

    /**
     * Deletes the player's account and everything stored with it. Firebase asks for a fresh
     * sign-in first, so the player picks their Google account once more to confirm.
     */
    suspend fun deleteAccount(ui: CredentialUi): DeleteAccountResult {
        val uid = google.currentUserId
        if (uid == null) {
            signOut()
            return DeleteAccountResult.Deleted
        }
        when (val confirmed = google.confirmIdentity(ui)) {
            is GoogleSignInResult.Success -> Unit
            GoogleSignInResult.Cancelled -> return DeleteAccountResult.Cancelled
            is GoogleSignInResult.Failed -> return DeleteAccountResult.Failed(confirmed.problem)
        }
        try {
            sync.deleteCloudData(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Couldn't delete the cloud data", e)
            return DeleteAccountResult.Failed(SignInProblem.Interrupted)
        }
        google.deleteUser()?.let { return DeleteAccountResult.Failed(it) }
        photos.clear()
        localStats.reset()
        repository.clear()
        return DeleteAccountResult.Deleted
    }

    private companion object {
        const val TAG = "AccountService"
    }
}
