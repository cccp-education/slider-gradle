package slider.ai

import slider.DeckContext
import slider.SliderConfig.yamlMapper
import java.io.File

/**
 * Pure DeckContext parsing helpers shared by the RAG tasks.
 */
public object DeckContextParser {
    public fun parseJson(rawJson: String): DeckContext {
        val clean = LlmResponseCleaner.stripCodeFence(rawJson)
        return runCatching {
            yamlMapper.readValue(clean, DeckContext::class.java)
        }.getOrElse { e ->
            error("LLM returned invalid JSON for DeckContext: ${e.message}\nRaw response:\n$rawJson")
        }
    }

    public fun parseYamlFile(file: File): DeckContext {
        require(file.exists()) { "Deck context file not found: ${file.path}" }
        return yamlMapper.readValue(file, DeckContext::class.java)
    }
}
