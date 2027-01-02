package az.pekstudios.platform.testing

import az.pekstudios.platform.common.AuthRepository
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.UserAccount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class FakeAuthRepository : AuthRepository {

    private val user = MutableStateFlow<String?>(null)
    override val userId: Flow<String?> = user
    override val isSignedIn: Flow<Boolean> = user.map { it != null }.distinctUntilChanged()

    /** What [account] says while somebody is signed in. */
    var signedInAccount = UserAccount("Test User", "test@example.com")
    override val account: Flow<UserAccount?> = user.map { id -> signedInAccount.takeIf { id != null } }

    override fun userIdNow(): String? = user.value

    override fun isSignedInNow(): Boolean = user.value != null

    fun setSignedIn(value: Boolean) = signInAs(if (value) USER_ID else null)

    fun signInAs(userId: String?) {
        user.value = userId
    }

    var googleResult: PekResult<Unit> = PekResult.Success(Unit)

    val googleCalls = mutableListOf<String>()
    var signOutCallCount = 0

    override suspend fun signInWithGoogle(idToken: String): PekResult<Unit> {
        googleCalls += idToken
        if (googleResult is PekResult.Success) setSignedIn(true)
        return googleResult
    }

    var confirmResult: PekResult<Unit> = PekResult.Success(Unit)
    var deleteResult: PekResult<Unit> = PekResult.Success(Unit)

    val confirmCalls = mutableListOf<String>()
    var deleteCallCount = 0

    override suspend fun signOut() {
        signOutCallCount++
        setSignedIn(false)
    }

    override suspend fun confirmAccount(idToken: String): PekResult<Unit> {
        confirmCalls += idToken
        return confirmResult
    }

    override suspend fun deleteAccount(): PekResult<Unit> {
        deleteCallCount++
        if (deleteResult is PekResult.Success) setSignedIn(false)
        return deleteResult
    }

    companion object {
        const val USER_ID = "user-1"
    }
}
