package az.pekstudios.platform.common

import kotlinx.coroutines.flow.Flow

interface NetworkMonitor {

    /** Whether the internet can be reached. Starts with the current state. */
    val isOnline: Flow<Boolean>
}
