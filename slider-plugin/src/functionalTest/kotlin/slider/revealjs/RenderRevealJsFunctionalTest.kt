package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/**
 * End-to-end test of the `asciidoctorRevealJs` task through Gradle TestKit.
 *
 * It renders a minimal deck with the embedded `asciidoc-kernel` converter and
 * Reveal.js runtime, and asserts the delivery: HTML structure, theme, custom
 * stylesheet, viewport, assets and the RTL flag. This closes the gap where the
 * rendering task was only exercised by the local dogfooding build.
 */
class RenderRevealJsFunctionalTest {
    @TempDir
    lateinit var projectDir: File

    private fun writeConsumer() {
        projectDir.resolve("settings.gradle.kts").writeText(
            """
            rootProject.name = "render-test"
            """.trimIndent(),
        )
        projectDir.resolve("build.gradle.kts").writeText(
            """
            plugins {
                id("education.cccp.slider")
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

            == Second

            Done.
            """.trimIndent(),
        )
        val image = projectDir.resolve("slides/misc/images/logo.svg")
        image.parentFile.mkdirs()
        image.writeText("<svg/>")
        projectDir.resolve("slides/misc/index.html").writeText("<!doctype html><html></html>")
    }

    private fun run(vararg arguments: String): String =
        GradleRunner
            .create()
            .withProjectDir(projectDir)
            .withPluginClasspath()
            .withArguments(*arguments, "--stacktrace")
            .forwardOutput()
            .build()
            .output

    private fun outputDir(): File = projectDir.resolve("build/docs/asciidocRevealJs")

    @Test
    fun `renders the deck with the embedded kernel, assets and custom stylesheet`() {
        writeConsumer()

        run("asciidoctorRevealJs")

        val output = outputDir()
        val html = output.resolve("tiny-deck.html")
        assertThat(html).exists()
        val text = html.readText()
        assertThat(text).contains("class=\"reveal\"")
        assertThat(text).contains("class=\"slides\"")
        assertThat(text).contains("theme/black.css")
        assertThat(text).contains("talaria.css")
        assertThat(text).contains("width: 960")
        assertThat(text).contains("height: 700")
        assertThat(output.resolve("talaria.css")).exists()
        assertThat(output.resolve("reveal.js/dist/reveal.js")).exists()
        assertThat(output.resolve("images/logo.svg")).exists()
    }

    @Test
    fun `the opt-in asciidoc-kmp engine renders the deck`() {
        writeConsumer()

        run("asciidoctorRevealJs", "-Prevealjs.engine=kmp")

        val output = outputDir()
        val html = output.resolve("tiny-deck.html")
        assertThat(html).exists()
        val text = html.readText()
        assertThat(text).contains("class=\"reveal\"")
        assertThat(text).contains("class=\"slides\"")
        assertThat(text).contains("theme/black.css")
        assertThat(output.resolve("reveal.js/dist/reveal.js")).exists()
    }

    @Test
    fun `a right-to-left language adds the revealjs rtl flag`() {
        writeConsumer()

        run("asciidoctorRevealJs", "-Planguage=ar")

        assertThat(outputDir().resolve("tiny-deck.html").readText()).contains("rtl: true")
    }

    @Test
    fun `stale images are purged from the output directory`() {
        writeConsumer()
        val stale = outputDir().resolve("images/stale.svg")
        stale.parentFile.mkdirs()
        stale.writeText("<svg/>")

        run("asciidoctorRevealJs")

        assertThat(stale).doesNotExist()
        assertThat(outputDir().resolve("images/logo.svg")).exists()
    }
}
