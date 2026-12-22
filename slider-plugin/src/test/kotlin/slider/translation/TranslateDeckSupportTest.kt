package slider.translation

import contracts.i18n.LanguageCatalog
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.AuthorContext
import slider.DeckContext
import slider.SliderConfig.yamlMapper
import java.io.File

class TranslateDeckSupportTest {
    private val deck =
        DeckContext(
            subject = "Demo",
            audience = "developers",
            duration = 30,
            languageCode = "fr",
            outputFile = "demo-deck.adoc",
            author = AuthorContext("A", "a@b.c"),
        )

    @Test
    fun `target languages parse csv and default to the whole catalogue`() {
        assertThat(TranslateDeckInputs.parseTargetLanguages(null))
            .containsExactlyElementsOf(LanguageCatalog.supportedCodes())
        assertThat(TranslateDeckInputs.parseTargetLanguages(" EN , ar ,, "))
            .containsExactly("en", "ar")
    }

    @Test
    fun `inputs resolve context and explicit adoc`(
        @TempDir dir: File,
    ) {
        val context = File(dir, "demo-deck-context.yml")
        yamlMapper.writeValue(context, deck)
        File(dir, "demo-deck.adoc").writeText("= Demo\n\n== Slide\nBonjour\n")

        val source = TranslateDeckInputs.resolve("${context.absolutePath}", null, "en,ar", "fr")

        assertThat(source.sourceDeck.subject).isEqualTo("Demo")
        assertThat(source.adocContent).contains("Bonjour")
        assertThat(source.targetLanguages).containsExactly("en", "ar")

        val custom = File(dir, "alt.adoc").apply { writeText("= Alt\n") }
        val explicit = TranslateDeckInputs.resolve(context.absolutePath, custom.absolutePath, null, "fr")
        assertThat(explicit.adocContent).contains("Alt")
        assertThat(explicit.targetLanguages).hasSize(22)
    }

    @Test
    fun `inputs fail on missing context or adoc`(
        @TempDir dir: File,
    ) {
        assertThatThrownBy { TranslateDeckInputs.resolve(File(dir, "missing.yml").absolutePath, null, null, "fr") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("translate.deckContextNotFound")

        val context = File(dir, "demo-deck-context.yml")
        yamlMapper.writeValue(context, deck)
        assertThatThrownBy { TranslateDeckInputs.resolve(context.absolutePath, null, null, "fr") }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("translate.adocNotFound")
    }

    @Test
    fun `writer persists translated context and adoc and ignores failures`(
        @TempDir dir: File,
    ) {
        val translatedDeck =
            deck.copy(
                languageCode = "en",
                outputFile = "demo_en-deck.adoc",
            )
        val outcome =
            TranslationOutcome(
                listOf(
                    TranslationResult.Translated("en", translatedDeck, "= Demo\n\n== Slide\nHello\n"),
                    TranslationResult.Failed("ar", "boom"),
                ),
            )

        val written = TranslateDeckWriter.write(outcome, dir)

        assertThat(written).hasSize(1)
        assertThat(written.first().first).isEqualTo("en")
        assertThat(File(dir, "demo_en-deck.adoc").readText()).contains("Hello")
        assertThat(File(dir, "demo_en-deck-context.yml")).exists()
        assertThat(File(dir, "demo_ar-deck.adoc")).doesNotExist()
    }
}
