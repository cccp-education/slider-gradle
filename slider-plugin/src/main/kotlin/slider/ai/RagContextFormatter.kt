package slider.ai

/**
 * Pure formatter for RAG retrieval matches: each match is rendered as
 * `### source: <source>` followed by its text, matches separated by a rule.
 */
public object RagContextFormatter {
    public const val SEPARATOR: String = "\n\n---\n\n"

    public fun format(matches: List<Pair<String?, String>>): String =
        matches.joinToString(separator = SEPARATOR) { (source, text) ->
            "### source: ${source ?: "unknown"}\n$text"
        }

    /**
     * Deterministic citation trace of the retrieved sources: distinct non-blank
     * sources in match order, or `unknown` for anonymous matches.
     */
    public fun citations(matches: List<Pair<String?, String>>): List<String> =
        matches
            .map { (source, _) -> source?.takeIf { it.isNotBlank() } ?: "unknown" }
            .distinct()
}
