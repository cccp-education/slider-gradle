package slider.dev

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DevIndexPageTest {
    @Test
    fun `lists decks and highlights the selected one with its share link and qr`() {
        val html = DevIndexPage.render("192.168.1.10", 8080, listOf("zeta", "alpha"), "alpha")

        assertThat(html)
            .contains("<a class=\"active\" href=\"/?deck=alpha\">alpha</a>")
            .contains("href=\"/?deck=zeta\">zeta</a>")
            .contains("http://192.168.1.10:8080/?deck=alpha")
            .contains("/__slider_dev/qr.svg?deck=alpha")
    }

    @Test
    fun `escapes deck names and supports an empty gallery`() {
        val html = DevIndexPage.render("localhost", 8080, listOf("a<b>&\"x"), null)
        assertThat(html).contains("a&lt;b&gt;&amp;&quot;x")
        val empty = DevIndexPage.render("localhost", 8080, emptyList(), null)
        assertThat(empty).contains("No rendered deck yet").contains("http://localhost:8080/")
    }
}
