package slider.revealjs

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class HubDeckGrouperTest {
    private fun deck(
        name: String,
        language: String,
    ): SlideMetadata = SlideMetadata(name = name, filename = "$name.html", language = language)

    @Test
    fun `groups language variants under their base slug and orders variants by language`() {
        val slides =
            listOf(
                deck("talk_fr-deck", "fr"),
                deck("other_en-deck", "en"),
                deck("talk_en-deck", "en"),
                deck("capsule-demo-ar_en-deck", "en"),
                deck("capsule-demo-fr-deck", "fr"),
            )

        val groups = HubDeckGrouper.group(slides)

        assertThat(groups.map { it.baseName }).containsExactly("capsule-demo", "other", "talk")
        assertThat(groups.first { it.baseName == "talk" }.variants.map { it.language }).containsExactly("en", "fr")
        assertThat(groups.first { it.baseName == "capsule-demo" }.variants.map { it.name })
            .containsExactly("capsule-demo-ar_en-deck", "capsule-demo-fr-deck")
        assertThat(HubDeckGrouper.order(slides).map { it.name })
            .containsExactly("capsule-demo-ar_en-deck", "capsule-demo-fr-deck", "other_en-deck", "talk_en-deck", "talk_fr-deck")
    }

    @Test
    fun `keeps plain deck names as their own base`() {
        val slide = SlideMetadata("plain", "plain.html", title = "Plain")
        assertThat(HubDeckGrouper.baseName(slide)).isEqualTo("plain")
        assertThat(HubDeckGrouper.group(listOf(slide)).single().variants).containsExactly(slide)
    }
}
