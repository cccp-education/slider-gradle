package slider.export

import java.io.File

/**
 * Output format supported by the unified `exportDeck` task.
 */
public enum class DeckExportFormat(
    public val id: String,
) {
    HTML("html"),
    PDF("pdf"),
    PNG("png"),
    PPTX("pptx"),
    HANDOUT("handout"),
    SINGLE("single"),
    ZIP("zip"),
    ;

    public companion object {
        public val DEFAULT: List<DeckExportFormat> = listOf(HTML, PDF, PNG, PPTX, HANDOUT, SINGLE, ZIP)

        public fun parse(raw: String): List<DeckExportFormat> {
            val tokens = raw.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }
            if (tokens.isEmpty()) return DEFAULT
            val parsed =
                tokens.map { token ->
                    entries.firstOrNull { it.id == token }
                        ?: error(
                            "Unsupported deck export format '$token' " +
                                "(supported: html, pdf, png, pptx, handout, single, zip)",
                        )
                }
            return parsed.distinct()
        }
    }
}

public data class DeckExportTarget(
    val deckName: String,
    val htmlFile: File,
    val sourceFile: File? = null,
)

public data class DeckExportPlan(
    val htmlRoot: File,
    val outputDir: File,
    val targets: List<DeckExportTarget>,
    val formats: Set<DeckExportFormat>,
) {
    public fun include(format: DeckExportFormat): Boolean = format in formats

    public fun htmlDir(): File = File(outputDir, "html")

    public fun pdfFile(deck: DeckExportTarget): File = File(outputDir, "pdf/${deck.deckName}.pdf")

    public fun pngDir(deck: DeckExportTarget): File = File(outputDir, "png/${deck.deckName}")

    public fun pptxFile(deck: DeckExportTarget): File = File(outputDir, "pptx/${deck.deckName}.pptx")

    public fun handoutHtmlFile(deck: DeckExportTarget): File = File(outputDir, "handout/${deck.deckName}.html")

    public fun handoutFile(deck: DeckExportTarget): File = File(outputDir, "handout/${deck.deckName}.pdf")

    public fun singleHtmlFile(deck: DeckExportTarget): File = File(outputDir, "single/${deck.deckName}.html")

    public fun pngZipFile(deck: DeckExportTarget): File = File(outputDir, "zip/${deck.deckName}.zip")
}

/**
 * Pure planner: derives export targets from rendered HTML files backed by an
 * AsciiDoc source (dashboard shells such as `index.html` are ignored).
 */
public object DeckExportPlanner {
    public fun plan(
        htmlRoot: File,
        sourceRoot: File,
        outputDir: File,
        formats: List<DeckExportFormat>,
    ): DeckExportPlan {
        val targets =
            htmlRoot
                .listFiles { file -> file.isFile && file.extension == "html" }
                .orEmpty()
                .sortedBy { it.name }
                .mapNotNull { html ->
                    val name = html.name.removeSuffix(".html")
                    val source = File(sourceRoot, "$name.adoc")
                    if (source.isFile) DeckExportTarget(name, html, source) else null
                }
        return DeckExportPlan(
            htmlRoot = htmlRoot,
            outputDir = outputDir,
            targets = targets,
            formats = formats.toSet(),
        )
    }
}
