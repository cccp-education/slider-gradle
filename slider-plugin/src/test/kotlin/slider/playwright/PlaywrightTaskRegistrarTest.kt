package slider.playwright

import com.github.gradle.node.npm.task.NpxTask
import org.assertj.core.api.Assertions.assertThat
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class PlaywrightTaskRegistrarTest {
    private fun project(dir: File) =
        ProjectBuilder.builder().withProjectDir(dir).build().also {
            it.plugins.apply("com.github.node-gradle.node")
        }

    @Test
    fun `registers no node task when the node plugin is not applied`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()

        PlaywrightTaskRegistrar.register(project)

        assertThat(project.tasks.findByName("serveSlides")).isNull()
        assertThat(project.tasks.findByName("previewDeck")).isNull()
        assertThat(project.tasks.findByName("installPlaywright")).isNull()
        assertThat(project.tasks.findByName("visualTest")).isNull()
    }

    @Test
    fun `registers node tasks when the node plugin is applied after registration`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()

        PlaywrightTaskRegistrar.register(project)
        project.plugins.apply("com.github.node-gradle.node")

        assertThat(project.tasks.findByName("serveSlides")).isNotNull()
        assertThat(project.tasks.findByName("previewDeck")).isNotNull()
        assertThat(project.tasks.findByName("installPlaywright")).isNotNull()
        assertThat(project.tasks.findByName("visualTest")).isNotNull()
    }

    @Test
    fun `registers serve install and visual test tasks`(
        @TempDir dir: File,
    ) {
        val project = project(dir)

        PlaywrightTaskRegistrar.register(project)

        assertThat(project.tasks.findByName("serveSlides")).isNotNull()
        assertThat(project.tasks.findByName("previewDeck")).isNotNull()
        assertThat(project.tasks.findByName("installPlaywright")).isNotNull()
        assertThat(project.tasks.findByName("visualTest")).isNotNull()
    }

    @Test
    fun `serve task runs the serve package on the rendered output directory`(
        @TempDir dir: File,
    ) {
        val project = project(dir)
        PlaywrightTaskRegistrar.register(project)

        val task = project.tasks.getByName("serveSlides") as NpxTask

        assertThat(task.command.get()).startsWith("serve")
        assertThat(task.args.get()).hasSize(1)
        assertThat(task.args.get().first()).contains("asciidocRevealJs")
        assertThat(task.dependsOn).anyMatch { it.toString().contains("asciidoctorRevealJs") }
    }

    @Test
    fun `install and visual test tasks use playwright with expected arguments`(
        @TempDir dir: File,
    ) {
        val project = project(dir)
        PlaywrightTaskRegistrar.register(project)

        val install = project.tasks.getByName("installPlaywright") as NpxTask
        assertThat(install.command.get()).startsWith("playwright@")
        assertThat(install.args.get()).containsExactly("install", "chromium")

        val visual = project.tasks.getByName("visualTest") as NpxTask
        assertThat(visual.command.get()).isEqualTo("playwright")
        assertThat(visual.args.get()).containsExactly("test", "--config", File(dir, "src/test/playwright/playwright.config.ts").absolutePath)
    }
}
