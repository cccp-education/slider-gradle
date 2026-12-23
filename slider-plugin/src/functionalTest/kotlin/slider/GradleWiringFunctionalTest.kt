package slider

import org.assertj.core.api.Assertions.assertThat
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/**
 * Functional test for the slider wiring (SLD-6.5, updated for the
 * `asciidoc-kernel` renderer).
 *
 * The wiring is validated through Gradle behaviour it triggers: the repository
 * and plugin declarations let the plugin apply, and the slider plugin registers
 * the `asciidoctorRevealJs` task. Rendering no longer needs gems or the
 * asciidoctor-gradle plugin: the kernel embeds its converter and runtime.
 */
class GradleWiringFunctionalTest {
    @TempDir
    lateinit var projectDir: File

    private fun writeBuildFile() {
        projectDir.resolve("settings.gradle.kts").writeText(
            """
            rootProject.name = "wiring-test"
            """.trimIndent(),
        )
        projectDir.resolve("build.gradle.kts").writeText(
            """
            plugins {
                id("education.cccp.slider")
            }
            """.trimIndent(),
        )
    }

    @Test
    fun `the slider plugin registers the asciidoctorRevealJs task`() {
        writeBuildFile()

        val output =
            GradleRunner
                .create()
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withArguments("tasks", "--all", "--quiet")
                .forwardOutput()
                .build()
                .output

        assertThat(output).contains("asciidoctorRevealJs")
        assertThat(output).doesNotContain("serveSlides")
        assertThat(output).doesNotContain("installPlaywright")
    }

    @Test
    fun `plugin application does not scaffold and initSlides creates the files`() {
        writeBuildFile()

        GradleRunner
            .create()
            .withProjectDir(projectDir)
            .withPluginClasspath()
            .withArguments("tasks", "--quiet")
            .forwardOutput()
            .build()

        assertThat(projectDir.resolve("slides")).doesNotExist()
        assertThat(projectDir.resolve("slides-context.yml")).doesNotExist()

        GradleRunner
            .create()
            .withProjectDir(projectDir)
            .withPluginClasspath()
            .withArguments("initSlides", "--quiet")
            .forwardOutput()
            .build()

        assertThat(projectDir.resolve("slides/misc").isDirectory).isTrue()
        assertThat(projectDir.resolve("slides-context.yml")).exists()
        assertThat(projectDir.resolve("slides/misc/example-deck-context.yml")).exists()
    }
}
