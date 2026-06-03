package io.homeassistant.companion.android.dashboard

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.homeassistant.companion.android.home.views.dashboard.WearDashboardTileSettingsView
import io.homeassistant.companion.android.home.views.dashboard.WearDashboardTileSettingsViewModel
import io.homeassistant.companion.android.theme.WearAppTheme
import io.homeassistant.companion.android.tiles.OpenTileSettingsActivity
import io.homeassistant.companion.android.tiles.dashboard.WearDashboardTile

/**
 * Standalone dashboard tile assignment screen launched from a tile's Open settings action.
 *
 * Uses a separate task so finishing returns to the watch face instead of the main app shell.
 */
@AndroidEntryPoint
class WearDashboardTileSettingsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tileId = intent.getIntExtra(WEAR_DASHBOARD_TILE_ID, 0)
        if (tileId == 0) {
            finish()
            return
        }
        intent.putExtra(WEAR_DASHBOARD_TILE_ID, tileId)

        setContent {
            val viewModel: WearDashboardTileSettingsViewModel = hiltViewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            WearAppTheme {
                WearDashboardTileSettingsView(
                    uiState = uiState,
                    onAssignDashboard = viewModel::assignDashboard,
                    onFinished = {
                        viewModel.requestTileUpdate()
                        finish()
                    },
                )
            }
        }
    }

    companion object {
        const val WEAR_DASHBOARD_TILE_ID = "wearDashboardTileId"

        /** Creates an intent that opens tile assignment for [tileId]. */
        fun newInstance(context: Context, tileId: Int): Intent {
            return Intent(context, WearDashboardTileSettingsActivity::class.java)
                .putExtra(WEAR_DASHBOARD_TILE_ID, tileId)
                .putExtra(OpenTileSettingsActivity.TILE_ID_KEY, tileId)
        }
    }
}
