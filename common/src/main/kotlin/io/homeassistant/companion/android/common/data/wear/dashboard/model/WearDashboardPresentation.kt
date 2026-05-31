package io.homeassistant.companion.android.common.data.wear.dashboard.model

import kotlinx.serialization.Serializable

/** Visual emphasis applied to a dashboard component. */
@Serializable
enum class PresentationEmphasis {
    Primary,
    Secondary,
    Tertiary,
    IconOnly,
}

/** Material chip variant override for mapped components. */
@Serializable
enum class ChipVariant {
    Standard,
    Compact,
    Avatar,
    Image,
    ToggleSwitch,
    ToggleRadio,
    ToggleCheckbox,
}

/** Material button variant override for mapped components. */
@Serializable
enum class ButtonVariant {
    Filled,
    Tonal,
    Outlined,
    Icon,
    Avatar,
    Text,
    Edge,
}

/** Material card variant override for mapped components. */
@Serializable
enum class CardVariant {
    Title,
    App,
    Data,
    GraphicData,
}

/**
 * Optional presentation overrides for a component, typically applied after entity profiling.
 */
@Serializable
data class WearDashboardPresentation(
    val emphasis: PresentationEmphasis? = null,
    val chipVariant: ChipVariant? = null,
    val buttonVariant: ButtonVariant? = null,
    val cardVariant: CardVariant? = null,
    /** When true, the component should open the full app or an overlay on tile surfaces. */
    val tileIncompatible: Boolean = false,
)
