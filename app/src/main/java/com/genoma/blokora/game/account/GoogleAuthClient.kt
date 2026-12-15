package com.genoma.blokora.game.account

import android.content.Context
import android.util.Base64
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
import org.json.JSONObject
import java.security.SecureRandom

/** Why a sign-in didn't go through, worded for the player by the login screen. */
enum class SignInProblem {
    /** No Google account on the phone. */
    NoAccount,

    /** The phone can't do Google sign-in (no Google Play services, or too old). */
    Unavailable,

    /** This build has no OAuth client ID, or Google rejected the app's configuration. */
    NotConfigured,

    /** The picker was interrupted (often no connection); trying again usually works. */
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

/** Sign in with Google. */
interface GoogleAuthClient {
    suspend fun signIn(ui: CredentialUi, now: Long): GoogleSignInResult

    /** Forgets the chosen account, so the next sign-in shows the picker again. */
    suspend fun signOut()
}

/**
 * [GoogleAuthClient] on Credential Manager with the "Sign in with Google" button flow, which
 * always shows Google's account picker (and lets the player add an account). There is no
 * server: the ID token is only read on the phone for the player's name, email and photo.
 *
 * @param webClientId the OAuth "Web application" client ID from Google Cloud; blank when
 *   this build wasn't given one.
 */
class CredentialManagerGoogleAuth(
    context: Context,
    private val webClientId: String,
) : GoogleAuthClient {

    private val credentialManager = CredentialManager.create(context.applicationContext)

    override suspend fun signIn(ui: CredentialUi, now: Long): GoogleSignInResult {
        if (webClientId.isBlank()) return GoogleSignInResult.Failed(SignInProblem.NotConfigured)

        val option = GetSignInWithGoogleOption.Builder(webClientId)
            .setNonce(newNonce())
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return try {
            val credential = credentialManager.getCredential(ui.activityContext(), request).credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleSignInResult.Success(GoogleIdTokenCredential.createFrom(credential.data).toProfile(now))
            } else {
                Log.w(TAG, "Unexpected credential type: ${credential.type}")
                GoogleSignInResult.Failed(SignInProblem.Unknown)
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (e: NoCredentialException) {
            Log.i(TAG, "No Google account to sign in with", e)
            GoogleSignInResult.Failed(SignInProblem.NoAccount)
        } catch (e: GetCredentialInterruptedException) {
            Log.w(TAG, "Sign-in interrupted", e)
            GoogleSignInResult.Failed(SignInProblem.Interrupted)
        } catch (e: GetCredentialProviderConfigurationException) {
            Log.w(TAG, "No credential provider (Google Play services missing?)", e)
            GoogleSignInResult.Failed(SignInProblem.Unavailable)
        } catch (e: GetCredentialUnsupportedException) {
            Log.w(TAG, "Credential Manager unsupported on this device", e)
            GoogleSignInResult.Failed(SignInProblem.Unavailable)
        } catch (e: GoogleIdTokenParsingException) {
            Log.w(TAG, "Couldn't read the Google ID token", e)
            GoogleSignInResult.Failed(SignInProblem.Unknown)
        } catch (e: GetCredentialException) {
            // A wrong package name or SHA-1 on the Android OAuth client lands here
            // ("Developer console is not set up correctly"); the log says which.
            Log.w(TAG, "Sign-in failed: ${e.type}: ${e.message}", e)
            val misconfigured = e.message.orEmpty().contains("developer console", ignoreCase = true)
            GoogleSignInResult.Failed(if (misconfigured) SignInProblem.NotConfigured else SignInProblem.Unknown)
        }
    }

    override suspend fun signOut() {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: ClearCredentialException) {
            Log.w(TAG, "Couldn't clear the credential state", e)
        }
    }

    private fun GoogleIdTokenCredential.toProfile(now: Long): UserProfile {
        val subject = idTokenClaim(idToken, "sub")
        val fullName = displayName
            ?: listOfNotNull(givenName, familyName).joinToString(" ").takeIf { it.isNotBlank() }
        return UserProfile(
            id = subject ?: id,
            // `id` is the account's email address.
            name = fullName ?: id.substringBefore('@'),
            email = id,
            photoUrl = profilePictureUri?.toString(),
            signedInAt = now,
        )
    }

    private companion object {
        const val TAG = "GoogleAuth"
        val random = SecureRandom()

        /** A one-time value the ID token must echo, so an old token can't be replayed. */
        fun newNonce(): String {
            val bytes = ByteArray(24).also(random::nextBytes)
            return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        }

        /** Reads one claim from a JWT's payload. The token came straight from Google Play services. */
        fun idTokenClaim(token: String, claim: String): String? = try {
            val payload = token.split('.').getOrNull(1) ?: return null
            val json = String(Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING))
            JSONObject(json).optString(claim).takeIf { it.isNotBlank() }
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: org.json.JSONException) {
            null
        }
    }
}
