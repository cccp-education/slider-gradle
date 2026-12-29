package slider.ai

import org.gradle.api.Project
import slider.config.PluginConfigurationResolver
import slider.extension.SliderExtension

/**
 * Strict opt-in gate for AI/RAG/Ollama/pgvector features: disabled unless
 * `-Pslider.ai=true`, DSL `slider { ai { enabled.set(true) } }`, or an explicit
 * test/mock override (`-Pollama.baseUrl`, `-Ppgvector.port`).
 */
public object AiOptIn {
    public const val PROPERTY: String = "slider.ai"
    public const val PROVIDER_PROPERTY: String = "ai.provider"
    public const val DEFAULT_PROVIDER: String = "ollama"

    public fun enabled(project: Project): Boolean {
        val dsl =
            project.extensions
                .findByType(SliderExtension::class.java)
                ?.ai
                ?.enabled
                ?.orNull
        val flag =
            PluginConfigurationResolver.resolveBoolean(
                property = project.findProperty(PROPERTY)?.toString(),
                dsl = dsl,
                yaml = null,
                default = false,
            )
        return flag ||
            project.findProperty("ollama.baseUrl") != null ||
            project.findProperty("pgvector.port") != null
    }

    public fun requireEnabled(
        project: Project,
        taskName: String,
    ) {
        if (enabled(project)) return
        throw org.gradle.api.GradleException(
            "$taskName: AI/RAG is opt-in — enable with -P$PROPERTY=true or " +
                "slider { ai { enabled.set(true) } } (provider via -Pai.provider or DSL ai.provider)",
        )
    }

    public fun resolveProvider(project: Project): String {
        val dsl =
            project.extensions
                .findByType(SliderExtension::class.java)
                ?.ai
                ?.provider
                ?.orNull
        return AiProviderName.normalize(
            PluginConfigurationResolver.resolveString(
                project.findProperty(PROVIDER_PROPERTY)?.toString(),
                dsl,
            ),
        )
    }
}
