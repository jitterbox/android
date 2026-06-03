package io.homeassistant.companion.android.home.views.dashboard

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScrollIndicator
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import io.homeassistant.companion.android.common.R
import io.homeassistant.companion.android.theme.WearAppTheme
import io.homeassistant.companion.android.views.ThemeLazyColumn

/**
 * Full-screen Wear dashboard driven by declarative config and cached entity state.
 */
@Composable
fun WearDashboardScreen(viewModel: WearDashboardViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    WearAppTheme {
        if (uiState.pendingConfirmation != null && uiState.overlaySpec == null) {
            AlertDialog(
                visible = true,
                onDismissRequest = viewModel::onDismissConfirmation,
                title = { Text(stringResource(R.string.wear_dashboard_confirm_action)) },
                confirmButton = {
                    AlertDialogDefaults.ConfirmButton(
                        onClick = { viewModel.onConfirmPendingAction(context) },
                    )
                },
                dismissButton = {
                    AlertDialogDefaults.DismissButton(onClick = viewModel::onDismissConfirmation)
                },
            )
        }
        when {
            uiState.isLoading -> {
                ThemeLazyColumn {
                    item {
                        Text(
                            stringResource(R.string.wear_dashboard_loading),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            uiState.config == null -> {
                ThemeLazyColumn {
                    item {
                        Text(
                            stringResource(R.string.wear_dashboard_not_found),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            uiState.overlaySpec != null -> {
                WearDashboardOverlayContent(
                    spec = checkNotNull(uiState.overlaySpec),
                    entity = uiState.overlayEntity,
                    onVolumeStep = viewModel::onOverlayVolumeStep,
                    onClimateStep = viewModel::onOverlayClimateStep,
                    onArmAway = viewModel::onOverlayArmAway,
                    onDisarm = viewModel::onOverlayDisarm,
                    pendingConfirmation = uiState.pendingConfirmation,
                    onConfirmPendingAction = { viewModel.onConfirmPendingAction(context) },
                    onDismissConfirmation = viewModel::onDismissConfirmation,
                )
            }
            else -> {
                val columnState = rememberTransformingLazyColumnState()
                ScreenScaffold(
                    scrollState = columnState,
                    timeText = { TimeText() },
                    scrollIndicator = { ScrollIndicator(columnState) },
                ) { contentPadding ->
                    TransformingLazyColumn(
                        state = columnState,
                        contentPadding = contentPadding,
                    ) {
                        item {
                            uiState.composeContent?.content?.invoke()
                        }
                    }
                }
            }
        }
    }
}
