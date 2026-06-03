package io.homeassistant.companion.android.dashboard

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import io.homeassistant.companion.android.common.data.wear.dashboard.WearDashboardRepository
import io.homeassistant.companion.android.common.data.wear.dashboard.state.WearDashboardUpdateCoordinator
import io.homeassistant.companion.android.phone.WearPhoneDashboardRequester
import io.homeassistant.companion.android.tiles.dashboard.WearDashboardTileMappingSync
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Restarts dashboard state tracking after process start so tiles stay subscribed to entity updates.
 */
@Singleton
class WearDashboardBootTracker @Inject constructor(
    private val dashboardRepository: WearDashboardRepository,
    private val updateCoordinator: WearDashboardUpdateCoordinator,
    private val wearPhoneDashboardRequester: WearPhoneDashboardRequester,
    private val wearDashboardTileMappingSync: WearDashboardTileMappingSync,
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    init {
        scope.launch {
            runCatching {
                wearPhoneDashboardRequester.requestFromPhoneNow()
                wearDashboardTileMappingSync.syncActiveTilesAndPublish(context)
                val dashboards = dashboardRepository.getAllDashboards()
                dashboards.keys.forEach { dashboardId ->
                    updateCoordinator.startTracking(dashboardId)
                }
                Timber.d("Wear dashboard boot tracking started for ${dashboards.size} dashboards")
            }.onFailure { error ->
                Timber.e(error, "Failed to start wear dashboard boot tracking")
            }
        }
    }
}
