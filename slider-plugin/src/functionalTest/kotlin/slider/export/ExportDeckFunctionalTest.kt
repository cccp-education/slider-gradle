package slider.export

import org.assertj.core.api.Assertions.assertThat
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/**
 * Consumer-side proof that `exportDeck` runs with the dashboard hub enabled:
 * `generateDashboard` finalizes `asciidoctorRevealJs` and writes into the same
 * rendered output directory, so export ordering must stay explicit.
 */
class ExportDeckFunctionalTest {
    @TempDir
    lateinit var projectDir: File

    private fun writeConsumer() {
        projectDir.resolve("settings.gradle.kts").writeText(
            """
            rootProject.name = "export-hub-test"
            """.trimIndent(),
        )
        projectDir.resolve("build.gradle.kts").writeText(
            """
            plugins {
                id("education.cccp.slider")
            }

            slider {
                dashboard.set(true)
            }
            """.trimIndent(),
        )
        val deck = projectDir.resolve("slides/misc/tiny-deck.adoc")
        deck.parentFile.mkdirs()
        deck.writeText(
            """
            = Tiny Deck
            :language: en

            == First

            Hello *world*.
            """.trimIndent(),
        )
    }

    @Test
    fun `exportDeck succeeds when the hub is enabled`() {
        writeConsumer()

        GradleRunner
            .create()
            .withProjectDir(projectDir)
            .withPluginClasspath()
            .withArguments("exportDeck", "-Pdeck.exportFormats=html,single", "--stacktrace")
            .forwardOutput()
            .build()

        val export = projectDir.resolve("build/slider/export")
        assertThat(export.resolve("single/tiny-deck.html")).exists()
        assertThat(export.resolve("html/index.html")).exists()
        assertThat(export.resolve("export-report.json")).exists()
    }
}
