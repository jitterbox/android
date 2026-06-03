package io.homeassistant.companion.android.dashboard

import io.homeassistant.companion.android.common.data.integration.Entity
import io.homeassistant.companion.android.common.data.integration.getVolumeLevel
import io.homeassistant.companion.android.common.data.integration.getVolumeStep
import io.homeassistant.companion.android.common.data.integration.supportsVolumeSet
import io.homeassistant.companion.android.common.data.servers.ServerManager
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import timber.log.Timber

/**
 * Executes Home Assistant service calls for specialized dashboard overlays.
 */
@Singleton
class WearDashboardEntityControls @Inject constructor(private val serverManager: ServerManager) {

    /**
     * Loads a single entity snapshot for overlay rendering.
     */
    suspend fun getEntity(entityId: String): Entity? = try {
        serverManager.integrationRepository().getEntity(entityId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.e(e, "Failed to load entity for dashboard overlay entityId=$entityId")
        null
    }

    /**
     * Adjusts media player volume by one step in [direction] (-1 or +1).
     */
    suspend fun adjustVolume(entityId: String, direction: Int) {
        if (direction == 0) return
        val entity = getEntity(entityId) ?: return
        if (!entity.supportsVolumeSet()) return
        val position = entity.getVolumeLevel() ?: return
        val stepPercent = entity.getVolumeStep() * 100f
        val nextValue = (position.value + direction * stepPercent)
            .coerceIn(position.min, position.max)
        setVolumePercent(entityId = entityId, percent = nextValue)
    }

    /**
     * Sets media player volume to [percent] on the 0–100 scale.
     */
    suspend fun setVolumePercent(entityId: String, percent: Float) {
        val volumeLevel = BigDecimal((percent / 100f).toDouble())
            .setScale(2, RoundingMode.HALF_UP)
        callService(
            domain = "media_player",
            service = "volume_set",
            data = mapOf(
                "entity_id" to entityId,
                "volume_level" to volumeLevel,
            ),
        )
    }

    /**
     * Sets climate target temperature using the entity domain service.
     */
    suspend fun adjustClimateTemperature(entityId: String, delta: Float) {
        val entity = getEntity(entityId) ?: return
        val currentTarget = entity.attributes["temperature"]?.toString()?.toFloat()
            ?: entity.attributes["target_temp_high"]?.toString()?.toFloat()
            ?: return
        val step = (entity.attributes["target_temp_step"] as? Number)?.toFloat() ?: 0.5f
        val next = currentTarget + delta * step
        callService(
            domain = entity.domain,
            service = "set_temperature",
            data = mapOf(
                "entity_id" to entityId,
                "temperature" to next,
            ),
        )
    }

    /**
     * Arms the alarm panel away mode for [entityId].
     */
    suspend fun armAlarmAway(entityId: String) {
        callService(
            domain = "alarm_control_panel",
            service = "alarm_arm_away",
            data = mapOf("entity_id" to entityId),
        )
    }

    /**
     * Disarms the alarm panel for [entityId].
     */
    suspend fun disarmAlarm(entityId: String) {
        callService(
            domain = "alarm_control_panel",
            service = "alarm_disarm",
            data = mapOf("entity_id" to entityId),
        )
    }

    /**
     * Sets a numeric entity value such as input_number, fan percentage, or brightness.
     */
    suspend fun setNumericEntityValue(entityId: String, value: Float, min: Int, max: Int) {
        val domain = entityId.substringBefore('.')
        when (domain) {
            "input_number" -> callService(
                domain = domain,
                service = "set_value",
                data = mapOf(
                    "entity_id" to entityId,
                    "value" to value.coerceIn(min.toFloat(), max.toFloat()),
                ),
            )
            "fan" -> callService(
                domain = domain,
                service = "set_percentage",
                data = mapOf(
                    "entity_id" to entityId,
                    "percentage" to value.toInt().coerceIn(min, max),
                ),
            )
            "light" -> callService(
                domain = domain,
                service = "turn_on",
                data = mapOf(
                    "entity_id" to entityId,
                    "brightness" to (value / 100f * 255f).toInt().coerceIn(0, 255),
                ),
            )
            "cover" -> callService(
                domain = domain,
                service = "set_cover_position",
                data = mapOf(
                    "entity_id" to entityId,
                    "position" to value.toInt().coerceIn(min, max),
                ),
            )
            "media_player" -> setVolumePercent(
                entityId = entityId,
                percent = value.coerceIn(min.toFloat(), max.toFloat()),
            )
            else -> Timber.w("Unsupported numeric dashboard control for entityId=$entityId")
        }
    }

    private suspend fun callService(domain: String, service: String, data: Map<String, Any>) {
        try {
            serverManager.integrationRepository().callAction(domain, service, HashMap(data))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Dashboard overlay service call failed domain=$domain service=$service")
        }
    }
}
