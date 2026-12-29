package slider.revealjs

import java.io.File

public data class DeckRenderAuditRun(
    val lines: List<String>,
    val htmlCount: Int,
    val findingCount: Int,
) {
    val passed: Boolean get() = findingCount == 0
}

public object DeckRenderAuditRunner {
    public fun run(
        htmlRoot: File,
        sourceRoot: File,
        contrast: List<ContrastMeasurement> = emptyList(),
    ): DeckRenderAuditRun {
        val lines = mutableListOf<String>()
        var findings = 0
        val htmlFiles =
            htmlRoot
                .listFiles { file -> file.isFile && file.extension == "html" }
                .orEmpty()
                .sortedBy { it.name }
        var auditedDecks = 0
        htmlFiles.forEach { htmlFile ->
            val sourceFile = File(sourceRoot, htmlFile.name.removeSuffix(".html") + ".adoc")
            // Only rendered decks backed by an AsciiDoc source are audited;
            // dashboard shells such as index.html are not slides.
            if (!sourceFile.isFile) return@forEach
            auditedDecks++
            val source = sourceFile.readText()
            val report = DeckRenderAudit.audit(htmlFile.name, htmlFile.readText(), source)
            findings += report.findings.size
            lines += report.summary()
        }
        contrast.forEach { entry ->
            val finding = ContrastReport.finding(entry)
            if (finding == null) {
                lines += "CONTRAST OK ${entry.slide} (ratio=${entry.ratio})"
            } else {
                findings++
                lines += finding
            }
        }
        if (lines.isEmpty()) {
            lines += "NO_HTML $htmlRoot"
        }
        return DeckRenderAuditRun(lines = lines, htmlCount = auditedDecks, findingCount = findings)
    }
}
