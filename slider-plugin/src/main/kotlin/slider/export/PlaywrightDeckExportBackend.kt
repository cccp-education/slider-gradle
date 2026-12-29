package slider.export

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserContext
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import java.io.File
import java.util.Locale

/**
 * Playwright (Chromium) adapter for PDF and PNG export.
 *
 * - PDF uses the Reveal.js `?print-pdf` layout and `page.pdf` with background
 *   printing and landscape orientation.
 * - PNG iterates `Reveal.getTotalSlides()` with `Reveal.slide(i)` and takes one
 *   viewport screenshot per slide (`slide-001.png`, ...).
 *
 * The Playwright factory is injectable so the adapter can be unit-tested without
 * launching a browser.
 */
public class PlaywrightDeckExportBackend(
    private val playwrightFactory: () -> Playwright = { Playwright.create() },
) : DeckExportBackend {
    private var playwright: Playwright? = null
    private var browser: Browser? = null

    private fun browser(): Browser {
        browser?.let { return it }
        val created = playwrightFactory()
        playwright = created
        val launched =
            created.chromium().launch(
                BrowserType
                    .LaunchOptions()
                    .setHeadless(true)
                    .setArgs(listOf("--no-sandbox", "--disable-gpu")),
            )
        browser = launched
        return launched
    }

    override fun exportPdf(
        html: File,
        pdf: File,
    ) {
        pdf.parentFile.mkdirs()
        val context = context()
        try {
            val page = context.newPage()
            page.navigate("${html.toURI().toURL()}?print-pdf")
            page.waitForSelector(".reveal .slides")
            page.pdf(
                Page
                    .PdfOptions()
                    .setPath(pdf.toPath())
                    .setPrintBackground(true)
                    .setLandscape(true)
                    .setPreferCSSPageSize(true),
            )
        } finally {
            context.close()
        }
    }

    override fun exportDocumentPdf(
        html: File,
        pdf: File,
    ) {
        pdf.parentFile.mkdirs()
        val context = context()
        try {
            val page = context.newPage()
            page.navigate(html.toURI().toURL().toString())
            page.waitForSelector("body")
            page.pdf(
                Page
                    .PdfOptions()
                    .setPath(pdf.toPath())
                    .setPrintBackground(true)
                    .setPreferCSSPageSize(true),
            )
        } finally {
            context.close()
        }
    }

    override fun exportPng(
        html: File,
        pngDir: File,
    ) {
        pngDir.mkdirs()
        val context = context()
        try {
            val page = context.newPage()
            page.navigate(html.toURI().toURL().toString())
            page.waitForSelector(".reveal .slides")
            val count = (page.evaluate("() => Reveal.getTotalSlides()") as Number).toInt()
            for (index in 0 until count) {
                page.evaluate("index => Reveal.slide(index)", index)
                val target = File(pngDir, "slide-${String.format(Locale.ROOT, "%03d", index + 1)}.png")
                page.screenshot(
                    Page
                        .ScreenshotOptions()
                        .setPath(target.toPath()),
                )
            }
        } finally {
            context.close()
        }
    }

    private fun context(): BrowserContext = browser().newContext()

    override fun close() {
        browser?.close()
        playwright?.close()
        browser = null
        playwright = null
    }
}
