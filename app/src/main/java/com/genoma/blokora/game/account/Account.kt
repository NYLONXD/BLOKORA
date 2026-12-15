package com.genoma.blokora.game.account

/**
 * The signed-in player, from their Google account. Kept on this phone only: BLOKORA has no
 * server, so this is what the profile screen shows, not an online account.
 */
data class UserProfile(
    /** Google's stable account ID (the ID token's `sub`), or the email if that wasn't available. */
    val id: String,
    val name: String,
    val email: String,
    val photoUrl: String?,
    /** When the player signed in, in epoch milliseconds. */
    val signedInAt: Long,
    /** When the profile photo was last saved on the phone; 0 while there is none. */
    val photoSavedAt: Long = 0L,
) {
    /** Up to two letters for the avatar when there's no photo: "Asha Rao" → "AR". */
    val initials: String
        get() {
            val words = name.split(' ', '.', '-', '_').filter { it.isNotBlank() }
            val letters = when {
                words.size >= 2 -> "${words.first().first()}${words.last().first()}"
                words.size == 1 -> words.first().take(1)
                else -> email.take(1)
            }
            return letters.uppercase().ifBlank { "?" }
        }

    /** The first word of the name, for greetings; the email's local part if there's no name. */
    val firstName: String
        get() = name.trim().split(' ').firstOrNull { it.isNotBlank() } ?: email.substringBefore('@')
}

/** Who is playing. */
sealed interface AccountState {
    /** Nobody has chosen yet (first launch, or after signing out): the login screen shows. */
    data object Undecided : AccountState

    /** Playing without an account. */
    data object Guest : AccountState

    data class SignedIn(val profile: UserProfile) : AccountState
}
