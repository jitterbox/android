package io.homeassistant.companion.android.common.data.wear.dashboard.state

/**
 * Extracts Home Assistant entity ids referenced inside Jinja template strings.
 */
object WearDashboardTemplateEntities {

    private val STATES_REGEX = Regex("""states\s*\(\s*['"]([^'"]+)['"]\s*\)""")
    private val STATE_ATTR_REGEX = Regex("""state_attr\s*\(\s*['"]([^'"]+)['"]""")
    private val IS_STATE_REGEX = Regex("""is_state\s*\(\s*['"]([^'"]+)['"]""")

    /**
     * Returns entity ids referenced by common Home Assistant template helpers in [template].
     */
    fun extractEntityIds(template: String): Set<String> {
        val entityIds = linkedSetOf<String>()
        STATES_REGEX.findAll(template).forEach { match ->
            entityIds += match.groupValues[1]
        }
        STATE_ATTR_REGEX.findAll(template).forEach { match ->
            entityIds += match.groupValues[1]
        }
        IS_STATE_REGEX.findAll(template).forEach { match ->
            entityIds += match.groupValues[1]
        }
        return entityIds
    }
}
