package io.homeassistant.companion.android.common.data.wear.dashboard.mapping

import io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlKind
import io.homeassistant.companion.android.common.data.wear.dashboard.model.ButtonVariant
import io.homeassistant.companion.android.common.data.wear.dashboard.model.CardVariant
import io.homeassistant.companion.android.common.data.wear.dashboard.model.ChipVariant
import io.homeassistant.companion.android.common.data.wear.dashboard.model.PresentationEmphasis
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardComponent
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardPresentation

/**
 * Material component type selected by [MaterialMappingEngine].
 */
enum class MaterialComponentType {
    Text,
    Icon,
    Button,
    IconButton,
    SwitchButton,
    Chip,
    ToggleChip,
    StatusChip,
    Card,
    Slider,
    Stepper,
    Picker,
    ProgressRing,
    EdgeButton,
    PageIndicator,
    Expandable,
    SwipeReveal,
}

/**
 * Planned Material component produced from HA control semantics.
 */
data class MaterialComponentPlan(
    val componentType: MaterialComponentType,
    val component: WearDashboardComponent,
    val presentation: WearDashboardPresentation,
    val requiresOverlay: Boolean = false,
)

/**
 * Maps HA control kinds and surfaces to Material component plans.
 */
object MaterialMappingEngine {

    private const val TILE_MAX_INTERACTIVE = 4

    /**
     * Maps [descriptorKind] to a [MaterialComponentPlan] for [surface].
     */
    fun mapControl(
        descriptorKind: HaControlKind,
        component: WearDashboardComponent,
        surface: io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind,
        presentationOverride: WearDashboardPresentation? = null,
    ): MaterialComponentPlan {
        val tileIncompatible = descriptorKind in TILE_INCOMPATIBLE_KINDS
        val presentation = presentationOverride ?: defaultPresentation(descriptorKind, surface)
            .copy(
                tileIncompatible =
                tileIncompatible &&
                    surface ==
                    io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind.Tile,
            )

        val componentType = when (descriptorKind) {
            HaControlKind.Toggle -> when (surface) {
                io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind.Tile ->
                    MaterialComponentType.IconButton
                else -> MaterialComponentType.SwitchButton
            }
            HaControlKind.Press -> MaterialComponentType.Button
            HaControlKind.NumericSlider -> when (surface) {
                io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind.Tile ->
                    MaterialComponentType.ProgressRing
                else -> MaterialComponentType.Slider
            }
            HaControlKind.NumericStepper -> MaterialComponentType.Stepper
            HaControlKind.EnumPicker -> MaterialComponentType.Picker
            HaControlKind.StatusReadOnly, HaControlKind.ProgressPercent -> MaterialComponentType.Chip
            HaControlKind.Lock, HaControlKind.AlarmPanel -> MaterialComponentType.StatusChip
            HaControlKind.Climate -> MaterialComponentType.Card
            HaControlKind.MediaTransport -> MaterialComponentType.Button
        }

        return MaterialComponentPlan(
            componentType = componentType,
            component = component,
            presentation = presentation,
            requiresOverlay = tileIncompatible &&
                surface ==
                io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind.Tile,
        )
    }

    /**
     * Returns whether [surface] can host another interactive control.
     */
    fun canAddInteractiveControl(
        surface: io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind,
        currentCount: Int,
    ): Boolean = when (surface) {
        io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind.Tile ->
            currentCount <= TILE_MAX_INTERACTIVE
        else -> true
    }

    private fun defaultPresentation(
        kind: HaControlKind,
        surface: io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind,
    ): WearDashboardPresentation = when (kind) {
        HaControlKind.Toggle -> WearDashboardPresentation(
            emphasis = PresentationEmphasis.Primary,
            chipVariant = if (surface ==
                io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind.Tile
            ) {
                ChipVariant.Compact
            } else {
                ChipVariant.ToggleSwitch
            },
            buttonVariant = ButtonVariant.Icon,
        )
        HaControlKind.Press -> WearDashboardPresentation(
            emphasis = PresentationEmphasis.Primary,
            buttonVariant = ButtonVariant.Filled,
        )
        HaControlKind.NumericSlider, HaControlKind.NumericStepper -> WearDashboardPresentation(
            emphasis = PresentationEmphasis.Secondary,
            cardVariant = CardVariant.Data,
        )
        HaControlKind.EnumPicker -> WearDashboardPresentation(
            emphasis = PresentationEmphasis.Secondary,
            chipVariant = ChipVariant.Standard,
            tileIncompatible =
            surface ==
                io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind.Tile,
        )
        HaControlKind.StatusReadOnly -> WearDashboardPresentation(
            emphasis = PresentationEmphasis.Tertiary,
            chipVariant = ChipVariant.Compact,
            cardVariant = CardVariant.Data,
        )
        HaControlKind.Lock, HaControlKind.AlarmPanel -> WearDashboardPresentation(
            emphasis = PresentationEmphasis.Primary,
            chipVariant = ChipVariant.Standard,
        )
        HaControlKind.Climate -> WearDashboardPresentation(
            cardVariant = CardVariant.Title,
        )
        HaControlKind.MediaTransport, HaControlKind.ProgressPercent -> WearDashboardPresentation(
            emphasis = PresentationEmphasis.Secondary,
            buttonVariant = ButtonVariant.Icon,
        )
    }

    private val TILE_INCOMPATIBLE_KINDS = setOf(
        HaControlKind.NumericStepper,
        HaControlKind.EnumPicker,
    )
}
