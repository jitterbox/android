package io.homeassistant.companion.android.dashboard

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.homeassistant.companion.android.common.data.integration.Entity
import io.homeassistant.companion.android.common.data.servers.ServerManager
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardAction
import io.homeassistant.companion.android.tiles.dashboard.WearDashboardActionExecutor
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import timber.log.Timber

private const val ARG_OVERLAY_PAGE_ID = "overlayPageId"

/** UI state for a tile-launched dashboard overlay. */
@Immutable
data class WearDashboardOverlayUiState(
    val isLoading: Boolean = true,
    val overlaySpec: WearDashboardOverlaySpec? = null,
    val entity: Entity? = null,
    val pendingConfirmation: WearDashboardAction? = null,
)

/**
 * Loads and controls a single specialized overlay opened from a Wear dashboard tile.
 */
@HiltViewModel
class WearDashboardOverlayViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val entityControls: WearDashboardEntityControls,
    private val serverManager: ServerManager,
    private val actionExecutor: WearDashboardActionExecutor,
    private val application: Application,
) : ViewModel() {

    private val overlayPageId: String = checkNotNull(savedStateHandle[ARG_OVERLAY_PAGE_ID])
    private val overlaySpec: WearDashboardOverlaySpec = checkNotNull(
        WearDashboardOverlayResolver.fromPageId(overlayPageId),
    )

    private val _uiState = MutableStateFlow(
        WearDashboardOverlayUiState(overlaySpec = overlaySpec),
    )
    val uiState: StateFlow<WearDashboardOverlayUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            refreshEntity()
            trackEntityUpdates()
        }
    }

    /** Steps media player volume up or down. */
    fun onVolumeStep(direction: Int) {
        viewModelScope.launch {
            entityControls.adjustVolume(entityId = overlaySpec.entityId, direction = direction)
            refreshEntity()
        }
    }

    /** Steps climate target temperature up or down. */
    fun onClimateStep(direction: Int) {
        viewModelScope.launch {
            entityControls.adjustClimateTemperature(
                entityId = overlaySpec.entityId,
                delta = direction.toFloat(),
            )
            refreshEntity()
        }
    }

    /** Arms the alarm panel away mode. */
    fun onArmAway() {
        executeAction(
            WearDashboardAction.CallService(
                domain = "alarm_control_panel",
                service = "alarm_arm_away",
                data = mapOf("entity_id" to JsonPrimitive(overlaySpec.entityId)),
                requiresConfirmation = true,
            ),
        )
    }

    /** Disarms the alarm panel. */
    fun onDisarm() {
        executeAction(
            WearDashboardAction.CallService(
                domain = "alarm_control_panel",
                service = "alarm_disarm",
                data = mapOf("entity_id" to JsonPrimitive(overlaySpec.entityId)),
                requiresConfirmation = true,
            ),
        )
    }

    /** Executes a pending action after the user confirms it. */
    fun onConfirmPendingAction(context: Context) {
        val pending = _uiState.value.pendingConfirmation ?: return
        _uiState.update { it.copy(pendingConfirmation = null) }
        viewModelScope.launch {
            actionExecutor.execute(context, pending, tileId = null)
            refreshEntity()
        }
    }

    /** Dismisses the pending confirmation dialog without executing the action. */
    fun onDismissConfirmation() {
        _uiState.update { it.copy(pendingConfirmation = null) }
    }

    private suspend fun trackEntityUpdates() {
        val entityId = overlaySpec.entityId
        try {
            val updates = serverManager.integrationRepository().getEntityUpdates(listOf(entityId))
                ?: return
            updates.collect { entity ->
                if (entity.entityId == entityId) {
                    _uiState.update { it.copy(entity = entity, isLoading = false) }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Wear dashboard overlay entity subscription failed for entityId=$entityId")
        }
    }

    private suspend fun refreshEntity() {
        val entity = entityControls.getEntity(overlaySpec.entityId)
        _uiState.update { it.copy(isLoading = false, entity = entity) }
    }

    private fun executeAction(action: WearDashboardAction) {
        if (actionExecutor.requiresConfirmation(action)) {
            _uiState.update { it.copy(pendingConfirmation = action) }
            return
        }
        viewModelScope.launch {
            actionExecutor.execute(application, action, tileId = null)
            refreshEntity()
        }
    }
}
