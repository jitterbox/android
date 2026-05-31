package io.homeassistant.companion.android.common.data.wear.dashboard.controls

import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardAction

/**
 * Numeric range metadata for slider and stepper controls.
 */
data class HaNumericRange(val current: Float, val min: Float, val max: Float, val step: Float)

/**
 * Semantic description of how a Home Assistant entity should be controlled on Wear.
 */
data class HaControlDescriptor(
    val entityId: String,
    val domain: String,
    val kind: HaControlKind,
    val friendlyName: String,
    val icon: String,
    val state: String,
    val numericRange: HaNumericRange? = null,
    val options: List<String> = emptyList(),
    val secondaryKind: HaControlKind? = null,
    val refreshClass: HaRefreshClass = HaRefreshClass.Realtime,
    val preferredTapAction: WearDashboardAction? = null,
    val fallbackReason: String? = null,
)
