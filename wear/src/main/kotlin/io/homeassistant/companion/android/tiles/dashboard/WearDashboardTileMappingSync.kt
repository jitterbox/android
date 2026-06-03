package io.homeassistant.companion.android.tiles.dashboard

import android.content.Context
import androidx.wear.tiles.TileService
import io.homeassistant.companion.android.common.data.wear.dashboard.WearDashboardRepository
import io.homeassistant.companion.android.common.data.wear.dashboard.WearDashboardTileMappingCompaction
import dagger.Lazy
import io.homeassistant.companion.android.phone.WearPhoneConfigPublisher
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.guava.await
import timber.log.Timber

/**
 * Keeps persisted dashboard tile mappings aligned with tiles currently on the watch carousel.
 */
@Singleton
class WearDashboardTileMappingSync @Inject constructor(
    private val dashboardRepository: WearDashboardRepository,
    private val wearPhoneConfigPublisher: Lazy<WearPhoneConfigPublisher>,
) {

    private val executor = Executors.newSingleThreadExecutor()

    /**
     * Compacts stale tile instance IDs and persists the result when it changed.
     *
     * @return `true` when the stored mapping changed.
     */
    suspend fun syncActiveTiles(context: Context): Boolean {
        val currentMapping = dashboardRepository.getTileDashboardMapping()
        val activeDashboardTileIds = readActiveDashboardTileIds(context)
        val syncedMapping = WearDashboardTileMappingCompaction.compact(
            currentMapping = currentMapping,
            activeTileIds = activeDashboardTileIds,
        )
        if (syncedMapping == currentMapping) {
            return false
        }
        dashboardRepository.setAllTileDashboardMapping(syncedMapping)
        Timber.d(
            "Synced dashboard tile mapping from ${currentMapping.size} entries to ${syncedMapping.size} " +
                "activeTiles=$activeDashboardTileIds",
        )
        return true
    }

    /**
     * Compacts stale tile mappings and publishes the latest watch config to the phone.
     *
     * @return `true` when the stored mapping changed.
     */
    suspend fun syncActiveTilesAndPublish(context: Context): Boolean {
        val changed = syncActiveTiles(context)
        wearPhoneConfigPublisher.get().publish()
        return changed
    }

    private suspend fun readActiveDashboardTileIds(context: Context): Set<Int>? {
        return try {
            TileService.getActiveTilesAsync(context, executor)
                .await()
                .filter { activeTile ->
                    activeTile.componentName.className == WearDashboardTile::class.java.name
                }
                .map { activeTile -> activeTile.instanceId }
                .toSet()
        } catch (e: Exception) {
            Timber.w(e, "Unable to read active dashboard tiles from carousel")
            null
        }
    }
}
