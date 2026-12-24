package slider.config

/**
 * Configuration cascade for plugin options, aligned with the workspace
 * convention: CLI / `gradle.properties` property > DSL extension > YAML config
 * > default.
 *
 * Gradle exposes both `-Pslider.x=...` and `gradle.properties` entries through
 * `Project.findProperty`, with the CLI winning over the file automatically.
 */
object PluginConfigurationResolver {
    const val DASHBOARD_PROPERTY: String = "slider.dashboard"
    const val DASHBOARD_LEGACY_PROPERTY: String = "deck.dashboard"
    const val DEPLOY_REPO_PROPERTY: String = "slider.deploy.repo"
    const val DEPLOY_REPO_LEGACY_PROPERTY: String = "deck.deployRepo"
    const val DEPLOY_BRANCH_PROPERTY: String = "slider.deploy.branch"
    const val DEPLOY_BRANCH_LEGACY_PROPERTY: String = "deck.deployBranch"
    const val DEPLOY_USERNAME_PROPERTY: String = "slider.deploy.username"
    const val DEPLOY_USERNAME_LEGACY_PROPERTY: String = "deck.deployUsername"
    const val ENDPOINT_URL_PROPERTY: String = "slider.endpointUrl"
    const val REPORT_TASKS_PROPERTY: String = "slider.reportTasks"
    const val LINT_CHECK_PROPERTY: String = "slider.lintCheck"

    fun parseBoolean(raw: String?): Boolean? = raw?.trim()?.lowercase()?.toBooleanStrictOrNull()

    fun resolveBoolean(
        property: String?,
        dsl: Boolean?,
        yaml: Boolean?,
        default: Boolean = false,
    ): Boolean = parseBoolean(property) ?: dsl ?: yaml ?: default

    fun resolveString(vararg candidates: String?): String? = candidates.firstOrNull { !it.isNullOrBlank() }
}
