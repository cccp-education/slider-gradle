package slider.revealjs

data class HubLanguageGroup(
    val baseName: String,
    val variants: List<SlideMetadata>,
)

/**
 * Groups language variants of the same deck (`<slug>_<lang>-deck.adoc`) and
 * provides the deterministic hub ordering: groups by base slug, variants by
 * language then name.
 */
object HubDeckGrouper {
    private val LANGUAGE_SUFFIX = Regex("(?:_[a-z]{2})+$")
    private val DECK_SUFFIX = Regex("-deck$")

    fun baseName(slide: SlideMetadata): String {
        val withoutDeck = DECK_SUFFIX.replace(slide.name, "")
        val withoutLanguage = LANGUAGE_SUFFIX.replace(withoutDeck, "")
        return withoutLanguage.ifBlank { slide.name }
    }

    fun group(slides: List<SlideMetadata>): List<HubLanguageGroup> =
        slides
            .groupBy { baseName(it) }
            .map { (base, variants) ->
                HubLanguageGroup(
                    baseName = base,
                    variants =
                        variants.sortedWith(
                            compareBy<SlideMetadata>({ it.language }, { it.name }),
                        ),
                )
            }.sortedBy { it.baseName }

    fun order(slides: List<SlideMetadata>): List<SlideMetadata> = group(slides).flatMap { it.variants }
}
