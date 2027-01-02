package az.pekstudios.platform.auth

import az.pekstudios.platform.common.AuthRepository
import az.pekstudios.platform.common.PekResult
import az.pekstudios.platform.common.UserAccount
import az.pekstudios.platform.network.DifferentAccountException
import az.pekstudios.platform.network.NotSignedInException
import az.pekstudios.platform.network.runCatchingData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class FirebaseAuthRepository @Inject constructor(private val auth: FirebaseAuth) : AuthRepository {

    override val userId: Flow<String?> = ofCurrentUser { it?.uid }

    override val account: Flow<UserAccount?> = ofCurrentUser { user ->
        user?.let {
            UserAccount(
                name = it.displayName?.ifBlank { null },
                email = it.email?.ifBlank { null },
                photoUrl = it.photoUrl?.toString(),
            )
        }
    }

    override fun userIdNow(): String? = auth.currentUser?.uid

    override val isSignedIn: Flow<Boolean> = userId.map { it != null }.distinctUntilChanged()

    override fun isSignedInNow(): Boolean = auth.currentUser != null

    override suspend fun signInWithGoogle(idToken: String): PekResult<Unit> = runCatchingData("signInWithGoogle") {
        auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    override suspend fun confirmAccount(idToken: String): PekResult<Unit> = runCatchingData("confirmAccount") {
        val user = currentUserOrThrow()

        // Firebase notices another account too, but creates a user for it before it does.
        val ownGoogleId = user.providerData.find { it.providerId == GoogleAuthProvider.PROVIDER_ID }?.uid
        if (googleIdOf(idToken) != ownGoogleId) throw DifferentAccountException()

        user.reauthenticate(GoogleAuthProvider.getCredential(idToken, null)).await()
    }

    override suspend fun deleteAccount(): PekResult<Unit> = runCatchingData("deleteAccount") {
        currentUserOrThrow().delete().await()
    }

    private fun <T> ofCurrentUser(transform: (FirebaseUser?) -> T): Flow<T> = callbackFlow {
        // Read here, because Firebase changes the user in place.
        val listener = FirebaseAuth.AuthStateListener { trySend(transform(it.currentUser)) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    /** The token is three parts with dots between them; the middle one says whose it is. */
    private fun googleIdOf(idToken: String): String {
        val claims = Base64.getUrlDecoder().decode(idToken.split('.')[1])
        return JSONObject(String(claims)).getString("sub")
    }

    private fun currentUserOrThrow(): FirebaseUser = auth.currentUser ?: throw NotSignedInException()
}
