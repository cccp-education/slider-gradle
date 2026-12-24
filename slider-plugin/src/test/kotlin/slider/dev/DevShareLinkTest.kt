package slider.dev

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DevShareLinkTest {
    @Test
    fun `builds live urls with optional deck selection`() {
        assertThat(DevShareLink.deckUrl("127.0.0.1", 8080)).isEqualTo("http://127.0.0.1:8080/")
        assertThat(DevShareLink.deckUrl("192.168.1.10", 9000, "demo deck"))
            .isEqualTo("http://192.168.1.10:9000/?deck=demo+deck")
    }

    @Test
    fun `renders a deterministic svg qr code`() {
        val first = DevShareLink.qrSvg("http://192.168.1.10:8080/?deck=demo")
        val second = DevShareLink.qrSvg("http://192.168.1.10:8080/?deck=demo")
        assertThat(first).startsWith("<svg").endsWith("</svg>")
        assertThat(first).contains("<rect").isEqualTo(second)
    }
}
