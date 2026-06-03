package io.homeassistant.companion.android.dashboard

import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardPage

private const val OVERLAY_SUFFIX = "_overlay"

/**
 * Specialized full-screen overlay kinds derived from dashboard page identifiers.
 */
sealed interface WearDashboardOverlaySpec {
    val entityId: String

    /** Horologist-style media volume stepper for [entityId]. */
    data class Volume(override val entityId: String) : WearDashboardOverlaySpec

    /** Climate or water heater temperature control for [entityId]. */
    data class Climate(override val entityId: String) : WearDashboardOverlaySpec

    /** Alarm panel arm and disarm actions for [entityId]. */
    data class Alarm(override val entityId: String) : WearDashboardOverlaySpec
}

/**
 * Maps overlay page ids and page content to specialized overlay specs.
 */
object WearDashboardOverlayResolver {

    /**
     * Returns an overlay spec for [pageId], or null when the page should render declarative JSON.
     */
    fun fromPageId(pageId: String): WearDashboardOverlaySpec? {
        if (!pageId.endsWith(OVERLAY_SUFFIX)) return null
        val entityId = pageId.removeSuffix(OVERLAY_SUFFIX)
        if (!isValidEntityId(entityId)) return null
        return fromEntityId(entityId)
    }

    /**
     * Returns an overlay spec inferred from [page] content when the page id is not conclusive.
     */
    fun fromPage(page: WearDashboardPage): WearDashboardOverlaySpec? {
        fromPageId(page.id)?.let { return it }
        return null
    }

    private fun fromEntityId(entityId: String): WearDashboardOverlaySpec? = when (entityId.substringBefore('.')) {
        "media_player" -> WearDashboardOverlaySpec.Volume(entityId)
        "climate", "water_heater" -> WearDashboardOverlaySpec.Climate(entityId)
        "alarm_control_panel" -> WearDashboardOverlaySpec.Alarm(entityId)
        else -> null
    }

    private fun isValidEntityId(entityId: String): Boolean =
        entityId.contains('.') && entityId.substringBefore('.').isNotBlank()
}
