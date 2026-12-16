package com.genoma.blokora.game.account

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountServiceTest {

    private val repository = FakeAccountRepository()
    private val photos = FakeProfilePhotos()

    private fun service(result: GoogleSignInResult, scope: CoroutineScope, google: FakeGoogleAuth = FakeGoogleAuth(result)) =
        accountService(repository, google, photos, scope, clock = { 42L })

    @Test
    fun `signing in saves the profile and then its photo`() = runTest {
        val asha = profile()
        val accounts = service(GoogleSignInResult.Success(asha), this)

        val result = accounts.signInWithGoogle(NoUi)
        testScheduler.advanceUntilIdle()

        assertEquals(GoogleSignInResult.Success(asha), result)
        assertEquals(listOf(asha.photoUrl), photos.saved)
        assertEquals(AccountState.SignedIn(asha.copy(photoSavedAt = 42L)), repository.current.value)
    }

    @Test
    fun `a failed photo download keeps the profile without a photo`() = runTest {
        photos.succeeds = false
        val asha = profile()
        val accounts = service(GoogleSignInResult.Success(asha), this)

        accounts.signInWithGoogle(NoUi)
        testScheduler.advanceUntilIdle()

        assertEquals(AccountState.SignedIn(asha), repository.current.value)
    }

    @Test
    fun `cancelling or failing changes nothing`() = runTest {
        repository.current.value = AccountState.Guest
        for (result in listOf(GoogleSignInResult.Cancelled, GoogleSignInResult.Failed(SignInProblem.NoAccount))) {
            assertEquals(result, service(result, backgroundScope).signInWithGoogle(NoUi))
        }
        assertEquals(AccountState.Guest, repository.current.value)
        assertTrue(photos.saved.isEmpty())
    }

    @Test
    fun `guest and sign out`() = runTest {
        val google = FakeGoogleAuth(GoogleSignInResult.Cancelled)
        val accounts = service(GoogleSignInResult.Cancelled, backgroundScope, google)

        accounts.continueAsGuest()
        assertEquals(AccountState.Guest, repository.current.value)

        accounts.signOut()
        assertEquals(AccountState.Undecided, repository.current.value)
        assertEquals(1, google.signOuts)
        assertEquals(1, photos.clears)
    }
}
