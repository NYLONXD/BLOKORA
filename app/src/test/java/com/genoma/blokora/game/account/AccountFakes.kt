package com.genoma.blokora.game.account

import com.genoma.blokora.game.data.StatisticsRepository
import com.genoma.blokora.game.presentation.game.FakeStatisticsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.File

class FakeAccountRepository(initial: AccountState = AccountState.Undecided) : AccountRepository {
    val current = MutableStateFlow(initial)
    override val account: Flow<AccountState> = current
    override suspend fun saveSignedIn(profile: UserProfile) {
        current.value = AccountState.SignedIn(profile)
    }

    override suspend fun saveGuest() {
        current.value = AccountState.Guest
    }

    override suspend fun savePhotoSaved(savedAt: Long) = current.update {
        if (it is AccountState.SignedIn) AccountState.SignedIn(it.profile.copy(photoSavedAt = savedAt)) else it
    }

    override suspend fun clear() {
        current.value = AccountState.Undecided
    }
}

/** Answers every sign-in with [result]. */
class FakeGoogleAuth(var result: GoogleSignInResult, signedInAs: String? = null) : GoogleAuthClient {
    override var currentUserId: String? = signedInAs
        private set
    var signIns = 0
        private set
    var signOuts = 0
        private set

    override suspend fun signIn(ui: CredentialUi, now: Long): GoogleSignInResult {
        signIns++
        (result as? GoogleSignInResult.Success)?.let { currentUserId = it.profile.id }
        return result
    }

    override suspend fun confirmIdentity(ui: CredentialUi): GoogleSignInResult = result

    override suspend fun deleteUser(): SignInProblem? {
        currentUserId = null
        return null
    }

    override suspend fun signOut() {
        signOuts++
        currentUserId = null
    }
}

/** An [AccountService] on fakes, with no cloud. */
fun accountService(
    repository: AccountRepository,
    google: GoogleAuthClient,
    photos: ProfilePhotos,
    scope: CoroutineScope,
    stats: StatisticsRepository = FakeStatisticsRepository(),
    clock: () -> Long = System::currentTimeMillis,
) = AccountService(repository, google, CloudSync(CloudStore.None, stats, { google.currentUserId }, scope), stats, photos, scope, clock)

class FakeProfilePhotos(var succeeds: Boolean = true) : ProfilePhotos {
    override val file: File = File("profile_photo.png")
    val saved = mutableListOf<String>()
    var clears = 0
        private set

    override suspend fun save(url: String): Boolean {
        saved += url
        return succeeds
    }

    override suspend fun clear() {
        clears++
    }
}

/** Never used by the fakes: they don't open a picker. */
val NoUi = CredentialUi { error("The fake sign-in doesn't show any UI") }

fun profile(name: String = "Asha Rao", email: String = "asha@example.com", photoUrl: String? = "https://example.com/a=s96-c") =
    UserProfile(id = "sub-1", name = name, email = email, photoUrl = photoUrl, signedInAt = 1_000L)
