package az.pekstudios.platform.testing

import az.pekstudios.platform.common.NetworkMonitor
import kotlinx.coroutines.flow.MutableStateFlow

class FakeNetworkMonitor : NetworkMonitor {
    override val isOnline = MutableStateFlow(true)
}
