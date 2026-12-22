package slider.translation

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.AuthorContext
import slider.DeckContext
import slider.SliderConfig.yamlMapper
import java.io.File

class TranslateDeckRunnerTest {
    private class FakeAdapter(
        private val responses: Map<String, String?>,
    ) : LanguageModelAdapter {
        override fun translate(
            deckContext: DeckContext,
            adocContent: String,
            sourceLanguage: String,
            targetLanguage: String,
        ): String? = responses[targetLanguage]
    }

    private val deck =
        DeckContext(
            subject = "Demo",
            audience = "developers",
            duration = 30,
            languageCode = "fr",
            outputFile = "demo-deck.adoc",
            author = AuthorContext("A", "a@b.c"),
        )

    private fun source(
        dir: File,
        targets: List<String>,
    ): TranslateDeckSource {
        val context = File(dir, "demo-deck-context.yml").apply { yamlMapper.writeValue(this, deck) }
        val adoc = File(dir, "demo-deck.adoc").apply { writeText("= Demo\n\n== Slide\nBonjour\n") }
        return TranslateDeckSource(context, deck, adoc, adoc.readText(), targets)
    }

    @Test
    fun `translates writes successful languages and logs failures`(
        @TempDir dir: File,
    ) {
        val logs = mutableListOf<String>()
        val errors = mutableListOf<String>()
        val adapter = FakeAdapter(mapOf("en" to "= Demo\n\n== Slide\nHello\n", "ar" to null))

        val run =
            TranslateDeckRunner.run(
                source = source(dir, listOf("en", "ar")),
                adapter = adapter,
                lang = "en",
                log = logs::add,
                logError = errors::add,
            )

        assertThat(run.outcome.translatedCount).isEqualTo(1)
        assertThat(run.outcome.failedCount).isEqualTo(1)
        assertThat(run.written).hasSize(1)
        assertThat(File(dir, "demo_en-deck.adoc")).exists()
        assertThat(logs).anyMatch { it.contains("demo_en-deck.adoc") }
        assertThat(errors).hasSize(1)
        assertThat(logs).anyMatch { it.contains("1 translated, 0 skipped, 1 failed") }
    }

    @Test
    fun `an identity-only plan logs noTargets and writes nothing`(
        @TempDir dir: File,
    ) {
        val logs = mutableListOf<String>()
        val run =
            TranslateDeckRunner.run(
                source = source(dir, listOf("fr")),
                adapter = FakeAdapter(emptyMap()),
                lang = "en",
                log = logs::add,
            )
        assertThat(run.outcome).isEqualTo(TranslationOutcome.EMPTY)
        assertThat(run.written).isEmpty()
        assertThat(logs).anyMatch { it.contains("fr") }
    }
}
