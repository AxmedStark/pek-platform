package az.pekstudios.platform.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import timber.log.Timber
import javax.inject.Inject
import kotlin.random.Random

/** Receives the pushes. What they say is up to the [PushReader] of the app. */
@AndroidEntryPoint
class PekMessagingService : FirebaseMessagingService() {

    @Inject
    internal lateinit var pushReader: PushReader

    @Inject
    internal lateinit var look: NotificationLook

    @Inject
    internal lateinit var topicSync: TopicSyncScheduler

    /**
     * Already runs off the main thread, and the process may be torn down as soon
     * as it returns. Blocking guarantees that the app has saved what it wants.
     */
    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        runBlocking { pushReader.read(message.data) }?.let(::show)
    }

    /**
     * A new installation ID starts with no topic subscriptions, and FCM does
     * not carry the old ones over, so every topic has to be re-applied.
     * FCM also calls this after an update of the app and about once a week.
     *
     * Blocks like [onMessageReceived], until Android has the request. From then
     * on it does not matter whether the process lives.
     */
    override fun onRegistered(installationId: String) {
        super.onRegistered(installationId)
        // Only debug builds write it. The Firebase console can send a test message to it.
        Timber.d("Registered for notifications as %s", installationId)
        runBlocking { topicSync.syncNow() }
    }

    private fun show(push: PushNotification) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(look.channelId, getString(look.channelName), NotificationManager.IMPORTANCE_HIGH),
        )

        val id = push.key?.hashCode() ?: Random.nextInt()
        val notification = NotificationCompat.Builder(this, look.channelId)
            .setSmallIcon(look.icon)
            .setContentTitle(push.title)
            .setContentText(push.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(push.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .apply { push.link?.let { setContentIntent(opening(it, id)) } }
            .build()

        manager.notify(id, notification)
    }

    /** Restricted to this app, because any other one may declare the same link. */
    private fun opening(link: String, requestCode: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, link.toUri())
            .setPackage(packageName)
            .putExtra(NotificationTap.EXTRA_FROM_NOTIFICATION, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        return PendingIntent.getActivity(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
