package slider.repository

import org.gradle.api.GradleException

/**
 * Resolves the deployment token from the environment only.
 *
 * Secrets are never read from the YAML configuration or written to logs:
 * the token comes from `GITHUB_TOKEN`, falling back to `GH_TOKEN` when the
 * first is absent or blank. A missing token fails the deployment loudly.
 */
public object DeployToken {
    public const val ENV_VAR: String = "GITHUB_TOKEN"
    public const val LEGACY_ENV_VAR: String = "GH_TOKEN"

    /**
     * Resolves the token using [env] (injectable for tests, defaults to the
     * process environment). Throws a [GradleException] naming the expected
     * variables when no non-blank token is available.
     */
    public fun fromEnvironment(env: (String) -> String? = System::getenv): String {
        val token =
            env(ENV_VAR)?.takeIf { it.isNotBlank() }
                ?: env(LEGACY_ENV_VAR)?.takeIf { it.isNotBlank() }
        return token ?: throw GradleException(
            "deploySlides: missing deployment token — set $ENV_VAR (or $LEGACY_ENV_VAR); " +
                "secrets are read from the environment only",
        )
    }
}
