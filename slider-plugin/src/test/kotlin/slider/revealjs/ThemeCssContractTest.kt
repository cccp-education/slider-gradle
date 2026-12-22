package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ThemeCssContractTest {
    private val css: String by lazy {
        val stream =
            ThemeCssContractTest::class.java.getResourceAsStream("/revealjs/theme/talaria.css")
                ?: error("bundled talaria.css theme resource is missing")
        stream.use { it.bufferedReader().readText() }
    }

    @Test
    fun `code blocks never produce scrollbars`() {
        assertThat(css).contains("white-space: pre-wrap !important")
        assertThat(css).contains("overflow: visible !important")
        assertThat(css).contains("max-height: none !important")
        assertThat(css).doesNotContain("overflow: auto")
        assertThat(css).doesNotContain("overflow: scroll")
    }

    @Test
    fun `theme keeps a compact presentation typography budget`() {
        assertThat(css).contains("font-size: 0.55em")
        assertThat(css).contains("line-height: 1.35")
        assertThat(css).contains("padding: 1.2rem 1.6rem")
    }
}
