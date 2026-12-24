package slider.export

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.io.File

class DeckExportPlannerTest {
    @Test
    fun `default formats are html pdf png pptx handout single zip`() {
        assertThat(DeckExportFormat.parse("")).containsExactly(
            DeckExportFormat.HTML,
            DeckExportFormat.PDF,
            DeckExportFormat.PNG,
            DeckExportFormat.PPTX,
            DeckExportFormat.HANDOUT,
            DeckExportFormat.SINGLE,
            DeckExportFormat.ZIP,
        )
    }

    @Test
    fun `parse formats trims lowercases deduplicates`() {
        assertThat(DeckExportFormat.parse(" HTML, pdf ,html , pptx , handout , single , zip "))
            .containsExactly(
                DeckExportFormat.HTML,
                DeckExportFormat.PDF,
                DeckExportFormat.PPTX,
                DeckExportFormat.HANDOUT,
                DeckExportFormat.SINGLE,
                DeckExportFormat.ZIP,
            )
    }

    @Test
    fun `parse rejects unknown format with actionable message`() {
        val error = assertThrows<IllegalStateException> { DeckExportFormat.parse("html,keynote") }
        assertThat(error)
            .hasMessageContaining("keynote")
            .hasMessageContaining("html, pdf, png, pptx, handout, single, zip")
    }

    @Test
    fun `plan keeps only html backed by an adoc source`(
        @TempDir dir: File,
    ) {
        val html = dir.resolve("build/html").apply { mkdirs() }
        val source = dir.resolve("slides").apply { mkdirs() }
        html.resolve("deck.html").writeText("<html/>")
        html.resolve("index.html").writeText("<html/>")
        html.resolve("dashboard.html").writeText("<html/>")
        source.resolve("deck.adoc").writeText("= Deck\n== Slide\n")
        source.resolve("dashboard.adoc").writeText("= Dashboard\n== Slide\n")

        val plan = DeckExportPlanner.plan(html, source, dir.resolve("out"), listOf(DeckExportFormat.PDF))

        assertThat(plan.targets.map { it.deckName }).containsExactly("dashboard", "deck")
        assertThat(plan.include(DeckExportFormat.PDF)).isTrue()
        assertThat(plan.include(DeckExportFormat.HTML)).isFalse()
    }
}

class DeckExportRunnerTest {
    private class RecordingBackend : DeckExportBackend {
        val pdfs = mutableListOf<String>()
        val pngs = mutableListOf<String>()
        var closed = false

        override fun exportPdf(
            html: File,
            pdf: File,
        ) {
            pdf.writeText("pdf")
            pdfs += pdf.name
        }

        override fun exportPng(
            html: File,
            pngDir: File,
        ) {
            pngDir.resolve("slide-001.png").writeText("png")
            pngs += pngDir.name
        }

        override fun close() {
            closed = true
        }
    }

    @Test
    fun `exports html copy pdf and png for every target`(
        @TempDir dir: File,
    ) {
        val htmlRoot = dir.resolve("rendered").apply { mkdirs() }
        htmlRoot.resolve("deck.html").writeText("<html/>")
        htmlRoot.resolve("assets").mkdirs()
        htmlRoot.resolve("assets/theme.css").writeText("body{}")
        val sourceRoot = dir.resolve("src").apply { mkdirs() }
        sourceRoot.resolve("deck.adoc").writeText("= Deck\n")
        val out = dir.resolve("export")
        val plan =
            DeckExportPlanner.plan(
                htmlRoot = htmlRoot,
                sourceRoot = sourceRoot,
                outputDir = out,
                formats =
                    listOf(
                        DeckExportFormat.HTML,
                        DeckExportFormat.PDF,
                        DeckExportFormat.PNG,
                        DeckExportFormat.PPTX,
                        DeckExportFormat.HANDOUT,
                        DeckExportFormat.SINGLE,
                        DeckExportFormat.ZIP,
                    ),
            )
        val backend = RecordingBackend()

        val report = DeckExportRunner.run(plan, backend)

        assertThat(out.resolve("html/deck.html")).exists()
        assertThat(out.resolve("html/assets/theme.css")).exists()
        assertThat(out.resolve("pdf/deck.pdf")).exists()
        assertThat(out.resolve("png/deck/slide-001.png")).exists()
        assertThat(out.resolve("zip/deck.zip")).exists()
        assertThat(out.resolve("pptx/deck.pptx")).exists()
        assertThat(out.resolve("handout/deck.html")).exists()
        assertThat(out.resolve("handout/deck.pdf")).exists()
        assertThat(out.resolve("single/deck.html")).exists()
        assertThat(backend.pdfs).containsExactly("deck.pdf", "deck.pdf")
        assertThat(backend.pngs).containsExactly("deck")
        assertThat(report.exportedCount).isEqualTo(7)
        assertThat(report.render())
            .contains("OK html")
            .contains("OK pdf deck")
            .contains("OK png deck")
            .contains("OK pptx deck")
            .contains("OK handout deck")
            .contains("OK single deck")
            .contains("OK zip deck")
    }

    @Test
    fun `empty plan renders NO_DECKS`() {
        assertThat(DeckExportReport(emptyList()).render()).isEqualTo("NO_DECKS\n")
        assertThat(DeckExportReport(emptyList()).toJson())
            .isEqualTo("{\"exportedCount\":0,\"entries\":[]}")
    }

    @Test
    fun `report json preserves deterministic entries and escapes strings`() {
        val report = DeckExportReport(listOf("OK html html", "OK pdf deck \"quoted\"\nline"))

        assertThat(report.render()).startsWith("OK html html\nOK pdf deck")
        assertThat(report.toJson()).isEqualTo(
            "{\"exportedCount\":2,\"entries\":[\"OK html html\",\"OK pdf deck \\\"quoted\\\"\\nline\"]}",
        )
    }
}

class PlaywrightDeckExportBackendTest {
    private fun mocks(): Triple<Playwright, Browser, Page> {
        val playwright = mock<Playwright>()
        val browserType = mock<BrowserType>()
        val browser = mock<Browser>()
        val context = mock<BrowserContext>()
        val page = mock<Page>()
        whenever(playwright.chromium()).thenReturn(browserType)
        whenever(browserType.launch(any<BrowserType.LaunchOptions>())).thenReturn(browser)
        whenever(browser.newContext()).thenReturn(context)
        whenever(context.newPage()).thenReturn(page)
        return Triple(playwright, browser, page)
    }

    @Test
    fun `pdf export navigates to print-pdf and calls page pdf`(
        @TempDir dir: File,
    ) {
        val (playwright, _, page) = mocks()
        val backend = PlaywrightDeckExportBackend { playwright }
        val html = dir.resolve("deck.html").apply { writeText("<html/>") }
        val pdf = dir.resolve("out/deck.pdf")

        backend.exportPdf(html, pdf)
        backend.close()

        verify(page).navigate(any<String>())
        verify(page).waitForSelector(".reveal .slides")
        verify(page).pdf(any<Page.PdfOptions>())
        assertThat(pdf.parentFile).exists()
    }

    @Test
    fun `png export takes one screenshot per reveal slide`(
        @TempDir dir: File,
    ) {
        val (playwright, _, page) = mocks()
        whenever(page.evaluate("() => Reveal.getTotalSlides()")).thenReturn(2)
        val backend = PlaywrightDeckExportBackend { playwright }
        val html = dir.resolve("deck.html").apply { writeText("<html/>") }
        val pngDir = dir.resolve("out/deck")

        backend.exportPng(html, pngDir)
        backend.close()

        verify(page, org.mockito.kotlin.times(2)).screenshot(any<Page.ScreenshotOptions>())
        verify(page).evaluate("index => Reveal.slide(index)", 0)
        verify(page).evaluate("index => Reveal.slide(index)", 1)
        assertThat(pngDir).exists()
    }
}
