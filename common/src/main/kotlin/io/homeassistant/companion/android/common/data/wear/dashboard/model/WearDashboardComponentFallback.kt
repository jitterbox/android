package io.homeassistant.companion.android.common.data.wear.dashboard.model

import kotlinx.serialization.Serializable

/** Behavior when a component cannot resolve its bindings or entity capabilities. */
@Serializable
enum class FallbackBehavior {
    Hide,
    Placeholder,
    Text,
}

/**
 * Per-component fallback configuration used when entities are unavailable or incompatible.
 */
@Serializable
data class WearDashboardComponentFallback(
    val onError: FallbackBehavior = FallbackBehavior.Hide,
    val message: WearDashboardBinding? = null,
)
