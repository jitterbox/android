package io.homeassistant.companion.android.common.data.wear.dashboard.mapping

import io.homeassistant.companion.android.common.data.integration.Entity
import io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlDescriptor
import io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlKind
import io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlProfiler
import io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaRefreshClass
import io.homeassistant.companion.android.common.data.wear.dashboard.model.AutoPageSlot
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardAction
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardAppSurface
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardBinding
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardComponent
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardConfig
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardPage
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardRefreshPolicy
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaces
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardTileSurface
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.JsonPrimitive

/**
 * Builds Wear Dashboard configs from entity selections using profiling and Material mapping.
 */
@Singleton
class WearDashboardAutoComposer @Inject constructor(private val profiler: HaControlProfiler) {

    /**
     * Composes a dashboard from [slots] and optional [title].
     */
    fun compose(
        id: String,
        title: String,
        slots: List<AutoPageSlot>,
        entities: Map<String, Entity>,
    ): WearDashboardConfig {
        val components = slots.mapNotNull { slot ->
            entities[slot.entityId]?.let { entity ->
                componentForSlot(slot = slot, entity = entity)
            }
        }
        val pageId = "main"
        return WearDashboardConfig(
            id = id,
            title = title,
            pages = listOf(
                WearDashboardPage(
                    id = pageId,
                    title = title,
                    root = WearDashboardComponent.Column(
                        id = "root",
                        children = components,
                    ),
                ),
            ),
            surfaces = WearDashboardSurfaces(
                tile = WearDashboardTileSurface(page = pageId),
                app = WearDashboardAppSurface(startPage = pageId),
            ),
            refreshPolicy = WearDashboardRefreshPolicy.OnEnter,
        )
    }

    /**
     * Expands an [AutoPage] component into concrete child components.
     */
    fun expandAutoPage(
        autoPage: WearDashboardComponent.AutoPage,
        entities: Map<String, Entity>,
        surface: WearDashboardSurfaceKind,
    ): List<WearDashboardComponent> = autoPage.slots.mapNotNull { slot ->
        entities[slot.entityId]?.let { entity ->
            componentForSlot(slot = slot, entity = entity, surface = surface)
        }
    }

    private fun componentForSlot(
        slot: AutoPageSlot,
        entity: Entity,
        surface: WearDashboardSurfaceKind = WearDashboardSurfaceKind.App,
    ): WearDashboardComponent {
        val descriptor = profiler.profile(entity)
        val baseComponent = buildComponent(descriptor, slot, surface)
        val plan = MaterialMappingEngine.mapControl(
            descriptorKind = descriptor.kind,
            component = baseComponent,
            surface = surface,
            presentationOverride = slot.presentation,
        )
        return plan.component.copyPresentation(plan.presentation)
    }

    private fun buildComponent(
        descriptor: HaControlDescriptor,
        slot: AutoPageSlot,
        surface: WearDashboardSurfaceKind,
    ): WearDashboardComponent {
        val entityBinding = WearDashboardBinding.EntityState(entityId = descriptor.entityId)
        val labelBinding = WearDashboardBinding.Constant(JsonPrimitive(descriptor.friendlyName))
        val iconBinding = WearDashboardBinding.Constant(JsonPrimitive(descriptor.icon))
        val id = slot.id

        return when (descriptor.kind) {
            HaControlKind.Toggle -> WearDashboardComponent.ToggleChip(
                id = id,
                label = labelBinding,
                checked = entityBinding,
                icon = iconBinding,
                tapAction = descriptor.preferredTapAction,
            )

            HaControlKind.Press -> WearDashboardComponent.Button(
                id = id,
                text = labelBinding,
                icon = iconBinding,
                tapAction = descriptor.preferredTapAction,
            )

            HaControlKind.NumericSlider -> {
                val range = descriptor.numericRange
                WearDashboardComponent.Slider(
                    id = id,
                    value = entityBinding,
                    min = range?.min?.toInt() ?: 0,
                    max = range?.max?.toInt() ?: 100,
                    step = range?.step?.toInt()?.coerceAtLeast(1) ?: 1,
                    entityId = descriptor.entityId,
                    tapAction = overlayActionIfNeeded(descriptor, surface),
                )
            }

            HaControlKind.NumericStepper -> {
                val range = descriptor.numericRange
                WearDashboardComponent.Stepper(
                    id = id,
                    value = entityBinding,
                    min = range?.min?.toInt() ?: 0,
                    max = range?.max?.toInt() ?: 100,
                    step = range?.step?.toInt()?.coerceAtLeast(1) ?: 1,
                    entityId = descriptor.entityId,
                    tapAction = overlayActionIfNeeded(descriptor, surface),
                )
            }

            HaControlKind.EnumPicker -> WearDashboardComponent.Picker(
                id = id,
                value = entityBinding,
                options = descriptor.options.map { option ->
                    io.homeassistant.companion.android.common.data.wear.dashboard.model.PickerOption(
                        value = option,
                        label = WearDashboardBinding.Constant(JsonPrimitive(option)),
                    )
                },
                entityId = descriptor.entityId,
                tapAction = overlayActionIfNeeded(descriptor, surface),
            )

            HaControlKind.Lock, HaControlKind.AlarmPanel -> WearDashboardComponent.StatusChip(
                id = id,
                state = entityBinding,
                label = labelBinding,
                tapAction = descriptor.preferredTapAction,
            )

            HaControlKind.Climate -> WearDashboardComponent.Card(
                id = id,
                title = labelBinding,
                content = WearDashboardComponent.Text(
                    id = "${id}_state",
                    text = entityBinding,
                ),
            )

            HaControlKind.ProgressPercent -> WearDashboardComponent.ProgressRing(
                id = id,
                value = entityBinding,
            )

            HaControlKind.MediaTransport, HaControlKind.StatusReadOnly -> WearDashboardComponent.Chip(
                id = id,
                label = labelBinding,
                icon = iconBinding,
                secondaryLabel = entityBinding,
            )
        }
    }

    private fun overlayActionIfNeeded(
        descriptor: HaControlDescriptor,
        surface: WearDashboardSurfaceKind,
    ): WearDashboardAction? {
        if (surface != WearDashboardSurfaceKind.Tile) return null
        return when (descriptor.kind) {
            HaControlKind.NumericStepper, HaControlKind.EnumPicker, HaControlKind.NumericSlider ->
                WearDashboardAction.OpenOverlay(
                    pageId = "${descriptor.entityId}_overlay",
                    dashboardId = null,
                )
            else -> null
        }
    }

    private fun WearDashboardComponent.copyPresentation(
        presentation: io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardPresentation,
    ): WearDashboardComponent = when (this) {
        is WearDashboardComponent.Text -> copy(presentation = presentation)
        is WearDashboardComponent.Icon -> copy(presentation = presentation)
        is WearDashboardComponent.Button -> copy(presentation = presentation)
        is WearDashboardComponent.StatusChip -> copy(presentation = presentation)
        is WearDashboardComponent.ProgressRing -> copy(presentation = presentation)
        is WearDashboardComponent.Row -> copy(presentation = presentation)
        is WearDashboardComponent.Column -> copy(presentation = presentation)
        is WearDashboardComponent.Box -> copy(presentation = presentation)
        is WearDashboardComponent.Conditional -> copy(presentation = presentation)
        is WearDashboardComponent.Card -> copy(presentation = presentation)
        is WearDashboardComponent.Chip -> copy(presentation = presentation)
        is WearDashboardComponent.ToggleChip -> copy(presentation = presentation)
        is WearDashboardComponent.Slider -> copy(presentation = presentation)
        is WearDashboardComponent.Stepper -> copy(presentation = presentation)
        is WearDashboardComponent.Picker -> copy(presentation = presentation)
        is WearDashboardComponent.PageIndicator -> copy(presentation = presentation)
        is WearDashboardComponent.EdgeButton -> copy(presentation = presentation)
        is WearDashboardComponent.Expandable -> copy(presentation = presentation)
        is WearDashboardComponent.SwipeReveal -> copy(presentation = presentation)
        is WearDashboardComponent.AutoPage -> copy(presentation = presentation)
    }
}

private fun HaControlDescriptor.refreshPolicy(): WearDashboardRefreshPolicy = when (refreshClass) {
    HaRefreshClass.Realtime, HaRefreshClass.TemplateStream -> WearDashboardRefreshPolicy.OnEnter
    HaRefreshClass.Interval -> WearDashboardRefreshPolicy.Interval(seconds = 30)
    HaRefreshClass.Static -> WearDashboardRefreshPolicy.Manual
}
