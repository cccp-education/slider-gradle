package slider.lint

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.revealjs.ContrastMeasurement
import slider.revealjs.ContrastReport
import slider.revealjs.DeckContentBudget
import java.io.File

class DeckA11yLinterTest {
    private val denseSource =
        "= Demo\n\n== Dense\n" +
            (1..9).joinToString("\n") { "* item $it" } +
            "\n"

    @Test
    fun `source lint reports content budget findings`(
        @TempDir dir: File,
    ) {
        val dense = dir.resolve("dense.adoc").apply { writeText(denseSource) }
        val denseFindings = DeckA11yLinter.lintSource(dense, dir)
        assertThat(denseFindings.map { it.code }).contains(DeckLintCode.SLIDE_CONTENT_TOO_DENSE)

        val tallCode = (1..DeckContentBudget.MAX_CODE_LINES_PER_BLOCK + 1).joinToString("\n") { "line $it" }
        val tall = dir.resolve("tall.adoc").apply { writeText("= Demo\n\n== Slide\n----\n$tallCode\n----\n") }
        assertThat(DeckA11yLinter.lintSource(tall, dir).map { it.code })
            .contains(DeckLintCode.CODE_BLOCK_TOO_TALL)

        val longLine = "x".repeat(DeckContentBudget.MAX_CODE_LINE_LENGTH + 5)
        val long = dir.resolve("long.adoc").apply { writeText("= Demo\n\n== Slide\n----\n$longLine\n----\n") }
        assertThat(DeckA11yLinter.lintSource(long, dir).map { it.code })
            .contains(DeckLintCode.CODE_LINE_TOO_LONG)
    }

    @Test
    fun `source lint reports missing image alt text and ignores described or literal images`(
        @TempDir dir: File,
    ) {
        val deck =
            dir.resolve("alt.adoc").apply {
                writeText(
                    """
                    = Alt deck

                    == Slide

                    image::shot.png[]

                    image:icon.png[alt,width=32]

                    image::ok.png[alt="Described",width=64]

                    ----
                    image::ignored.png[]
                    ----
                    """.trimIndent(),
                )
            }

        val findings = DeckA11yLinter.lintSource(deck, dir).filter { it.code == DeckLintCode.MISSING_IMAGE_ALT }

        assertThat(findings).hasSize(1)
        assertThat(findings.first().line).isEqualTo(5)
        assertThat(findings.first().message).contains("shot.png")
    }

    @Test
    fun `contrast lint reports failing measurements and tolerates passing or missing reports`() {
        val failing =
            ContrastReport.toJson(
                listOf(
                    ContrastMeasurement("Slide A", 2.0),
                    ContrastMeasurement("Slide B", 7.0),
                ),
            )
        val findings = DeckA11yLinter.lintContrast(failing)

        assertThat(findings).hasSize(1)
        assertThat(findings.first().code).isEqualTo(DeckLintCode.CONTRAST)
        assertThat(findings.first().deck).isEqualTo("Slide A")
        assertThat(findings.first().message).contains("2.0").contains(ContrastReport.MIN_CONTRAST.toString())

        assertThat(DeckA11yLinter.lintContrast(null)).isEmpty()
        assertThat(DeckA11yLinter.lintContrast(ContrastReport.toJson(listOf(ContrastMeasurement("Slide B", 7.0))))).isEmpty()
        assertThat(DeckA11yLinter.lintContrast("not-json").map { it.code }).contains(DeckLintCode.CONTRAST)
    }

    @Test
    fun `rendered lint reuses DeckRenderAudit without duplicating content budget findings`(
        @TempDir dir: File,
    ) {
        val sourceRoot = dir.resolve("slides").apply { mkdirs() }
        sourceRoot.resolve("deck.adoc").writeText(denseSource)
        val htmlRoot = dir.resolve("html").apply { mkdirs() }
        val html = "<html lang=\"en\"><body><div class=\"reveal\"><div class=\"slides\"><section></section></div></div></body></html>"
        htmlRoot.resolve("deck.html").writeText(html)

        val findings = DeckA11yLinter.lintRendered(htmlRoot, sourceRoot)

        assertThat(findings.map { it.code }).contains(DeckLintCode.RENDER_AUDIT)
        assertThat(findings.map { it.code }).doesNotContain(
            DeckLintCode.SLIDE_CONTENT_TOO_DENSE,
            DeckLintCode.CODE_BLOCK_TOO_TALL,
            DeckLintCode.CODE_LINE_TOO_LONG,
        )
    }

    @Test
    fun `rendered lint ignores html without matching source and missing render directory`(
        @TempDir dir: File,
    ) {
        val sourceRoot = dir.resolve("slides").apply { mkdirs() }
        val htmlRoot = dir.resolve("html").apply { mkdirs() }
        htmlRoot.resolve("orphan.html").writeText("<html><body></body></html>")

        assertThat(DeckA11yLinter.lintRendered(htmlRoot, sourceRoot)).isEmpty()
        assertThat(DeckA11yLinter.lintRendered(dir.resolve("missing"), sourceRoot)).isEmpty()
    }
}
