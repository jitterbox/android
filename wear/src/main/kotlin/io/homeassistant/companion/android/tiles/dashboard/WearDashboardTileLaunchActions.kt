package io.homeassistant.companion.android.tiles.dashboard

import androidx.wear.protolayout.ActionBuilders
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardAction
import io.homeassistant.companion.android.home.HomeActivity

/**
 * Builds [ActionBuilders.LaunchAction] instances for Wear Dashboard tile navigation.
 *
 * Opening the full app from a tile must use [ActionBuilders.LaunchAction] instead of
 * [ActionBuilders.LoadAction] so [androidx.wear.tiles.TileService.onTileRequest] is not
 * invoked for navigation-only taps.
 */
object WearDashboardTileLaunchActions {

    /** Intent extra carrying a [homeassistant://wear-dashboard/...] deep link from a tile. */
    const val EXTRA_LAUNCH_URI = "wear_dashboard_launch_uri"

    /**
     * Returns a launch action that opens [dashboardId] at optional [pageId] in the Wear app.
     */
    fun launchAction(
        packageName: String,
        dashboardId: String,
        pageId: String? = null,
    ): ActionBuilders.LaunchAction {
        val pageSegment = pageId?.let { "/$it" }.orEmpty()
        val uri = "homeassistant://wear-dashboard/$dashboardId$pageSegment"
        return ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(packageName)
                    .setClassName(HomeActivity::class.java.name)
                    .addKeyToExtraMapping(
                        EXTRA_LAUNCH_URI,
                        ActionBuilders.AndroidStringExtra.Builder().setValue(uri).build(),
                    )
                    .build(),
            )
            .build()
    }

    /**
     * Returns a launch action for navigation-style [action], or null when [action] should use
     * [ActionBuilders.LoadAction] and be handled inside the tile service.
     */
    fun launchActionFor(
        packageName: String,
        configDashboardId: String,
        action: WearDashboardAction,
    ): ActionBuilders.LaunchAction? = when (action) {
        is WearDashboardAction.OpenOverlay -> null
        is WearDashboardAction.Navigate -> launchAction(
            packageName = packageName,
            dashboardId = action.dashboardId,
            pageId = action.pageId,
        )
        is WearDashboardAction.OpenFullDashboard -> launchAction(
            packageName = packageName,
            dashboardId = action.dashboardId,
            pageId = action.pageId,
        )
        else -> null
    }
}
