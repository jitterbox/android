package io.homeassistant.companion.android.common.data.wear.dashboard.mapping

import io.homeassistant.companion.android.common.data.wear.dashboard.controls.HaControlKind
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardComponent
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardSurfaceKind
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MaterialMappingEngineTest {

    @Test
    fun `Given toggle on tile when mapped then uses icon button plan`() {
        val component = WearDashboardComponent.Button(
            id = "light",
            icon = constantBinding("mdi:lightbulb"),
        )

        val plan = MaterialMappingEngine.mapControl(
            descriptorKind = HaControlKind.Toggle,
            component = component,
            surface = WearDashboardSurfaceKind.Tile,
        )

        assertEquals(MaterialComponentType.IconButton, plan.componentType)
    }

    @Test
    fun `Given stepper on tile when mapped then requires overlay`() {
        val component = WearDashboardComponent.Stepper(
            id = "volume",
            value = constantBinding("50"),
        )

        val plan = MaterialMappingEngine.mapControl(
            descriptorKind = HaControlKind.NumericStepper,
            component = component,
            surface = WearDashboardSurfaceKind.Tile,
        )

        assertTrue(plan.requiresOverlay)
        assertTrue(plan.presentation.tileIncompatible)
    }

    private fun constantBinding(value: String) = io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardBinding.Constant(
        JsonPrimitive(value),
    )
}
