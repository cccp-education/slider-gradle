package slider.revealjs

import asciidoc.kernel.revealjs.RevealJsCapabilities
import asciidoc.kernel.revealjs.RevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsRequest
import asciidoc.kernel.revealjs.RevealJsResult
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class RevealTaskSeamTest {
    private class FakeRenderer(
        private val degrade: Boolean = false,
    ) : RevealJsRenderer {
        override val id: String = "fake"
        override val capabilities: RevealJsCapabilities = RevealJsCapabilities.ALL

        override fun render(request: RevealJsRequest): RevealJsResult {
            if (degrade) return RevealJsResult.degraded("boom")
            val name = File(request.source.path).name.removeSuffix(".adoc") + ".html"
            val html = File(request.outputDir, name).apply { writeText("<html>ok</html>") }
            return RevealJsResult.rendered(html)
        }
    }

    private fun renderTask(dir: File): RenderRevealJsTask {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val task = project.tasks.register("render", RenderRevealJsTask::class.java).get()
        task.sourceDir.set(File(dir, "slides/misc"))
        task.outputDir.set(File(dir, "build/docs/asciidocRevealJs"))
        task.attributes.set(emptyMap())
        task.language.set("en")
        task.buildGradleFile.set("build.gradle.kts")
        task.engine.set("asciidoctorj")
        return task
    }

    @Test
    fun `renderWith writes assets and rendered html`(
        @TempDir dir: File,
    ) {
        val source = File(dir, "slides/misc").apply { mkdirs() }
        File(source, "demo.adoc").writeText("= Demo\n")
        File(source, "images/logo.svg").also { it.parentFile.mkdirs() }.writeText("<svg/>")
        val task = renderTask(dir)

        task.renderWith(FakeRenderer())

        val output = File(dir, "build/docs/asciidocRevealJs")
        assertThat(File(output, "demo.html")).exists()
        assertThat(File(output, RevealJsStaticAssets.TALARIA_CSS)).exists()
        assertThat(File(output, "images/logo.svg")).exists()
    }

    @Test
    fun `renderWith copies consumer themes next to rendered html without overriding talaria`(
        @TempDir dir: File,
    ) {
        val source = File(dir, "slides/misc").apply { mkdirs() }
        File(source, "demo.adoc").writeText("= Demo\n")
        val themes = File(dir, "slides/themes").apply { mkdirs() }
        val ocean = File(themes, "ocean.css").apply { writeText("/* @theme ocean */") }
        val customTalaria = File(themes, RevealJsStaticAssets.TALARIA_CSS).apply { writeText("/* custom */") }
        val task = renderTask(dir)
        task.themeFiles.from(ocean, customTalaria)

        task.renderWith(FakeRenderer())

        val output = File(dir, "build/docs/asciidocRevealJs")
        assertThat(File(output, "ocean.css")).exists()
        assertThat(File(output, "ocean.css").readText()).contains("@theme ocean")
        assertThat(File(output, RevealJsStaticAssets.TALARIA_CSS).readText()).doesNotContain("/* custom */")
    }

    @Test
    fun `renderWith fails when a deck degrades`(
        @TempDir dir: File,
    ) {
        val source = File(dir, "slides/misc").apply { mkdirs() }
        File(source, "demo.adoc").writeText("= Demo\n")
        val task = renderTask(dir)

        assertThatThrownBy { task.renderWith(FakeRenderer(degrade = true)) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("Reveal.js rendering failed")
    }

    @Test
    fun `smokeWith writes the report and fails on broken render`(
        @TempDir dir: File,
    ) {
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        val task = project.tasks.register("smoke", SliderSmokeTask::class.java).get()
        task.outputDir.set(File(dir, "build/smoke"))
        task.reportFile.set(File(dir, "build/smoke/report.json"))

        task.smokeWith(SmokeRenderer(ok = true))
        assertThat(File(dir, "build/smoke/report.json").readText()).contains("\"passed\": true")

        assertThatThrownBy { task.smokeWith(SmokeRenderer(ok = false)) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("slider smoke failed")
    }
}

class SmokeRenderer(
    private val ok: Boolean,
) : asciidoc.kernel.revealjs.RevealJsRenderer {
    override val id: String = "smoke-fake"
    override val capabilities: asciidoc.kernel.revealjs.RevealJsCapabilities = asciidoc.kernel.revealjs.RevealJsCapabilities.ALL

    override fun render(request: RevealJsRequest): RevealJsResult {
        val sourceFile = File(request.source.path)
        val name = sourceFile.name.removeSuffix(".adoc")
        val html = File(request.outputDir, "$name.html")
        if (!ok) {
            html.writeText("<html><body>broken</body></html>")
            return RevealJsResult.rendered(html)
        }
        val lang = if (name == "smoke-deck") "en" else request.language
        val rtl = if (request.source.text.contains(":revealjs_direction: rtl")) "rtl: true" else ""
        html.writeText(
            "<!DOCTYPE html><html lang=\"$lang\"><body>$rtl" +
                "<div class=\"reveal\"><div class=\"slides\"><section><h1>Deck</h1><h2>Slide</h2>" +
                "<aside class=\"notes\">note</aside><section></section></section></div></div></body></html>",
        )
        return RevealJsResult.rendered(html)
    }
}
