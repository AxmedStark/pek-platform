package az.pekstudios.platform.common

/**
 * Keeps the notification topics of this phone in step with what the user follows.
 *
 * FCM binds topic subscriptions to the *installation ID*, not to the account.
 * A new ID — from a reinstall, cleared app data, or a long time without use —
 * starts with no subscriptions at all, and FCM does not migrate them. Unless
 * something re-subscribes, pushes stop silently and permanently.
 */
interface TopicSynchronizer {

    /** Re-applies every topic subscription for the signed-in user. After a failure it has to be tried again. */
    suspend fun reconcile(): PekResult<Unit>

    /**
     * Ends the notifications of the account on this phone. To be called before it
     * signs out, because nobody may read what it follows after that.
     * Works offline: FCM keeps the requests and sends them when the phone is online.
     */
    suspend fun leave()
}
