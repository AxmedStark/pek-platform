package az.pekstudios.platform.notifications

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.google.firebase.messaging.RemoteMessage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PushTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val shown: List<Notification> get() = shadowOf(manager).allNotifications

    @Test
    fun `a push is shown with the words and the look of the app`() {
        push("title" to "Series One", "body" to "Issue 5 is out")

        val notification = shown.single()
        assertThat(notification.extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Series One")
        assertThat(notification.extras.getString(Notification.EXTRA_TEXT)).isEqualTo("Issue 5 is out")
        assertThat(notification.smallIcon.resId).isEqualTo(android.R.drawable.star_on)
        assertThat(notification.channelId).isEqualTo("news")
        assertThat(manager.getNotificationChannel("news").name.toString())
            .isEqualTo(context.getString(android.R.string.ok))
    }

    /** After signing out, a push that was already on its way still arrives. */
    @Test
    fun `a push that the app does not want is not shown`() {
        push("title" to "wanted")
        push("body" to "without a title")

        assertThat(shown).hasSize(1)
    }

    @Test
    fun `a newer notification with the same key replaces the older one`() {
        push("title" to "Issue 5", "key" to "series-1")
        push("title" to "Issue 6", "key" to "series-1")
        push("title" to "Issue 1", "key" to "series-2")

        assertThat(shown.map { it.extras.getString(Notification.EXTRA_TITLE) }).containsExactly("Issue 6", "Issue 1")
    }

    @Test
    fun `notifications without a key stay next to each other`() {
        push("title" to "one")
        push("title" to "two")

        assertThat(shown).hasSize(2)
    }

    @Test
    fun `a tap opens the link in this app and is known as a tap`() {
        push("title" to "Issue 5", "link" to "app://series/42")

        val intent = tap(shown.single())

        assertThat(intent.data).isEqualTo("app://series/42".toUri())
        assertThat(intent.`package`).isEqualTo(context.packageName)
        assertThat(NotificationTap.isTap(intent)).isTrue()
    }

    @Test
    fun `each notification opens its own link`() {
        push("title" to "Issue 5", "link" to "app://series/1", "key" to "series-1")
        push("title" to "Issue 1", "link" to "app://series/2", "key" to "series-2")

        assertThat(shown.map { tap(it).data.toString() }).containsExactly("app://series/1", "app://series/2")
    }

    @Test
    fun `a notification without a link has nothing to open`() {
        push("title" to "Hello")

        assertThat(shown.single().contentIntent).isNull()
    }

    @Test
    fun `a link from another app and a normal start are not taps`() {
        val link = Intent(Intent.ACTION_VIEW, "app://series/42".toUri())

        assertThat(NotificationTap.isTap(link)).isFalse()
        assertThat(NotificationTap.isTap(Intent(Intent.ACTION_MAIN))).isFalse()
    }

    /** Android starts the app with the last intent again, which can be days old. */
    @Test
    fun `opening the app from the recent apps is not a second tap`() {
        push("title" to "Issue 5", "link" to "app://series/42")
        val again = tap(shown.single()).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)

        assertThat(NotificationTap.isTap(again)).isFalse()
    }

    private fun tap(notification: Notification): Intent = shadowOf(notification.contentIntent).savedIntent

    private fun push(vararg data: Pair<String, String>) {
        val service = Robolectric.buildService(PekMessagingService::class.java).get()
        service.look = NotificationLook("news", channelName = android.R.string.ok, icon = android.R.drawable.star_on)
        service.pushReader = TitleReader

        service.onMessageReceived(RemoteMessage.Builder("to").setData(data.toMap()).build())
    }

    /** An app that shows every push with a title. */
    private object TitleReader : PushReader {
        override suspend fun read(data: Map<String, String>): PushNotification? {
            val title = data["title"] ?: return null
            return PushNotification(title, data["body"].orEmpty(), link = data["link"], key = data["key"])
        }
    }
}
