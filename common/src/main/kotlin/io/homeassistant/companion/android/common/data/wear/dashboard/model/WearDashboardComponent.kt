package io.homeassistant.companion.android.common.data.wear.dashboard.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Semantic dashboard component tree node independent of any Android UI framework.
 */
@Serializable
sealed interface WearDashboardComponent {
    val id: String?
    val visible: WearDashboardBinding?
    val enabled: WearDashboardBinding?
    val presentation: WearDashboardPresentation?
    val fallback: WearDashboardComponentFallback?
    val tapAction: WearDashboardAction?
    val holdAction: WearDashboardAction?

    /** Static or dynamically bound text content. */
    @Serializable
    @SerialName("text")
    data class Text(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val text: WearDashboardBinding,
    ) : WearDashboardComponent

    /** An icon resolved from a binding, typically an MDI icon name. */
    @Serializable
    @SerialName("icon")
    data class Icon(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val icon: WearDashboardBinding,
    ) : WearDashboardComponent

    /** A tappable control with optional icon and label bindings. */
    @Serializable
    @SerialName("button")
    data class Button(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val text: WearDashboardBinding? = null,
        val icon: WearDashboardBinding? = null,
    ) : WearDashboardComponent

    /** A compact status indicator for entity states such as doors, locks, or batteries. */
    @Serializable
    @SerialName("status_chip")
    data class StatusChip(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val state: WearDashboardBinding,
        val label: WearDashboardBinding? = null,
    ) : WearDashboardComponent

    /** A circular progress indicator bound to a numeric value. */
    @Serializable
    @SerialName("progress_ring")
    data class ProgressRing(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val value: WearDashboardBinding,
        val min: Int = 0,
        val max: Int = 100,
    ) : WearDashboardComponent

    /** Horizontally arranges a limited number of child components. */
    @Serializable
    @SerialName("row")
    data class Row(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val children: List<WearDashboardComponent> = emptyList(),
    ) : WearDashboardComponent

    /** Vertically arranges a limited number of child components. */
    @Serializable
    @SerialName("column")
    data class Column(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val children: List<WearDashboardComponent> = emptyList(),
    ) : WearDashboardComponent

    /** Overlays child components, useful for progress rings with centered text. */
    @Serializable
    @SerialName("box")
    data class Box(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val children: List<WearDashboardComponent> = emptyList(),
    ) : WearDashboardComponent

    /** Renders one branch based on binding truthiness. */
    @Serializable
    @SerialName("conditional")
    data class Conditional(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val condition: WearDashboardBinding,
        val then: WearDashboardComponent,
        @SerialName("else")
        val elseComponent: WearDashboardComponent? = null,
    ) : WearDashboardComponent

    /** Material card container with optional title and content bindings. */
    @Serializable
    @SerialName("card")
    data class Card(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val title: WearDashboardBinding? = null,
        val content: WearDashboardComponent? = null,
    ) : WearDashboardComponent

    /** Compact chip for status or short actions. */
    @Serializable
    @SerialName("chip")
    data class Chip(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val label: WearDashboardBinding,
        val icon: WearDashboardBinding? = null,
        val secondaryLabel: WearDashboardBinding? = null,
    ) : WearDashboardComponent

    /** Toggle chip bound to an entity or explicit checked binding. */
    @Serializable
    @SerialName("toggle_chip")
    data class ToggleChip(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val label: WearDashboardBinding,
        val checked: WearDashboardBinding,
        val icon: WearDashboardBinding? = null,
    ) : WearDashboardComponent

    /** Numeric slider for brightness, fan speed, cover position, and similar controls. */
    @Serializable
    @SerialName("slider")
    data class Slider(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val value: WearDashboardBinding,
        val min: Int = 0,
        val max: Int = 100,
        val step: Int = 1,
        val entityId: String? = null,
    ) : WearDashboardComponent

    /** Stepper for discrete numeric adjustments such as volume. */
    @Serializable
    @SerialName("stepper")
    data class Stepper(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val value: WearDashboardBinding,
        val min: Int = 0,
        val max: Int = 100,
        val step: Int = 1,
        val entityId: String? = null,
    ) : WearDashboardComponent

    /** Option picker, typically rendered as an overlay on tile surfaces. */
    @Serializable
    @SerialName("picker")
    data class Picker(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val value: WearDashboardBinding,
        val options: List<PickerOption> = emptyList(),
        val entityId: String? = null,
    ) : WearDashboardComponent

    /** Horizontal page indicator for multi-page dashboards. */
    @Serializable
    @SerialName("page_indicator")
    data class PageIndicator(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val pageCount: Int,
        val selectedPage: WearDashboardBinding,
    ) : WearDashboardComponent

    /** Edge-aligned primary action button for full-screen surfaces. */
    @Serializable
    @SerialName("edge_button")
    data class EdgeButton(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val label: WearDashboardBinding,
        val icon: WearDashboardBinding? = null,
    ) : WearDashboardComponent

    /** Expandable list item with header and expanded content. */
    @Serializable
    @SerialName("expandable")
    data class Expandable(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val header: WearDashboardComponent,
        val expanded: WearDashboardComponent,
    ) : WearDashboardComponent

    /** Swipe-to-reveal container with primary content and secondary action. */
    @Serializable
    @SerialName("swipe_reveal")
    data class SwipeReveal(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val primary: WearDashboardComponent,
        val revealAction: WearDashboardAction,
        val revealedLabel: WearDashboardBinding? = null,
    ) : WearDashboardComponent

    /** Wizard-generated page composed from entity slots and auto-mapped controls. */
    @Serializable
    @SerialName("auto_page")
    data class AutoPage(
        override val id: String? = null,
        override val visible: WearDashboardBinding? = null,
        override val enabled: WearDashboardBinding? = null,
        override val presentation: WearDashboardPresentation? = null,
        override val fallback: WearDashboardComponentFallback? = null,
        override val tapAction: WearDashboardAction? = null,
        override val holdAction: WearDashboardAction? = null,
        val slots: List<AutoPageSlot> = emptyList(),
    ) : WearDashboardComponent
}

/** A selectable option for [WearDashboardComponent.Picker]. */
@Serializable
data class PickerOption(val value: String, val label: WearDashboardBinding)

/** Entity slot used by [WearDashboardComponent.AutoPage] and the phone wizard. */
@Serializable
data class AutoPageSlot(val id: String, val entityId: String, val presentation: WearDashboardPresentation? = null)
