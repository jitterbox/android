package io.homeassistant.companion.android.data.wear

import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import dagger.hilt.android.AndroidEntryPoint
import io.homeassistant.companion.android.common.data.wear.dashboard.WearDashboardRepository
import io.homeassistant.companion.android.common.data.wear.dashboard.model.wearDashboardJson
import io.homeassistant.companion.android.common.util.WearDataMessages
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/**
 * Pushes stored Wear Dashboard configs to the watch when it requests a sync.
 */
@AndroidEntryPoint
class WearDashboardSyncListener : WearableListenerService() {

    @Inject
    lateinit var wearDashboardRepository: WearDashboardRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(event: MessageEvent) {
        if (event.path == WearDataMessages.PATH_REQUEST_WEAR_DASHBOARDS) {
            scope.launch {
                pushDashboardDataToWatch()
            }
        }
    }

    private suspend fun pushDashboardDataToWatch() {
        val dashboards = wearDashboardRepository.getAllDashboards()
        try {
            val dashboardsRequest = PutDataMapRequest.create(WearDataMessages.PATH_UPDATE_WEAR_DASHBOARDS).run {
                dataMap.putLong(WearDataMessages.KEY_UPDATE_TIME, System.nanoTime())
                dataMap.putString(
                    WearDataMessages.CONFIG_WEAR_DASHBOARDS,
                    wearDashboardJson.encodeToString(dashboards),
                )
                setUrgent()
                asPutDataRequest()
            }
            Wearable.getDataClient(this@WearDashboardSyncListener).putDataItem(dashboardsRequest).await()
            Timber.d("Pushed ${dashboards.size} wear dashboards to watch")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Failed to push wear dashboards to watch")
        }
    }
}
