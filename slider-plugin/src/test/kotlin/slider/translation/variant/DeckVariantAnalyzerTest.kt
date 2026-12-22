package slider.translation.variant

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class DeckVariantAnalyzerTest {
    @Test
    fun `variant layout mirrors the historical deck naming convention`() {
        assertThat(DeckVariantLayout.variantFileName("kotlin-deck.adoc", "en")).isEqualTo("kotlin_en-deck.adoc")
        assertThat(DeckVariantLayout.variantFileName("capsule-feed-demo-fr-deck.adoc", "ar"))
            .isEqualTo("capsule-feed-demo-fr_ar-deck.adoc")
        assertThat(DeckVariantLayout.variantFileName("deck_fr-deck.adoc", "en")).isEqualTo("deck_en-deck.adoc")
        assertThat(DeckVariantLayout.languageOf("deck_en-deck.adoc")).isEqualTo("en")
        assertThat(DeckVariantLayout.languageOf("deck_fr-deck.adoc")).isEqualTo("fr")
    }

    @Test
    fun `blank deck is reported as empty`() {
        val defects = DeckVariantAnalyzer.defects("en", "   \n")
        assertThat(defects.map { it.code }).containsExactly(DeckDefectCode.EMPTY_DECK)
    }

    @Test
    fun `missing title is reported`() {
        val defects = DeckVariantAnalyzer.defects("en", "== Slide\ncontent\n")
        assertThat(defects.map { it.code }).contains(DeckDefectCode.MISSING_TITLE)
    }

    @Test
    fun `rtl language missing direction attribute is reported and repaired idempotently`() {
        val source = "= Titre\n:revealjs_theme: sky\n\n== Slide\nBonjour\n"
        assertThat(DeckVariantAnalyzer.defects("ar", source).map { it.code })
            .contains(DeckDefectCode.RTL_DIRECTION_MISSING)

        val repaired = DeckVariantAnalyzer.repair("ar", source)
        assertThat(repaired.changed).isTrue()
        assertThat(repaired.content).contains(DeckVariantAnalyzer.RTL_DIRECTION_ATTRIBUTE)
        assertThat(repaired.remaining.map { it.code }).doesNotContain(DeckDefectCode.RTL_DIRECTION_MISSING)
        assertThat(DeckVariantAnalyzer.repair("ar", repaired.content).changed).isFalse()
    }

    @Test
    fun `ltr language carrying rtl direction attribute is repaired by removing it`() {
        val source = "= Title\n:revealjs_direction: rtl\n\n== Slide\nHello\n"
        assertThat(DeckVariantAnalyzer.defects("en", source).map { it.code })
            .contains(DeckDefectCode.RTL_DIRECTION_UNEXPECTED)
        val repaired = DeckVariantAnalyzer.repair("en", source)
        assertThat(repaired.changed).isTrue()
        assertThat(repaired.content).doesNotContain(DeckVariantAnalyzer.RTL_DIRECTION_ATTRIBUTE)
        assertThat(repaired.remaining.map { it.code }).doesNotContain(DeckDefectCode.RTL_DIRECTION_UNEXPECTED)
    }

    @Test
    fun `refusal markers are detected with their line number`() {
        val content = "= Title\nI'm sorry, but I can't help with that.\n"
        val findings = DeckVariantAnalyzer.refusals(content)
        assertThat(findings).hasSize(1)
        assertThat(findings.first().line).isEqualTo(2)
    }

    @Test
    fun `repair never writes when a refusal is detected`() {
        val content = "= Title\n[LLM_REFUSAL]\nMissing direction.\n"
        val result = DeckVariantAnalyzer.repair("ar", content)
        assertThat(result.changed).isFalse()
        assertThat(result.content).isEqualTo(content)
    }

    @Test
    fun `incomplete deck reports missing slides, notes and title relative to source`() {
        val source =
            "= Source\n\n== One\n[NOTE.speaker]\n--\nnote\n--\n\n== Two\nbody\n"
        val variant = "== One\nbody\n"
        val findings = DeckVariantAnalyzer.incomplete(source, variant)
        assertThat(findings.map { it.code }).containsExactlyInAnyOrder(
            DeckIncompleteCode.MISSING_TITLE,
            DeckIncompleteCode.MISSING_SLIDES,
            DeckIncompleteCode.MISSING_SPEAKER_NOTES,
        )
    }

    @Test
    fun `complete deck produces no incomplete findings`() {
        val source = "= Source\n\n== One\n[NOTE.speaker]\n--\nnote\n--\n"
        val variant = "= Source\n\n== One\n[NOTE.speaker]\n--\nnote\n--\n"
        assertThat(DeckVariantAnalyzer.incomplete(source, variant)).isEmpty()
    }
}
