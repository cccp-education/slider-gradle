package slider.ai

/**
 * Pure formatter for RAG retrieval matches: each match is rendered as
 * `### source: <source>` followed by its text, matches separated by a rule.
 */
object RagContextFormatter {
    const val SEPARATOR: String = "\n\n---\n\n"

    fun format(matches: List<Pair<String?, String>>): String =
        matches.joinToString(separator = SEPARATOR) { (source, text) ->
            "### source: ${source ?: "unknown"}\n$text"
        }
}
