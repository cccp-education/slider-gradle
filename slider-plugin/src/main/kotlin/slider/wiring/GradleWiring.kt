package slider.wiring

import org.gradle.api.Project

/**
 * Thin Gradle adapter that translates a [WiringSpec] into concrete Gradle
 * repository declarations and plugin applications.
 *
 * Replaces the former `SliderManager.Repositories` and `SliderManager.Plugins`
 * nested objects. The pure wiring data lives in [WiringSpec] (no Gradle
 * dependency); this object only knows how to apply that data to a Gradle
 * [Project].
 *
 * Usage:
 * ```
 * GradleWiring.configure(project)             // applies WiringSpec.DEFAULT
 * GradleWiring.configure(project, customSpec) // applies a custom spec (tests)
 * ```
 */
public object GradleWiring {
    /**
     * Applies the supplied [spec] to [project]:
     * 1. configures all repositories,
     * 2. applies all plugins.
     *
     * Defaults to [WiringSpec.DEFAULT] when no spec is provided.
     */
    public fun configure(
        project: Project,
        spec: WiringSpec = WiringSpec.DEFAULT,
    ) {
        configureRepositories(project, spec.repositories)
        applyPlugins(project, spec.plugins)
    }

    /**
     * Declares every [repositories] entry on [project] using its
     * [org.gradle.api.artifacts.dsl.RepositoryHandler].
     */
    public fun configureRepositories(
        project: Project,
        repositories: List<RepositorySpec>,
    ) {
        repositories.forEach { spec ->
            when (spec.kind) {
                RepositoryKind.MAVEN ->
                    project.repositories.maven { repo ->
                        repo.url = project.uri(spec.url!!)
                    }
                RepositoryKind.MAVEN_CENTRAL ->
                    project.repositories.mavenCentral()
            }
        }
    }

    /**
     * Applies every [plugins] entry to [project] via `project.plugins.apply`.
     */
    public fun applyPlugins(
        project: Project,
        plugins: List<PluginSpec>,
    ) {
        plugins.forEach { spec -> project.plugins.apply(spec.id) }
    }
}
