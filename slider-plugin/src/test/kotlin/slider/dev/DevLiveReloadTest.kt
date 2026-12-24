package slider.dev

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DevLiveReloadTest {
    @Test
    fun `injects the live reload script before the closing body tag and is idempotent`() {
        val html = "<html><body><h1>Deck</h1></body></html>"

        val injected = DevLiveReload.inject(html)

        assertThat(injected).contains(DevLiveReload.MARKER).contains(DevLiveReload.EVENT_PATH)
        assertThat(injected.indexOf(DevLiveReload.MARKER)).isLessThan(injected.indexOf("</body>"))
        assertThat(DevLiveReload.inject(injected)).isEqualTo(injected)
    }

    @Test
    fun `appends the script when the html has no closing body tag`() {
        val html = "<html><body><h1>Deck</h1>"

        val injected = DevLiveReload.inject(html)

        assertThat(injected).startsWith(html).contains(DevLiveReload.MARKER)
    }
}
