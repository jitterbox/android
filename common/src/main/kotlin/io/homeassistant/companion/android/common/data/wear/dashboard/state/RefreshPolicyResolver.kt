package io.homeassistant.companion.android.common.data.wear.dashboard.state

import io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlDescriptor
import io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaRefreshClass
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardBinding
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardBindingRefresh
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardRefreshPolicy
import kotlin.time.Duration.Companion.seconds

private const val HOT_NUMERIC_COALESCE_MS = 250L
private const val DEFAULT_ENTITY_COALESCE_MS = 500L
private const val SLOW_SENSOR_INTERVAL_SECONDS = 60

/**
 * Resolves effective refresh behavior for dashboard bindings and control descriptors.
 */
object RefreshPolicyResolver {

    /**
     * Returns coalesce interval in milliseconds for tile updates driven by [descriptor].
     */
    fun coalesceMillis(descriptor: HaControlDescriptor): Long = when (descriptor.refreshClass) {
        HaRefreshClass.Realtime -> when (descriptor.kind) {
            io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlKind.NumericSlider,
            io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlKind.NumericStepper,
            -> HOT_NUMERIC_COALESCE_MS
            else -> DEFAULT_ENTITY_COALESCE_MS
        }
        HaRefreshClass.TemplateStream -> DEFAULT_ENTITY_COALESCE_MS
        HaRefreshClass.Interval -> SLOW_SENSOR_INTERVAL_SECONDS.seconds.inWholeMilliseconds
        HaRefreshClass.Static -> Long.MAX_VALUE
    }

    /**
     * Computes the effective refresh policy for a binding override layered on [dashboardPolicy].
     */
    fun effectivePolicy(
        dashboardPolicy: WearDashboardRefreshPolicy,
        bindingRefresh: WearDashboardBindingRefresh?,
        descriptor: HaControlDescriptor?,
    ): WearDashboardRefreshPolicy {
        bindingRefresh?.intervalSeconds?.let { seconds ->
            return WearDashboardRefreshPolicy.Interval(seconds = seconds.coerceAtLeast(1))
        }
        descriptor?.let { profile ->
            return when (profile.refreshClass) {
                HaRefreshClass.Realtime, HaRefreshClass.TemplateStream -> dashboardPolicy
                HaRefreshClass.Interval -> WearDashboardRefreshPolicy.Interval(
                    seconds = SLOW_SENSOR_INTERVAL_SECONDS,
                )
                HaRefreshClass.Static -> WearDashboardRefreshPolicy.Manual
            }
        }
        return dashboardPolicy
    }

    /**
     * Extracts refresh override from [binding] when present.
     */
    fun refreshOverride(binding: WearDashboardBinding): WearDashboardBindingRefresh? = when (binding) {
        is WearDashboardBinding.Template -> binding.refresh
        is WearDashboardBinding.EntityRef -> binding.refresh
        else -> null
    }
}
