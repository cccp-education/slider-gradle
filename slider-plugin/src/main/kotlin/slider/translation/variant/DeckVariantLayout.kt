package slider.translation.variant

/**
 * Pure naming contract for translated deck variants.
 *
 * Mirrors the historical `DeckTranslator.buildOutputFile` convention:
 * `<slug>_<lang>-deck.adoc`, with `_<lang>` stripped from the base when the
 * source file already carries a two-letter language suffix.
 */
public object DeckVariantLayout {
    public const val DECK_SUFFIX: String = "-deck.adoc"

    private val LANG_SUFFIX = Regex("_[a-zA-Z]{2}$")
    private val VARIANT_LANGUAGE = Regex("_([a-z]{2})-deck\\.(?:adoc|html)$")

    public fun variantFileName(
        sourceFileName: String,
        targetLanguage: String,
    ): String {
        require(targetLanguage.isNotBlank()) { "targetLanguage must not be blank" }
        val lang = targetLanguage.trim().lowercase()
        return if (sourceFileName.endsWith(DECK_SUFFIX)) {
            val base = sourceFileName.removeSuffix(DECK_SUFFIX)
            val cleanBase =
                if (LANG_SUFFIX.containsMatchIn(base)) {
                    LANG_SUFFIX.replace(base, "")
                } else {
                    base
                }
            "${cleanBase}_$lang$DECK_SUFFIX"
        } else {
            sourceFileName.replace(Regex("\\.adoc$"), "_$lang.adoc")
        }
    }

    public fun languageOf(variantFileName: String): String? = VARIANT_LANGUAGE.find(variantFileName)?.groupValues?.get(1)
}
