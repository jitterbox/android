package io.homeassistant.companion.android.dashboard

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class WearDashboardOverlayResolverTest {

    @Test
    fun `Given media player overlay page id when resolving then returns volume spec`() {
        val spec = WearDashboardOverlayResolver.fromPageId("media_player.speaker_overlay")

        assertEquals(WearDashboardOverlaySpec.Volume("media_player.speaker"), spec)
    }

    @Test
    fun `Given climate overlay page id when resolving then returns climate spec`() {
        val spec = WearDashboardOverlayResolver.fromPageId("climate.living_room_overlay")

        assertEquals(WearDashboardOverlaySpec.Climate("climate.living_room"), spec)
    }

    @Test
    fun `Given alarm overlay page id when resolving then returns alarm spec`() {
        val spec = WearDashboardOverlayResolver.fromPageId("alarm_control_panel.home_overlay")

        assertEquals(WearDashboardOverlaySpec.Alarm("alarm_control_panel.home"), spec)
    }

    @Test
    fun `Given non overlay page id when resolving then returns null`() {
        assertNull(WearDashboardOverlayResolver.fromPageId("home"))
    }
}
