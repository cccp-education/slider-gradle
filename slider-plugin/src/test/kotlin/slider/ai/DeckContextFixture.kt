package slider.ai

import slider.AuthorContext
import slider.DeckContext

object DeckContextFixture {
    fun deck(): DeckContext =
        DeckContext(
            subject = "Demo",
            audience = "developers",
            duration = 30,
            languageCode = "fr",
            outputFile = "demo-deck.adoc",
            author = AuthorContext("A", "a@b.c"),
        )
}
