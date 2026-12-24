package slider.export

import java.io.File

/**
 * Output backend for the browser-driven formats (PDF and PNG).
 * HTML export is a pure filesystem copy and needs no backend.
 */
interface DeckExportBackend : AutoCloseable {
    fun exportPdf(
        html: File,
        pdf: File,
    )

    fun exportPng(
        html: File,
        pngDir: File,
    )

    override fun close() {}
}

data class DeckExportReport(
    val lines: List<String>,
) {
    val exportedCount: Int get() = lines.count { it.startsWith("OK ") }

    fun render(): String = if (lines.isEmpty()) "NO_DECKS\n" else lines.joinToString("\n", postfix = "\n")
}

object DeckExportRunner {
    fun run(
        plan: DeckExportPlan,
        backend: DeckExportBackend,
    ): DeckExportReport {
        val lines = mutableListOf<String>()
        plan.outputDir.mkdirs()
        if (plan.include(DeckExportFormat.HTML)) {
            val target = plan.htmlDir()
            if (target.exists()) target.deleteRecursively()
            plan.htmlRoot.copyRecursively(target, overwrite = true)
            lines += "OK html ${target.absolutePath}"
        }
        plan.targets.forEach { deck ->
            if (plan.include(DeckExportFormat.PDF)) {
                val pdf = plan.pdfFile(deck)
                pdf.parentFile.mkdirs()
                backend.exportPdf(deck.htmlFile, pdf)
                lines += "OK pdf ${deck.deckName}"
            }
            if (plan.include(DeckExportFormat.PNG)) {
                val pngDir = plan.pngDir(deck)
                pngDir.mkdirs()
                backend.exportPng(deck.htmlFile, pngDir)
                lines += "OK png ${deck.deckName}"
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
        }
        return DeckExportReport(lines)
    }
}
