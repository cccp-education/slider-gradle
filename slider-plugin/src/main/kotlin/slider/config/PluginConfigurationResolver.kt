package slider.config

/**
 * Configuration cascade for plugin options, aligned with the workspace
 * convention: CLI / `gradle.properties` property > DSL extension > YAML config
 * > default.
 *
 * Gradle exposes both `-Pslider.x=...` and `gradle.properties` entries through
 * `Project.findProperty`, with the CLI winning over the file automatically.
 */
public object PluginConfigurationResolver {
    public const val DASHBOARD_PROPERTY: String = "slider.dashboard"
    public const val DASHBOARD_LEGACY_PROPERTY: String = "deck.dashboard"
    public const val DEPLOY_REPO_PROPERTY: String = "slider.deploy.repo"
    public const val DEPLOY_REPO_LEGACY_PROPERTY: String = "deck.deployRepo"
    public const val DEPLOY_BRANCH_PROPERTY: String = "slider.deploy.branch"
    public const val DEPLOY_BRANCH_LEGACY_PROPERTY: String = "deck.deployBranch"
    public const val DEPLOY_USERNAME_PROPERTY: String = "slider.deploy.username"
    public const val DEPLOY_USERNAME_LEGACY_PROPERTY: String = "deck.deployUsername"
    public const val ENDPOINT_URL_PROPERTY: String = "slider.endpointUrl"
    public const val REPORT_TASKS_PROPERTY: String = "slider.reportTasks"
    public const val LINT_CHECK_PROPERTY: String = "slider.lintCheck"

    public fun parseBoolean(raw: String?): Boolean? = raw?.trim()?.lowercase()?.toBooleanStrictOrNull()

    public fun resolveBoolean(
        property: String?,
        dsl: Boolean?,
        yaml: Boolean?,
        default: Boolean = false,
    ): Boolean = parseBoolean(property) ?: dsl ?: yaml ?: default

    public fun resolveString(vararg candidates: String?): String? = candidates.firstOrNull { !it.isNullOrBlank() }
}
