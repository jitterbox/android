package io.homeassistant.companion.android.common.data.wear.dashboard

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WearDashboardTileMappingCompactionTest {

    @Test
    fun `Given assigned tile and empty ghosts when compacting then only assigned tile remains`() {
        val result = WearDashboardTileMappingCompaction.compact(
            currentMapping = mapOf(
                1 to "tv",
                2 to "",
                3 to "",
                4 to "",
            ),
            activeTileIds = setOf(1, 2, 3, 4),
        )

        assertEquals(mapOf(1 to "tv"), result)
    }

    @Test
    fun `Given only empty ghost tiles when compacting then newest unassigned tile remains`() {
        val result = WearDashboardTileMappingCompaction.compact(
            currentMapping = mapOf(
                2 to "",
                5 to "",
                8 to "",
            ),
            activeTileIds = setOf(2, 5, 8),
        )

        assertEquals(mapOf(8 to ""), result)
    }

    @Test
    fun `Given active tile query failed when compacting then assigned tiles remain`() {
        val result = WearDashboardTileMappingCompaction.compact(
            currentMapping = mapOf(
                1 to "tv",
                2 to "",
                3 to "",
            ),
            activeTileIds = null,
        )

        assertEquals(mapOf(1 to "tv"), result)
    }

    @Test
    fun `Given no active dashboard tiles when compacting then mapping is cleared`() {
        val result = WearDashboardTileMappingCompaction.compact(
            currentMapping = mapOf(1 to "tv", 2 to ""),
            activeTileIds = emptySet(),
        )

        assertEquals(emptyMap<Int, String>(), result)
    }
}
