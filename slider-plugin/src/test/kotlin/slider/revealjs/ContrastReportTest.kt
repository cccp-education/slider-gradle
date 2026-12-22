package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.testfixtures.ProjectBuilder
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ContrastReportTest {
    @Test
    fun `json round trip and empty report`() {
        val entries = listOf(ContrastMeasurement("slide-0", 5.2), ContrastMeasurement("slide-1", 3.1))
        val json = ContrastReport.toJson(entries)
        assertThat(ContrastReport.parse(json)).isEqualTo(entries)
        assertThat(ContrastReport.parse("[]")).isEmpty()
        assertThat(ContrastReport.parse("  ")).isEmpty()
    }

    @Test
    fun `invalid report is rejected`() {
        assertThatThrownBy { ContrastReport.parse("not-json") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("Invalid contrast report")
    }

    @Test
    fun `finding is emitted only below wcag aa`() {
        assertThat(ContrastReport.finding(ContrastMeasurement("s", 4.5))).isNull()
        assertThat(ContrastReport.finding(ContrastMeasurement("s", 4.4)))
            .isEqualTo("CONTRAST s: ratio 4.4 < 4.5 (WCAG AA)")
    }

    @Test
    fun `runner appends contrast checks to the audit lines`(
        @TempDir dir: File,
    ) {
        val htmlDir = File(dir, "html").apply { mkdirs() }
        val run =
            DeckRenderAuditRunner.run(
                htmlDir,
                dir,
                listOf(ContrastMeasurement("ok", 6.0), ContrastMeasurement("bad", 2.0)),
            )
        assertThat(run.findingCount).isEqualTo(1)
        assertThat(run.lines).contains("CONTRAST OK ok (ratio=6.0)")
        assertThat(run.lines).anyMatch { it.startsWith("CONTRAST bad:") }
    }

    @Test
    fun `audit task consumes the playwright contrast report`(
        @TempDir dir: File,
    ) {
        val htmlDir = File(dir, "build/docs/asciidocRevealJs").apply { mkdirs() }
        val sourceDir = File(dir, "slides/misc").apply { mkdirs() }
        val validHtml =
            "<!DOCTYPE html><html lang=\"en\"><body><div class=\"reveal\"><div class=\"slides\">" +
                "<section><h1>Deck</h1><h2>Slide</h2><aside class=\"notes\">note</aside><section></section></section>" +
                "</div></div></body></html>"
        File(htmlDir, "deck_en-deck.html").writeText(validHtml)
        File(sourceDir, "deck_en-deck.adoc").writeText("= Deck\n\n== Slide\n[NOTE.speaker]\n--\nnote\n--\n")
        val contrastFile = File(dir, "build/slider/contrast-report.json")
        contrastFile.parentFile.mkdirs()
        contrastFile.writeText(ContrastReport.toJson(listOf(ContrastMeasurement("slide-0", 2.0))))
        val project = ProjectBuilder.builder().withProjectDir(dir).build()
        RevealJsTaskRegistrar.register(project)
        val task = project.tasks.getByName("auditDeckRender") as AuditDeckRenderTask
        task.strict.set(true)

        assertThatThrownBy { task.audit() }
            .isInstanceOf(org.gradle.api.GradleException::class.java)
            .hasMessageContaining("Deck render audit failed")

        val report = task.reportFile.get().asFile
        assertThat(report.readText()).contains("CONTRAST slide-0")
    }
}
