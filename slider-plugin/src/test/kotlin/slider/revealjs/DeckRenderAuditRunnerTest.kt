package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DeckRenderAuditRunnerTest {
    private val validHtml =
        """
        <!DOCTYPE html>
        <html lang="en">
        <body>
        <div class="reveal"><div class="slides">
        <section><h1>Deck</h1><h2>Slide</h2><aside class="notes">note</aside><section></section></section>
        </div></div>
        </body>
        </html>
        """.trimIndent()

    @Test
    fun `audits html files against their source and reports counts`(
        @TempDir dir: File,
    ) {
        val htmlDir = File(dir, "html").apply { mkdirs() }
        val sourceDir = File(dir, "source").apply { mkdirs() }
        File(htmlDir, "deck_en-deck.html").writeText(validHtml)
        File(sourceDir, "deck_en-deck.adoc").writeText("= Deck\n\n== Slide\n[NOTE.speaker]\n--\nnote\n--\n")
        File(htmlDir, "broken_en-deck.html").writeText("")
        File(sourceDir, "broken_en-deck.adoc").writeText("= Broken\n")

        val run = DeckRenderAuditRunner.run(htmlDir, sourceDir)

        assertThat(run.htmlCount).isEqualTo(2)
        assertThat(run.findingCount).isEqualTo(1)
        assertThat(run.passed).isFalse()
        assertThat(run.lines).anyMatch { it.startsWith("OK deck_en-deck.html") }
        assertThat(run.lines).anyMatch { it.startsWith("broken_en-deck.html: EMPTY_HTML") }
    }

    @Test
    fun `reports NO_HTML when the output directory has no deck`(
        @TempDir dir: File,
    ) {
        val htmlDir = File(dir, "html").apply { mkdirs() }
        val sourceDir = File(dir, "source").apply { mkdirs() }

        val run = DeckRenderAuditRunner.run(htmlDir, sourceDir)

        assertThat(run.htmlCount).isEqualTo(0)
        assertThat(run.findingCount).isEqualTo(0)
        assertThat(run.passed).isTrue()
        assertThat(run.lines).containsExactly("NO_HTML ${htmlDir.path}")
    }

    @Test
    fun `skips dashboard shells without an AsciiDoc source`(
        @TempDir dir: File,
    ) {
        val htmlDir = File(dir, "html").apply { mkdirs() }
        val sourceDir = File(dir, "source").apply { mkdirs() }
        File(htmlDir, "index.html").writeText("<html><body><h1>Dashboard</h1></body></html>")

        val run = DeckRenderAuditRunner.run(htmlDir, sourceDir)

        assertThat(run.htmlCount).isEqualTo(0)
        assertThat(run.findingCount).isEqualTo(0)
        assertThat(run.lines).containsExactly("NO_HTML ${htmlDir.path}")
    }
}
