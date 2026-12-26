package az.pekstudios.platform.common

import javax.inject.Qualifier

/**
 * A CoroutineScope that lives as long as the process.
 *
 * For work that must outlive whatever screen started it, or that starts where
 * there is no viewModelScope, for example in a Service.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
