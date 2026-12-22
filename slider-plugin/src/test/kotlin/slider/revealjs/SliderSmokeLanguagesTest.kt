package slider.revealjs

import contracts.i18n.LanguageCatalog
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import slider.translation.variant.DeckVariantLayout

class SliderSmokeLanguagesTest {
    @Test
    fun `covers every supported language once`() {
        val codes = SliderSmokeLanguages.cases().map { it.code }
        assertThat(codes).containsExactlyInAnyOrderElementsOf(LanguageCatalog.supportedCodes())
        assertThat(codes).hasSize(22)
        assertThat(codes).doesNotHaveDuplicates()
    }

    @Test
    fun `flags the RTL languages from the N0 catalogue`() {
        assertThat(SliderSmokeLanguages.rtlCodes()).containsExactlyInAnyOrder("ar", "fa", "ur")
    }

    @Test
    fun `fixture carries the language attribute and only RTL decks carry the direction`() {
        val cases = SliderSmokeLanguages.cases()
        cases.forEach { case ->
            assertThat(case.fixture).contains(":lang: ${case.code}")
            assertThat(case.sourceFileName).isEqualTo("smoke_${case.code}-deck.adoc")
            assertThat(DeckVariantLayout.languageOf(case.sourceFileName)).isEqualTo(case.code)
            if (case.rtl) {
                assertThat(case.fixture).contains(":revealjs_direction: rtl")
            } else {
                assertThat(case.fixture).doesNotContain(":revealjs_direction: rtl")
            }
        }
    }

    @Test
    fun `html lang marker matches the language code`() {
        assertThat(SliderSmokeLanguages.htmlLangMarker("ar")).isEqualTo("lang=\"ar\"")
    }
}
