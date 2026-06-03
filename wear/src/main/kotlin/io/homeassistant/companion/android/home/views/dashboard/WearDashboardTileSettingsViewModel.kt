package io.homeassistant.companion.android.home.views.dashboard

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.homeassistant.companion.android.common.data.wear.dashboard.WearDashboardRepository
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardConfig
import io.homeassistant.companion.android.common.data.wear.dashboard.state.WearDashboardStateCache
import io.homeassistant.companion.android.dashboard.WearDashboardSyncNotifier
import io.homeassistant.companion.android.phone.WearPhoneConfigPublisher
import io.homeassistant.companion.android.phone.WearPhoneDashboardRequester
import io.homeassistant.companion.android.tiles.dashboard.WearDashboardTile
import javax.inject.Inject
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

private const val ARG_WEAR_DASHBOARD_TILE_ID = "wearDashboardTileId"

/** UI state for dashboard tile settings and assignment. */
data class WearDashboardTileSettingsUiState(
    val assignedDashboardId: String? = null,
    val dashboards: List<WearDashboardConfig> = emptyList(),
    val previewText: String = "",
)

/**
 * Loads synced dashboards and manages which dashboard is assigned to a tile instance.
 */
@HiltViewModel
class WearDashboardTileSettingsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
    private val dashboardRepository: WearDashboardRepository,
    private val stateCache: WearDashboardStateCache,
    private val wearPhoneConfigPublisher: WearPhoneConfigPublisher,
    private val wearPhoneDashboardRequester: WearPhoneDashboardRequester,
    private val wearDashboardSyncNotifier: WearDashboardSyncNotifier,
) : ViewModel() {

    private val tileId: Int = checkNotNull(
        savedStateHandle.get<Int>(ARG_WEAR_DASHBOARD_TILE_ID),
    )

    private val _uiState = MutableStateFlow(WearDashboardTileSettingsUiState())
    val uiState: StateFlow<WearDashboardTileSettingsUiState> = _uiState.asStateFlow()

    init {
        wearDashboardSyncNotifier.dashboardsUpdated
            .onEach { refreshState() }
            .launchIn(viewModelScope)
        viewModelScope.launch {
            wearPhoneDashboardRequester.requestFromPhoneNow()
            refreshState()
        }
    }

    /** Assigns [dashboardId] to this tile instance and refreshes the tile. */
    fun assignDashboard(dashboardId: String) {
        if (dashboardId == _uiState.value.assignedDashboardId) {
            return
        }
        viewModelScope.launch {
            dashboardRepository.setTileDashboard(tileId = tileId, dashboardId = dashboardId)
            wearPhoneConfigPublisher.publish()
            refreshState()
            requestTileUpdate()
        }
    }

    private suspend fun refreshState() {
        val dashboards = dashboardRepository.getAllDashboards().values.sortedBy { it.title.orEmpty() }
        val assignedDashboardId = dashboardRepository.getDashboardTileAssignmentAndSaveTileId(tileId)
        val preview = assignedDashboardId?.let { id ->
            stateCache.getState(id)?.bindingValues?.values?.firstOrNull().orEmpty()
        }.orEmpty()
        _uiState.update {
            WearDashboardTileSettingsUiState(
                assignedDashboardId = assignedDashboardId,
                dashboards = dashboards,
                previewText = preview,
            )
        }
    }

    /** Requests a refresh of this tile instance on the watch face. */
    fun requestTileUpdate() {
        try {
            WearDashboardTile.requestUpdate(context)
        } catch (e: Exception) {
            Timber.w(e, "Unable to request dashboard tile update after assignment")
        }
    }
}
