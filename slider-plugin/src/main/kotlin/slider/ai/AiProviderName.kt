package slider.ai

/**
 * Pure provider selection helpers (no Gradle, no I/O).
 */
object AiProviderName {
    const val DEFAULT: String = "ollama"

    fun normalize(raw: String?): String = (raw ?: DEFAULT).lowercase().trim()
}
