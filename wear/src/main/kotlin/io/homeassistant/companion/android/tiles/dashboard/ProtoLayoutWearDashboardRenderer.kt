package io.homeassistant.companion.android.tiles.dashboard

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.DimensionBuilders
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.material.ChipColors
import androidx.wear.protolayout.material.Colors
import androidx.wear.protolayout.material.CompactChip
import androidx.wear.protolayout.material3.ColorScheme
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.types.argb
import io.homeassistant.companion.android.R
import io.homeassistant.companion.android.common.R as commonR
import io.homeassistant.companion.android.common.data.wear.dashboard.WearDashboardRenderer
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardAction
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardBinding
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardCapabilities
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardComponent
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardConfig
import io.homeassistant.companion.android.common.data.wear.dashboard.state.WearDashboardResolvedState
import javax.inject.Inject
import javax.inject.Singleton

private const val DEFAULT_TEXT_SIZE_SP = 14f
private const val BUTTON_SIZE_DP = 48f
private const val ICON_SIZE_DP = 24f
private const val SPACING_DP = 4f
private const val PROGRESS_RING_THICKNESS_DP = 4f
private const val PROGRESS_RING_COLOR = 0xFF03DAC5.toInt()
private const val PROGRESS_RING_BACKGROUND_COLOR = 0x33FFFFFF.toInt()
private const val TILE_BACKGROUND_COLOR = 0xFF000000.toInt()

/**
 * Renders Wear Dashboard components into ProtoLayout [LayoutElement] trees for tiles.
 */
@Singleton
class ProtoLayoutWearDashboardRenderer @Inject constructor(
    private val stateResolver: WearDashboardTileStateResolver,
    private val actionSerializer: WearDashboardActionSerializer,
    private val dynamicExpressionRenderer: WearDashboardDynamicExpressionRenderer,
) : WearDashboardRenderer<LayoutElement> {

    /** Icon resource IDs referenced by the latest render pass. */
    val iconResourceIds: MutableSet<String> = linkedSetOf()

    /** Device parameters from the active tile request. */
    var deviceParameters: DeviceParameters? = null

    private var dashboardId: String? = null

    override fun render(
        config: WearDashboardConfig,
        pageId: String,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
    ): LayoutElement {
        actionSerializer.clear()
        iconResourceIds.clear()
        dynamicExpressionRenderer.beginRenderPass(capabilities.maxDynamicExpressions)
        dashboardId = config.id

        val page = config.pages.firstOrNull { it.id == pageId }
            ?: config.pages.firstOrNull()

        if (page == null) {
            return emptyStateText("Missing page")
        }

        val context = applicationContext ?: return emptyStateText("Missing context")
        val deviceParams = deviceParameters ?: return emptyStateText("Missing device parameters")

        val content = renderComponent(
            context = context,
            deviceParams = deviceParams,
            component = page.root,
            state = state,
            capabilities = capabilities,
            depth = 0,
        ) ?: emptyStateText("Unsupported layout")

        return wrapInPrimaryLayout(context, deviceParams, content)
    }

    private var applicationContext: Context? = null

    /**
     * Renders a dashboard page using Android [context] and [deviceParams].
     */
    fun renderWithContext(
        context: Context,
        deviceParams: DeviceParameters,
        config: WearDashboardConfig,
        pageId: String,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
    ): LayoutElement {
        applicationContext = context.applicationContext
        deviceParameters = deviceParams
        return render(config, pageId, state, capabilities)
    }

    private fun renderComponent(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
        depth: Int,
    ): LayoutElement? {
        if (!WearDashboardLayoutRules.canDescend(depth, capabilities.maxComponentTreeDepth)) {
            return null
        }

        component.visible?.let { visibleBinding ->
            val visibleValue = stateResolver.resolveString(visibleBinding, state)
            if (!WearDashboardLayoutRules.isVisible(visibleValue)) {
                return null
            }
        }

        val enabled = isComponentEnabled(component, state)

        return when (component) {
            is WearDashboardComponent.Text -> renderText(component, state)
            is WearDashboardComponent.Icon -> renderIcon(component, state)
            is WearDashboardComponent.Button -> renderButton(
                context,
                deviceParams,
                component,
                state,
                enabled = enabled,
            )
            is WearDashboardComponent.StatusChip -> renderStatusChip(
                context,
                deviceParams,
                component,
                state,
                enabled = enabled,
            )
            is WearDashboardComponent.ProgressRing -> renderProgressRing(component, state, capabilities)
            is WearDashboardComponent.Row -> renderRow(context, deviceParams, component, state, capabilities, depth)
            is WearDashboardComponent.Column -> renderColumn(
                context,
                deviceParams,
                component,
                state,
                capabilities,
                depth,
            )
            is WearDashboardComponent.Box -> renderBox(context, deviceParams, component, state, capabilities, depth)
            is WearDashboardComponent.Conditional -> renderConditional(
                context,
                deviceParams,
                component,
                state,
                capabilities,
                depth,
            )
            is WearDashboardComponent.Card -> renderCard(
                context,
                deviceParams,
                component,
                state,
                capabilities,
                depth,
            )
            is WearDashboardComponent.Chip -> renderChip(
                context,
                deviceParams,
                component,
                state,
                enabled = enabled,
            )
            is WearDashboardComponent.ToggleChip -> renderToggleChip(
                context,
                deviceParams,
                component,
                state,
                enabled = enabled,
            )
            is WearDashboardComponent.Slider -> renderSlider(component, state, capabilities)
            is WearDashboardComponent.Stepper -> renderStepper(component, state)
            is WearDashboardComponent.Picker -> renderPicker(
                context,
                deviceParams,
                component,
                state,
                enabled = enabled,
            )
            is WearDashboardComponent.PageIndicator -> renderPageIndicator(component, state)
            is WearDashboardComponent.EdgeButton -> renderEdgeButton(
                context,
                deviceParams,
                component,
                state,
                enabled = enabled,
            )
            is WearDashboardComponent.Expandable -> renderExpandable(
                context,
                deviceParams,
                component,
                state,
                capabilities,
                depth,
            )
            is WearDashboardComponent.SwipeReveal -> renderSwipeReveal(
                context,
                deviceParams,
                component,
                state,
                capabilities,
                depth,
            )
            is WearDashboardComponent.AutoPage -> renderAutoPage(
                context,
                deviceParams,
                component,
                state,
                capabilities,
                depth,
            )
        }?.let { element ->
            applyComponentActions(context, element, component, enabled)
        }
    }

    private fun isComponentEnabled(component: WearDashboardComponent, state: WearDashboardResolvedState): Boolean {
        val binding = component.enabled ?: return true
        return WearDashboardLayoutRules.isEnabled(stateResolver.resolveString(binding, state))
    }

    private fun renderText(component: WearDashboardComponent.Text, state: WearDashboardResolvedState): LayoutElement {
        val text = stateResolver.resolveString(component.text, state)
        return LayoutElementBuilders.Text.Builder()
            .setText(text)
            .setMaxLines(4)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(DimensionBuilders.sp(DEFAULT_TEXT_SIZE_SP))
                    .build(),
            )
            .build()
    }

    private fun renderIcon(component: WearDashboardComponent.Icon, state: WearDashboardResolvedState): LayoutElement {
        val iconName = stateResolver.resolveString(component.icon, state)
        val resourceId = iconResourceId(component.id, iconName)
        iconResourceIds.add(resourceId)
        return LayoutElementBuilders.Image.Builder()
            .setResourceId(resourceId)
            .setWidth(DimensionBuilders.dp(ICON_SIZE_DP))
            .setHeight(DimensionBuilders.dp(ICON_SIZE_DP))
            .build()
    }

    private fun renderButton(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.Button,
        state: WearDashboardResolvedState,
        enabled: Boolean,
    ): LayoutElement {
        val label = component.text?.let { stateResolver.resolveString(it, state) }.orEmpty()
        val iconName = component.icon?.let { stateResolver.resolveString(it, state) }
        val tapAction = component.tapAction?.takeIf { enabled }
        val clickable = tapAction?.let { action ->
            buildClickable(context, action, component.id)
        }

        if (label.isNotBlank() && clickable != null) {
            return CompactChip.Builder(
                context,
                label,
                clickable,
                deviceParams,
            )
                .setChipColors(ChipColors.primaryChipColors(materialColors(context)))
                .build()
        }

        if (iconName != null && clickable != null) {
            val resourceId = iconResourceId(component.id, iconName)
            iconResourceIds.add(resourceId)
            return LayoutElementBuilders.Box.Builder()
                .setWidth(DimensionBuilders.dp(BUTTON_SIZE_DP))
                .setHeight(DimensionBuilders.dp(BUTTON_SIZE_DP))
                .setModifiers(
                    clickableModifiers(
                        context = context,
                        action = component.tapAction,
                        componentId = component.id,
                        enabled = enabled,
                    ),
                )
                .addContent(
                    LayoutElementBuilders.Image.Builder()
                        .setResourceId(resourceId)
                        .setWidth(DimensionBuilders.dp(ICON_SIZE_DP))
                        .setHeight(DimensionBuilders.dp(ICON_SIZE_DP))
                        .build(),
                )
                .build()
        }

        if (clickable != null) {
            return CompactChip.Builder(
                context,
                label.ifEmpty { " " },
                clickable,
                deviceParams,
            )
                .setChipColors(ChipColors.primaryChipColors(materialColors(context)))
                .build()
        }

        return LayoutElementBuilders.Text.Builder()
            .setText(label.ifEmpty { iconName.orEmpty() })
            .setMaxLines(2)
            .build()
    }

    private fun renderStatusChip(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.StatusChip,
        state: WearDashboardResolvedState,
        enabled: Boolean,
    ): LayoutElement {
        val stateText = stateResolver.resolveString(component.state, state)
        val labelText = component.label?.let { stateResolver.resolveString(it, state) }
        val chipText = listOfNotNull(labelText?.takeIf { it.isNotBlank() }, stateText)
            .joinToString(": ")

        val tapAction = component.tapAction?.takeIf { enabled }
        val clickable = tapAction?.let { action ->
            buildClickable(context, action, component.id)
        }

        if (clickable != null) {
            return CompactChip.Builder(
                context,
                chipText.ifEmpty { " " },
                clickable,
                deviceParams,
            )
                .setChipColors(ChipColors.primaryChipColors(materialColors(context)))
                .build()
        }

        return LayoutElementBuilders.Text.Builder()
            .setText(chipText)
            .setMaxLines(2)
            .build()
    }

    private fun renderProgressRing(
        component: WearDashboardComponent.ProgressRing,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
    ): LayoutElement {
        val progress = progressFraction(component.value, component.min, component.max, state)
        val backgroundArc = buildStaticProgressArc(
            sweepDegrees = 360f,
            color = PROGRESS_RING_BACKGROUND_COLOR,
        )

        if (capabilities.supportsDynamicExpressions) {
            dynamicExpressionRenderer.renderProgressRing(progress)?.let { progressArc ->
                return LayoutElementBuilders.Box.Builder()
                    .addContent(backgroundArc)
                    .addContent(progressArc)
                    .build()
            }
        }

        val progressArc = buildStaticProgressArc(
            sweepDegrees = progress * 360f,
            color = PROGRESS_RING_COLOR,
        )
        return LayoutElementBuilders.Box.Builder()
            .addContent(backgroundArc)
            .addContent(progressArc)
            .build()
    }

    private fun buildStaticProgressArc(sweepDegrees: Float, color: Int): LayoutElement =
        LayoutElementBuilders.Arc.Builder()
            .addContent(
                LayoutElementBuilders.ArcLine.Builder()
                    .setLength(DimensionBuilders.DegreesProp.Builder(sweepDegrees).build())
                    .setThickness(DimensionBuilders.DpProp.Builder(PROGRESS_RING_THICKNESS_DP).build())
                    .setColor(ColorBuilders.argb(color))
                    .build(),
            )
            .build()

    private fun progressFraction(
        value: WearDashboardBinding,
        min: Int,
        max: Int,
        state: WearDashboardResolvedState,
    ): Float {
        val rawValue = stateResolver.resolveString(value, state)
        val numericValue = stateResolver.parseInt(rawValue, min)
        val range = (max - min).coerceAtLeast(1)
        return ((numericValue - min).toFloat() / range).coerceIn(0f, 1f)
    }

    private fun renderRow(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.Row,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
        depth: Int,
    ): LayoutElement {
        val children = renderChildComponents(
            context,
            deviceParams,
            WearDashboardLayoutRules.limitChildren(component.children, capabilities.maxChildrenPerContainer),
            state,
            capabilities,
            depth + 1,
        )
        return LayoutElementBuilders.Row.Builder().apply {
            children.forEachIndexed { index, child ->
                if (index > 0) {
                    addContent(
                        LayoutElementBuilders.Spacer.Builder()
                            .setWidth(DimensionBuilders.dp(SPACING_DP))
                            .build(),
                    )
                }
                addContent(child)
            }
        }.build()
    }

    private fun renderColumn(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.Column,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
        depth: Int,
    ): LayoutElement {
        val limitedChildren = WearDashboardLayoutRules.limitChildren(
            component.children,
            capabilities.maxChildrenPerContainer,
        )
        val arcOverlays = mutableListOf<LayoutElement>()
        val regularElements = mutableListOf<LayoutElement>()

        limitedChildren.forEach { child ->
            when (child) {
                is WearDashboardComponent.Slider -> {
                    arcOverlays.add(renderSlider(child, state, capabilities))
                    regularElements.add(renderSliderVolumeLabel(child, state))
                }
                is WearDashboardComponent.ProgressRing -> {
                    arcOverlays.add(renderProgressRing(child, state, capabilities))
                }
                else -> {
                    renderComponent(context, deviceParams, child, state, capabilities, depth + 1)
                        ?.let { regularElements.add(it) }
                }
            }
        }

        return when {
            arcOverlays.isEmpty() -> buildVerticalStack(regularElements)
            regularElements.isEmpty() -> LayoutElementBuilders.Box.Builder().apply {
                arcOverlays.forEach { addContent(it) }
            }.build()
            else -> LayoutElementBuilders.Box.Builder()
                .addContent(buildVerticalStack(regularElements))
                .apply { arcOverlays.forEach { addContent(it) } }
                .build()
        }
    }

    private fun buildVerticalStack(elements: List<LayoutElement>): LayoutElement =
        LayoutElementBuilders.Column.Builder().apply {
            elements.forEachIndexed { index, child ->
                if (index > 0) {
                    addContent(
                        LayoutElementBuilders.Spacer.Builder()
                            .setHeight(DimensionBuilders.dp(SPACING_DP))
                            .build(),
                    )
                }
                addContent(child)
            }
        }.build()

    private fun renderBox(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.Box,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
        depth: Int,
    ): LayoutElement {
        val children = renderChildComponents(
            context,
            deviceParams,
            WearDashboardLayoutRules.limitChildren(component.children, capabilities.maxChildrenPerContainer),
            state,
            capabilities,
            depth + 1,
        )
        return LayoutElementBuilders.Box.Builder().apply {
            children.forEach { addContent(it) }
        }.build()
    }

    private fun renderConditional(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.Conditional,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
        depth: Int,
    ): LayoutElement? {
        val conditionValue = stateResolver.resolveString(component.condition, state)
        val branch = if (stateResolver.isTruthy(conditionValue)) {
            component.then
        } else {
            component.elseComponent
        }
        return branch?.let {
            renderComponent(context, deviceParams, it, state, capabilities, depth + 1)
        }
    }

    private fun renderChildComponents(
        context: Context,
        deviceParams: DeviceParameters,
        children: List<WearDashboardComponent>,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
        depth: Int,
    ): List<LayoutElement> = children.mapNotNull { child ->
        renderComponent(context, deviceParams, child, state, capabilities, depth)
    }

    private fun renderChip(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.Chip,
        state: WearDashboardResolvedState,
        enabled: Boolean,
    ): LayoutElement = renderCompactChipFromLabel(
        context = context,
        deviceParams = deviceParams,
        label = stateResolver.resolveString(component.label, state),
        tapAction = component.tapAction,
        componentId = component.id,
        enabled = enabled,
    )

    private fun renderToggleChip(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.ToggleChip,
        state: WearDashboardResolvedState,
        enabled: Boolean,
    ): LayoutElement {
        val label = stateResolver.resolveString(component.label, state)
        val checked = stateResolver.isTruthy(stateResolver.resolveString(component.checked, state))
        val chipText = if (checked) "$label: on" else "$label: off"
        return renderCompactChipFromLabel(
            context = context,
            deviceParams = deviceParams,
            label = chipText,
            tapAction = component.tapAction,
            componentId = component.id,
            enabled = enabled,
        )
    }

    private fun renderSlider(
        component: WearDashboardComponent.Slider,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
    ): LayoutElement = renderProgressRing(
        component = WearDashboardComponent.ProgressRing(
            id = component.id,
            value = component.value,
            min = component.min,
            max = component.max,
        ),
        state = state,
        capabilities = capabilities,
    )

    private fun renderSliderVolumeLabel(
        component: WearDashboardComponent.Slider,
        state: WearDashboardResolvedState,
    ): LayoutElement {
        val rawValue = stateResolver.resolveString(component.value, state)
        val label = if (rawValue.isBlank()) "—" else "$rawValue%"
        return LayoutElementBuilders.Text.Builder()
            .setText(label)
            .setMaxLines(1)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(DimensionBuilders.sp(DEFAULT_TEXT_SIZE_SP))
                    .build(),
            )
            .build()
    }

    private fun renderStepper(
        component: WearDashboardComponent.Stepper,
        state: WearDashboardResolvedState,
    ): LayoutElement {
        val rawValue = stateResolver.resolveString(component.value, state)
        val numericValue = stateResolver.parseInt(rawValue, component.min)
        return LayoutElementBuilders.Text.Builder()
            .setText("$numericValue")
            .setMaxLines(1)
            .build()
    }

    private fun renderPicker(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.Picker,
        state: WearDashboardResolvedState,
        enabled: Boolean,
    ): LayoutElement {
        val valueText = stateResolver.resolveString(component.value, state)
        return renderCompactChipFromLabel(
            context = context,
            deviceParams = deviceParams,
            label = valueText,
            tapAction = component.tapAction,
            componentId = component.id,
            enabled = enabled,
        )
    }

    private fun renderPageIndicator(
        component: WearDashboardComponent.PageIndicator,
        state: WearDashboardResolvedState,
    ): LayoutElement {
        val selected = stateResolver.parseInt(
            stateResolver.resolveString(component.selectedPage, state),
            default = 0,
        )
        val pageText = "${selected.coerceIn(0, component.pageCount - 1) + 1}/${component.pageCount}"
        return LayoutElementBuilders.Text.Builder()
            .setText(pageText)
            .setMaxLines(1)
            .build()
    }

    private fun renderEdgeButton(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.EdgeButton,
        state: WearDashboardResolvedState,
        enabled: Boolean,
    ): LayoutElement = renderButton(
        context = context,
        deviceParams = deviceParams,
        component = WearDashboardComponent.Button(
            id = component.id,
            text = component.label,
            icon = component.icon,
            tapAction = component.tapAction,
            holdAction = component.holdAction,
        ),
        state = state,
        enabled = enabled,
    )

    private fun renderCard(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.Card,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
        depth: Int,
    ): LayoutElement {
        val children = buildList {
            component.title?.let { titleBinding ->
                add(renderText(WearDashboardComponent.Text(text = titleBinding), state))
            }
            component.content?.let { content ->
                renderComponent(context, deviceParams, content, state, capabilities, depth + 1)
                    ?.let { add(it) }
            }
        }
        return LayoutElementBuilders.Column.Builder().apply {
            children.forEachIndexed { index, child ->
                if (index > 0) {
                    addContent(
                        LayoutElementBuilders.Spacer.Builder()
                            .setHeight(DimensionBuilders.dp(SPACING_DP))
                            .build(),
                    )
                }
                addContent(child)
            }
        }.build()
    }

    private fun renderExpandable(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.Expandable,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
        depth: Int,
    ): LayoutElement? = renderComponent(
        context,
        deviceParams,
        component.header,
        state,
        capabilities,
        depth + 1,
    )

    private fun renderSwipeReveal(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.SwipeReveal,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
        depth: Int,
    ): LayoutElement? = renderComponent(
        context,
        deviceParams,
        component.primary,
        state,
        capabilities,
        depth + 1,
    )

    private fun renderAutoPage(
        context: Context,
        deviceParams: DeviceParameters,
        component: WearDashboardComponent.AutoPage,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
        depth: Int,
    ): LayoutElement {
        val chips = WearDashboardLayoutRules
            .limitChildren(component.slots, capabilities.maxChildrenPerContainer)
            .mapNotNull { slot ->
                val label = stateResolver.resolveString(
                    WearDashboardBinding.EntityState(entityId = slot.entityId),
                    state,
                )
                if (label.isBlank()) return@mapNotNull null
                renderCompactChipFromLabel(
                    context = context,
                    deviceParams = deviceParams,
                    label = label,
                    tapAction = null,
                    componentId = slot.id,
                    enabled = true,
                )
            }
        return LayoutElementBuilders.Column.Builder().apply {
            chips.forEachIndexed { index, chip ->
                if (index > 0) {
                    addContent(
                        LayoutElementBuilders.Spacer.Builder()
                            .setHeight(DimensionBuilders.dp(SPACING_DP))
                            .build(),
                    )
                }
                addContent(chip)
            }
        }.build()
    }

    private fun renderCompactChipFromLabel(
        context: Context,
        deviceParams: DeviceParameters,
        label: String,
        tapAction: WearDashboardAction?,
        componentId: String?,
        enabled: Boolean,
    ): LayoutElement {
        val clickable = tapAction?.takeIf { enabled }?.let { action ->
            buildClickable(context, action, componentId)
        }
        if (clickable != null) {
            return CompactChip.Builder(
                context,
                label.ifEmpty { " " },
                clickable,
                deviceParams,
            )
                .setChipColors(ChipColors.primaryChipColors(materialColors(context)))
                .build()
        }
        return LayoutElementBuilders.Text.Builder()
            .setText(label)
            .setMaxLines(2)
            .build()
    }

    private fun wrapInPrimaryLayout(
        context: Context,
        deviceParams: DeviceParameters,
        content: LayoutElement,
    ): LayoutElement {
        val tileColorScheme = ColorScheme(
            background = TILE_BACKGROUND_COLOR.argb,
            onBackground = 0xFFFFFFFF.toInt().argb,
        )
        return materialScope(
            context = context,
            deviceConfiguration = deviceParams,
            allowDynamicTheme = false,
            defaultColorScheme = tileColorScheme,
        ) {
            primaryLayout(
                mainSlot = { content },
            )
        }
    }

    private fun applyComponentActions(
        context: Context,
        element: LayoutElement,
        component: WearDashboardComponent,
        enabled: Boolean,
    ): LayoutElement {
        if (!enabled || component is WearDashboardComponent.Button) {
            return element
        }
        val tapAction = component.tapAction ?: return element
        return LayoutElementBuilders.Box.Builder()
            .addContent(element)
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setClickable(buildClickable(context, tapAction, component.id))
                    .build(),
            )
            .build()
    }

    private fun buildClickable(
        context: Context,
        action: WearDashboardAction,
        componentId: String?,
    ): ModifiersBuilders.Clickable {
        val configDashboardId = dashboardId
        val launchAction = configDashboardId?.let { dashboardIdValue ->
            WearDashboardTileLaunchActions.launchActionFor(
                packageName = context.packageName,
                configDashboardId = dashboardIdValue,
                action = action,
            )
        }
        val clickableBuilder = ModifiersBuilders.Clickable.Builder()
        if (launchAction != null) {
            clickableBuilder
                .setId(componentId ?: "wear_dashboard_launch")
                .setOnClick(launchAction)
        } else {
            clickableBuilder
                .setId(actionSerializer.registerAction(action, componentId))
                .setOnClick(ActionBuilders.LoadAction.Builder().build())
        }
        return clickableBuilder.build()
    }

    private fun clickableModifiers(
        context: Context,
        action: WearDashboardAction?,
        componentId: String?,
        enabled: Boolean = true,
    ): ModifiersBuilders.Modifiers {
        if (action == null || !enabled) {
            return ModifiersBuilders.Modifiers.Builder().build()
        }
        return ModifiersBuilders.Modifiers.Builder()
            .setClickable(buildClickable(context, action, componentId))
            .build()
    }

    private fun iconResourceId(componentId: String?, iconName: String): String =
        "icon:${componentId.orEmpty()}:$iconName"

    private fun materialColors(context: Context): Colors = Colors(
        ContextCompat.getColor(context, commonR.color.colorPrimary),
        ContextCompat.getColor(context, commonR.color.colorOnPrimary),
        ContextCompat.getColor(context, R.color.colorOverlay),
        ContextCompat.getColor(context, android.R.color.white),
    )

    private fun emptyStateText(message: String): LayoutElement = LayoutElementBuilders.Text.Builder()
        .setText(message)
        .setMaxLines(3)
        .build()
}
