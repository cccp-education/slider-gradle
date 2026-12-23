package slider.revealjs

import asciidoc.kernel.revealjs.RevealJsCapabilities
import asciidoc.kernel.revealjs.RevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsRequest
import asciidoc.kernel.revealjs.RevealJsResult
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class SliderSmokeRunnerTest {
    private class FakeRenderer(
        private val mode: String = "ok",
    ) : RevealJsRenderer {
        override val id: String = "fake"
        override val capabilities: RevealJsCapabilities = RevealJsCapabilities.ALL

        override fun render(request: RevealJsRequest): RevealJsResult {
            val name = File(request.source.path).name
            if (mode == "degraded-base" && name == "smoke-deck.adoc") {
                return RevealJsResult.degraded("base failed")
            }
            if (mode == "degraded-language" && name != "smoke-deck.adoc") {
                return RevealJsResult.degraded("language failed")
            }
            val html = File(request.outputDir, name.removeSuffix(".adoc") + ".html")
            val lang = if (name == "smoke-deck.adoc") "en" else request.language
            val rtl = if (request.source.text.contains(":revealjs_direction: rtl")) "rtl: true" else ""
            val dependency =
                if (mode == "dangling-asset") {
                    """<script src="reveal.js/plugin/notes/notes.js"></script>"""
                } else {
                    ""
                }
            val body =
                if (mode == "broken") {
                    "<html><body>broken</body></html>"
                } else {
                    """
                    <!DOCTYPE html>
                    <html lang="$lang">
                    <body>$rtl
                    <div class="reveal"><div class="slides">
                    <section><h1>Deck</h1><h2>Slide</h2><aside class="notes">note</aside><section></section></section>
                    </div></div>$dependency
                    </body>
                    </html>
                    """.trimIndent()
                }
            html.writeText(body)
            return RevealJsResult.rendered(html)
        }
    }

    @Test
    fun `passes when all 22 languages render with green audits and rtl`(
        @TempDir dir: File,
    ) {
        val result = SliderSmokeRunner.run(FakeRenderer(), dir)
        assertThat(result.passed).isTrue()
        assertThat(result.checks).hasSize(10)
        assertThat(result.checks.map { it.name }).contains("languages-rendered", "rtl-languages", "runtime-assets")
        assertThat(result.reportJson).contains("\"passed\": true")
    }

    @Test
    fun `fails when the generated html references a reveal js asset that was not copied`(
        @TempDir dir: File,
    ) {
        val result = SliderSmokeRunner.run(FakeRenderer("dangling-asset"), dir)
        assertThat(result.passed).isFalse()
        val runtimeAssets = result.checks.first { it.name == "runtime-assets" }
        assertThat(runtimeAssets.passed).isFalse()
        assertThat(runtimeAssets.detail).contains("reveal.js/plugin/notes/notes.js")
    }

    @Test
    fun `fails when the base render is degraded`(
        @TempDir dir: File,
    ) {
        assertThatThrownBy { SliderSmokeRunner.run(FakeRenderer("degraded-base"), dir) }
            .isInstanceOf(org.gradle.api.GradleException::class.java)
            .hasMessageContaining("slider smoke render failed: base failed")
    }

    @Test
    fun `reports missing languages as a failed check`(
        @TempDir dir: File,
    ) {
        val result = SliderSmokeRunner.run(FakeRenderer("degraded-language"), dir)
        assertThat(result.passed).isFalse()
        val rendered = result.checks.first { it.name == "languages-rendered" }
        assertThat(rendered.passed).isFalse()
        assertThat(rendered.detail).contains("/22")
    }

    @Test
    fun `reports broken html and missing rtl as failed checks`(
        @TempDir dir: File,
    ) {
        val result = SliderSmokeRunner.run(FakeRenderer("broken"), dir)
        assertThat(result.passed).isFalse()
        assertThat(result.checks.first { it.name == "html-non-blank" }.passed).isTrue()
        assertThat(result.checks.first { it.name == "render-audit" }.passed).isFalse()
        assertThat(result.checks.first { it.name == "rtl-languages" }.passed).isFalse()
    }

    @Test
    fun `report json escapes quotes in details`() {
        val json =
            SliderSmokeRunner.renderReport(
                passed = false,
                checks = listOf(SmokeCheck("a", false, "say \"hi\"")),
            )
        assertThat(json).contains("say 'hi'")
        assertThat(json).contains("\"passed\": false")
    }
}
