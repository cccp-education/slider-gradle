package slider.revealjs

import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Deterministic content-budget guard for generated slides (no browser, no I/O
 * beyond the deck source text).
 *
 * The budget is calibrated on the rendered slide geometry and the bundled
 * theme metrics:
 * - Reveal frame 960×700 (renderer defaults), base font 42px;
 * - slide padding 1.2rem vertical (2 × 19.2px), h2 1.9em (1.25 line-height + 20px);
 * - prose line 1em × 1.5 = 63px; code line 0.55 × 0.95 × 1.35 ≈ 29.6px;
 * - wrapping is estimated from the usable width (42 prose chars / 64 code chars
 *   per rendered line), and a code block pays its padding/border/margin once.
 *
 * `MAX_CODE_LINES_PER_BLOCK` is derived from that geometry (~16 rendered code
 * lines alone on a slide with its heading), so a block can never exceed the
 * frame once scrollbars are disabled by the theme.
 */
public object DeckContentBudget {
    public const val SLIDE_HEIGHT_PX: Double = 700.0
    public const val BASE_FONT_PX: Double = 42.0
    public const val SLIDE_PADDING_V_PX: Double = 2 * 1.2 * 16.0
    public const val TITLE_BLOCK_PX: Double = 1.9 * BASE_FONT_PX * 1.25 + 20.0
    public const val AVAILABLE_CONTENT_PX: Double = SLIDE_HEIGHT_PX - SLIDE_PADDING_V_PX - TITLE_BLOCK_PX
    public const val TEXT_LINE_PX: Double = BASE_FONT_PX * 1.5
    public const val CODE_LINE_PX: Double = BASE_FONT_PX * 0.55 * 0.95 * 1.35
    public const val CODE_BLOCK_OVERHEAD_PX: Double =
        (0.5 * BASE_FONT_PX * 0.55 * 0.95 * 2) + 2.0 + (0.4 * BASE_FONT_PX * 0.55 * 2)
    public const val PROSE_CHARS_PER_LINE: Int = 42
    public const val CODE_CHARS_PER_LINE: Int = 64
    public const val MAX_CODE_LINE_LENGTH: Int = 100
    public val MAX_CODE_LINES_PER_BLOCK: Int =
        ((AVAILABLE_CONTENT_PX - CODE_BLOCK_OVERHEAD_PX) / CODE_LINE_PX).toInt().coerceAtLeast(1)

    public fun audit(sourceAdoc: String): List<DeckRenderFinding> {
        val findings = mutableListOf<DeckRenderFinding>()
        var currentSlide = ""
        var seenSlide = false
        var usedHeight = 0.0
        var renderedCodeLines = 0
        var inListing = false
        var inNote = false
        var awaitingNoteStart = false
        var noteDelimiter: String? = null

        fun finalizeSlide() {
            if (!seenSlide) return
            if (inListing && renderedCodeLines > MAX_CODE_LINES_PER_BLOCK) {
                findings +=
                    DeckRenderFinding(
                        DeckRenderFindingCode.CODE_BLOCK_TOO_TALL,
                        "slide '$currentSlide' needs $renderedCodeLines rendered code lines (max $MAX_CODE_LINES_PER_BLOCK)",
                    )
            }
            if (usedHeight > AVAILABLE_CONTENT_PX) {
                findings +=
                    DeckRenderFinding(
                        DeckRenderFindingCode.SLIDE_CONTENT_TOO_DENSE,
                        "slide '$currentSlide' needs ${usedHeight.roundToInt()}px (max ${AVAILABLE_CONTENT_PX.roundToInt()}px)",
                    )
            }
            usedHeight = 0.0
            renderedCodeLines = 0
            inListing = false
            inNote = false
            awaitingNoteStart = false
            noteDelimiter = null
        }

        sourceAdoc.lines().forEachIndexed { index, raw ->
            val line = raw.trimEnd()
            val trimmed = line.trim()
            if (SLIDE_HEADING.matches(trimmed)) {
                finalizeSlide()
                seenSlide = true
                currentSlide = trimmed.replace(Regex("^={2,}\\s+"), "").trim()
                return@forEachIndexed
            }
            if (!seenSlide) return@forEachIndexed
            if (!inNote && !awaitingNoteStart && (trimmed == "[NOTE.speaker]" || trimmed.startsWith("[.notes"))) {
                awaitingNoteStart = true
                return@forEachIndexed
            }
            if (awaitingNoteStart) {
                if (trimmed.isEmpty()) return@forEachIndexed
                awaitingNoteStart = false
                if (isBlockDelimiter(trimmed)) {
                    inNote = true
                    noteDelimiter = trimmed
                    return@forEachIndexed
                }
                // Single-paragraph note: the rest of the paragraph until a blank line is note content.
                inNote = true
                noteDelimiter = null
                return@forEachIndexed
            }
            if (inNote) {
                if (noteDelimiter != null) {
                    if (trimmed == noteDelimiter) inNote = false
                } else if (trimmed.isEmpty()) {
                    inNote = false
                }
                return@forEachIndexed
            }
            if (trimmed.isEmpty()) return@forEachIndexed
            if (!inListing && trimmed.length >= 4 && trimmed.all { it == '-' }) {
                inListing = true
                renderedCodeLines = 0
                usedHeight += CODE_BLOCK_OVERHEAD_PX
                return@forEachIndexed
            }
            if (inListing) {
                if (trimmed.length >= 4 && trimmed.all { it == '-' }) {
                    if (renderedCodeLines > MAX_CODE_LINES_PER_BLOCK) {
                        findings +=
                            DeckRenderFinding(
                                DeckRenderFindingCode.CODE_BLOCK_TOO_TALL,
                                "slide '$currentSlide' needs $renderedCodeLines rendered code lines (max $MAX_CODE_LINES_PER_BLOCK)",
                            )
                    }
                    renderedCodeLines = 0
                    inListing = false
                    return@forEachIndexed
                }
                val wrapped = ceil(line.length.toDouble() / CODE_CHARS_PER_LINE).toInt().coerceAtLeast(1)
                renderedCodeLines += wrapped
                usedHeight += wrapped * CODE_LINE_PX
                if (line.length > MAX_CODE_LINE_LENGTH) {
                    findings +=
                        DeckRenderFinding(
                            DeckRenderFindingCode.CODE_LINE_TOO_LONG,
                            "slide '$currentSlide' line ${index + 1} has ${line.length} chars (max $MAX_CODE_LINE_LENGTH)",
                        )
                }
                return@forEachIndexed
            }
            if (trimmed.startsWith(":") || trimmed.startsWith("[") || trimmed.startsWith("//")) {
                return@forEachIndexed
            }
            val wrapped = ceil(line.length.toDouble() / PROSE_CHARS_PER_LINE).toInt().coerceAtLeast(1)
            usedHeight += wrapped * TEXT_LINE_PX
        }
        finalizeSlide()
        return findings
    }

    private fun isBlockDelimiter(trimmed: String): Boolean =
        trimmed.length >= 2 && trimmed.all { it == trimmed[0] } && trimmed[0] in charArrayOf('-', '=', '.', '*', '_')

    private val SLIDE_HEADING = Regex("^={2,}\\s+.*")
}
