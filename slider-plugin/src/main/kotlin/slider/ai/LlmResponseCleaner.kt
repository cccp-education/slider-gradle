package slider.ai

/**
 * Pure cleaner for raw LLM deck-context responses: strips markdown code fences
 * (```json / ```) and trims surrounding whitespace.
 */
object LlmResponseCleaner {
    fun stripCodeFence(raw: String): String =
        raw
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
}
