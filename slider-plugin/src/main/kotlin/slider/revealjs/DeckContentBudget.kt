package slider.revealjs

/**
 * Deterministic content-budget guard for generated slides (no browser, no I/O
 * beyond the deck source text). Complements the HTML structure/a11y audit and
 * the optional Playwright contrast/overflow measurement: it catches the two
 * presentation defects that break the frame regardless of engine — code lines
 * too long / blocks too tall, and slides with too much visible content.
 *
 * Budgets are intentionally tolerant (they guard the frame, not style):
 * the bundled theme wraps code lines and keeps readable compact typography.
 */
object DeckContentBudget {
    const val MAX_CODE_LINE_LENGTH: Int = 100
    const val MAX_CODE_LINES_PER_BLOCK: Int = 24
    const val MAX_VISIBLE_LINES_PER_SLIDE: Int = 24

    fun audit(sourceAdoc: String): List<DeckRenderFinding> {
        val findings = mutableListOf<DeckRenderFinding>()
        val lines = sourceAdoc.lines()
        var currentSlide = "(title)"
        var visibleLines = 0
        var codeLines = 0
        var inListing = false
        var inSpeakerNote = false
        var awaitingSpeakerNoteStart = false

        fun finalizeSlide() {
            if (inListing && codeLines > MAX_CODE_LINES_PER_BLOCK) {
                findings +=
                    DeckRenderFinding(
                        DeckRenderFindingCode.CODE_BLOCK_TOO_TALL,
                        "slide '$currentSlide' has $codeLines code lines (max $MAX_CODE_LINES_PER_BLOCK)",
                    )
            }
            if (visibleLines > MAX_VISIBLE_LINES_PER_SLIDE) {
                findings +=
                    DeckRenderFinding(
                        DeckRenderFindingCode.SLIDE_CONTENT_TOO_DENSE,
                        "slide '$currentSlide' has $visibleLines visible lines (max $MAX_VISIBLE_LINES_PER_SLIDE)",
                    )
            }
            visibleLines = 0
            codeLines = 0
            inListing = false
            inSpeakerNote = false
            awaitingSpeakerNoteStart = false
        }

        lines.forEachIndexed { index, raw ->
            val line = raw.trimEnd()
            val trimmed = line.trim()
            if (trimmed.startsWith("== ")) {
                finalizeSlide()
                currentSlide = trimmed.removePrefix("== ").trim()
                return@forEachIndexed
            }
            if (trimmed.isEmpty()) return@forEachIndexed
            if (!inSpeakerNote && !awaitingSpeakerNoteStart && trimmed == "[NOTE.speaker]") {
                awaitingSpeakerNoteStart = true
                return@forEachIndexed
            }
            if (awaitingSpeakerNoteStart) {
                awaitingSpeakerNoteStart = false
                if (trimmed == "--") {
                    inSpeakerNote = true
                    return@forEachIndexed
                }
            }
            if (inSpeakerNote) {
                if (trimmed == "--") inSpeakerNote = false
                return@forEachIndexed
            }
            if (!inListing && trimmed.startsWith("----") && trimmed.toSet() == setOf('-')) {
                inListing = true
                codeLines = 0
                return@forEachIndexed
            }
            if (inListing) {
                if (trimmed.startsWith("----") && trimmed.toSet() == setOf('-')) {
                    if (codeLines > MAX_CODE_LINES_PER_BLOCK) {
                        findings +=
                            DeckRenderFinding(
                                DeckRenderFindingCode.CODE_BLOCK_TOO_TALL,
                                "slide '$currentSlide' has $codeLines code lines (max $MAX_CODE_LINES_PER_BLOCK)",
                            )
                    }
                    codeLines = 0
                    inListing = false
                    return@forEachIndexed
                }
                codeLines++
                visibleLines++
                if (line.length > MAX_CODE_LINE_LENGTH) {
                    findings +=
                        DeckRenderFinding(
                            DeckRenderFindingCode.CODE_LINE_TOO_LONG,
                            "slide '$currentSlide' line ${index + 1} has ${line.length} chars (max $MAX_CODE_LINE_LENGTH)",
                        )
                }
                return@forEachIndexed
            }
            // Skip attributes, block roles and comments — they render nothing.
            if (trimmed.startsWith(":") || trimmed.startsWith("[") || trimmed.startsWith("//")) {
                return@forEachIndexed
            }
            visibleLines++
        }
        finalizeSlide()
        return findings
    }
}
