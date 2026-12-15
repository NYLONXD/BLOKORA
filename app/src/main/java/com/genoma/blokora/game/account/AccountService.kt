package com.genoma.blokora.game.account

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.File

/**
 * Signing in, playing as a guest and signing out. A successful sign-in is saved at once; the
 * profile photo then downloads in the background on [scope], so the player isn't kept waiting
 * and a slow connection never blocks the game.
 */
class AccountService(
    private val repository: AccountRepository,
    private val google: GoogleAuthClient,
    private val photos: ProfilePhotos,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    val account: Flow<AccountState> = repository.account

    /** Where the signed-in player's photo is kept, once it has downloaded. */
    val photoFile: File get() = photos.file

    suspend fun signInWithGoogle(ui: CredentialUi): GoogleSignInResult {
        val result = google.signIn(ui, clock())
        if (result is GoogleSignInResult.Success) {
            photos.clear()
            repository.saveSignedIn(result.profile)
            val url = result.profile.photoUrl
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

    /** Signs out (or stops being a guest). Scores and the saved game stay on the phone. */
    suspend fun signOut() {
        google.signOut()
        photos.clear()
        repository.clear()
    }
}
