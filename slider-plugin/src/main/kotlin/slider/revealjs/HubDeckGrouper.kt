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
    private val LANGUAGE_SUFFIX = Regex("(?:[-_][a-z]{2})+$")

    fun baseName(slide: SlideMetadata): String {
        if (!slide.name.endsWith("-deck")) return slide.name
        val withoutDeck = slide.name.removeSuffix("-deck")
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
