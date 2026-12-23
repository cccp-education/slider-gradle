package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DashboardHtmlRendererTest {
    @Test
    fun `renders every deck as a link sorted by name`() {
        val html =
            DashboardHtmlRenderer.render(
                listOf(
                    SlideMetadata("zebra", "zebra.html"),
                    SlideMetadata("alpha", "alpha.html"),
                ),
            )
        assertThat(html).contains("2 presentations")
        assertThat(html).contains("href=\"alpha.html\"")
        assertThat(html).contains("href=\"zebra.html\"")
        assertThat(html.indexOf("alpha.html")).isLessThan(html.indexOf("zebra.html"))
        assertThat(html).doesNotContain("cdn.jsdelivr.net")
    }

    @Test
    fun `renders empty state when no deck exists`() {
        val html = DashboardHtmlRenderer.render(emptyList())
        assertThat(html).contains("0 presentations")
        assertThat(html).contains("No presentation found")
    }

    @Test
    fun `escapes html in titles and href attributes`() {
        val html =
            DashboardHtmlRenderer.render(
                listOf(SlideMetadata("a <b> & \"quote\"", "a\"b.html")),
            )
        assertThat(html).contains("a &lt;b&gt; &amp; &quot;quote&quot;")
        assertThat(html).contains("href=\"a&quot;b.html\"")
        assertThat(html).doesNotContain("<b>")
    }

    @Test
    fun `uses singular for one presentation`() {
        val html = DashboardHtmlRenderer.render(listOf(SlideMetadata("only", "only.html")))
        assertThat(html).contains("1 presentation<")
    }

    @Test
    fun `renders bakery-style theme selector with persisted preference`() {
        val html = DashboardHtmlRenderer.render(listOf(SlideMetadata("demo", "demo.html")))
        assertThat(html).contains("id=\"theme-select\"")
        assertThat(html).contains("value=\"light\"")
        assertThat(html).contains("value=\"dark\"")
        assertThat(html).contains("value=\"high-contrast\"")
        assertThat(html).contains("preferred-theme")
        assertThat(html).contains("data-bs-theme")
        assertThat(html).contains("prefers-color-scheme: dark")
    }
}
