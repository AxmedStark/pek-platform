package az.pekstudios.platform.notifications

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/**
 * What the user sees of a push.
 *
 * @param link opened inside the app by a tap, such as "pekseries://show/42". The app's manifest needs
 * an activity for it. Without a link, a tap does nothing.
 * @param key a newer notification with the same key replaces the older one, for example the id of the
 * series. Without a key, each one stays.
 */
data class PushNotification(
    val title: String,
    val body: String,
    val link: String? = null,
    val key: String? = null,
)

/** How the notifications of the app look. Every app provides one. */
data class NotificationLook(
    val channelId: String,
    @param:StringRes val channelName: Int,
    @param:DrawableRes val icon: Int,
)

/** The part of a push that only the app understands. Every app provides one. */
interface PushReader {

    /**
     * The process may end as soon as the notification is shown, so whatever the app keeps of the push
     * has to be saved when this returns.
     *
     * @return null if nothing is to be shown: a push that was already on its way still arrives after
     * the user has signed out.
     */
    suspend fun read(data: Map<String, String>): PushNotification?
}
