package slider.ai

import dev.langchain4j.data.message.AiMessage
import dev.langchain4j.data.message.ChatMessage
import dev.langchain4j.model.chat.ChatModel
import dev.langchain4j.model.chat.response.ChatResponse
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import slider.AuthorContext
import slider.DeckContext
import slider.SliderConfig.yamlMapper
import java.io.File

class RagFlowsTest {
    private val validJson =
        """
        {
          "subject": "Kotlin Coroutines",
          "audience": "developers",
          "duration": 60,
          "languageCode": "fr",
          "outputFile": "kotlin-coroutines-deck_fr.adoc",
          "author": { "name": "A", "email": "a@b.c" }
        }
        """.trimIndent()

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
    fun `propose inputs resolve language author and output path`() {
        val defaults =
            ProposeDeckInputsResolver.resolve(
                subjectProperty = "Kotlin Coroutines",
                languageProperty = null,
                dslLanguage = "",
                authorNameProperty = null,
                authorEmailProperty = null,
                gitName = "G",
                gitEmail = "g@b.c",
                outputOverride = null,
            )
        assertThat(defaults.language).isEqualTo("fr")
        assertThat(defaults.authorName).isEqualTo("G")
        assertThat(defaults.outputPath).isEqualTo("slides/misc/kotlin-coroutines-deck-context.yml")

        val explicit =
            ProposeDeckInputsResolver.resolve(
                subjectProperty = "S",
                languageProperty = "en",
                dslLanguage = "de",
                authorNameProperty = "A",
                authorEmailProperty = "a@b.c",
                gitName = "G",
                gitEmail = "g@b.c",
                outputOverride = "custom/ctx.yml",
            )
        assertThat(explicit.language).isEqualTo("en")
        assertThat(explicit.authorName).isEqualTo("A")
        assertThat(explicit.outputPath).isEqualTo("custom/ctx.yml")
    }

    @Test
    fun `propose inputs reject missing subject`() {
        assertThatThrownBy {
            ProposeDeckInputsResolver.resolve(null, null, "", null, null, null, null, null)
        }.isInstanceOf(IllegalStateException::class.java)
            .hasMessageContaining("Missing required property -Psubject")
    }

    @Test
    fun `propose flow retrieves context calls the chat and writes the context`(
        @TempDir dir: File,
    ) {
        val logs = mutableListOf<String>()
        val captured = mutableListOf<Pair<String, String>>()
        val chat =
            RagChat { system, user ->
                captured += system to user
                validJson
            }
        val inputs =
            ProposeDeckInputs("Kotlin Coroutines", "fr", "A", "a@b.c", "slides/misc/ctx.yml")

        val outcome =
            ProposeDeckFlow.run(
                projectDir = dir,
                inputs = inputs,
                provider = "ollama",
                ragLookup = { "chunk one\nchunk two" },
                chat = chat,
                log = logs::add,
            )

        assertThat(outcome.context.subject).isEqualTo("Kotlin Coroutines")
        assertThat(outcome.outputFile).exists()
        assertThat(logs).anyMatch { it.contains("2 lines of context retrieved") }
        assertThat(logs).anyMatch { it.contains("DeckContext written") }
        assertThat(captured).hasSize(1)
        assertThat(captured.first().second).contains("chunk one")
    }

    @Test
    fun `propose flow handles an empty rag context`(
        @TempDir dir: File,
    ) {
        val logs = mutableListOf<String>()
        val outcome =
            ProposeDeckFlow.run(
                projectDir = dir,
                inputs = ProposeDeckInputs("S", "fr", "A", "a@b.c", "ctx.yml"),
                provider = "ollama",
                ragLookup = { "" },
                chat = RagChat { _, _ -> validJson },
                log = logs::add,
            )
        assertThat(outcome.outputFile).exists()
        assertThat(logs).anyMatch { it.contains("No relevant chunks found") }
    }

    @Test
    fun `generate flow reads the context calls the chat and writes the deck`(
        @TempDir dir: File,
    ) {
        val contextFile = File(dir, "ctx.yml")
        yamlMapper.writeValue(contextFile, deck)
        val logs = mutableListOf<String>()
        val captured = mutableListOf<Pair<String, String>>()
        val chat =
            RagChat { system, user ->
                captured += system to user
                "= Demo\n\n== Slide\nHello\n"
            }

        val output =
            GenerateDeckFlow.run(
                projectDir = dir,
                contextPath = contextFile.absolutePath,
                provider = "ollama",
                ragLookup = { "syntax example" },
                chat = chat,
                log = logs::add,
            )

        assertThat(output).isEqualTo(File(dir, "slides/misc/demo-deck.adoc"))
        assertThat(output.readText()).contains("Hello")
        assertThat(logs).anyMatch { it.contains("AsciiDoc examples retrieved") }
        assertThat(captured.first().second).contains("syntax example")
    }

    @Test
    fun `generate flow handles an empty rag context`(
        @TempDir dir: File,
    ) {
        val contextFile = File(dir, "ctx.yml")
        yamlMapper.writeValue(contextFile, deck)
        val logs = mutableListOf<String>()
        val output =
            GenerateDeckFlow.run(
                projectDir = dir,
                contextPath = contextFile.absolutePath,
                provider = "ollama",
                ragLookup = { "" },
                chat = RagChat { _, _ -> "= Demo\n" },
                log = logs::add,
            )
        assertThat(output).exists()
        assertThat(logs).anyMatch { it.contains("relying on system prompt only") }
    }

    private class StubChatModel : ChatModel {
        override fun chat(messages: List<ChatMessage>): ChatResponse = ChatResponse.builder().aiMessage(AiMessage.from("size=${messages.size}")).build()
    }

    @Test
    fun `chat model rag chat forwards both messages to the model`() {
        assertThat(ChatModelRagChat(StubChatModel()).complete("system", "user")).isEqualTo("size=2")
    }
}
