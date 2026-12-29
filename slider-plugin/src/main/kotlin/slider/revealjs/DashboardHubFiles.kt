package slider.revealjs

/**
 * Pure sidecars of the presentations hub: RSS feed, per-language pages and
 * the print stylesheet. All outputs are deterministic for a given slide list.
 */
public object DashboardHubFiles {
    public fun rss(
        slides: List<SlideMetadata>,
        title: String = "Presentations",
    ): String {
        val sorted = HubDeckGrouper.order(slides)
        return buildString {
            appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            appendLine("""<rss version="2.0">""")
            appendLine("  <channel>")
            appendLine("    <title>${escape(title)}</title>")
            appendLine("    <link>index.html</link>")
            appendLine("    <description>${escape("$title — slider presentations hub")}</description>")
            sorted.forEach { slide ->
                appendLine("    <item>")
                appendLine("      <title>${escape(slide.title.ifBlank { slide.name })}</title>")
                appendLine("      <link>${escape(slide.filename)}</link>")
                if (slide.description.isNotBlank()) {
                    appendLine("      <description>${escape(slide.description)}</description>")
                }
                if (slide.language.isNotBlank()) appendLine("      <language>${escape(slide.language)}</language>")
                if (slide.date.isNotBlank()) appendLine("      <pubDate>${escape(slide.date)}</pubDate>")
                slide.tags.forEach { tag -> appendLine("      <category>${escape(tag)}</category>") }
                appendLine("    </item>")
            }
            appendLine("  </channel>")
            appendLine("</rss>")
        }
    }

    public fun languagePages(slides: List<SlideMetadata>): Map<String, String> =
        slides
            .filter { it.language.isNotBlank() }
            .groupBy { it.language }
            .toSortedMap()
            .mapValues { (language, group) ->
                DashboardHtmlRenderer.render(group, "Presentations — $language")
            }.mapKeys { (language, _) -> "lang-$language.html" }

    public fun printCss(): String =
        """
        @page { size: A4 landscape; margin: 10mm; }
        @media print {
          body { background: #fff !important; color: #000 !important; }
          .toolbar, .card-open { display: none !important; }
          main { display: block !important; padding: 0 !important; }
          .card { display: block !important; border: 1px solid #000 !important; margin: 0 0 8mm !important; break-inside: avoid; page-break-inside: avoid; }
          a { color: #000 !important; text-decoration: none !important; }
        }
        """.trimIndent() + "\n"

    private fun escape(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
