package com.genoma.blokora.game.account

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.tasks.await

/** Why a sign-in didn't go through, worded for the player by the login screen. */
enum class SignInProblem {
    /** No Google account on the phone. */
    NoAccount,

    /** The phone can't do Google sign-in (no Google Play services, or too old). */
    Unavailable,

    /** Firebase isn't set up in this build, or Google rejected the app's configuration. */
    NotConfigured,

    /** Interrupted, usually by a lost connection; trying again usually works. */
    Interrupted,
    Unknown,
}

sealed interface GoogleSignInResult {
    data class Success(val profile: UserProfile) : GoogleSignInResult

    /** The player closed the picker: not an error, nothing to show. */
    data object Cancelled : GoogleSignInResult

    data class Failed(val problem: SignInProblem) : GoogleSignInResult
}

/**
 * Whatever can show Google's account picker: in the app, the current activity. Credential
 * Manager needs an activity context, so the screen passes one in for the length of the call.
 */
fun interface CredentialUi {
    fun activityContext(): Context
}

/** Sign in with Google, through Firebase Authentication. */
interface GoogleAuthClient {
    /** The Firebase user ID of whoever is signed in, or null. */
    val currentUserId: String?

    suspend fun signIn(ui: CredentialUi, now: Long): GoogleSignInResult

    /**
     * Asks the signed-in player to pick their Google account again, which Firebase wants
     * shortly before an account is deleted.
     */
    suspend fun confirmIdentity(ui: CredentialUi): GoogleSignInResult

    /** Deletes the signed-in Firebase user. Returns null when done. */
    suspend fun deleteUser(): SignInProblem?

    /** Signs out of Firebase and forgets the chosen account, so the next sign-in shows the picker. */
    suspend fun signOut()
}

/**
 * [GoogleAuthClient] on Credential Manager and Firebase Authentication. Credential Manager's
 * "Sign in with Google" button flow shows Google's account picker and returns an ID token;
 * Firebase signs in with it, so the player gets the same user ID on every phone.
 *
 * @param auth null when this build has no Firebase project (no google-services.json).
 * @param webClientId the Web client ID Firebase made for Google sign-in
 *   (`default_web_client_id`); null without google-services.json.
 */
class FirebaseGoogleAuth(
    context: Context,
    private val auth: FirebaseAuth?,
    private val webClientId: String?,
) : GoogleAuthClient {

    private val credentialManager = CredentialManager.create(context.applicationContext)

    override val currentUserId: String?
        get() = auth?.currentUser?.uid

    override suspend fun signIn(ui: CredentialUi, now: Long): GoogleSignInResult {
        val auth = auth ?: return notConfigured()
        val google = when (val token = googleIdToken(ui)) {
            is TokenResult.Token -> token.credential
            is TokenResult.Stopped -> return token.result
        }
        return try {
            val user = auth.signInWithCredential(GoogleAuthProvider.getCredential(google.idToken, null)).await().user
                ?: return GoogleSignInResult.Failed(SignInProblem.Unknown)
            GoogleSignInResult.Success(user.toProfile(google, now))
        } catch (e: FirebaseNetworkException) {
            Log.w(TAG, "No connection for Firebase sign-in", e)
            GoogleSignInResult.Failed(SignInProblem.Interrupted)
        } catch (e: FirebaseException) {
            // Google sign-in not enabled in the Firebase console, or a SHA-1 missing, lands here.
            Log.w(TAG, "Firebase sign-in failed: ${e.message}", e)
            GoogleSignInResult.Failed(SignInProblem.Unknown)
        }
    }

    override suspend fun confirmIdentity(ui: CredentialUi): GoogleSignInResult {
        val user = auth?.currentUser ?: return notConfigured()
        val google = when (val token = googleIdToken(ui)) {
            is TokenResult.Token -> token.credential
            is TokenResult.Stopped -> return token.result
        }
        return try {
            user.reauthenticate(GoogleAuthProvider.getCredential(google.idToken, null)).await()
            GoogleSignInResult.Success(user.toProfile(google, System.currentTimeMillis()))
        } catch (e: FirebaseNetworkException) {
            Log.w(TAG, "No connection to confirm the account", e)
            GoogleSignInResult.Failed(SignInProblem.Interrupted)
        } catch (e: FirebaseException) {
            // Picking a different Google account than the signed-in one lands here.
            Log.w(TAG, "Couldn't confirm the account: ${e.message}", e)
            GoogleSignInResult.Failed(SignInProblem.Unknown)
        }
    }

    override suspend fun deleteUser(): SignInProblem? {
        val user = auth?.currentUser ?: return null
        return try {
            user.delete().await()
            clearCredentials()
            null
        } catch (e: FirebaseNetworkException) {
            Log.w(TAG, "No connection to delete the account", e)
            SignInProblem.Interrupted
        } catch (e: FirebaseException) {
            Log.w(TAG, "Couldn't delete the account: ${e.message}", e)
            SignInProblem.Unknown
        }
    }

    override suspend fun signOut() {
        auth?.signOut()
        clearCredentials()
    }

    private suspend fun clearCredentials() {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            Log.w(TAG, "Couldn't clear the credential state", e)
        }
    }

    private sealed interface TokenResult {
        data class Token(val credential: GoogleIdTokenCredential) : TokenResult
        data class Stopped(val result: GoogleSignInResult) : TokenResult
    }

    /** Shows Google's account picker and returns the chosen account's ID token. */
    private suspend fun googleIdToken(ui: CredentialUi): TokenResult {
        if (webClientId.isNullOrBlank()) return TokenResult.Stopped(notConfigured())

        // No nonce: Firebase checks the token itself, and rejects Google tokens that carry
        // a nonce it wasn't given.
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
            .build()

        fun failed(problem: SignInProblem) = TokenResult.Stopped(GoogleSignInResult.Failed(problem))

        return try {
            val credential = credentialManager.getCredential(ui.activityContext(), request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                TokenResult.Token(GoogleIdTokenCredential.createFrom(credential.data))
            } else {
                Log.w(TAG, "Unexpected credential type: ${credential.type}")
                failed(SignInProblem.Unknown)
            }
        } catch (_: GetCredentialCancellationException) {
            TokenResult.Stopped(GoogleSignInResult.Cancelled)
        } catch (e: NoCredentialException) {
            Log.i(TAG, "No Google account to sign in with", e)
            failed(SignInProblem.NoAccount)
        } catch (e: GetCredentialInterruptedException) {
            Log.w(TAG, "Sign-in interrupted", e)
            failed(SignInProblem.Interrupted)
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.w(TAG, "No credential provider (Google Play services missing?)", e)
            failed(SignInProblem.Unavailable)
        } catch (e: GetCredentialUnsupportedException) {
            Log.w(TAG, "Credential Manager unsupported on this device", e)
            failed(SignInProblem.Unavailable)
        } catch (e: GoogleIdTokenParsingException) {
            Log.w(TAG, "Couldn't read the Google ID token", e)
            failed(SignInProblem.Unknown)
        } catch (e: GetCredentialException) {
            // A SHA-1 missing from the Firebase project lands here
            // ("Developer console is not set up correctly"); the log says which.
            Log.w(TAG, "Sign-in failed: ${e.type}: ${e.message}", e)
            val misconfigured = e.message.orEmpty().contains("developer console", ignoreCase = true)
            failed(if (misconfigured) SignInProblem.NotConfigured else SignInProblem.Unknown)
        }
    }

    private fun FirebaseUser.toProfile(google: GoogleIdTokenCredential, now: Long): UserProfile {
        // The Google credential's `id` is the account's email address.
        val email = email ?: google.id
        val fullName = displayName?.takeIf { it.isNotBlank() }
            ?: google.displayName
            ?: listOfNotNull(google.givenName, google.familyName).joinToString(" ").takeIf { it.isNotBlank() }
        return UserProfile(
            id = uid,
            name = fullName ?: email.substringBefore('@'),
            email = email,
            photoUrl = (photoUrl ?: google.profilePictureUri)?.toString(),
            // When the account was created, so "Playing since" is the same on every phone.
            signedInAt = metadata?.creationTimestamp?.takeIf { it > 0 } ?: now,
        )
    }

    private fun notConfigured() = GoogleSignInResult.Failed(SignInProblem.NotConfigured)

    private companion object {
        const val TAG = "GoogleAuth"
    }
}
