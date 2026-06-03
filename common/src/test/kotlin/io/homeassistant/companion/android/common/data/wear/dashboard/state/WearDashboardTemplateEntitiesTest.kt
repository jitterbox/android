package io.homeassistant.companion.android.common.data.wear.dashboard.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WearDashboardTemplateEntitiesTest {

    @Test
    fun `Given state_attr template when extracting entity ids then return referenced entity`() {
        val template =
            "{{ (state_attr('media_player.tx_rz610', 'volume_level') | float(0) * 100) | round(0) }}"

        val entityIds = WearDashboardTemplateEntities.extractEntityIds(template)

        assertEquals(setOf("media_player.tx_rz610"), entityIds)
    }

    @Test
    fun `Given states template when extracting entity ids then return referenced entity`() {
        val template = "{{ states('sensor.car_battery') }}%"

        val entityIds = WearDashboardTemplateEntities.extractEntityIds(template)

        assertEquals(setOf("sensor.car_battery"), entityIds)
    }
}
