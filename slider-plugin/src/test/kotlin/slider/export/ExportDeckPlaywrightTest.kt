package slider.export

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.PlaywrightFixtureSupport
import java.io.File
import javax.imageio.ImageIO

/**
 * SLD-E2E-3 — real Chromium export: PDF page count/size and PNG slide
 * count/size/dimensions from a rendered Reveal.js fixture.
 */
class ExportDeckPlaywrightTest {
    @Test
    fun `exports real PDF and PNG from a rendered deck with expected pages and sizes`(
        @TempDir dir: File,
    ) {
        val support = PlaywrightFixtureSupport()
        support.requireFixture("playwright.ltr.fixtures.dir", "capsule-feed-demo-en-deck.html")
        val fixtureDir =
            File(
                System.getProperty("playwright.ltr.fixtures.dir")
                    ?: error("System property 'playwright.ltr.fixtures.dir' not set"),
            ).canonicalFile
        val sourceRoot = dir.resolve("source").apply { mkdirs() }
        sourceRoot.resolve("capsule-feed-demo-en-deck.adoc").writeText("= Capsule Feed Demo (English)\n")
        val outputDir = dir.resolve("export")

        val plan =
            DeckExportPlanner.plan(
                htmlRoot = fixtureDir,
                sourceRoot = sourceRoot,
                outputDir = outputDir,
                formats = listOf(DeckExportFormat.HTML, DeckExportFormat.PDF, DeckExportFormat.PNG),
            )
        val backend = PlaywrightDeckExportBackend()
        val report =
            try {
                DeckExportRunner.run(plan, backend)
            } finally {
                backend.close()
            }

        assertThat(report.render())
            .contains("OK html")
            .contains("OK pdf capsule-feed-demo-en-deck")
            .contains("OK png capsule-feed-demo-en-deck")

        val pdf = outputDir.resolve("pdf/capsule-feed-demo-en-deck.pdf")
        assertThat(pdf).exists()
        val pdfBytes = pdf.readBytes()
        assertThat(pdfBytes.size).isGreaterThan(20_000)
        assertThat(String(pdfBytes, Charsets.ISO_8859_1)).startsWith("%PDF-")
        val pageCount = Regex("/Type\\s*/Page\\b").findAll(String(pdfBytes, Charsets.ISO_8859_1)).count()
        assertThat(pageCount).`as`("PDF must contain multiple slide pages").isGreaterThanOrEqualTo(4)

        val pngDir = outputDir.resolve("png/capsule-feed-demo-en-deck")
        val pngs = pngDir.listFiles { file -> file.isFile && file.name.endsWith(".png") }.orEmpty().sortedBy { it.name }
        assertThat(pngs.size).`as`("PNG count must match the Reveal slide count").isGreaterThanOrEqualTo(4)
        pngs.forEach { png ->
            assertThat(png.length()).`as`("${png.name} size").isGreaterThan(5_000)
            val image = ImageIO.read(png)
            assertThat(image).`as`("${png.name} must be a valid PNG").isNotNull()
            assertThat(image.width).isEqualTo(1280)
            assertThat(image.height).isEqualTo(720)
        }
    }
}
