package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.security.MessageDigest

class DashboardGoldenTest {
    private val slides =
        listOf(
            SlideMetadata(
                name = "talk_en-deck",
                filename = "talk_en-deck.html",
                title = "Talk EN",
                description = "English talk",
                language = "en",
                date = "2026-12-24",
                tags = listOf("gradle", "slides"),
                thumbnail = "images/talk.png",
            ),
            SlideMetadata(
                name = "talk_fr-deck",
                filename = "talk_fr-deck.html",
                title = "Talk FR",
                description = "Talk français",
                language = "fr",
                date = "2026-12-23",
                tags = listOf("slides"),
            ),
        )

    private fun sha256(value: String): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    @Test
    fun `hub index golden is deterministic`() {
        val first = DashboardHtmlRenderer.render(slides, "Deck Hub")
        val second = DashboardHtmlRenderer.render(slides, "Deck Hub")

        assertThat(first).isEqualTo(second)
        assertThat(sha256(first)).isEqualTo("414d55f979f58398c8ba02882709a7704dfc6674f078a309ff5cc88f134bf54b")
    }

    @Test
    fun `rss golden is deterministic`() {
        val first = DashboardHubFiles.rss(slides, "Deck Hub")
        val second = DashboardHubFiles.rss(slides, "Deck Hub")

        assertThat(first).isEqualTo(second)
        assertThat(sha256(first)).isEqualTo("46e34f86c1902fe5f961602795a8fabe0fbcf05f1308e4d570f10ce2b99c25b8")
    }
}
