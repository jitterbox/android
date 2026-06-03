package io.homeassistant.companion.android.home.views.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import com.mikepenz.iconics.compose.Image
import io.homeassistant.companion.android.common.R
import io.homeassistant.companion.android.common.data.integration.Entity
import io.homeassistant.companion.android.common.data.integration.friendlyName
import io.homeassistant.companion.android.common.data.integration.getIcon
import io.homeassistant.companion.android.common.data.integration.getVolumeLevel
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardAction
import io.homeassistant.companion.android.dashboard.WearDashboardOverlaySpec

/**
 * Renders a specialized full-screen overlay for volume, climate, or alarm controls.
 */
@Composable
fun WearDashboardOverlayContent(
    spec: WearDashboardOverlaySpec,
    entity: Entity?,
    onVolumeStep: (direction: Int) -> Unit,
    onClimateStep: (direction: Int) -> Unit,
    onArmAway: () -> Unit,
    onDisarm: () -> Unit,
    pendingConfirmation: WearDashboardAction?,
    onConfirmPendingAction: () -> Unit,
    onDismissConfirmation: () -> Unit,
) {
    AlertDialog(
        visible = pendingConfirmation != null,
        onDismissRequest = onDismissConfirmation,
        title = { Text(stringResource(R.string.wear_dashboard_confirm_action)) },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(onClick = onConfirmPendingAction)
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(onClick = onDismissConfirmation)
        },
    )

    ScreenScaffold(timeText = { TimeText() }) {
        when (spec) {
            is WearDashboardOverlaySpec.Volume -> VolumeOverlay(
                entity = entity,
                onVolumeStep = onVolumeStep,
            )
            is WearDashboardOverlaySpec.Climate -> ClimateOverlay(
                entity = entity,
                onClimateStep = onClimateStep,
            )
            is WearDashboardOverlaySpec.Alarm -> AlarmOverlay(
                entity = entity,
                onArmAway = onArmAway,
                onDisarm = onDisarm,
            )
        }
    }
}

@Composable
private fun VolumeOverlay(entity: Entity?, onVolumeStep: (direction: Int) -> Unit) {
    val volumePercent = entity?.getVolumeLevel()?.value?.toInt() ?: 0
    val title = entity?.friendlyName ?: stringResource(R.string.media_player)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        entity?.let { DashboardEntityIcon(entity = it) }
        Text(
            text = title,
            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            textAlign = TextAlign.Center,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledIconButton(
                onClick = { onVolumeStep(-1) },
                modifier = Modifier.size(52.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = stringResource(R.string.widget_media_volume_down_button),
                )
            }
            Text(
                text = "$volumePercent%",
                fontSize = 40.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            FilledIconButton(
                onClick = { onVolumeStep(1) },
                modifier = Modifier.size(52.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.widget_media_volume_up_button),
                )
            }
        }
    }
}

@Composable
private fun ClimateOverlay(entity: Entity?, onClimateStep: (direction: Int) -> Unit) {
    val currentTemp = entity?.attributes?.get("current_temperature")?.toString()
    val targetTemp = entity?.attributes?.get("temperature")?.toString()
    val hvacAction = entity?.attributes?.get("hvac_action")?.toString().orEmpty()
    val title = entity?.friendlyName ?: stringResource(R.string.domain_climate)
    val actionLabel = when (hvacAction) {
        "heating" -> stringResource(R.string.climate_heating)
        "cooling" -> stringResource(R.string.climate_cooling)
        "idle" -> stringResource(R.string.state_idle)
        "off" -> stringResource(R.string.state_off)
        else -> hvacAction.replaceFirstChar { char -> char.uppercase() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        entity?.let { DashboardEntityIcon(entity = it) }
        Text(text = title, textAlign = TextAlign.Center)
        currentTemp?.let {
            Text(
                text = stringResource(R.string.wear_dashboard_climate_current, it),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Text(
            text = actionLabel,
            modifier = Modifier.padding(vertical = 4.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledIconButton(onClick = { onClimateStep(-1) }) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = stringResource(R.string.wear_dashboard_climate_decrease),
                )
            }
            Text(
                text = targetTemp ?: "--",
                fontSize = 36.sp,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            FilledIconButton(onClick = { onClimateStep(1) }) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.wear_dashboard_climate_increase),
                )
            }
        }
    }
}

@Composable
private fun AlarmOverlay(entity: Entity?, onArmAway: () -> Unit, onDisarm: () -> Unit) {
    val title = entity?.friendlyName ?: stringResource(R.string.alarm_control_panels)
    val state = entity?.state.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        entity?.let { DashboardEntityIcon(entity = it) }
        Text(text = title, textAlign = TextAlign.Center)
        Text(
            text = stringResource(R.string.state_name, state),
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Button(onClick = onArmAway, label = { Text(stringResource(R.string.wear_dashboard_alarm_arm_away)) })
        Button(onClick = onDisarm, label = { Text(stringResource(R.string.wear_dashboard_alarm_disarm)) })
    }
}

@Composable
private fun DashboardEntityIcon(entity: Entity) {
    val context = LocalContext.current
    Image(
        asset = entity.getIcon(context),
        modifier = Modifier.size(32.dp),
        colorFilter = ColorFilter.tint(Color.White),
    )
}
