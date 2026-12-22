package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DeckRenderAuditTest {
    private val validHtml =
        """
        <!DOCTYPE html>
        <html lang="en">
        <body>
        <div class="reveal"><div class="slides">
        <section><h1>Deck</h1><h2>Slide</h2><aside class="notes">note</aside><section></section></section>
        </div></div>
        </body>
        </html>
        """.trimIndent()

    private val source = "= Deck\n\n== Slide\n[NOTE.speaker]\n--\nnote\n--\n"

    @Test
    fun `valid rendered deck passes`() {
        val report = DeckRenderAudit.audit("deck_en-deck.html", validHtml, source)
        assertThat(report.passed).isTrue()
    }

    @Test
    fun `empty html is reported`() {
        val report = DeckRenderAudit.audit("deck_en-deck.html", "  ", source)
        assertThat(report.findings.map { it.code }).containsExactly(DeckRenderFindingCode.EMPTY_HTML)
    }

    @Test
    fun `missing containers and slides are reported`() {
        val report = DeckRenderAudit.audit("deck_en-deck.html", "<html lang=\"en\"><body><h1>Deck</h1></body></html>", source)
        assertThat(report.findings.map { it.code }).contains(
            DeckRenderFindingCode.MISSING_REVEAL_CONTAINER,
            DeckRenderFindingCode.MISSING_SLIDES_CONTAINER,
            DeckRenderFindingCode.NO_SLIDES,
            DeckRenderFindingCode.MISSING_SPEAKER_NOTES,
        )
    }

    @Test
    fun `missing speaker notes are reported only when the source has notes`() {
        val html = validHtml.replace("<aside class=\"notes\">note</aside>", "")
        val withNotes = DeckRenderAudit.audit("deck_en-deck.html", html, source)
        assertThat(withNotes.findings.map { it.code }).contains(DeckRenderFindingCode.MISSING_SPEAKER_NOTES)
        val withoutNotes = DeckRenderAudit.audit("deck_en-deck.html", html, "= Deck\n\n== Slide\nbody\n")
        assertThat(withoutNotes.findings.map { it.code }).doesNotContain(DeckRenderFindingCode.MISSING_SPEAKER_NOTES)
    }

    @Test
    fun `missing and unexpected rtl direction are reported`() {
        val rtlSource = "= Titre\n:revealjs_direction: rtl\n\n== Slide\nBonjour\n"
        val missing = DeckRenderAudit.audit("deck_ar-deck.html", validHtml, rtlSource)
        assertThat(missing.findings.map { it.code }).contains(DeckRenderFindingCode.RTL_DIRECTION_MISSING)

        val unexpected =
            DeckRenderAudit.audit(
                "deck_en-deck.html",
                validHtml.replace("</body>", "<script>Reveal.initialize({rtl: true});</script></body>"),
                "= Deck\n\n== Slide\nHello\n",
            )
        assertThat(unexpected.findings.map { it.code }).contains(DeckRenderFindingCode.RTL_DIRECTION_UNEXPECTED)
    }

    @Test
    fun `heading hierarchy and missing lang are reported`() {
        val html = "<html><body><div class=\"reveal\"><div class=\"slides\"><section><h3>Skip</h3></section></div></div></body></html>"
        val report = DeckRenderAudit.audit("deck_en-deck.html", html, null)
        assertThat(report.findings.map { it.code }).contains(
            DeckRenderFindingCode.MISSING_HTML_LANG,
            DeckRenderFindingCode.HEADING_HIERARCHY,
        )
    }
}
