package slider.ai

/**
 * Pure subject → kebab-case slug used by the default `*-deck-context.yml`
 * output path.
 */
public object DeckSlug {
    private const val ACCENTED = "àáâãäåèéêëìíîïòóôõöùúûüç"
    private const val PLAIN = "aaaaaaeeeeiiiiooooouuuuc"

    private val ACCENTS: Map<Char, Char> = ACCENTED.zip(PLAIN).toMap()

    public fun of(subject: String): String =
        subject
            .lowercase()
            .map { ACCENTS[it] ?: it }
            .joinToString("")
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
}
