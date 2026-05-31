package io.homeassistant.companion.android.common.data.wear.dashboard.fallback

import io.homeassistant.companion.android.common.data.integration.Entity
import io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlKind
import io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlProfiler
import io.homeassistant.companion.android.common.data.wear.dashboard.model.FallbackBehavior
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardBinding
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardComponent
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardComponentFallback
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.JsonPrimitive
import timber.log.Timber

/**
 * Resolves runtime fallback behavior when entities or capabilities are unavailable.
 */
@Singleton
class WearDashboardFallbackResolver @Inject constructor(private val profiler: HaControlProfiler) {

    /**
     * Returns a component adjusted for [entity] availability, or null when hidden.
     */
    fun resolveComponent(
        component: WearDashboardComponent,
        entity: Entity?,
        entityId: String?,
    ): WearDashboardComponent? {
        if (entity == null && entityId != null) {
            return handleMissingEntity(component, entityId)
        }
        if (entity != null && entity.state == "unavailable") {
            return handleUnavailable(component, entity)
        }
        if (entity != null && entityId != null) {
            return downgradeIfNeeded(component, entity)
        }
        return component
    }

    private fun handleMissingEntity(component: WearDashboardComponent, entityId: String): WearDashboardComponent? =
        when (component.fallback?.onError) {
            FallbackBehavior.Hide -> null
            FallbackBehavior.Placeholder, FallbackBehavior.Text, null -> placeholderChip(
                component = component,
                message = component.fallback?.message,
                defaultText = entityId,
            )
        }

    private fun handleUnavailable(component: WearDashboardComponent, entity: Entity): WearDashboardComponent? {
        val friendlyName = entity.attributes["friendly_name"] as? String ?: entity.entityId
        return when (component.fallback?.onError) {
            FallbackBehavior.Hide -> null
            FallbackBehavior.Placeholder, FallbackBehavior.Text, null -> placeholderChip(
                component = component,
                message = component.fallback?.message,
                defaultText = "$friendlyName unavailable",
            )
        }
    }

    private fun downgradeIfNeeded(component: WearDashboardComponent, entity: Entity): WearDashboardComponent {
        val descriptor = profiler.profile(entity)
        if (component is WearDashboardComponent.Slider &&
            descriptor.kind != HaControlKind.NumericSlider &&
            descriptor.numericRange == null
        ) {
            Timber.w("Downgrading slider for entityId=${entity.entityId} to toggle")
            return WearDashboardComponent.ToggleChip(
                id = component.id,
                label = WearDashboardBinding.Constant(JsonPrimitive(descriptor.friendlyName)),
                checked = WearDashboardBinding.EntityState(entity.entityId),
                tapAction = descriptor.preferredTapAction,
            )
        }
        return component
    }

    private fun placeholderChip(
        component: WearDashboardComponent,
        message: WearDashboardBinding?,
        defaultText: String,
    ): WearDashboardComponent = WearDashboardComponent.Chip(
        id = component.id,
        label = message ?: WearDashboardBinding.Constant(JsonPrimitive(defaultText)),
        presentation = component.presentation,
        fallback = component.fallback ?: WearDashboardComponentFallback(onError = FallbackBehavior.Text),
    )
}
