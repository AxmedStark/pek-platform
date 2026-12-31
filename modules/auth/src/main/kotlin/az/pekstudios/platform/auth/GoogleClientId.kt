package az.pekstudios.platform.auth

import javax.inject.Qualifier

/**
 * The id under which Google knows the app's server. Every app provides its own as a String: it is
 * `R.string.default_web_client_id`, which the Google services plugin makes from the Firebase config.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GoogleClientId
