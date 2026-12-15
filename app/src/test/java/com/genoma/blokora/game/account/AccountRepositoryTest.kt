package com.genoma.blokora.game.account

import com.genoma.blokora.game.data.DataStoreHarness
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AccountRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val harness by lazy { DataStoreHarness(folder, "account") }

    @After
    fun tearDown() = harness.close()

    @Test
    fun `nobody has chosen on first launch`() = runBlocking {
        assertEquals(AccountState.Undecided, DataStoreAccountRepository(harness.store).account.first())
    }

    @Test
    fun `a signed-in profile survives a restart`() = runBlocking {
        val asha = profile()
        DataStoreAccountRepository(harness.store).saveSignedIn(asha)

        val restarted = DataStoreAccountRepository(harness.reopen())

        assertEquals(AccountState.SignedIn(asha), restarted.account.first())
    }

    @Test
    fun `a profile without a photo stays without one`() = runBlocking {
        val repository = DataStoreAccountRepository(harness.store)
        repository.saveSignedIn(profile(photoUrl = null))

        val state = repository.account.first() as AccountState.SignedIn
        assertEquals(null, state.profile.photoUrl)
        assertEquals(0L, state.profile.photoSavedAt)
    }

    @Test
    fun `guest replaces a signed-in profile`() = runBlocking {
        val repository = DataStoreAccountRepository(harness.store)
        repository.saveSignedIn(profile())

        repository.saveGuest()

        assertEquals(AccountState.Guest, repository.account.first())
    }

    @Test
    fun `photo time is recorded only while signed in`() = runBlocking {
        val repository = DataStoreAccountRepository(harness.store)
        repository.saveGuest()
        repository.savePhotoSaved(5L)
        assertEquals(AccountState.Guest, repository.account.first())

        repository.saveSignedIn(profile())
        repository.savePhotoSaved(9L)
        assertEquals(9L, (repository.account.first() as AccountState.SignedIn).profile.photoSavedAt)
    }

    @Test
    fun `clearing goes back to undecided`() = runBlocking {
        val repository = DataStoreAccountRepository(harness.store)
        repository.saveSignedIn(profile())

        repository.clear()

        assertEquals(AccountState.Undecided, repository.account.first())
    }
}
