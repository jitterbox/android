package io.homeassistant.companion.android.common.data.wear.dashboard.controls

/**
 * Default MDI icon names for domains when the entity has no custom icon attribute.
 */
object HaDefaultIcons {
    const val FAN = "mdi:fan"
    const val LIGHT = "mdi:lightbulb"
    const val SWITCH = "mdi:flash"
    const val SPEAKER = "mdi:volume-high"
    const val LOCK = "mdi:lock"
    const val CLIMATE = "mdi:thermostat"
    const val COVER = "mdi:window-shutter"
    const val SENSOR = "mdi:eye"
    const val BUTTON = "mdi:gesture-tap-button"
    const val MEDIA = "mdi:cast"
    const val ALARM = "mdi:shield-home"
    const val UNAVAILABLE = "mdi:alert-circle-outline"

    /**
     * Returns a fallback MDI icon name for the given [domain].
     */
    fun forDomain(domain: String): String = when (domain) {
        "fan" -> FAN
        "light" -> LIGHT
        "switch", "input_boolean" -> SWITCH
        "media_player" -> SPEAKER
        "lock" -> LOCK
        "climate", "water_heater" -> CLIMATE
        "cover" -> COVER
        "sensor", "binary_sensor" -> SENSOR
        "button", "input_button", "scene", "script" -> BUTTON
        "alarm_control_panel" -> ALARM
        else -> SENSOR
    }
}
