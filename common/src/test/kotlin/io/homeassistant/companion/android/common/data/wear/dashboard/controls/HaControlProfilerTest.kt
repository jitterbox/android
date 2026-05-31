package io.homeassistant.companion.android.common.data.wear.dashboard.controls

import io.homeassistant.companion.android.common.data.integration.Entity
import io.homeassistant.companion.android.common.data.integration.EntityExt
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class HaControlProfilerTest {

    private val profiler = HaControlProfiler()

    @Test
    fun `Given switch entity when profiled then returns toggle kind`() {
        val entity = entity(
            entityId = "switch.kitchen",
            state = "on",
            attributes = mapOf("friendly_name" to "Kitchen"),
        )

        val descriptor = profiler.profile(entity)

        assertEquals(HaControlKind.Toggle, descriptor.kind)
        assertEquals("Kitchen", descriptor.friendlyName)
    }

    @Test
    fun `Given fan with percentage when profiled then returns numeric slider`() {
        val entity = entity(
            entityId = "fan.bedroom",
            state = "on",
            attributes = mapOf(
                "friendly_name" to "Bedroom fan",
                "supported_features" to EntityExt.FAN_SUPPORT_SET_SPEED,
                "percentage" to 50,
                "percentage_step" to 10.0,
            ),
        )

        val descriptor = profiler.profile(entity)

        assertEquals(HaControlKind.NumericSlider, descriptor.kind)
        assertNotNull(descriptor.numericRange)
        assertEquals(50f, descriptor.numericRange?.current)
    }

    @Test
    fun `Given media player with volume when profiled then returns numeric stepper`() {
        val entity = entity(
            entityId = "media_player.speaker",
            state = "playing",
            attributes = mapOf(
                "friendly_name" to "Speaker",
                "supported_features" to EntityExt.MEDIA_PLAYER_SUPPORT_VOLUME_SET,
                "volume_level" to 0.5,
            ),
        )

        val descriptor = profiler.profile(entity)

        assertEquals(HaControlKind.NumericStepper, descriptor.kind)
        assertEquals(50f, descriptor.numericRange?.current)
    }

    @Test
    fun `Given input select when profiled then returns enum picker`() {
        val entity = entity(
            entityId = "input_select.mode",
            state = "Eco",
            attributes = mapOf(
                "friendly_name" to "Mode",
                "options" to listOf("Eco", "Comfort", "Away"),
            ),
        )

        val descriptor = profiler.profile(entity)

        assertEquals(HaControlKind.EnumPicker, descriptor.kind)
        assertEquals(listOf("Eco", "Comfort", "Away"), descriptor.options)
    }

    private fun entity(
        entityId: String,
        state: String,
        attributes: Map<String, Any?>,
    ): Entity = Entity(
        entityId = entityId,
        state = state,
        attributes = attributes,
        lastChanged = LocalDateTime.now(),
        lastUpdated = LocalDateTime.now(),
    )
}
