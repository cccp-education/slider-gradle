package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DashboardHubFilesTest {
    private val slides =
        listOf(
            SlideMetadata(
                name = "talk_en-deck",
                filename = "talk_en-deck.html",
                title = "Talk <EN>",
                description = "Desc & more",
                language = "en",
                date = "2026-12-24",
                tags = listOf("gradle", "slides"),
            ),
            SlideMetadata(
                name = "talk_fr-deck",
                filename = "talk_fr-deck.html",
                title = "Talk FR",
                language = "fr",
            ),
            SlideMetadata(name = "plain", filename = "plain.html", title = "Plain"),
        )

    @Test
    fun `rss feed is deterministic ordered and escaped`() {
        val rss = DashboardHubFiles.rss(slides, "Deck Hub")

        assertThat(rss)
            .startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
            .contains("<rss version=\"2.0\">")
            .contains("<title>Deck Hub</title>")
            .contains("<title>Plain</title>")
            .contains("<title>Talk &lt;EN&gt;</title>")
            .contains("<description>Desc &amp; more</description>")
            .contains("<link>talk_en-deck.html</link>")
            .contains("<language>en</language>")
            .contains("<pubDate>2026-12-24</pubDate>")
            .contains("<category>gradle</category>")
            .contains("<category>slides</category>")
        assertThat(rss.indexOf("plain.html")).isLessThan(rss.indexOf("talk_en-deck.html"))
        assertThat(rss.indexOf("talk_en-deck.html")).isLessThan(rss.indexOf("talk_fr-deck.html"))
    }

    @Test
    fun `generates one page per language with only matching decks`() {
        val pages = DashboardHubFiles.languagePages(slides)

        assertThat(pages.keys).containsExactly("lang-en.html", "lang-fr.html")
        assertThat(pages.getValue("lang-en.html"))
            .contains("Talk &lt;EN&gt;")
            .contains("href=\"talk_en-deck.html\"")
            .doesNotContain("href=\"talk_fr-deck.html\"")
        assertThat(pages.getValue("lang-fr.html"))
            .contains("Talk FR")
            .contains("href=\"talk_fr-deck.html\"")
            .doesNotContain("href=\"talk_en-deck.html\"")
    }

    @Test
    fun `print stylesheet hides controls and paginates cards`() {
        val css = DashboardHubFiles.printCss()
        assertThat(css)
            .contains("@page")
            .contains("@media print")
            .contains(".toolbar, .card-open { display: none !important; }")
            .contains("page-break-inside: avoid")
    }
}
