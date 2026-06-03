package io.homeassistant.companion.android.common.data.wear.dashboard.state

import io.homeassistant.companion.android.common.data.wear.dashboard.WearDashboardTestFixtures
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WearDashboardDependencyExtractorTest {

    @Test
    fun `Given car dashboard when extracting dependencies then entity ids and templates are found`() {
        val dependencies = WearDashboardDependencyExtractor.extract(WearDashboardTestFixtures.carDashboard)

        assertEquals(
            setOf("sensor.car_battery", "button.car_lock", "button.car_start_air_conditioner"),
            dependencies.entityIds,
        )
        assertEquals(setOf("{{ states('sensor.car_battery') }}%"), dependencies.templates)
    }

    @Test
    fun `Given car dashboard when extracting dependencies then binding paths include text and value bindings`() {
        val dependencies = WearDashboardDependencyExtractor.extract(WearDashboardTestFixtures.carDashboard)
        val paths = dependencies.bindings.map { it.path }.toSet()

        assertTrue("battery_ring.value" in paths)
        assertTrue("battery_text.text" in paths)
        assertTrue("lock.icon" in paths)
    }

    @Test
    fun `Given template with state_attr when extracting dependencies then entity id is included`() {
        val template =
            "{{ (state_attr('media_player.tx_rz610', 'volume_level') | float(0) * 100) | round(0) }}"

        val entityIds = WearDashboardTemplateEntities.extractEntityIds(template)

        assertTrue("media_player.tx_rz610" in entityIds)
    }
}
