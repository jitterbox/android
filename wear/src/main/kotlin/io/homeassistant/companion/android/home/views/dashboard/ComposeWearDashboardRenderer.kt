package io.homeassistant.companion.android.home.views.dashboard

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Slider
import androidx.wear.compose.material3.Stepper
import androidx.wear.compose.material3.SwipeToReveal
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import com.mikepenz.iconics.compose.Image
import io.homeassistant.companion.android.common.data.wear.dashboard.WearDashboardRenderer
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardAction
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardBinding
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardCapabilities
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardComponent
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardConfig
import io.homeassistant.companion.android.common.data.wear.dashboard.state.WearDashboardResolvedState
import io.homeassistant.companion.android.tiles.dashboard.WearDashboardLayoutRules
import io.homeassistant.companion.android.tiles.dashboard.WearDashboardTileStateResolver
import io.homeassistant.companion.android.util.getIcon
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Root composable tree produced by [ComposeWearDashboardRenderer.render].
 */
data class WearDashboardComposeContent(val content: @Composable () -> Unit)

/**
 * Renders Wear Dashboard components into a Jetpack Compose tree for the full-screen app.
 */
@Singleton
class ComposeWearDashboardRenderer @Inject constructor(private val stateResolver: WearDashboardTileStateResolver) :
    WearDashboardRenderer<WearDashboardComposeContent> {

    override fun render(
        config: WearDashboardConfig,
        pageId: String,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
    ): WearDashboardComposeContent {
        val page = config.pages.firstOrNull { it.id == pageId } ?: config.pages.firstOrNull()
        return WearDashboardComposeContent {
            if (page == null) {
                Text("Missing page")
            } else {
                RenderScope(
                    stateResolver = stateResolver,
                    state = state,
                    capabilities = capabilities,
                    onAction = {},
                    onNumericValueChange = { _, _, _, _ -> },
                ).RenderComponent(component = page.root, depth = 0)
            }
        }
    }

    /**
     * Renders [config] with an [onAction] callback wired to interactive components.
     */
    fun renderInteractive(
        config: WearDashboardConfig,
        pageId: String,
        state: WearDashboardResolvedState,
        capabilities: WearDashboardCapabilities,
        onAction: (WearDashboardAction) -> Unit,
        onNumericValueChange: (entityId: String, value: Float, min: Int, max: Int) -> Unit = { _, _, _, _ -> },
    ): WearDashboardComposeContent {
        val page = config.pages.firstOrNull { it.id == pageId } ?: config.pages.firstOrNull()
        return WearDashboardComposeContent {
            if (page == null) {
                Text("Missing page")
            } else {
                RenderScope(
                    stateResolver = stateResolver,
                    state = state,
                    capabilities = capabilities,
                    onAction = onAction,
                    onNumericValueChange = onNumericValueChange,
                ).RenderComponent(component = page.root, depth = 0)
            }
        }
    }

    private class RenderScope(
        private val stateResolver: WearDashboardTileStateResolver,
        private val state: WearDashboardResolvedState,
        private val capabilities: WearDashboardCapabilities,
        private val onAction: (WearDashboardAction) -> Unit,
        private val onNumericValueChange: (entityId: String, value: Float, min: Int, max: Int) -> Unit,
    ) {
        @Composable
        fun RenderComponent(component: WearDashboardComponent, depth: Int) {
            if (!WearDashboardLayoutRules.canDescend(depth, capabilities.maxComponentTreeDepth)) return

            component.visible?.let { visibleBinding ->
                if (!WearDashboardLayoutRules.isVisible(stateResolver.resolveString(visibleBinding, state))) {
                    return
                }
            }

            val enabled = isComponentEnabled(component)

            when (component) {
                is WearDashboardComponent.Text -> {
                    Text(stateResolver.resolveString(component.text, state))
                }
                is WearDashboardComponent.Icon -> {
                    DashboardIcon(stateResolver.resolveString(component.icon, state))
                }
                is WearDashboardComponent.Button -> {
                    val label = component.text?.let { stateResolver.resolveString(it, state) }.orEmpty()
                    val iconName = component.icon?.let { stateResolver.resolveString(it, state) }
                    val tapHandler = actionHandler(component.tapAction, enabled)
                    val holdHandler = holdHandler(component.holdAction, enabled)
                    if (iconName != null && label.isBlank()) {
                        FilledIconButton(
                            onClick = tapHandler,
                            enabled = enabled,
                            modifier = holdModifier(onClick = tapHandler, onLongClick = holdHandler),
                        ) {
                            DashboardIcon(iconName)
                        }
                    } else {
                        Button(
                            onClick = tapHandler,
                            enabled = enabled,
                            modifier = holdModifier(onClick = tapHandler, onLongClick = holdHandler),
                            label = { Text(label.ifEmpty { iconName.orEmpty() }) },
                        )
                    }
                }
                is WearDashboardComponent.StatusChip -> {
                    val stateText = stateResolver.resolveString(component.state, state)
                    val labelText = component.label?.let { stateResolver.resolveString(it, state) }
                    val chipText = listOfNotNull(labelText?.takeIf { it.isNotBlank() }, stateText)
                        .joinToString(": ")
                    Button(
                        onClick = actionHandler(component.tapAction, enabled),
                        enabled = enabled,
                        label = { Text(chipText) },
                    )
                }
                is WearDashboardComponent.ProgressRing -> {
                    val rawValue = stateResolver.resolveString(component.value, state)
                    val numericValue = stateResolver.parseInt(rawValue, component.min)
                    val range = (component.max - component.min).coerceAtLeast(1)
                    val progress = ((numericValue - component.min).toFloat() / range).coerceIn(0f, 1f)
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(progress = { progress })
                    }
                }
                is WearDashboardComponent.Row -> {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        renderChildren(component.children, depth)
                    }
                }
                is WearDashboardComponent.Column -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        renderChildren(component.children, depth)
                    }
                }
                is WearDashboardComponent.Box -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        renderChildren(component.children, depth)
                    }
                }
                is WearDashboardComponent.Conditional -> {
                    val conditionValue = stateResolver.resolveString(component.condition, state)
                    val branch = if (stateResolver.isTruthy(conditionValue)) {
                        component.then
                    } else {
                        component.elseComponent
                    }
                    branch?.let { RenderComponent(it, depth + 1) }
                }
                is WearDashboardComponent.Card -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        component.title?.let { titleBinding ->
                            Text(
                                stateResolver.resolveString(titleBinding, state),
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                        component.content?.let { RenderComponent(it, depth + 1) }
                    }
                }
                is WearDashboardComponent.Chip -> {
                    val label = stateResolver.resolveString(component.label, state)
                    Button(
                        onClick = actionHandler(component.tapAction, enabled),
                        enabled = enabled,
                        label = { Text(label) },
                    )
                }
                is WearDashboardComponent.ToggleChip -> {
                    val label = stateResolver.resolveString(component.label, state)
                    val checked = stateResolver.isTruthy(
                        stateResolver.resolveString(component.checked, state),
                    )
                    val holdHandler = holdHandler(component.holdAction, enabled)
                    SwitchButton(
                        checked = checked,
                        onCheckedChange = { if (enabled) component.tapAction?.let(onAction) },
                        label = { Text(label) },
                        enabled = enabled,
                        modifier = holdModifier(onLongClick = holdHandler),
                    )
                }
                is WearDashboardComponent.Slider -> {
                    val rawValue = stateResolver.resolveString(component.value, state)
                    val numericValue = stateResolver.parseInt(rawValue, component.min)
                    val range = (component.max - component.min).coerceAtLeast(1)
                    val sliderValue = ((numericValue - component.min).toFloat() / range).coerceIn(0f, 1f)
                    val steps = (range / component.step.coerceAtLeast(1)).coerceAtLeast(0)
                    Slider(
                        value = sliderValue,
                        onValueChange = { fraction ->
                            if (!enabled) return@Slider
                            val entityId = component.entityId ?: return@Slider
                            val value = component.min + fraction * range
                            onNumericValueChange(entityId, value, component.min, component.max)
                        },
                        steps = steps,
                        enabled = enabled,
                    )
                }
                is WearDashboardComponent.Stepper -> {
                    val rawValue = stateResolver.resolveString(component.value, state)
                    val numericValue = stateResolver.parseInt(rawValue, component.min)
                    val stepCount = ((component.max - component.min) / component.step).coerceAtLeast(1)
                    Stepper(
                        value = numericValue.toFloat(),
                        onValueChange = { newValue ->
                            if (!enabled) return@Stepper
                            val entityId = component.entityId ?: return@Stepper
                            onNumericValueChange(
                                entityId,
                                newValue.coerceIn(component.min.toFloat(), component.max.toFloat()),
                                component.min,
                                component.max,
                            )
                        },
                        steps = stepCount,
                        enabled = enabled,
                        decreaseIcon = { Text("-") },
                        increaseIcon = { Text("+") },
                    ) {
                        Text(numericValue.toString())
                    }
                }
                is WearDashboardComponent.Picker -> {
                    val valueText = stateResolver.resolveString(component.value, state)
                    Button(
                        onClick = actionHandler(component.tapAction, enabled),
                        enabled = enabled,
                        label = { Text(valueText) },
                    )
                }
                is WearDashboardComponent.PageIndicator -> {
                    val selected = stateResolver.parseInt(
                        stateResolver.resolveString(component.selectedPage, state),
                        default = 0,
                    )
                    val pageText =
                        "${selected.coerceIn(0, component.pageCount - 1) + 1}/${component.pageCount}"
                    Text(pageText)
                }
                is WearDashboardComponent.EdgeButton -> {
                    val label = stateResolver.resolveString(component.label, state)
                    Button(
                        onClick = actionHandler(component.tapAction, enabled),
                        enabled = enabled,
                        label = { Text(label) },
                    )
                }
                is WearDashboardComponent.Expandable -> {
                    var expanded by remember(component.id) { mutableStateOf(false) }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.combinedClickable(
                                onClick = { expanded = !expanded },
                                onLongClick = holdHandler(component.holdAction, enabled),
                            ),
                        ) {
                            RenderComponent(component.header, depth + 1)
                        }
                        if (expanded) {
                            RenderComponent(component.expanded, depth + 1)
                        }
                    }
                }
                is WearDashboardComponent.SwipeReveal -> {
                    if (capabilities.supportsSwipeToReveal) {
                        val revealLabel = component.revealedLabel
                            ?.let { stateResolver.resolveString(it, state) }
                            .orEmpty()
                        val revealHandler = { dispatchAction(component.revealAction, enabled) }
                        SwipeToReveal(
                            primaryAction = {
                                PrimaryActionButton(
                                    onClick = revealHandler,
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = revealLabel,
                                        )
                                    },
                                    text = { Text(revealLabel.ifEmpty { "Action" }) },
                                )
                            },
                            onSwipePrimaryAction = revealHandler,
                        ) {
                            RenderComponent(component.primary, depth + 1)
                        }
                    } else {
                        RenderComponent(component.primary, depth + 1)
                    }
                }
                is WearDashboardComponent.AutoPage -> {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        WearDashboardLayoutRules
                            .limitChildren(component.slots, capabilities.maxChildrenPerContainer)
                            .forEach { slot ->
                                val label = stateResolver.resolveString(
                                    WearDashboardBinding.EntityState(entityId = slot.entityId),
                                    state,
                                )
                                if (label.isNotBlank()) {
                                    Button(
                                        onClick = {},
                                        enabled = enabled,
                                        label = { Text(label) },
                                    )
                                }
                            }
                    }
                }
            }
        }

        @Composable
        private fun renderChildren(children: List<WearDashboardComponent>, depth: Int) {
            WearDashboardLayoutRules
                .limitChildren(children, capabilities.maxChildrenPerContainer)
                .forEach { child ->
                    RenderComponent(child, depth + 1)
                }
        }

        private fun isComponentEnabled(component: WearDashboardComponent): Boolean {
            val binding = component.enabled ?: return true
            return WearDashboardLayoutRules.isEnabled(stateResolver.resolveString(binding, state))
        }

        private fun actionHandler(action: WearDashboardAction?, enabled: Boolean): () -> Unit = {
            if (enabled) {
                action?.let(onAction)
            }
        }

        private fun holdHandler(action: WearDashboardAction?, enabled: Boolean): (() -> Unit)? =
            if (enabled && action != null) {
                { onAction(action) }
            } else {
                null
            }

        private fun holdModifier(onClick: (() -> Unit)? = null, onLongClick: (() -> Unit)?): Modifier =
            if (onLongClick != null) {
                Modifier.combinedClickable(
                    onClick = onClick ?: {},
                    onLongClick = onLongClick,
                )
            } else {
                Modifier
            }

        private fun dispatchAction(action: WearDashboardAction, enabled: Boolean) {
            if (enabled) {
                onAction(action)
            }
        }
    }
}

@Composable
private fun DashboardIcon(iconName: String) {
    val context = LocalContext.current
    Image(
        asset = getIcon(iconName, "sensor", context),
        modifier = Modifier.size(24.dp),
        colorFilter = ColorFilter.tint(Color.White),
    )
}
