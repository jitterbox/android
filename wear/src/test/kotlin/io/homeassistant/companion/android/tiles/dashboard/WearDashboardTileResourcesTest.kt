package io.homeassistant.companion.android.tiles.dashboard

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WearDashboardTileResourcesTest {

    @Test
    fun `Given mdi icon resource id when parsing then return full icon name`() {
        val resourceId = "icon:volume:mdi:volume-high"

        val iconName = WearDashboardTileResources.iconNameFromResourceId(resourceId)

        assertEquals("mdi:volume-high", iconName)
    }

    @Test
    fun `Given empty component id when parsing icon resource id then return full icon name`() {
        val resourceId = "icon::mdi:television"

        val iconName = WearDashboardTileResources.iconNameFromResourceId(resourceId)

        assertEquals("mdi:television", iconName)
    }

    @Test
    fun `Given invalid resource id when parsing then throw`() {
        val exception = org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            WearDashboardTileResources.iconNameFromResourceId("volume:mdi:volume-high")
        }
        assertTrue(exception.message!!.contains("Invalid icon resource id"))
    }
}
