package az.pekstudios.platform.ui.component

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import az.pekstudios.platform.common.DataError
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ErrorMessageTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    /** Google is the only way in, so advice about an email or a password leads nowhere. */
    @Test
    fun `sign-in errors do not talk about an email or a password`() {
        listOf(
            DataError.Auth.InvalidCredentials,
            DataError.Auth.UserDisabled,
            DataError.Auth.RequiresRecentLogin,
            DataError.Auth.TooManyAttempts,
            DataError.Auth.GoogleUnavailable,
        ).forEach { error ->
            val message = context.getString(error.messageId)
            assertWithMessage("$error").that(message).doesNotContainMatch("(?i)email|password")
        }
    }

    /** "Try again" is wrong here: the file stays the same. */
    @Test
    fun `every file error says what is wrong and does not ask to try again`() {
        val messages = listOf(
            DataError.File.Unavailable,
            DataError.File.Damaged,
            DataError.File.Protected,
            DataError.File.Empty,
            DataError.File.TooLarge,
            DataError.File.Unsupported,
        ).map { error -> context.getString(error.messageId) }

        assertThat(messages).containsNoDuplicates()
        messages.forEach { message ->
            assertThat(message).contains("file")
            assertThat(message).doesNotContainMatch("(?i)try again")
        }
    }
}
