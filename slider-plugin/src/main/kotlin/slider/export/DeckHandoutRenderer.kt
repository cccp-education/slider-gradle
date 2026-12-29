package slider.export

import slider.content.AsciidocContentParser
import slider.content.SlideContent
import java.io.File

public enum class DeckPrintTheme(
    public val id: String,
    public val css: String,
) {
    PRINT(
        id = "print",
        css =
            """
            @page { size: A4 landscape; margin: 14mm; }
            * { box-sizing: border-box; }
            body { font-family: system-ui, -apple-system, 'Segoe UI', sans-serif; color: #111; margin: 0; }
            .handout-header h1 { font-size: 22px; margin: 0 0 12px; }
            .handout-slide { page-break-after: always; break-after: page; padding: 8mm 0; }
            .handout-slide:last-child { page-break-after: auto; break-after: auto; }
            .slide-number { font-size: 11px; color: #666; text-transform: uppercase; letter-spacing: .08em; }
            .handout-slide h2 { font-size: 20px; margin: 4px 0 8px; }
            .handout-slide h3 { font-size: 15px; margin: 6px 0; color: #333; }
            .handout-slide p, .handout-slide li { font-size: 13px; line-height: 1.45; }
            .speaker-notes { margin-top: 10px; padding: 8px; border-left: 3px solid #888; background: #f5f5f5; }
            .speaker-notes h4 { font-size: 12px; margin: 0 0 4px; text-transform: uppercase; letter-spacing: .06em; }
            @media print { .handout-slide { page-break-after: always; } }
            """.trimIndent(),
    ),
    HIGH_CONTRAST(
        id = "high-contrast",
        css =
            """
            @page { size: A4 landscape; margin: 14mm; }
            * { box-sizing: border-box; }
            body { font-family: Arial, Helvetica, sans-serif; color: #000; background: #fff; margin: 0; }
            .handout-header h1 { font-size: 24px; margin: 0 0 12px; }
            .handout-slide { page-break-after: always; break-after: page; padding: 8mm 0; border-top: 2px solid #000; }
            .handout-slide:last-child { page-break-after: auto; break-after: auto; }
            .slide-number { font-size: 12px; color: #000; font-weight: 700; text-transform: uppercase; letter-spacing: .08em; }
            .handout-slide h2 { font-size: 22px; margin: 4px 0 8px; }
            .handout-slide h3 { font-size: 17px; margin: 6px 0; }
            .handout-slide p, .handout-slide li { font-size: 15px; line-height: 1.5; }
            .speaker-notes { margin-top: 12px; padding: 10px; border: 2px solid #000; background: #fff; }
            .speaker-notes h4 { font-size: 13px; margin: 0 0 4px; text-transform: uppercase; letter-spacing: .06em; }
            @media print { .handout-slide { page-break-after: always; } }
            """.trimIndent(),
    ),
    ;

    public companion object {
        public fun parse(raw: String?): DeckPrintTheme {
            val clean = raw?.trim()?.lowercase().orEmpty()
            if (clean.isEmpty()) return PRINT
            return entries.firstOrNull { it.id == clean }
                ?: error("Unsupported print theme '$raw' (supported: ${entries.joinToString(", ") { it.id }})")
        }
    }
}

/**
 * Pure handout renderer: turns a deck source into a print-ready HTML document
 * (one slide per page, slide content plus speaker notes) styled by
 * [DeckPrintTheme]. The Playwright backend converts it to PDF.
 */
public object DeckHandoutRenderer {
    public fun render(
        sourceAdoc: File,
        theme: DeckPrintTheme = DeckPrintTheme.PRINT,
    ): String {
        val text = sourceAdoc.readText()
        val title =
            text
                .lineSequence()
                .firstOrNull { it.startsWith("= ") && !it.startsWith("== ") }
                ?.removePrefix("= ")
                ?.trim()
                ?: sourceAdoc.nameWithoutExtension
        val slides = if (text.isBlank()) emptyList() else AsciidocContentParser.parseDeck(text)
        return render(title, slides, theme)
    }

    public fun render(
        title: String,
        slides: List<SlideContent>,
        theme: DeckPrintTheme = DeckPrintTheme.PRINT,
    ): String =
        buildString {
            appendLine("<!DOCTYPE html>")
            appendLine("<html lang=\"en\">")
            appendLine("<head><meta charset=\"utf-8\">")
            appendLine("<title>${escape(title)} — Handout</title>")
            appendLine("<style>")
            appendLine(theme.css)
            appendLine("</style></head><body>")
            appendLine("<header class=\"handout-header\"><h1>${escape(title)}</h1></header>")
            slides.forEachIndexed { index, slide ->
                appendLine("<section class=\"handout-slide\">")
                appendLine("<div class=\"slide-number\">Slide ${index + 1}</div>")
                appendLine("<h2>${escape(slide.title)}</h2>")
                slide.subtitles.forEach { subtitle -> appendLine("<h3>${escape(subtitle)}</h3>") }
                slide.paragraphs.forEach { paragraph -> appendLine("<p>${escape(paragraph)}</p>") }
                slide.lists.forEach { list ->
                    appendLine("<ul>")
                    list.forEach { item -> appendLine("<li>${escape(item)}</li>") }
                    appendLine("</ul>")
                }
                slide.speakerNote?.let { note ->
                    appendLine("<aside class=\"speaker-notes\"><h4>Speaker notes</h4>")
                    note.lines().forEach { line -> appendLine("<p>${escape(line)}</p>") }
                    appendLine("</aside>")
                }
                appendLine("</section>")
            }
            appendLine("</body></html>")
        }

    private fun escape(value: String): String =
        buildString {
            value.forEach { char ->
                when (char) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    else -> append(char)
                }
            }
        }
}
