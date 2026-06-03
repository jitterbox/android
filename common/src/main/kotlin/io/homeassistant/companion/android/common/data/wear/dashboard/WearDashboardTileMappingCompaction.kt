package io.homeassistant.companion.android.common.data.wear.dashboard

/**
 * Removes stale dashboard tile instance IDs from mappings synced between watch and phone.
 */
object WearDashboardTileMappingCompaction {

    /**
     * Returns a compacted tile mapping suitable for display and persistence.
     *
     * When at least one tile has an assigned dashboard, unassigned ghost entries are removed.
     * When [activeTileIds] is available, only those instance IDs are kept. When the active tile
     * query fails, only assigned tiles are kept.
     */
    fun compact(
        currentMapping: Map<Int, String>,
        activeTileIds: Set<Int>?,
    ): Map<Int, String> {
        val withoutLegacy = currentMapping.filterKeys { tileId ->
            tileId != WearDashboardRepository.UNKNOWN_TILE_ID
        }
        val scopedMapping = when {
            activeTileIds == null -> withoutLegacy
            activeTileIds.isEmpty() -> emptyMap()
            else -> activeTileIds.associateWith { tileId ->
                withoutLegacy[tileId].orEmpty()
            }
        }
        return compactUnassignedGhosts(scopedMapping)
    }

    private fun compactUnassignedGhosts(mapping: Map<Int, String>): Map<Int, String> {
        val assignedEntries = mapping.filterValues { dashboardId -> dashboardId.isNotEmpty() }
        if (assignedEntries.isNotEmpty()) {
            return assignedEntries
        }
        val newestUnassignedTileId = mapping.keys.maxOrNull() ?: return emptyMap()
        return mapOf(newestUnassignedTileId to "")
    }
}
