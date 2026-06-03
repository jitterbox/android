package io.homeassistant.companion.android.home.views.dashboard

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.homeassistant.companion.android.common.data.integration.Entity
import io.homeassistant.companion.android.common.data.wear.dashboard.WearDashboardRepository
import io.homeassistant.companion.android.common.data.wear.dashboard.model.ScreenShape
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardAction
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardCapabilities
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardConfig
import io.homeassistant.companion.android.common.data.wear.dashboard.state.WearDashboardResolvedState
import io.homeassistant.companion.android.common.data.wear.dashboard.state.WearDashboardStateCache
import io.homeassistant.companion.android.common.data.wear.dashboard.state.WearDashboardUpdateCoordinator
import io.homeassistant.companion.android.dashboard.WearDashboardEntityControls
import io.homeassistant.companion.android.dashboard.WearDashboardOverlayResolver
import io.homeassistant.companion.android.dashboard.WearDashboardOverlaySpec
import io.homeassistant.companion.android.dashboard.ongoing.WearDashboardOngoingActivityManager
import io.homeassistant.companion.android.tiles.dashboard.WearDashboardActionExecutor
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive

private const val ARG_DASHBOARD_ID = "dashboardId"
private const val ARG_PAGE_ID = "pageId"

/** UI state for the full-screen Wear dashboard. */
@Immutable
data class WearDashboardUiState(
    val isLoading: Boolean = true,
    val config: WearDashboardConfig? = null,
    val pageId: String? = null,
    val resolvedState: WearDashboardResolvedState = WearDashboardResolvedState(),
    val composeContent: WearDashboardComposeContent? = null,
    val capabilities: WearDashboardCapabilities = WearDashboardCapabilities.defaults(),
    val overlaySpec: WearDashboardOverlaySpec? = null,
    val overlayEntity: Entity? = null,
    val pendingConfirmation: WearDashboardAction? = null,
)

/**
 * Loads dashboard config and resolved state for the full-screen Wear dashboard screen.
 */
@HiltViewModel
class WearDashboardViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val dashboardRepository: WearDashboardRepository,
    private val stateCache: WearDashboardStateCache,
    private val updateCoordinator: WearDashboardUpdateCoordinator,
    private val composeRenderer: ComposeWearDashboardRenderer,
    private val actionExecutor: WearDashboardActionExecutor,
    private val entityControls: WearDashboardEntityControls,
    private val ongoingActivityManager: WearDashboardOngoingActivityManager,
    private val application: Application,
) : ViewModel() {

    private val dashboardId: String = checkNotNull(savedStateHandle[ARG_DASHBOARD_ID])
    private val initialPageId: String? = savedStateHandle.get<String>(ARG_PAGE_ID)

    private val _uiState = MutableStateFlow(WearDashboardUiState())
    val uiState: StateFlow<WearDashboardUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val config = dashboardRepository.getDashboard(dashboardId)
            if (config == null) {
                _uiState.update { it.copy(isLoading = false, config = null) }
                return@launch
            }

            val defaultPageId = initialPageId
                ?: config.surfaces.app?.startPage
                ?: config.pages.firstOrNull()?.id

            updateCoordinator.startTracking(dashboardId)
            stateCache.observeState(dashboardId).collect { resolved ->
                val previous = _uiState.value
                val activePageId = previous.pageId ?: defaultPageId
                val state = resolved ?: WearDashboardResolvedState()
                val capabilities = resolveCapabilities()
                val overlaySpec = previous.overlaySpec
                    ?: activePageId?.let(WearDashboardOverlayResolver::fromPageId)
                val overlayEntity = overlaySpec?.let { spec ->
                    entityControls.getEntity(spec.entityId)
                }
                val content = buildComposeContent(
                    config = config,
                    pageId = activePageId,
                    state = state,
                    capabilities = capabilities,
                    overlaySpec = overlaySpec,
                )
                ongoingActivityManager.sync(config, state)
                _uiState.update {
                    WearDashboardUiState(
                        isLoading = false,
                        config = config,
                        pageId = activePageId,
                        resolvedState = state,
                        composeContent = content,
                        capabilities = capabilities,
                        overlaySpec = overlaySpec,
                        overlayEntity = overlayEntity,
                        pendingConfirmation = previous.pendingConfirmation,
                    )
                }
            }
        }
    }

    /** Handles a dashboard component action from the Compose UI. */
    fun onDashboardAction(context: Context, action: WearDashboardAction) {
        viewModelScope.launch {
            when (action) {
                is WearDashboardAction.Navigate -> navigateToPage(action.pageId)
                is WearDashboardAction.OpenOverlay -> openOverlay(action.pageId)
                else -> executeAction(context, action)
            }
        }
    }

    /** Steps media player volume up or down in the specialized overlay. */
    fun onOverlayVolumeStep(direction: Int) {
        val entityId = (_uiState.value.overlaySpec as? WearDashboardOverlaySpec.Volume)?.entityId ?: return
        viewModelScope.launch {
            entityControls.adjustVolume(entityId = entityId, direction = direction)
            refreshOverlayEntity()
        }
    }

    /** Steps climate target temperature up or down in the specialized overlay. */
    fun onOverlayClimateStep(direction: Int) {
        val entityId = (_uiState.value.overlaySpec as? WearDashboardOverlaySpec.Climate)?.entityId ?: return
        viewModelScope.launch {
            entityControls.adjustClimateTemperature(entityId = entityId, delta = direction.toFloat())
            refreshOverlayEntity()
        }
    }

    /** Arms the alarm panel away mode from the specialized overlay. */
    fun onOverlayArmAway() {
        val entityId = (_uiState.value.overlaySpec as? WearDashboardOverlaySpec.Alarm)?.entityId ?: return
        executeAction(
            context = application,
            action = WearDashboardAction.CallService(
                domain = "alarm_control_panel",
                service = "alarm_arm_away",
                data = mapOf("entity_id" to JsonPrimitive(entityId)),
                requiresConfirmation = true,
            ),
        )
    }

    /** Disarms the alarm panel from the specialized overlay. */
    fun onOverlayDisarm() {
        val entityId = (_uiState.value.overlaySpec as? WearDashboardOverlaySpec.Alarm)?.entityId ?: return
        executeAction(
            context = application,
            action = WearDashboardAction.CallService(
                domain = "alarm_control_panel",
                service = "alarm_disarm",
                data = mapOf("entity_id" to JsonPrimitive(entityId)),
                requiresConfirmation = true,
            ),
        )
    }

    /** Executes a pending action after the user confirms it in the dialog. */
    fun onConfirmPendingAction(context: Context) {
        val pending = _uiState.value.pendingConfirmation ?: return
        _uiState.update { it.copy(pendingConfirmation = null) }
        viewModelScope.launch {
            actionExecutor.execute(context, pending, tileId = null)
            refreshOverlayEntity()
        }
    }

    /** Dismisses the pending confirmation dialog without executing the action. */
    fun onDismissConfirmation() {
        _uiState.update { it.copy(pendingConfirmation = null) }
    }

    override fun onCleared() {
        updateCoordinator.stopTracking(dashboardId)
        ongoingActivityManager.stop(dashboardId)
        super.onCleared()
    }

    private suspend fun navigateToPage(pageId: String) {
        val config = _uiState.value.config ?: return
        val overlaySpec = WearDashboardOverlayResolver.fromPageId(pageId)
        if (overlaySpec != null) {
            openSpecializedOverlay(overlaySpec)
            return
        }
        val capabilities = _uiState.value.capabilities
        val state = _uiState.value.resolvedState
        val content = buildComposeContent(
            config = config,
            pageId = pageId,
            state = state,
            capabilities = capabilities,
            overlaySpec = null,
        )
        _uiState.update {
            it.copy(
                pageId = pageId,
                composeContent = content,
                overlaySpec = null,
                overlayEntity = null,
            )
        }
    }

    private suspend fun openOverlay(pageId: String) {
        WearDashboardOverlayResolver.fromPageId(pageId)?.let { spec ->
            openSpecializedOverlay(spec)
            return
        }
        navigateToPage(pageId)
    }

    private suspend fun openSpecializedOverlay(spec: WearDashboardOverlaySpec) {
        val entity = entityControls.getEntity(spec.entityId)
        _uiState.update {
            it.copy(
                pageId = "${spec.entityId}_overlay",
                overlaySpec = spec,
                overlayEntity = entity,
                composeContent = null,
            )
        }
    }

    private suspend fun refreshOverlayEntity() {
        val spec = _uiState.value.overlaySpec ?: return
        val entity = entityControls.getEntity(spec.entityId)
        _uiState.update { it.copy(overlayEntity = entity) }
    }

    private fun executeAction(context: Context, action: WearDashboardAction) {
        if (actionExecutor.requiresConfirmation(action) ||
            (action is WearDashboardAction.CallService && action.requiresConfirmation)
        ) {
            _uiState.update { it.copy(pendingConfirmation = action) }
            return
        }
        viewModelScope.launch {
            actionExecutor.execute(context, action, tileId = null)
        }
    }

    private fun buildComposeContent(
        config: WearDashboardConfig,
        pageId: String?,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
        overlaySpec: WearDashboardOverlaySpec?,
    ): WearDashboardComposeContent? {
        if (overlaySpec != null || pageId == null) return null
        if (WearDashboardOverlayResolver.fromPageId(pageId) != null) return null
        return composeRenderer.renderInteractive(
            config = config,
            pageId = pageId,
            state = state,
            capabilities = capabilities,
            onAction = { action -> onDashboardAction(application, action) },
            onNumericValueChange = { entityId, value, min, max ->
                viewModelScope.launch {
                    entityControls.setNumericEntityValue(
                        entityId = entityId,
                        value = value,
                        min = min,
                        max = max,
                    )
                }
            },
        )
    }

    private fun resolveCapabilities(): WearDashboardCapabilities {
        val configuration = application.resources.configuration
        val screenWidthDp = configuration.screenWidthDp
        val screenHeightDp = configuration.screenHeightDp
        val screenShape = if (screenWidthDp == screenHeightDp) {
            ScreenShape.Round
        } else {
            ScreenShape.Square
        }
        return WearDashboardCapabilities.fromDeviceParameters(
            screenWidthDp = screenWidthDp,
            screenHeightDp = screenHeightDp,
            screenShape = screenShape,
            sdkInt = Build.VERSION.SDK_INT,
        )
    }
}
