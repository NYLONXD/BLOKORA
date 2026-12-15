package com.genoma.blokora.game.account

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.genoma.blokora.game.data.safeData
import com.genoma.blokora.game.data.safeEdit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Remembers who is playing: undecided, a guest, or a signed-in Google profile. */
interface AccountRepository {
    val account: Flow<AccountState>
    suspend fun saveSignedIn(profile: UserProfile)
    suspend fun saveGuest()

    /** Records that the profile photo was saved at [savedAt]; ignored if nobody is signed in. */
    suspend fun savePhotoSaved(savedAt: Long)

    /** Back to [AccountState.Undecided]. */
    suspend fun clear()
}

class DataStoreAccountRepository(private val dataStore: DataStore<Preferences>) : AccountRepository {

    override val account: Flow<AccountState> = dataStore.safeData().map(::read).distinctUntilChanged()

    override suspend fun saveSignedIn(profile: UserProfile) {
        dataStore.safeEdit { prefs ->
            prefs.clear()
            prefs[MODE] = MODE_GOOGLE
            prefs[ID] = profile.id
            prefs[NAME] = profile.name
            prefs[EMAIL] = profile.email
            profile.photoUrl?.let { prefs[PHOTO_URL] = it }
            prefs[SIGNED_IN_AT] = profile.signedInAt
            if (profile.photoSavedAt > 0) prefs[PHOTO_SAVED_AT] = profile.photoSavedAt
        }
    }

    override suspend fun saveGuest() {
        dataStore.safeEdit { prefs ->
            prefs.clear()
            prefs[MODE] = MODE_GUEST
        }
    }

    override suspend fun savePhotoSaved(savedAt: Long) {
        dataStore.safeEdit { prefs ->
            if (prefs[MODE] == MODE_GOOGLE) prefs[PHOTO_SAVED_AT] = savedAt
        }
    }

    override suspend fun clear() {
        dataStore.safeEdit { it.clear() }
    }

    private fun read(prefs: Preferences): AccountState = when (prefs[MODE]) {
        MODE_GUEST -> AccountState.Guest
        MODE_GOOGLE -> {
            val email = prefs[EMAIL]
            if (email == null) {
                AccountState.Undecided
            } else {
                AccountState.SignedIn(
                    UserProfile(
                        id = prefs[ID] ?: email,
                        name = prefs[NAME].orEmpty(),
                        email = email,
                        photoUrl = prefs[PHOTO_URL],
                        signedInAt = prefs[SIGNED_IN_AT] ?: 0L,
                        photoSavedAt = prefs[PHOTO_SAVED_AT] ?: 0L,
                    ),
                )
            }
        }

        else -> AccountState.Undecided
    }

    private companion object {
        const val MODE_GUEST = "guest"
        const val MODE_GOOGLE = "google"

        val MODE = stringPreferencesKey("mode")
        val ID = stringPreferencesKey("id")
        val NAME = stringPreferencesKey("name")
        val EMAIL = stringPreferencesKey("email")
        val PHOTO_URL = stringPreferencesKey("photo_url")
        val SIGNED_IN_AT = longPreferencesKey("signed_in_at")
        val PHOTO_SAVED_AT = longPreferencesKey("photo_saved_at")
    }
}
