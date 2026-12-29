package slider.revealjs

import contracts.i18n.LanguageCatalog
import slider.translation.variant.DeckVariantLayout

public enum class DeckRenderFindingCode {
    EMPTY_HTML,
    MISSING_REVEAL_CONTAINER,
    MISSING_SLIDES_CONTAINER,
    NO_SLIDES,
    MISSING_TITLE,
    MISSING_SPEAKER_NOTES,
    RTL_DIRECTION_MISSING,
    RTL_DIRECTION_UNEXPECTED,
    HEADING_HIERARCHY,
    MISSING_HTML_LANG,
    CODE_LINE_TOO_LONG,
    CODE_BLOCK_TOO_TALL,
    SLIDE_CONTENT_TOO_DENSE,
}

public data class DeckRenderFinding(
    val code: DeckRenderFindingCode,
    val message: String,
)

public data class DeckRenderAuditReport(
    val htmlFileName: String,
    val findings: List<DeckRenderFinding>,
) {
    val passed: Boolean get() = findings.isEmpty()

    public fun summary(): String =
        if (passed) {
            "OK $htmlFileName"
        } else {
            findings.joinToString("\n") { "$htmlFileName: ${it.code} — ${it.message}" }
        }
}

/**
 * Pure render audit (no browser, no Gradle, no I/O).
 *
 * Complements the Playwright measurements (`ContentRenderAssertion` for
 * contrast/font/overflow and `RtlSlideAssertion`) with deterministic checks on
 * the generated HTML: Reveal.js structure, title/heading hierarchy, speaker
 * notes, RTL direction and the document language.
 */
public object DeckRenderAudit {
    private val SOURCE_TITLE = Regex("(?m)^=\\s+\\S")
    private val HEADING = Regex("<h([1-6])[^>]*>", RegexOption.IGNORE_CASE)
    private val HTML_LANG = Regex("<html[^>]*\\blang\\s*=\\s*[\"'][^\"']+[\"']", RegexOption.IGNORE_CASE)
    private val REVEAL_CLASS = Regex("class\\s*=\\s*[\"'][^\"']*\\breveal\\b", RegexOption.IGNORE_CASE)
    private val SLIDES_CLASS = Regex("class\\s*=\\s*[\"'][^\"']*\\bslides\\b", RegexOption.IGNORE_CASE)
    private val NOTES_CLASS = Regex("class\\s*=\\s*[\"'][^\"']*\\bnotes\\b", RegexOption.IGNORE_CASE)

    public fun audit(
        htmlFileName: String,
        html: String,
        sourceAdoc: String?,
    ): DeckRenderAuditReport {
        if (html.isBlank()) {
            return DeckRenderAuditReport(
                htmlFileName,
                listOf(DeckRenderFinding(DeckRenderFindingCode.EMPTY_HTML, "rendered HTML is empty")),
            )
        }
        val findings = mutableListOf<DeckRenderFinding>()
        if (!REVEAL_CLASS.containsMatchIn(html)) {
            findings += DeckRenderFinding(DeckRenderFindingCode.MISSING_REVEAL_CONTAINER, "missing Reveal.js 'reveal' container")
        }
        if (!SLIDES_CLASS.containsMatchIn(html)) {
            findings += DeckRenderFinding(DeckRenderFindingCode.MISSING_SLIDES_CONTAINER, "missing Reveal.js 'slides' container")
        }
        if (!html.contains("<section", ignoreCase = true)) {
            findings += DeckRenderFinding(DeckRenderFindingCode.NO_SLIDES, "no <section> slide found")
        }
        if (!HTML_LANG.containsMatchIn(html)) {
            findings += DeckRenderFinding(DeckRenderFindingCode.MISSING_HTML_LANG, "missing <html lang=\"...\">")
        }
        auditHeadings(html, sourceAdoc, findings)
        auditNotes(html, sourceAdoc, findings)
        auditDirection(htmlFileName, html, sourceAdoc, findings)
        if (sourceAdoc != null) findings += DeckContentBudget.audit(sourceAdoc)
        return DeckRenderAuditReport(htmlFileName, findings)
    }

    private fun auditHeadings(
        html: String,
        sourceAdoc: String?,
        findings: MutableList<DeckRenderFinding>,
    ) {
        val levels = HEADING.findAll(html).map { it.groupValues[1].toInt() }.toList()
        if (sourceAdoc != null && SOURCE_TITLE.containsMatchIn(sourceAdoc) && levels.none { it == 1 }) {
            findings += DeckRenderFinding(DeckRenderFindingCode.MISSING_TITLE, "source has a title but rendered HTML has no <h1>")
        }
        if (levels.isNotEmpty() && levels.first() > 1) {
            findings +=
                DeckRenderFinding(
                    DeckRenderFindingCode.HEADING_HIERARCHY,
                    "first heading is h${levels.first()} instead of h1",
                )
        }
        levels.zipWithNext().forEach { (previous, current) ->
            if (current > previous + 1) {
                findings +=
                    DeckRenderFinding(
                        DeckRenderFindingCode.HEADING_HIERARCHY,
                        "heading level jumps from h$previous to h$current",
                    )
            }
        }
    }

    private fun auditNotes(
        html: String,
        sourceAdoc: String?,
        findings: MutableList<DeckRenderFinding>,
    ) {
        if (sourceAdoc != null && sourceAdoc.contains("[NOTE.speaker]") && !NOTES_CLASS.containsMatchIn(html)) {
            findings += DeckRenderFinding(DeckRenderFindingCode.MISSING_SPEAKER_NOTES, "source has speaker notes but HTML has no notes block")
        }
    }

    private fun auditDirection(
        htmlFileName: String,
        html: String,
        sourceAdoc: String?,
        findings: MutableList<DeckRenderFinding>,
    ) {
        val fromSource = sourceAdoc?.contains(":revealjs_direction: rtl")
        val language = DeckVariantLayout.languageOf(htmlFileName)
        val expectedRtl =
            fromSource ?: (language != null && LanguageCatalog.findByCode(language)?.rtl == true)
        val hasRtl = Regex("rtl\\s*:\\s*true").containsMatchIn(html) || Regex("dir\\s*=\\s*[\"']rtl[\"']").containsMatchIn(html)
        if (expectedRtl && !hasRtl) {
            findings += DeckRenderFinding(DeckRenderFindingCode.RTL_DIRECTION_MISSING, "RTL deck rendered without rtl: true / dir=rtl")
        }
        if (!expectedRtl && hasRtl) {
            findings += DeckRenderFinding(DeckRenderFindingCode.RTL_DIRECTION_UNEXPECTED, "LTR deck rendered with rtl direction")
        }
    }
}
