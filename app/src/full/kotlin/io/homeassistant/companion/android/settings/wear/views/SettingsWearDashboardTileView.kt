package io.homeassistant.companion.android.settings.wear.views

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.homeassistant.companion.android.common.R as commonR
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardConfig
import io.homeassistant.companion.android.util.safeBottomPaddingValues

@Composable
fun SettingsWearDashboardTileView(
    tileIndex: Int,
    assignedDashboardId: String,
    wearDashboards: Map<String, WearDashboardConfig>,
    onDashboardSelected: (String) -> Unit,
    onBackClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sortedDashboards = remember(wearDashboards) {
        wearDashboards.values.sortedBy { it.title ?: it.id }
    }
    val selectedTitle = sortedDashboards.firstOrNull { it.id == assignedDashboardId }?.title
        ?: assignedDashboardId.takeIf { it.isNotEmpty() }
        ?: stringResource(commonR.string.wear_dashboard_tile_unassigned)

    Scaffold(
        modifier = modifier,
        topBar = {
            SettingsWearTopAppBar(
                title = { Text(stringResource(commonR.string.wear_dashboard_tile_n, tileIndex)) },
                onBackClicked = onBackClicked,
                docsLink = WEAR_DOCS_LINK,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(safeBottomPaddingValues())
                .padding(padding)
                .padding(all = 16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(commonR.string.wear_dashboard_tile_assign_dashboard),
                    modifier = Modifier.padding(end = 8.dp),
                )
                Box {
                    var dropdownExpanded by remember { mutableStateOf(false) }
                    OutlinedButton(onClick = { dropdownExpanded = true }) {
                        Text(selectedTitle)
                    }
                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false },
                    ) {
                        sortedDashboards.forEach { dashboard ->
                            DropdownMenuItem(
                                onClick = {
                                    onDashboardSelected(dashboard.id)
                                    dropdownExpanded = false
                                },
                            ) {
                                Text(dashboard.title ?: dashboard.id)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun PreviewSettingsWearDashboardTileView() {
    SettingsWearDashboardTileView(
        tileIndex = 1,
        assignedDashboardId = "home",
        wearDashboards = mapOf(
            "home" to WearDashboardConfig(id = "home", title = "Home", pages = emptyList()),
            "car" to WearDashboardConfig(id = "car", title = "Car", pages = emptyList()),
        ),
        onDashboardSelected = {},
        onBackClicked = {},
    )
}
