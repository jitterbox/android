package io.homeassistant.companion.android.settings.wear.views

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mikepenz.iconics.typeface.library.community.material.CommunityMaterial
import io.homeassistant.companion.android.common.R as commonR
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardConfig
import io.homeassistant.companion.android.settings.views.SettingsRow
import io.homeassistant.companion.android.util.safeBottomPaddingValues

@Composable
fun SettingsWearDashboardTileList(
    dashboardTiles: Map<Int, String>,
    wearDashboards: Map<String, WearDashboardConfig>,
    onDashboardTileClicked: (tileId: Int) -> Unit,
    onBackClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            SettingsWearTopAppBar(
                title = { Text(stringResource(commonR.string.wear_dashboard_tiles)) },
                onBackClicked = onBackClicked,
                docsLink = WEAR_DOCS_LINK,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(safeBottomPaddingValues())
                .padding(padding),
        ) {
            if (dashboardTiles.isEmpty()) {
                Text(
                    text = stringResource(commonR.string.wear_dashboard_tile_no_tiles_yet),
                    modifier = Modifier.padding(all = 16.dp),
                )
            } else {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(start = 72.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(commonR.string.wear_dashboard_tile_configure),
                        style = MaterialTheme.typography.body2,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.primary,
                    )
                }

                var index = 1
                dashboardTiles.entries.sortedBy { it.key }.forEach { (tileId, dashboardId) ->
                    val dashboardTitle = wearDashboards[dashboardId]?.title
                        ?: dashboardId.takeIf { it.isNotEmpty() }
                        ?: stringResource(commonR.string.wear_dashboard_tile_unassigned)
                    SettingsRow(
                        primaryText = stringResource(commonR.string.wear_dashboard_tile_n, index++),
                        secondaryText = dashboardTitle,
                        mdiIcon = CommunityMaterial.Icon3.cmd_view_dashboard,
                        enabled = true,
                        onClicked = { onDashboardTileClicked(tileId) },
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewSettingsWearDashboardTileList() {
    SettingsWearDashboardTileList(
        dashboardTiles = mapOf(123 to "home", 456 to ""),
        wearDashboards = mapOf("home" to WearDashboardConfig(id = "home", title = "Home", pages = emptyList())),
        onDashboardTileClicked = {},
        onBackClicked = {},
    )
}
