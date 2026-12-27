package az.pekstudios.platform.network

import javax.inject.Qualifier

/** Interceptors that show the requests to a developer. They come from `:platform:devtools`. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DevTools
