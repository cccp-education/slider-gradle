package slider.export

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DeckHandoutRendererTest {
    @Test
    fun `renders a print-ready handout with slides and speaker notes`(
        @TempDir dir: File,
    ) {
        val source =
            dir.resolve("demo.adoc").apply {
                writeText(
                    """
                    = Demo Deck

                    == Slide One

                    Intro <tag> & more

                    * Point A
                    * Point B

                    [NOTE.speaker]
                    --
                    Speak slowly.
                    Ask a question.
                    --

                    == Slide Two

                    Closing paragraph
                    """.trimIndent(),
                )
            }

        val html = DeckHandoutRenderer.render(source)

        assertThat(html)
            .startsWith("<!DOCTYPE html>")
            .contains("<title>Demo Deck — Handout</title>")
            .contains("@page")
            .contains("@media print")
            .contains("<h2>Slide One</h2>")
            .contains("<p>Intro &lt;tag&gt; &amp; more</p>")
            .contains("<li>Point A</li>")
            .contains("<h4>Speaker notes</h4>")
            .contains("<p>Speak slowly.</p>")
            .contains("<h2>Slide Two</h2>")
    }

    @Test
    fun `print themes parse with a safe default and distinct css`() {
        assertThat(DeckPrintTheme.parse(null)).isEqualTo(DeckPrintTheme.PRINT)
        assertThat(DeckPrintTheme.parse("high-contrast")).isEqualTo(DeckPrintTheme.HIGH_CONTRAST)
        assertThat(DeckPrintTheme.HIGH_CONTRAST.css).isNotEqualTo(DeckPrintTheme.PRINT.css)
        assertThatThrownBy { DeckPrintTheme.parse("unknown") }
            .isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("Unsupported print theme")
            .hasMessageContaining("print, high-contrast")
    }

    @Test
    fun `renders an empty handout for a title-only deck`() {
        val html = DeckHandoutRenderer.render("Standalone", emptyList(), DeckPrintTheme.HIGH_CONTRAST)
        assertThat(html).contains("<h1>Standalone</h1>").contains("A4 landscape")
    }
}
