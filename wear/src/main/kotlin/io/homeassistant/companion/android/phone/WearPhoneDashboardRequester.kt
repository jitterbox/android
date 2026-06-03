package io.homeassistant.companion.android.phone

import android.content.Context
import com.google.android.gms.wearable.Wearable
import dagger.hilt.android.qualifiers.ApplicationContext
import io.homeassistant.companion.android.common.util.WearDataMessages
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/**
 * Asks the paired phone app to push the latest Wear Dashboard configs to the watch.
 */
@Singleton
class WearPhoneDashboardRequester @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Requests a dashboard sync from connected phone nodes asynchronously. */
    fun requestFromPhone() {
        scope.launch {
            requestFromPhoneNow()
        }
    }

    /** Requests a dashboard sync from connected phone nodes and waits until the request is sent. */
    suspend fun requestFromPhoneNow() {
        try {
            val nodes = Wearable.getNodeClient(context).connectedNodes.await()
            if (nodes.isEmpty()) {
                Timber.d("No connected phone nodes for wear dashboard sync request")
                return
            }
            nodes.forEach { node ->
                try {
                    Wearable.getMessageClient(context).sendMessage(
                        node.id,
                        WearDataMessages.PATH_REQUEST_WEAR_DASHBOARDS,
                        ByteArray(0),
                    ).await()
                    Timber.d("Requested wear dashboards from phone node ${node.id}")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.w(e, "Failed to request wear dashboards from phone node ${node.id}")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Failed to request wear dashboards from phone")
        }
    }
}
