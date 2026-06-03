package io.homeassistant.companion.android.dashboard

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Notifies UI when dashboard configs or tile mappings are updated on the watch.
 */
@Singleton
class WearDashboardSyncNotifier @Inject constructor() {

    private val _dashboardsUpdated = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val dashboardsUpdated: SharedFlow<Unit> = _dashboardsUpdated.asSharedFlow()

    /** Signals that dashboard configs or tile mappings changed on the watch. */
    fun notifyDashboardsUpdated() {
        _dashboardsUpdated.tryEmit(Unit)
    }
}
