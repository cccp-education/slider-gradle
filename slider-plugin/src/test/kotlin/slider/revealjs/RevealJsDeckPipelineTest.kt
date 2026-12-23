package slider.revealjs

import asciidoc.kernel.revealjs.RevealJsCapabilities
import asciidoc.kernel.revealjs.RevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsRequest
import asciidoc.kernel.revealjs.RevealJsResult
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class RevealJsDeckPipelineTest {
    private class FakeRenderer(
        private val degradeFor: Set<String> = emptySet(),
    ) : RevealJsRenderer {
        override val id: String = "fake"
        override val capabilities: RevealJsCapabilities = RevealJsCapabilities.ALL

        override fun render(request: RevealJsRequest): RevealJsResult {
            val deckName = File(request.source.path).name
            if (deckName in degradeFor) return RevealJsResult.degraded("boom")
            val html = File(request.outputDir, deckName.removeSuffix(".adoc") + ".html")
            html.writeText("<html><body>ok</body></html>")
            return RevealJsResult.rendered(html)
        }
    }

    private fun settings(): RevealJsRenderSettings =
        RevealJsRenderSettings.from(
            attributes = emptyMap(),
            rightToLeft = false,
            buildGradleFile = "test",
            capabilities = RevealJsCapabilities.ALL,
        )

    @Test
    fun `renders every deck in sorted order`(
        @TempDir dir: File,
    ) {
        val source = File(dir, "source").apply { mkdirs() }
        File(source, "b.adoc").writeText("= B")
        File(source, "a.adoc").writeText("= A")
        File(source, "ignored.txt").writeText("x")
        val output = File(dir, "out").apply { mkdirs() }

        val run = RevealJsDeckPipeline.render(FakeRenderer(), source, output, settings(), "en")

        assertThat(run.passed).isTrue()
        assertThat(run.rendered).containsExactly("a.html", "b.html")
        assertThat(run.failures).isEmpty()
    }

    @Test
    fun `reports degraded decks as failures`(
        @TempDir dir: File,
    ) {
        val source = File(dir, "source").apply { mkdirs() }
        File(source, "ok.adoc").writeText("= OK")
        File(source, "bad.adoc").writeText("= Bad")
        val output = File(dir, "out").apply { mkdirs() }

        val run = RevealJsDeckPipeline.render(FakeRenderer(setOf("bad.adoc")), source, output, settings(), "en")

        assertThat(run.passed).isFalse()
        assertThat(run.rendered).containsExactly("ok.html")
        assertThat(run.failures).containsExactly("bad.adoc: boom")
    }

    @Test
    fun `per-deck rtl directive and variant language set revealjs_rtl`(
        @TempDir dir: File,
    ) {
        val source = File(dir, "source").apply { mkdirs() }
        File(source, "directive.adoc").writeText("= Deck\n:revealjs_direction: rtl\n\n== Slide\n")
        File(source, "deck_ar-deck.adoc").writeText("= Deck\n\n== Slide\n")
        File(source, "plain.adoc").writeText("= Deck\n\n== Slide\n")
        val seen = mutableMapOf<String, Map<String, String>>()
        val renderer =
            object : RevealJsRenderer {
                override val id: String = "capture"
                override val capabilities: RevealJsCapabilities = RevealJsCapabilities.ALL

                override fun render(request: RevealJsRequest): RevealJsResult {
                    seen[File(request.source.path).name] = request.source.attributes
                    val html = File(request.outputDir, File(request.source.path).name.removeSuffix(".adoc") + ".html")
                    html.writeText("<html></html>")
                    return RevealJsResult.rendered(html)
                }
            }

        RevealJsDeckPipeline.render(renderer, source, File(dir, "out").apply { mkdirs() }, settings(), "en")

        assertThat(seen.getValue("directive.adoc")["revealjs_rtl"]).isEqualTo("true")
        assertThat(seen.getValue("deck_ar-deck.adoc")["revealjs_rtl"]).isEqualTo("true")
        assertThat(seen.getValue("plain.adoc")).doesNotContainKey("revealjs_rtl")
    }

    @Test
    fun `empty source directory renders nothing`(
        @TempDir dir: File,
    ) {
        val run = RevealJsDeckPipeline.render(FakeRenderer(), dir, dir, settings(), "en")
        assertThat(run.rendered).isEmpty()
        assertThat(run.failures).isEmpty()
    }

    @Test
    fun `incremental stamps skip unchanged decks and re-render only modified ones`(
        @TempDir dir: File,
    ) {
        val source = File(dir, "source").apply { mkdirs() }
        File(source, "a.adoc").writeText("= A")
        File(source, "b.adoc").writeText("= B")
        val output = File(dir, "out").apply { mkdirs() }
        val stamps = File(dir, "stamps")
        val calls = mutableListOf<String>()
        val renderer =
            object : RevealJsRenderer {
                override val id: String = "counting"
                override val capabilities: RevealJsCapabilities = RevealJsCapabilities.ALL

                override fun render(request: RevealJsRequest): RevealJsResult {
                    val deckName = File(request.source.path).name
                    calls += deckName
                    val html = File(request.outputDir, deckName.removeSuffix(".adoc") + ".html")
                    html.writeText("<html>${request.source.text}</html>")
                    return RevealJsResult.rendered(html)
                }
            }

        val first = RevealJsDeckPipeline.render(renderer, source, output, settings(), "en", stamps)
        assertThat(first.rendered).containsExactly("a.html", "b.html")
        assertThat(first.skipped).isEmpty()

        val second = RevealJsDeckPipeline.render(renderer, source, output, settings(), "en", stamps)
        assertThat(second.rendered).isEmpty()
        assertThat(second.skipped).containsExactly("a.html", "b.html")

        File(source, "a.adoc").writeText("= A v2")
        calls.clear()
        val third = RevealJsDeckPipeline.render(renderer, source, output, settings(), "en", stamps)
        assertThat(calls).containsExactly("a.adoc")
        assertThat(third.rendered).containsExactly("a.html")
        assertThat(third.skipped).containsExactly("b.html")
    }

    @Test
    fun `changing the render signature invalidates all incremental stamps`(
        @TempDir dir: File,
    ) {
        val source = File(dir, "source").apply { mkdirs() }
        File(source, "a.adoc").writeText("= A")
        val output = File(dir, "out").apply { mkdirs() }
        val stamps = File(dir, "stamps")

        RevealJsDeckPipeline.render(FakeRenderer(), source, output, settings(), "en", stamps)
        val changed =
            RevealJsRenderSettings.from(
                attributes = mapOf(RevealJsAttributeKeys.ENDPOINT_URL to "https://example.org/"),
                rightToLeft = false,
                buildGradleFile = "test",
                capabilities = RevealJsCapabilities.ALL,
            )

        val rerun = RevealJsDeckPipeline.render(FakeRenderer(), source, output, changed, "en", stamps)

        assertThat(rerun.rendered).containsExactly("a.html")
        assertThat(rerun.skipped).isEmpty()
    }

    @Test
    fun `static assets writer copies the bundled stylesheet`(
        @TempDir dir: File,
    ) {
        RevealJsStaticAssets.writeTalariaCss(dir)
        val css = File(dir, RevealJsStaticAssets.TALARIA_CSS)
        assertThat(css).exists()
        assertThat(css.readText()).isNotBlank()
    }
}
