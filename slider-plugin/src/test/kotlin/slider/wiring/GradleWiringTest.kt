package slider.wiring

import org.assertj.core.api.Assertions.assertThat
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test

class GradleWiringTest {
    @Test
    fun `configure applies repositories and plugins from a custom spec`() {
        val project = ProjectBuilder.builder().build()
        val spec =
            WiringSpec(
                repositories =
                    listOf(
                        RepositorySpec(RepositoryKind.MAVEN, "https://example.invalid/m2"),
                        RepositorySpec(RepositoryKind.MAVEN_CENTRAL, null),
                    ),
                plugins = listOf(PluginSpec("base")),
            )

        GradleWiring.configure(project, spec)

        assertThat(project.repositories).hasSize(2)
        assertThat(project.plugins.hasPlugin("base")).isTrue()
    }

    @Test
    fun `slider wiring registrar declares the default repositories`() {
        val project = ProjectBuilder.builder().build()

        SliderWiringRegistrar.configureRepositories(project)

        assertThat(project.repositories.map { it.name }).contains("MavenRepo")
    }

    @Test
    fun `apply plugins handles an empty plugin list`() {
        val project = ProjectBuilder.builder().build()
        GradleWiring.applyPlugins(project, emptyList())
        assertThat(project.plugins.hasPlugin("base")).isFalse()
    }
}
