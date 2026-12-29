package slider.translation

/**
 * Aggregated outcome of a deck translation pipeline run.
 *
 * Wraps the list of [TranslationResult]s (one per target language) and
 * exposes convenience queries for counting, filtering, and summarising.
 *
 * @param results  one result per target language, must not be empty,
 *                 must not contain duplicate target languages.
 */
public data class TranslationOutcome(
    val results: List<TranslationResult>,
) {
    init {
        val targetLanguages = results.map { it.targetLanguage }
        require(targetLanguages.toSet().size == targetLanguages.size) {
            "TranslationOutcome.results must not contain duplicate target languages: $targetLanguages"
        }
    }

    public companion object {
        public val EMPTY: TranslationOutcome = TranslationOutcome(emptyList())

        /**
         * Factory that validates and wraps a list of results.
         */
        public fun of(results: List<TranslationResult>): TranslationOutcome = if (results.isEmpty()) EMPTY else TranslationOutcome(results)
    }

    val totalCount: Int get() = results.size

    val translatedCount: Int
        get() = results.count { it.status == TranslationStatus.TRANSLATED }

    val skippedCount: Int
        get() = results.count { it.status == TranslationStatus.SKIPPED }

    val failedCount: Int
        get() = results.count { it.status == TranslationStatus.FAILED }

    /**
     * Returns only the [TranslationResult.Translated] results.
     */
    public fun translatedResults(): List<TranslationResult.Translated> = results.filterIsInstance<TranslationResult.Translated>()

    /**
     * Returns only the [TranslationResult.Failed] results.
     */
    public fun failures(): List<TranslationResult.Failed> = results.filterIsInstance<TranslationResult.Failed>()

    /**
     * Returns the target languages of all successfully translated decks.
     */
    public fun translatedLanguages(): List<String> = translatedResults().map { it.targetLanguage }

    /**
     * True when every result is [TranslationStatus.TRANSLATED].
     */
    public fun isAllTranslated(): Boolean = results.all { it.status == TranslationStatus.TRANSLATED }

    /**
     * Human-readable summary line with counts.
     */
    public fun summary(): String = "$translatedCount translated, $skippedCount skipped, $failedCount failed (total $totalCount)"
}
