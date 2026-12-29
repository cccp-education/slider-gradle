package slider.lint

import slider.revealjs.ContrastMeasurement
import slider.revealjs.ContrastReport
import slider.revealjs.DeckContentBudget
import slider.revealjs.DeckRenderAudit
import slider.revealjs.DeckRenderFindingCode
import java.io.File

/**
 * Accessibility, contrast and content-budget lint, reusing the deterministic
 * render audit primitives ([DeckRenderAudit], [DeckContentBudget]) and the
 * [ContrastReport] contract instead of duplicating their rules.
 *
 * Source-only rules ([lintSource]) run without any browser or render; the
 * rendered-HTML audit ([lintRendered]) and the contrast report ([lintContrast])
 * enrich the same deck-lint report when their inputs are available.
 */
public object DeckA11yLinter {
    private val IMAGE = Regex("""image::?([^\[\s]+)\[([^\]]*)]""")
    private val DELIMITER = Regex("""^\s*(-{4,}|\.{4,}|/{4,})\s*$""")
    private val BUDGET_CODES =
        setOf(
            DeckRenderFindingCode.CODE_LINE_TOO_LONG,
            DeckRenderFindingCode.CODE_BLOCK_TOO_TALL,
            DeckRenderFindingCode.SLIDE_CONTENT_TOO_DENSE,
        )

    public fun lintSource(
        deckFile: File,
        sourceRoot: File,
    ): List<DeckLintFinding> {
        val text = deckFile.readText()
        val findings = mutableListOf<DeckLintFinding>()
        findings += budgetFindings(deckFile.name, text)
        findings += altTextFindings(deckFile.name, text)
        return findings
    }

    public fun lintContrast(json: String?): List<DeckLintFinding> {
        if (json.isNullOrBlank()) return emptyList()
        val entries: List<ContrastMeasurement> =
            try {
                ContrastReport.parse(json)
            } catch (e: IllegalArgumentException) {
                return listOf(
                    DeckLintFinding(
                        DeckLintCode.CONTRAST,
                        "contrast-report.json",
                        null,
                        "invalid contrast report: ${e.message}",
                    ),
                )
            }
        return entries.mapNotNull { entry ->
            ContrastReport.finding(entry)?.let { finding ->
                DeckLintFinding(DeckLintCode.CONTRAST, entry.slide, null, finding)
            }
        }
    }

    public fun lintRendered(
        htmlRoot: File,
        sourceRoot: File,
    ): List<DeckLintFinding> {
        if (!htmlRoot.isDirectory) return emptyList()
        val findings = mutableListOf<DeckLintFinding>()
        htmlRoot
            .listFiles { file -> file.isFile && file.extension == "html" }
            .orEmpty()
            .sortedBy { it.name }
            .forEach { htmlFile ->
                val sourceFile = File(sourceRoot, htmlFile.name.removeSuffix(".html") + ".adoc")
                if (!sourceFile.isFile) return@forEach
                val report = DeckRenderAudit.audit(htmlFile.name, htmlFile.readText(), sourceFile.readText())
                report.findings
                    .filterNot { it.code in BUDGET_CODES }
                    .forEach { finding ->
                        findings +=
                            DeckLintFinding(
                                DeckLintCode.RENDER_AUDIT,
                                htmlFile.name,
                                null,
                                "${finding.code} — ${finding.message}",
                            )
                    }
            }
        return findings
    }

    private fun budgetFindings(
        deckName: String,
        text: String,
    ): List<DeckLintFinding> =
        DeckContentBudget.audit(text).map { finding ->
            DeckLintFinding(budgetCode(finding.code), deckName, null, finding.message)
        }

    private fun budgetCode(code: DeckRenderFindingCode): DeckLintCode =
        when (code) {
            DeckRenderFindingCode.CODE_LINE_TOO_LONG -> DeckLintCode.CODE_LINE_TOO_LONG
            DeckRenderFindingCode.CODE_BLOCK_TOO_TALL -> DeckLintCode.CODE_BLOCK_TOO_TALL
            DeckRenderFindingCode.SLIDE_CONTENT_TOO_DENSE -> DeckLintCode.SLIDE_CONTENT_TOO_DENSE
            else -> DeckLintCode.RENDER_AUDIT
        }

    private fun altTextFindings(
        deckName: String,
        text: String,
    ): List<DeckLintFinding> {
        val findings = mutableListOf<DeckLintFinding>()
        var inListing = false
        var inCommentBlock = false
        text.lines().forEachIndexed { index, raw ->
            val line = raw.trim()
            if (DELIMITER.matches(raw)) {
                if (line.startsWith("/")) {
                    inCommentBlock = !inCommentBlock
                } else {
                    inListing = !inListing
                }
                return@forEachIndexed
            }
            if (inListing || inCommentBlock || line.startsWith("//") || line.isBlank()) return@forEachIndexed
            IMAGE.findAll(raw).forEach { match ->
                val target = match.groupValues[1].trim()
                val attributes = match.groupValues[2]
                if (!hasAltText(attributes)) {
                    findings +=
                        DeckLintFinding(
                            DeckLintCode.MISSING_IMAGE_ALT,
                            deckName,
                            index + 1,
                            "image '$target' has no alt text",
                        )
                }
            }
        }
        return findings
    }

    private fun hasAltText(attributes: String): Boolean {
        val tokens = attributes.split(',').map { it.trim() }.filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return false
        val namedAlt =
            tokens.any { token ->
                token.startsWith("alt=") &&
                    token
                        .substringAfter('=')
                        .trim()
                        .trim('"', '\'')
                        .isNotBlank()
            }
        if (namedAlt) return true
        val first = tokens.first()
        if ('=' in first) return false
        return first.isNotBlank()
    }
}
