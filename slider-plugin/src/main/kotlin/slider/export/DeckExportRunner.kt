package slider.export

import java.io.File

/**
 * Output backend for the browser-driven formats (PDF and PNG).
 * HTML export is a pure filesystem copy and needs no backend.
 */
public interface DeckExportBackend : AutoCloseable {
    public fun exportPdf(
        html: File,
        pdf: File,
    )

    public fun exportPng(
        html: File,
        pngDir: File,
    )

    /**
     * Renders a print-ready handout HTML document (no Reveal.js runtime) to
     * PDF. Backends that only know the Reveal.js layout can fall back to
     * [exportPdf]; the Playwright backend overrides it to navigate directly.
     */
    public fun exportDocumentPdf(
        html: File,
        pdf: File,
    ) {
        exportPdf(html, pdf)
    }

    override fun close() {}
}

public data class DeckExportReport(
    val lines: List<String>,
) {
    val exportedCount: Int get() = lines.count { it.startsWith("OK ") }

    public fun render(): String = if (lines.isEmpty()) "NO_DECKS\n" else lines.joinToString("\n", postfix = "\n")

    public fun toJson(): String {
        val entries =
            lines.joinToString(",") { line ->
                "\"${escapeJson(line)}\""
            }
        return "{\"exportedCount\":$exportedCount,\"entries\":[$entries]}"
    }

    private fun escapeJson(value: String): String =
        buildString {
            value.forEach { char ->
                when (char) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(char)
                }
            }
        }
}

public object DeckExportRunner {
    public fun run(
        plan: DeckExportPlan,
        backend: DeckExportBackend,
        printTheme: DeckPrintTheme = DeckPrintTheme.PRINT,
    ): DeckExportReport {
        val lines = mutableListOf<String>()
        plan.outputDir.mkdirs()
        if (plan.include(DeckExportFormat.HTML)) {
            val target = plan.htmlDir()
            if (target.exists()) target.deleteRecursively()
            plan.htmlRoot.copyRecursively(target, overwrite = true)
            lines += "OK html ${target.name}"
        }
        plan.targets.forEach { deck ->
            if (plan.include(DeckExportFormat.PDF)) {
                val pdf = plan.pdfFile(deck)
                pdf.parentFile.mkdirs()
                backend.exportPdf(deck.htmlFile, pdf)
                lines += "OK pdf ${deck.deckName}"
            }
            val pngRequired = plan.include(DeckExportFormat.PNG) || plan.include(DeckExportFormat.ZIP)
            if (pngRequired) {
                val pngDir = plan.pngDir(deck)
                pngDir.mkdirs()
                backend.exportPng(deck.htmlFile, pngDir)
                if (plan.include(DeckExportFormat.PNG)) lines += "OK png ${deck.deckName}"
            }
            if (plan.include(DeckExportFormat.ZIP)) {
                val zipFile = plan.pngZipFile(deck)
                DeckPngZip.zip(plan.pngDir(deck), zipFile)
                lines += "OK zip ${deck.deckName}"
            }
            if (plan.include(DeckExportFormat.PPTX)) {
                val pptx = plan.pptxFile(deck)
                val source = deck.sourceFile
                if (source != null && source.isFile) {
                    PptxExporter.export(source, pptx)
                } else {
                    PptxExporter.exportTitle(deck.deckName, pptx)
                }
                lines += "OK pptx ${deck.deckName}"
            }
            if (plan.include(DeckExportFormat.HANDOUT)) {
                val source = deck.sourceFile
                val handoutHtml = plan.handoutHtmlFile(deck)
                handoutHtml.parentFile.mkdirs()
                val content =
                    if (source != null && source.isFile) {
                        DeckHandoutRenderer.render(source, printTheme)
                    } else {
                        DeckHandoutRenderer.render(deck.deckName, emptyList(), printTheme)
                    }
                handoutHtml.writeText(content)
                val handoutPdf = plan.handoutFile(deck)
                handoutPdf.parentFile.mkdirs()
                backend.exportDocumentPdf(handoutHtml, handoutPdf)
                lines += "OK handout ${deck.deckName}"
            }
            if (plan.include(DeckExportFormat.SINGLE)) {
                val single = plan.singleHtmlFile(deck)
                single.parentFile.mkdirs()
                single.writeText(HtmlSingleFileInliner.inline(deck.htmlFile, plan.htmlRoot))
                lines += "OK single ${deck.deckName}"
            }
        }
        return DeckExportReport(lines)
    }
}
