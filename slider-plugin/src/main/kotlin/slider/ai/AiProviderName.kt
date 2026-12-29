package slider.ai

/**
 * Pure provider selection helpers (no Gradle, no I/O).
 */
public object AiProviderName {
    public const val DEFAULT: String = "ollama"

    public fun normalize(raw: String?): String = (raw ?: DEFAULT).lowercase().trim()
}
