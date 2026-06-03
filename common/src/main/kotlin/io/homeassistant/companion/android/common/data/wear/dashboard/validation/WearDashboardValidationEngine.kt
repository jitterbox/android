package io.homeassistant.companion.android.common.data.wear.dashboard.validation

import io.homeassistant.companion.android.common.data.integration.Entity
import io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlKind
import io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlProfiler
import io.homeassistant.companion.android.common.data.wear.dashboard.mapping.MaterialMappingEngine
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardAction
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardBinding
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardComponent
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardConfig
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardPresentation
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Validates Wear Dashboard configurations structurally and semantically against Home Assistant.
 */
@Singleton
class WearDashboardValidationEngine @Inject constructor(private val profiler: HaControlProfiler) {

    /**
     * Runs structural validation only (no HA connection required).
     */
    fun validateStructural(config: WearDashboardConfig): ValidationResult = validate(config)

    /**
     * Runs structural and semantic validation using known [entities].
     */
    fun validateSemantic(
        config: WearDashboardConfig,
        entities: Map<String, Entity>,
        online: Boolean,
    ): ValidationResult {
        val errors = validate(config).errors.toMutableList()
        val warnings = mutableListOf<ValidationIssue>()

        config.pages.forEach { page ->
            collectEntityRefIssues(page.root, "pages.${page.id}.root", entities, online, errors, warnings)
            countTileInteractiveControls(page.root, WearDashboardSurfaceKind.Tile, errors, "pages.${page.id}.root")
        }

        return ValidationResult(
            errors = errors,
            warnings = warnings,
        )
    }

    private fun collectEntityRefIssues(
        component: WearDashboardComponent,
        path: String,
        entities: Map<String, Entity>,
        online: Boolean,
        errors: MutableList<ValidationError>,
        warnings: MutableList<ValidationIssue>,
    ) {
        collectBindingEntityRef(component.visible, "$path.visible", entities, online, errors, warnings)
        collectBindingEntityRef(component.enabled, "$path.enabled", entities, online, errors, warnings)

        when (component) {
            is WearDashboardComponent.AutoPage -> {
                component.slots.forEach { slot ->
                    validateEntityPresence(slot.entityId, "$path.slots.${slot.id}", entities, online, errors, warnings)
                    entities[slot.entityId]?.let { entity ->
                        validatePresentationCompatibility(
                            slot.presentation,
                            profiler.profile(entity),
                            "$path.slots.${slot.id}.presentation",
                            errors,
                        )
                    }
                }
            }
            is WearDashboardComponent.Slider -> {
                component.entityId?.let { entityId ->
                    validateSliderEntity(entityId, path, entities, online, errors, warnings)
                }
            }
            is WearDashboardComponent.Stepper -> {
                component.entityId?.let { entityId ->
                    validateStepperEntity(entityId, path, entities, online, errors, warnings)
                }
                val hasOverlayAction = component.tapAction is WearDashboardAction.OpenOverlay
                if (component.presentation?.tileIncompatible != true && !hasOverlayAction) {
                    errors += ValidationError(
                        path,
                        "Stepper on tile requires open_overlay tapAction or tileIncompatible presentation",
                    )
                }
            }
            is WearDashboardComponent.Picker -> {
                val hasOverlayAction = component.tapAction is WearDashboardAction.OpenOverlay
                if (component.presentation?.tileIncompatible != true && !hasOverlayAction) {
                    errors += ValidationError(
                        path,
                        "Picker on tile requires open_overlay tapAction or tileIncompatible presentation",
                    )
                }
            }
            is WearDashboardComponent.Row,
            is WearDashboardComponent.Column,
            is WearDashboardComponent.Box,
            -> componentChildren(component).forEachIndexed { index, child ->
                collectEntityRefIssues(child, "$path.children[$index]", entities, online, errors, warnings)
            }
            is WearDashboardComponent.Conditional -> {
                collectEntityRefIssues(component.then, "$path.then", entities, online, errors, warnings)
                component.elseComponent?.let {
                    collectEntityRefIssues(it, "$path.else", entities, online, errors, warnings)
                }
            }
            is WearDashboardComponent.Card -> {
                component.content?.let {
                    collectEntityRefIssues(it, "$path.content", entities, online, errors, warnings)
                }
            }
            is WearDashboardComponent.Expandable -> {
                collectEntityRefIssues(component.header, "$path.header", entities, online, errors, warnings)
                collectEntityRefIssues(component.expanded, "$path.expanded", entities, online, errors, warnings)
            }
            is WearDashboardComponent.SwipeReveal -> {
                collectEntityRefIssues(component.primary, "$path.primary", entities, online, errors, warnings)
            }
            else -> validateComponentBindings(component, path, entities, online, errors, warnings)
        }

        component.holdAction?.let { hold ->
            if (hold is WearDashboardAction.CallService && hold.requiresConfirmation.not()) {
                warnings += ValidationIssue(
                    path = "$path.holdAction",
                    message = "Sensitive hold actions should set requiresConfirmation on app surfaces",
                )
            }
        }
    }

    private fun validateComponentBindings(
        component: WearDashboardComponent,
        path: String,
        entities: Map<String, Entity>,
        online: Boolean,
        errors: MutableList<ValidationError>,
        warnings: MutableList<ValidationIssue>,
    ) {
        bindingsForComponent(component).forEach { (suffix, binding) ->
            collectBindingEntityRef(binding, "$path.$suffix", entities, online, errors, warnings)
        }
    }

    private fun collectBindingEntityRef(
        binding: WearDashboardBinding?,
        path: String,
        entities: Map<String, Entity>,
        online: Boolean,
        errors: MutableList<ValidationError>,
        warnings: MutableList<ValidationIssue>,
    ) {
        when (binding) {
            is WearDashboardBinding.EntityRef -> validateEntityPresence(
                binding.entityId,
                path,
                entities,
                online,
                errors,
                warnings,
            )
            is WearDashboardBinding.EntityState -> validateEntityPresence(
                binding.entityId,
                path,
                entities,
                online,
                errors,
                warnings,
            )
            else -> Unit
        }
    }

    private fun validateEntityPresence(
        entityId: String,
        path: String,
        entities: Map<String, Entity>,
        online: Boolean,
        errors: MutableList<ValidationError>,
        warnings: MutableList<ValidationIssue>,
    ) {
        if (entityId !in entities) {
            val issue = ValidationIssue(path, "Unknown entity '$entityId'")
            if (online) {
                errors += ValidationError(path, issue.message)
            } else {
                warnings += issue
            }
        }
    }

    private fun validatePresentationCompatibility(
        presentation: WearDashboardPresentation?,
        descriptor: io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlDescriptor,
        path: String,
        errors: MutableList<ValidationError>,
    ) {
        if (presentation == null) return
        if (presentation.emphasis != null && descriptor.kind == HaControlKind.StatusReadOnly) return
        if (descriptor.kind == HaControlKind.NumericSlider &&
            descriptor.numericRange == null &&
            presentation.cardVariant != null
        ) {
            errors += ValidationError(path, "Entity does not support slider presentation")
        }
    }

    private fun validateSliderEntity(
        entityId: String,
        path: String,
        entities: Map<String, Entity>,
        online: Boolean,
        errors: MutableList<ValidationError>,
        warnings: MutableList<ValidationIssue>,
    ) {
        validateEntityPresence(entityId, path, entities, online, errors, warnings)
        entities[entityId]?.let { entity ->
            val kind = profiler.profile(entity).kind
            if (kind != HaControlKind.NumericSlider && kind != HaControlKind.NumericStepper) {
                errors += ValidationError(path, "Entity '$entityId' is not compatible with slider")
            }
        }
    }

    private fun validateStepperEntity(
        entityId: String,
        path: String,
        entities: Map<String, Entity>,
        online: Boolean,
        errors: MutableList<ValidationError>,
        warnings: MutableList<ValidationIssue>,
    ) {
        validateEntityPresence(entityId, path, entities, online, errors, warnings)
        entities[entityId]?.let { entity ->
            val kind = profiler.profile(entity).kind
            if (kind != HaControlKind.NumericStepper && kind != HaControlKind.NumericSlider) {
                errors += ValidationError(path, "Entity '$entityId' is not compatible with stepper")
            }
        }
    }

    private fun countTileInteractiveControls(
        component: WearDashboardComponent,
        surface: WearDashboardSurfaceKind,
        errors: MutableList<ValidationError>,
        path: String,
        counter: IntArray = intArrayOf(0),
    ) {
        if (isInteractive(component)) {
            counter[0] += 1
            if (!MaterialMappingEngine.canAddInteractiveControl(surface, counter[0])) {
                errors += ValidationError(path, "Tile surface exceeds maximum interactive controls")
            }
        }
        componentChildren(component).forEachIndexed { index, child ->
            countTileInteractiveControls(child, surface, errors, "$path.children[$index]", counter)
        }
    }

    private fun isInteractive(component: WearDashboardComponent): Boolean = when (component) {
        is WearDashboardComponent.Button,
        is WearDashboardComponent.ToggleChip,
        is WearDashboardComponent.Slider,
        is WearDashboardComponent.Stepper,
        is WearDashboardComponent.EdgeButton,
        -> component.tapAction != null
        is WearDashboardComponent.Chip,
        is WearDashboardComponent.StatusChip,
        -> component.tapAction != null
        else -> false
    }

    private fun componentChildren(component: WearDashboardComponent): List<WearDashboardComponent> = when (component) {
        is WearDashboardComponent.Row -> component.children
        is WearDashboardComponent.Column -> component.children
        is WearDashboardComponent.Box -> component.children
        else -> emptyList()
    }

    private fun bindingsForComponent(component: WearDashboardComponent): List<Pair<String, WearDashboardBinding>> =
        when (component) {
            is WearDashboardComponent.Text -> listOf("text" to component.text)
            is WearDashboardComponent.Icon -> listOf("icon" to component.icon)
            is WearDashboardComponent.Button -> buildList {
                component.text?.let { add("text" to it) }
                component.icon?.let { add("icon" to it) }
            }
            is WearDashboardComponent.StatusChip -> buildList {
                add("state" to component.state)
                component.label?.let { add("label" to it) }
            }
            is WearDashboardComponent.ProgressRing -> listOf("value" to component.value)
            is WearDashboardComponent.Chip -> buildList {
                add("label" to component.label)
                component.icon?.let { add("icon" to it) }
                component.secondaryLabel?.let { add("secondaryLabel" to it) }
            }
            is WearDashboardComponent.ToggleChip -> buildList {
                add("label" to component.label)
                add("checked" to component.checked)
                component.icon?.let { add("icon" to it) }
            }
            is WearDashboardComponent.Slider -> listOf("value" to component.value)
            is WearDashboardComponent.Stepper -> listOf("value" to component.value)
            is WearDashboardComponent.Picker -> listOf("value" to component.value)
            is WearDashboardComponent.PageIndicator -> listOf("selectedPage" to component.selectedPage)
            is WearDashboardComponent.EdgeButton -> buildList {
                add("label" to component.label)
                component.icon?.let { add("icon" to it) }
            }
            else -> emptyList()
        }
}

/** Non-blocking validation issue surfaced as a warning in the phone editor. */
data class ValidationIssue(val path: String, val message: String)
