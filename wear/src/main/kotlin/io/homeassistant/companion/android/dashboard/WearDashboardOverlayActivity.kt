package io.homeassistant.companion.android.dashboard

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.homeassistant.companion.android.home.views.dashboard.WearDashboardOverlayContent
import io.homeassistant.companion.android.theme.WearAppTheme

/**
 * Lightweight entry point for specialized dashboard overlays launched from tiles.
 *
 * Avoids initializing the full [io.homeassistant.companion.android.home.HomeActivity] shell so
 * tile taps can open volume, climate, or alarm controls within the Wear launch timeout.
 */
@AndroidEntryPoint
class WearDashboardOverlayActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val overlayPageId = intent.getStringExtra(EXTRA_OVERLAY_PAGE_ID)
        if (overlayPageId == null || WearDashboardOverlayResolver.fromPageId(overlayPageId) == null) {
            finish()
            return
        }
        intent.putExtra(ARG_OVERLAY_PAGE_ID, overlayPageId)

        setContent {
            val viewModel: WearDashboardOverlayViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val spec = uiState.overlaySpec ?: return@setContent

            WearAppTheme {
                WearDashboardOverlayContent(
                    spec = spec,
                    entity = uiState.entity,
                    onVolumeStep = viewModel::onVolumeStep,
                    onClimateStep = viewModel::onClimateStep,
                    onArmAway = viewModel::onArmAway,
                    onDisarm = viewModel::onDisarm,
                    pendingConfirmation = uiState.pendingConfirmation,
                    onConfirmPendingAction = { viewModel.onConfirmPendingAction(context) },
                    onDismissConfirmation = viewModel::onDismissConfirmation,
                )
            }
        }
    }

    companion object {
        /** Intent extra for the overlay page id, for example `media_player.living_room_overlay`. */
        const val EXTRA_OVERLAY_PAGE_ID = "wear_dashboard_overlay_page_id"

        /** Saved state key mirrored from [EXTRA_OVERLAY_PAGE_ID] for the overlay ViewModel. */
        const val ARG_OVERLAY_PAGE_ID = "overlayPageId"

        /** Returns an intent that opens [overlayPageId] in a dedicated overlay activity. */
        fun newIntent(context: Context, overlayPageId: String): Intent =
            Intent(context, WearDashboardOverlayActivity::class.java).apply {
                putExtra(EXTRA_OVERLAY_PAGE_ID, overlayPageId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
    }
}
