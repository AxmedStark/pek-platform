package az.pekstudios.platform.notifications

import android.content.Intent

object NotificationTap {

    internal const val EXTRA_FROM_NOTIFICATION = "fromNotification"

    /** Whether a tap on a notification opened the app. Any other app can send the same link. */
    fun isTap(intent: Intent): Boolean {
        // From the recent apps, Android starts the app with its last intent again.
        val isRepeated = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        return !isRepeated && intent.getBooleanExtra(EXTRA_FROM_NOTIFICATION, false)
    }
}
