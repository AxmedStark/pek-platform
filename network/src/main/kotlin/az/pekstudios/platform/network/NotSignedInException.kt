package az.pekstudios.platform.network

/**
 * Thrown when a user's own data is asked for while nobody is signed in. Mapped to
 * DataError.Unauthenticated, so the UI can ask to sign in instead of showing an
 * empty screen.
 */
class NotSignedInException : IllegalStateException("No signed-in user")
