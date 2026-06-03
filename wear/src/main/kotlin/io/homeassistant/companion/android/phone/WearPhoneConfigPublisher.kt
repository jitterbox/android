package io.homeassistant.companion.android.phone

import android.content.Context
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import dagger.hilt.android.qualifiers.ApplicationContext
import io.homeassistant.companion.android.common.data.prefs.WearPrefsRepository
import io.homeassistant.companion.android.common.data.servers.ServerManager
import io.homeassistant.companion.android.common.data.wear.dashboard.WearDashboardRepository
import io.homeassistant.companion.android.common.data.wear.dashboard.model.wearDashboardJson
import io.homeassistant.companion.android.common.util.WearDataMessages
import io.homeassistant.companion.android.common.util.kotlinJsonMapper
import io.homeassistant.companion.android.database.wear.FavoritesDao
import io.homeassistant.companion.android.database.wear.getAll
import io.homeassistant.companion.android.home.HomePresenterImpl
import io.homeassistant.companion.android.tiles.dashboard.WearDashboardTileMappingSync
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
 * Publishes the watch's current configuration to the paired phone via the `/config` data item.
 */
@Singleton
class WearPhoneConfigPublisher @Inject constructor(
    @ApplicationContext private val context: Context,
    private val serverManager: ServerManager,
    private val favoritesDao: FavoritesDao,
    private val wearPrefsRepository: WearPrefsRepository,
    private val dashboardRepository: WearDashboardRepository,
    private val wearDashboardTileMappingSync: WearDashboardTileMappingSync,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Publishes the latest watch configuration to the phone asynchronously. */
    fun publish() {
        scope.launch {
            publishNow()
        }
    }

    /** Publishes the latest watch configuration to the phone and waits until the sync completes. */
    suspend fun publishNow() {
        wearDashboardTileMappingSync.syncActiveTiles(context)
        val currentFavorites = favoritesDao.getAll()
        val putDataRequest = PutDataMapRequest.create("/config").run {
            dataMap.putLong(WearDataMessages.KEY_UPDATE_TIME, System.nanoTime())
            val isRegistered = serverManager.isRegistered()
            dataMap.putBoolean(WearDataMessages.CONFIG_IS_AUTHENTICATED, isRegistered)
            if (isRegistered) {
                dataMap.putInt(WearDataMessages.CONFIG_SERVER_ID, serverManager.getServer()?.id ?: 0)
                dataMap.putString(
                    WearDataMessages.CONFIG_SERVER_EXTERNAL_URL,
                    serverManager.getServer()?.connection?.externalUrl ?: "",
                )
                dataMap.putString(
                    WearDataMessages.CONFIG_SERVER_WEBHOOK_ID,
                    serverManager.getServer()?.connection?.webhookId ?: "",
                )
                dataMap.putString(
                    WearDataMessages.CONFIG_SERVER_CLOUD_URL,
                    serverManager.getServer()?.connection?.cloudUrl ?: "",
                )
                dataMap.putString(
                    WearDataMessages.CONFIG_SERVER_CLOUDHOOK_URL,
                    serverManager.getServer()?.connection?.cloudhookUrl ?: "",
                )
                dataMap.putBoolean(
                    WearDataMessages.CONFIG_SERVER_USE_CLOUD,
                    serverManager.getServer()?.connection?.useCloud ?: false,
                )
                dataMap.putString(
                    WearDataMessages.CONFIG_SERVER_REFRESH_TOKEN,
                    serverManager.getServer()?.session?.refreshToken ?: "",
                )
            }
            dataMap.putString(
                WearDataMessages.CONFIG_SUPPORTED_DOMAINS,
                kotlinJsonMapper.encodeToString(HomePresenterImpl.supportedDomains),
            )
            dataMap.putString(WearDataMessages.CONFIG_FAVORITES, kotlinJsonMapper.encodeToString(currentFavorites))
            dataMap.putString(
                WearDataMessages.CONFIG_TEMPLATE_TILES,
                kotlinJsonMapper.encodeToString(wearPrefsRepository.getAllTemplateTiles()),
            )
            dataMap.putString(
                WearDataMessages.CONFIG_WEAR_DASHBOARD_TILES,
                wearDashboardJson.encodeToString(
                    dashboardRepository.getTileDashboardMapping().mapKeys { it.key.toString() },
                ),
            )
            setUrgent()
            asPutDataRequest()
        }

        try {
            Wearable.getDataClient(context).putDataItem(putDataRequest).await()
            Timber.d("Successfully sent /config to phone")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Failed to send /config to phone")
        }
    }
}
