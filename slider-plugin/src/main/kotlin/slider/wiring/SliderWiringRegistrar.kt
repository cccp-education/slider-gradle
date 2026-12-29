package slider.wiring

import org.gradle.api.Project

public object SliderWiringRegistrar {
    public fun configureRepositories(project: Project): Unit =
        GradleWiring.configureRepositories(
            project = project,
            repositories = WiringSpec.DEFAULT.repositories,
        )

    public fun applyPlugins(project: Project): Unit =
        GradleWiring.applyPlugins(
            project = project,
            plugins = WiringSpec.DEFAULT.plugins,
        )
}
