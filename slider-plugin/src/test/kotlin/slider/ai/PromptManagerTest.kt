package slider.ai

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import slider.AuthorContext
import slider.DeckContext
import slider.NotesConfiguration
import slider.PageNotesStyle
import slider.RevealJsContext
import slider.SlideHint

class PromptManagerTest {
    private val context =
        DeckContext(
            subject = "Kotlin Coroutines",
            audience = "intermediate developers",
            duration = 60,
            languageCode = "fr",
            outputFile = "kotlin-coroutines-deck_fr.adoc",
            author = AuthorContext("cheroliv", "cheroliv@example.com"),
            revealjs = RevealJsContext(theme = "sky", transition = "fade", slideNumber = "c/t"),
            notes = NotesConfiguration(speakerNotes = true, pageNotes = true, pageNotesStyle = PageNotesStyle.DETAILED),
            slides =
                listOf(
                    SlideHint(
                        title = "Agenda",
                        speakerHint = "Present the plan.",
                        pageNotesHint = "List prerequisites.",
                        transition = "zoom",
                        autoAnimate = true,
                        autoAnimateEasing = "ease-in-out",
                        autoAnimateDuration = 1.5,
                    ),
                    SlideHint(title = "Summary"),
                ),
        )

    @Test
    fun `context system prompt carries the output contract`() {
        assertThat(AssistantManager.PromptManager.contextSystemPrompt)
            .contains("E-3PO")
            .contains("\"subject\"")
            .contains("Agenda slide")
            .contains("Summary/Conclusion")
    }

    @Test
    fun `deck system prompt carries the asciidoc contract`() {
        assertThat(AssistantManager.PromptManager.deckSystemPrompt)
            .contains("Output raw AsciiDoc ONLY")
            .contains(":revealjs_theme:")
            .contains("%auto-animate")
            .contains("[NOTE.speaker]")
    }

    @Test
    fun `context user message includes subject language author and rag`() {
        val message =
            AssistantManager.PromptManager.contextUserMessage(
                subject = "Kotlin Coroutines",
                language = "fr",
                authorName = "cheroliv",
                authorEmail = "cheroliv@example.com",
                ragContext = "example chunk",
            )
        assertThat(message)
            .contains("Subject : Kotlin Coroutines")
            .contains("Language: fr")
            .contains("Author name : cheroliv")
            .contains("Author email: cheroliv@example.com")
            .contains("## Relevant examples from the project")
            .contains("example chunk")
            .contains("Return ONLY the JSON object")
    }

    @Test
    fun `context user message omits the rag section when empty`() {
        val message =
            AssistantManager.PromptManager.contextUserMessage("Subject", "en", "A", "a@b.c", "")
        assertThat(message).doesNotContain("Relevant examples from the project")
        assertThat(message).contains("Language: en")
    }

    @Test
    fun `deck user message includes every context and slide hint field`() {
        val message = AssistantManager.PromptManager.deckUserMessage(context, "syntax sample")
        assertThat(message)
            .contains("Subject   : Kotlin Coroutines")
            .contains("Audience  : intermediate developers")
            .contains("Duration  : 60 minutes")
            .contains("Language  : fr")
            .contains("OutputFile: kotlin-coroutines-deck_fr.adoc")
            .contains("Name  : cheroliv")
            .contains("Email : cheroliv@example.com")
            .contains("theme        : sky")
            .contains("transition   : fade")
            .contains("speakerNotes   : true")
            .contains("pageNotesStyle : DETAILED")
            .contains("- title: Agenda")
            .contains("transition: zoom")
            .contains("autoAnimate: true")
            .contains("autoAnimateEasing: ease-in-out")
            .contains("autoAnimateDuration: 1.5")
            .contains("speakerHint: Present the plan.")
            .contains("pageNotesHint: List prerequisites.")
            .contains("- title: Summary")
            .contains("## AsciiDoc syntax reference examples")
            .contains("syntax sample")
    }

    @Test
    fun `deck user message handles empty slides and empty rag`() {
        val message =
            AssistantManager.PromptManager.deckUserMessage(
                context.copy(slides = emptyList()),
                "",
            )
        assertThat(message).contains("No slide hints provided")
        assertThat(message).doesNotContain("AsciiDoc syntax reference examples")
    }
}
