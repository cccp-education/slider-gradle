package slider.repository

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.gradle.api.Task
import org.gradle.api.internal.TaskInternal
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.AiConfiguration
import slider.GitPushConfiguration
import slider.RepositoryConfiguration
import slider.RepositoryCredentials
import slider.SliderConfig
import slider.SliderConfig.yamlMapper
import slider.SlidesConfiguration
import java.io.File

class PublishTaskRegistrarTest {
    private fun executeActions(task: Task) {
        (task as TaskInternal).actions.forEach { it.execute(task) }
    }

    private fun writeConfig(
        dir: File,
        to: String,
    ): File {
        val config =
            SlidesConfiguration(
                srcPath = "docs/asciidocRevealJs",
                pushSlides =
                    GitPushConfiguration(
                        from = "docs/asciidocRevealJs",
                        to = to,
                        repo =
                            RepositoryConfiguration(
                                name = "slides",
                                repository = "https://example.invalid/slides.git",
                                credentials = RepositoryCredentials("user"),
                            ),
                        branch = "gh-pages",
                        message = "deploy slides",
                    ),
                ai = AiConfiguration(),
            )
        return File(dir, "slides-context.yml").also { yamlMapper.writeValue(it, config) }
    }

    @Test
    fun `registers the deploySlides task wired to the render task`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()

        PublishTaskRegistrar.register(project)

        val task = project.tasks.getByName("deploySlides")
        assertThat(task.group).isEqualTo("deploy")
        assertThat(task.description).isNotBlank()
        assertThat(task.dependsOn).anyMatch { it.toString().contains("asciidoctorRevealJs") }
    }

    @Test
    fun `deploySlides fails loudly when the deployment token is missing`(
        @TempDir dir: File,
    ) {
        assumeTrue(
            System.getenv(DeployToken.ENV_VAR).isNullOrBlank() &&
                System.getenv(DeployToken.LEGACY_ENV_VAR).isNullOrBlank(),
        )
        val configFile = writeConfig(dir, to = "slides-repo")
        File(dir, "build/docs/asciidocRevealJs").mkdirs()
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        project.extensions.extraProperties.set(SliderConfig.CONFIG_PATH_KEY, configFile.absolutePath)
        PublishTaskRegistrar.register(project)

        val task = project.tasks.getByName("deploySlides")

        assertThatThrownBy { executeActions(task) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("deploySlides")
            .hasMessageContaining("missing deployment token")
    }
}
