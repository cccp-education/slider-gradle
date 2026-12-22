package slider.ai

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class AiPureTest {
    @Test
    fun `provider name defaults to ollama and normalizes`() {
        assertThat(AiProviderName.normalize(null)).isEqualTo("ollama")
        assertThat(AiProviderName.normalize("  GEMINI ")).isEqualTo("gemini")
        assertThat(AiProviderName.normalize("OLLAMA")).isEqualTo("ollama")
    }

    @Test
    fun `deck slug lowercases strips accents and collapses punctuation`() {
        assertThat(DeckSlug.of("Kotlin Coroutines")).isEqualTo("kotlin-coroutines")
        assertThat(DeckSlug.of("Programmation réactive")).isEqualTo("programmation-reactive")
        assertThat(DeckSlug.of("Étalonnage / Çà & Là !")).isEqualTo("etalonnage-ca-la")
        assertThat(DeckSlug.of("  --Foo__Bar--  ")).isEqualTo("foo-bar")
    }

    @Test
    fun `llm response cleaner strips json and plain code fences`() {
        assertThat(LlmResponseCleaner.stripCodeFence("```json\n{\"a\":1}\n```")).isEqualTo("{\"a\":1}")
        assertThat(LlmResponseCleaner.stripCodeFence("```\n{\"a\":1}\n```")).isEqualTo("{\"a\":1}")
        assertThat(LlmResponseCleaner.stripCodeFence("  {\"a\":1}  ")).isEqualTo("{\"a\":1}")
    }

    @Test
    fun `output paths derive from slug and project dir`() {
        assertThat(DeckOutputPaths.defaultContextPath("Spring Boot")).isEqualTo("slides/misc/spring-boot-deck-context.yml")
        assertThat(DeckOutputPaths.deckFile(File("/tmp/proj"), "my-deck.adoc"))
            .isEqualTo(File("/tmp/proj/slides/misc/my-deck.adoc"))
    }

    @Test
    fun `rag sources collect adoc and deck-context files from a tree`(
        @TempDir tempDir: File,
    ) {
        File(tempDir, "slides/misc").mkdirs()
        File(tempDir, "slides/misc/a.adoc").writeText("= A")
        File(tempDir, "slides/misc/b-deck-context.yml").writeText("subject: b")
        File(tempDir, "README.adoc").writeText("= Readme")
        File(tempDir, "notes.txt").writeText("ignored")
        File(tempDir, "slides/misc/other.yml").writeText("ignored")

        val names = RagSources.collect(tempDir).map { it.name }.sorted()

        assertThat(names).containsExactly("README.adoc", "a.adoc", "b-deck-context.yml")
    }

    @Test
    fun `rag sources sha256 matches the content digest`(
        @TempDir tempDir: File,
    ) {
        val file = File(tempDir, "x.txt").apply { writeText("abc") }
        assertThat(RagSources.sha256(file))
            .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
    }

    @Test
    fun `rag context formatter renders source headers and separators`() {
        assertThat(RagContextFormatter.format(emptyList())).isEmpty()
        val formatted =
            RagContextFormatter.format(
                listOf(
                    "slides/a.adoc" to "first chunk",
                    null to "second chunk",
                ),
            )
        assertThat(formatted)
            .isEqualTo(
                "### source: slides/a.adoc\nfirst chunk\n\n---\n\n### source: unknown\nsecond chunk",
            )
    }
}
