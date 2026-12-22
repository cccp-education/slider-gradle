package slider.translation

import dev.langchain4j.data.message.AiMessage
import dev.langchain4j.data.message.ChatMessage
import dev.langchain4j.data.message.SystemMessage
import dev.langchain4j.model.chat.ChatModel
import dev.langchain4j.model.chat.response.ChatResponse
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import slider.AuthorContext
import slider.DeckContext

class OllamaLanguageModelAdapterTest {
    private val deck =
        DeckContext(
            subject = "Demo",
            audience = "developers",
            duration = 30,
            languageCode = "fr",
            outputFile = "demo-deck.adoc",
            author = AuthorContext("A", "a@b.c"),
        )

    private class FakeChatModel(
        private val respond: () -> ChatResponse,
    ) : ChatModel {
        var lastMessages: List<ChatMessage> = emptyList()

        override fun chat(messages: List<ChatMessage>): ChatResponse {
            lastMessages = messages
            return respond()
        }
    }

    private fun response(text: String): ChatResponse =
        ChatResponse
            .builder()
            .aiMessage(AiMessage.from(text))
            .build()

    @Test
    fun `adapter returns the translated text and sends a translation prompt`() {
        val model = FakeChatModel { response("= Démo\n\n== Slide\nHello\n") }
        val adapter = OllamaLanguageModelAdapter(model)

        val translated = adapter.translate(deck, "= Démo\n\n== Slide\nBonjour\n", "fr", "en")

        assertThat(translated).isEqualTo("= Démo\n\n== Slide\nHello\n")
        assertThat(model.lastMessages).hasSize(2)
        val systemPrompt = (model.lastMessages.first() as SystemMessage).text()
        assertThat(systemPrompt).contains("Français (fr)").contains("English (en)")
    }

    @Test
    fun `adapter returns null on blank response`() {
        val adapter = OllamaLanguageModelAdapter(FakeChatModel { response("   ") })
        assertThat(adapter.translate(deck, "text", "fr", "en")).isNull()
    }

    @Test
    fun `adapter degrades to null when the model throws`() {
        val adapter = OllamaLanguageModelAdapter(FakeChatModel { error("provider down") })
        assertThat(adapter.translate(deck, "text", "fr", "en")).isNull()
    }
}
