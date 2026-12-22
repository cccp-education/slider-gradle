package slider.pipeline

import dev.langchain4j.data.message.AiMessage
import dev.langchain4j.data.message.ChatMessage
import dev.langchain4j.model.chat.ChatModel
import dev.langchain4j.model.chat.response.ChatResponse
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import slider.AuthorContext
import slider.DeckContext
import slider.SliderConfig.yamlMapper

class PipelineAdaptersTest {
    private val deck =
        DeckContext(
            subject = "Kotlin Coroutines",
            audience = "developers",
            duration = 60,
            languageCode = "fr",
            outputFile = "kotlin-coroutines-deck_fr.adoc",
            author = AuthorContext("cheroliv", "cheroliv@example.com"),
        )

    private fun state(deckContextJson: String = ""): DeckState =
        DeckState(
            subject = "Kotlin Coroutines",
            language = "fr",
            authorName = "cheroliv",
            authorEmail = "cheroliv@example.com",
            ragContext = "rag sample",
            deckContextJson = deckContextJson,
        )

    @Test
    fun `prompt builder concatenates propose system and user prompts`() {
        val prompt = PromptManagerDeckPromptBuilder().buildProposePrompt(state())
        assertThat(prompt)
            .contains("E-3PO")
            .contains("Subject : Kotlin Coroutines")
            .contains("Language: fr")
            .contains("rag sample")
    }

    @Test
    fun `prompt builder renders the generate prompt from the deck context`() {
        val json = yamlMapper.writeValueAsString(deck)
        val prompt = PromptManagerDeckPromptBuilder().buildGeneratePrompt(state(json))
        assertThat(prompt)
            .contains("Output raw AsciiDoc ONLY")
            .contains("Subject   : Kotlin Coroutines")
            .contains("OutputFile: kotlin-coroutines-deck_fr.adoc")
            .contains("rag sample")
    }

    @Test
    fun `chat model deck llm forwards propose and generate to the model`() {
        val model =
            object : ChatModel {
                override fun chat(messages: List<ChatMessage>): ChatResponse =
                    ChatResponse.builder().aiMessage(AiMessage.from("response:${messages.size}")).build()
            }
        val llm = ChatModelDeckLlm(model)
        assertThat(llm.propose("p")).isEqualTo("response:1")
        assertThat(llm.generate("g")).isEqualTo("response:1")
    }
}
