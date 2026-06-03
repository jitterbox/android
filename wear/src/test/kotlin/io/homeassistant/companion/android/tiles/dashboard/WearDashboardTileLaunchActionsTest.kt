package io.homeassistant.companion.android.tiles.dashboard

import androidx.wear.protolayout.ActionBuilders
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardAction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class WearDashboardTileLaunchActionsTest {

    @Test
    fun `Given open overlay action when building launch action then returns null`() {
        val launchAction = WearDashboardTileLaunchActions.launchActionFor(
            packageName = "io.homeassistant.companion.android",
            configDashboardId = "dashboard-1",
            action = WearDashboardAction.OpenOverlay(pageId = "media_player.living_room_overlay"),
        )

        assertNull(launchAction)
    }

    @Test
    fun `Given toggle entity action when building launch action then returns null`() {
        val launchAction = WearDashboardTileLaunchActions.launchActionFor(
            packageName = "io.homeassistant.companion.android",
            configDashboardId = "dashboard-1",
            action = WearDashboardAction.ToggleEntity(entityId = "light.kitchen"),
        )

        assertNull(launchAction)
    }
}
