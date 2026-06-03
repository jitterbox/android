package io.homeassistant.companion.android.home.views.dashboard

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Text
import androidx.wear.tooling.preview.devices.WearDevices
import com.mikepenz.iconics.compose.Image
import com.mikepenz.iconics.typeface.library.community.material.CommunityMaterial
import io.homeassistant.companion.android.common.R
import io.homeassistant.companion.android.theme.WearAppTheme
import io.homeassistant.companion.android.theme.getFilledTonalButtonColors
import io.homeassistant.companion.android.theme.wearColorScheme
import io.homeassistant.companion.android.views.ListHeader
import io.homeassistant.companion.android.views.ThemeLazyColumn

/**
 * Dashboard tile settings with on-watch assignment and a read-only preview of live values.
 */
@Composable
fun WearDashboardTileSettingsView(
    uiState: WearDashboardTileSettingsUiState,
    onAssignDashboard: (String) -> Unit,
    onFinished: () -> Unit,
) {
    val assignedDashboard = uiState.dashboards.firstOrNull { it.id == uiState.assignedDashboardId }
    val canChangeAssignment = uiState.dashboards.size > 1
    val singleUnassignedDashboard = uiState.dashboards.singleOrNull()?.takeIf {
        uiState.assignedDashboardId == null
    }
    val assignmentHeaderRes = when {
        canChangeAssignment && uiState.assignedDashboardId != null -> R.string.wear_dashboard_tile_change
        else -> R.string.wear_dashboard_tile_assign
    }

    WearAppTheme {
        ThemeLazyColumn {
            item {
                ListHeader(id = R.string.wear_dashboard_tile)
            }
            if (uiState.dashboards.isNotEmpty()) {
                item {
                    ListHeader(assignmentHeaderRes)
                }
            }
            if (uiState.dashboards.isEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.wear_dashboard_tile_no_dashboards),
                        textAlign = TextAlign.Center,
                    )
                }
            } else if (canChangeAssignment) {
                items(uiState.dashboards, key = { it.id }) { dashboard ->
                    val isAssigned = dashboard.id == uiState.assignedDashboardId
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        icon = if (isAssigned) {
                            {
                                Image(
                                    asset = CommunityMaterial.Icon.cmd_check,
                                    colorFilter = ColorFilter.tint(wearColorScheme.onSurface),
                                )
                            }
                        } else {
                            null
                        },
                        label = { Text(dashboard.title.orEmpty()) },
                        secondaryLabel = if (isAssigned) {
                            { Text(stringResource(R.string.wear_dashboard_tile_assigned)) }
                        } else {
                            null
                        },
                        onClick = { onAssignDashboard(dashboard.id) },
                        colors = getFilledTonalButtonColors(),
                    )
                }
            }
            singleUnassignedDashboard?.let { dashboard ->
                item {
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        icon = {
                            Image(
                                asset = CommunityMaterial.Icon3.cmd_view_dashboard,
                                colorFilter = ColorFilter.tint(wearColorScheme.onSurface),
                            )
                        },
                        label = { Text(stringResource(R.string.wear_dashboard_tile_assign)) },
                        secondaryLabel = { Text(dashboard.title.orEmpty()) },
                        onClick = { onAssignDashboard(dashboard.id) },
                        colors = getFilledTonalButtonColors(),
                    )
                }
            }
            if (assignedDashboard != null) {
                item {
                    Text(stringResource(R.string.wear_dashboard_tile_change_message))
                }
                item {
                    ListHeader(R.string.wear_dashboard_preview)
                }
                item {
                    Text(
                        uiState.previewText.ifEmpty {
                            assignedDashboard.title.orEmpty()
                        },
                        color = Color.DarkGray,
                    )
                }
                item {
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        icon = {
                            Image(
                                asset = CommunityMaterial.Icon.cmd_check,
                                colorFilter = ColorFilter.tint(wearColorScheme.onSurface),
                            )
                        },
                        label = { Text(stringResource(R.string.ok)) },
                        onClick = onFinished,
                        colors = getFilledTonalButtonColors(),
                    )
                }
            }
        }
    }
}

@Composable
fun WearDashboardTileSettingsRoute(viewModel: WearDashboardTileSettingsViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    WearDashboardTileSettingsView(
        uiState = uiState,
        onAssignDashboard = viewModel::assignDashboard,
        onFinished = {
            (context as? ComponentActivity)?.finish()
        },
    )
}

@Preview(device = WearDevices.LARGE_ROUND)
@Composable
private fun WearDashboardTileSettingsPreview() {
    WearDashboardTileSettingsView(
        uiState = WearDashboardTileSettingsUiState(
            assignedDashboardId = "home",
            dashboards = listOf(
                previewDashboard(id = "home", title = "Home"),
                previewDashboard(id = "car", title = "Car"),
            ),
            previewText = "72°F",
        ),
        onAssignDashboard = {},
        onFinished = {},
    )
}

@Preview(device = WearDevices.LARGE_ROUND)
@Composable
private fun WearDashboardTileSettingsUnassignedPreview() {
    WearDashboardTileSettingsView(
        uiState = WearDashboardTileSettingsUiState(
            dashboards = listOf(previewDashboard(id = "home", title = "Home")),
        ),
        onAssignDashboard = {},
        onFinished = {},
    )
}

private fun previewDashboard(id: String, title: String) =
    io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardConfig(
        id = id,
        title = title,
        pages = emptyList(),
    )
