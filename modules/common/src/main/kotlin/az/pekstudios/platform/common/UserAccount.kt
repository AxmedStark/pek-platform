package az.pekstudios.platform.common

/** What Google says about the signed-in user. Everything is null if it says nothing. */
data class UserAccount(val name: String? = null, val email: String? = null, val photoUrl: String? = null)
