package io.homeassistant.companion.android.common.data.wear.dashboard.controls

import io.homeassistant.companion.android.common.data.integration.Entity
import io.homeassistant.companion.android.common.data.integration.EntityExt
import io.homeassistant.companion.android.common.data.integration.getCoverPosition
import io.homeassistant.companion.android.common.data.integration.getFanSpeed
import io.homeassistant.companion.android.common.data.integration.getFanSteps
import io.homeassistant.companion.android.common.data.integration.getLightBrightness
import io.homeassistant.companion.android.common.data.integration.getVolumeLevel
import io.homeassistant.companion.android.common.data.integration.getVolumeStep
import io.homeassistant.companion.android.common.data.integration.supportsAlarmControlPanelArmAway
import io.homeassistant.companion.android.common.data.integration.supportsFanSetSpeed
import io.homeassistant.companion.android.common.data.integration.supportsLightBrightness
import io.homeassistant.companion.android.common.data.integration.supportsVolumeSet
import io.homeassistant.companion.android.common.data.wear.dashboard.model.WearDashboardAction
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.JsonPrimitive

private const val DEFAULT_INPUT_NUMBER_MIN = 0f
private const val DEFAULT_INPUT_NUMBER_MAX = 100f
private const val DEFAULT_INPUT_NUMBER_STEP = 1f
private const val STEPPER_MAX_SEGMENTS = 8

/**
 * Maps Home Assistant entities to semantic control descriptors for dashboard composition.
 */
@Singleton
class HaControlProfiler @Inject constructor() {

    /**
     * Profiles [entity] and returns a [HaControlDescriptor].
     */
    fun profile(entity: Entity): HaControlDescriptor {
        val friendlyName = entity.attributes["friendly_name"] as? String ?: entity.entityId
        val icon = (entity.attributes["icon"] as? String) ?: HaDefaultIcons.forDomain(entity.domain)
        val base = HaControlDescriptor(
            entityId = entity.entityId,
            domain = entity.domain,
            kind = HaControlKind.StatusReadOnly,
            friendlyName = friendlyName,
            icon = icon,
            state = entity.state,
        )

        return when (entity.domain) {
            "switch", "input_boolean" -> base.copy(
                kind = HaControlKind.Toggle,
                refreshClass = HaRefreshClass.Realtime,
                preferredTapAction = WearDashboardAction.ToggleEntity(entity.entityId),
            )

            "light" -> profileLight(entity, base)
            "fan" -> profileFan(entity, base)
            "media_player" -> profileMediaPlayer(entity, base)
            "cover" -> profileCover(entity, base)
            "input_number" -> profileInputNumber(entity, base)
            "input_select", "select" -> profileSelect(entity, base)
            "sensor", "binary_sensor" -> base.copy(
                kind = HaControlKind.StatusReadOnly,
                refreshClass = HaRefreshClass.Realtime,
            )

            "button", "input_button", "scene", "script" -> base.copy(
                kind = HaControlKind.Press,
                preferredTapAction = WearDashboardAction.CallService(
                    domain = entity.domain,
                    service = if (entity.domain == "scene") "turn_on" else "press",
                    data = mapOf("entity_id" to JsonPrimitive(entity.entityId)),
                ),
            )

            "lock" -> base.copy(
                kind = HaControlKind.Lock,
                preferredTapAction = WearDashboardAction.ToggleEntity(entity.entityId),
            )

            "alarm_control_panel" -> base.copy(
                kind = HaControlKind.AlarmPanel,
                refreshClass = HaRefreshClass.Realtime,
                fallbackReason = if (!entity.supportsAlarmControlPanelArmAway()) {
                    "Limited alarm panel features"
                } else {
                    null
                },
            )

            "climate", "water_heater" -> base.copy(
                kind = HaControlKind.Climate,
                refreshClass = HaRefreshClass.Interval,
            )

            else -> base.copy(
                kind = if (entity.domain in EntityExt.DOMAINS_TOGGLE) {
                    HaControlKind.Toggle
                } else if (entity.domain in EntityExt.DOMAINS_PRESS) {
                    HaControlKind.Press
                } else {
                    HaControlKind.StatusReadOnly
                },
                preferredTapAction = when {
                    entity.domain in EntityExt.DOMAINS_TOGGLE ->
                        WearDashboardAction.ToggleEntity(entity.entityId)
                    else -> null
                },
            )
        }
    }

    private fun profileLight(entity: Entity, base: HaControlDescriptor): HaControlDescriptor {
        val brightness = entity.getLightBrightness()
        return if (entity.supportsLightBrightness() && brightness != null) {
            base.copy(
                kind = HaControlKind.Toggle,
                secondaryKind = HaControlKind.NumericSlider,
                numericRange = HaNumericRange(
                    current = brightness.value,
                    min = brightness.min,
                    max = brightness.max,
                    step = 1f,
                ),
                preferredTapAction = WearDashboardAction.ToggleEntity(entity.entityId),
            )
        } else {
            base.copy(
                kind = HaControlKind.Toggle,
                preferredTapAction = WearDashboardAction.ToggleEntity(entity.entityId),
            )
        }
    }

    private fun profileFan(entity: Entity, base: HaControlDescriptor): HaControlDescriptor {
        if (!entity.supportsFanSetSpeed()) {
            return base.copy(
                kind = HaControlKind.Toggle,
                preferredTapAction = WearDashboardAction.ToggleEntity(entity.entityId),
            )
        }
        val speed = entity.getFanSpeed() ?: return base.copy(kind = HaControlKind.NumericSlider)
        val steps = entity.getFanSteps()
        val kind = if (steps != null && steps <= STEPPER_MAX_SEGMENTS) {
            HaControlKind.NumericStepper
        } else {
            HaControlKind.NumericSlider
        }
        return base.copy(
            kind = kind,
            numericRange = HaNumericRange(
                current = speed.value,
                min = speed.min,
                max = speed.max,
                step = (100f / (steps?.coerceAtLeast(1) ?: 10)).coerceAtLeast(1f),
            ),
            preferredTapAction = WearDashboardAction.ToggleEntity(entity.entityId),
        )
    }

    private fun profileMediaPlayer(entity: Entity, base: HaControlDescriptor): HaControlDescriptor {
        if (!entity.supportsVolumeSet()) {
            return base.copy(
                kind = HaControlKind.MediaTransport,
                preferredTapAction = WearDashboardAction.ToggleEntity(entity.entityId),
            )
        }
        val volume = entity.getVolumeLevel() ?: return base.copy(kind = HaControlKind.NumericStepper)
        return base.copy(
            kind = HaControlKind.NumericStepper,
            numericRange = HaNumericRange(
                current = volume.value,
                min = volume.min,
                max = volume.max,
                step = entity.getVolumeStep() * 100f,
            ),
            refreshClass = HaRefreshClass.Realtime,
        )
    }

    private fun profileCover(entity: Entity, base: HaControlDescriptor): HaControlDescriptor {
        val position = entity.getCoverPosition()
        return if (position != null) {
            base.copy(
                kind = HaControlKind.NumericSlider,
                numericRange = HaNumericRange(
                    current = position.value,
                    min = position.min,
                    max = position.max,
                    step = 1f,
                ),
                preferredTapAction = WearDashboardAction.ToggleEntity(entity.entityId),
            )
        } else {
            base.copy(
                kind = HaControlKind.Toggle,
                preferredTapAction = WearDashboardAction.ToggleEntity(entity.entityId),
            )
        }
    }

    private fun profileInputNumber(entity: Entity, base: HaControlDescriptor): HaControlDescriptor {
        val min = (entity.attributes["min"] as? Number)?.toFloat() ?: DEFAULT_INPUT_NUMBER_MIN
        val max = (entity.attributes["max"] as? Number)?.toFloat() ?: DEFAULT_INPUT_NUMBER_MAX
        val step = (entity.attributes["step"] as? Number)?.toFloat() ?: DEFAULT_INPUT_NUMBER_STEP
        val current = entity.state.toFloatOrNull() ?: min
        val segments = ((max - min) / step).toInt().coerceAtLeast(1)
        val kind = if (segments <= STEPPER_MAX_SEGMENTS) {
            HaControlKind.NumericStepper
        } else {
            HaControlKind.NumericSlider
        }
        return base.copy(
            kind = kind,
            numericRange = HaNumericRange(
                current = current,
                min = min,
                max = max,
                step = step,
            ),
        )
    }

    private fun profileSelect(entity: Entity, base: HaControlDescriptor): HaControlDescriptor {
        @Suppress("UNCHECKED_CAST")
        val options = (entity.attributes["options"] as? List<String>).orEmpty()
        return base.copy(
            kind = HaControlKind.EnumPicker,
            options = options,
            refreshClass = HaRefreshClass.Realtime,
        )
    }
}
