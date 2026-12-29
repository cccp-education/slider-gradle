package slider.scaffold

public data class StarterSlide(
    val heading: String,
    val bullets: List<String>,
    val speakerNote: String,
)

public data class DeckStarterKit(
    val id: String,
    val title: String,
    val description: String,
    val slides: List<StarterSlide>,
)

/**
 * Built-in gallery of deck starter kits used by `newDeck`/`initDeck`:
 * each kit renders a ready-to-edit AsciiDoc deck following the slider
 * conventions (title, lang, Reveal.js attributes, slide sections, speaker
 * notes).
 */
public object DeckStarterKitCatalog {
    public val KITS: List<DeckStarterKit> =
        listOf(
            DeckStarterKit(
                id = "basic",
                title = "Basic deck",
                description = "Agenda, key idea and summary",
                slides =
                    listOf(
                        StarterSlide(
                            "Agenda",
                            listOf("Context", "Key idea", "Takeaways"),
                            "Introduce the plan in two minutes and ask what the audience already knows.",
                        ),
                        StarterSlide(
                            "Key idea",
                            listOf("Explain the core idea here", "Add evidence or an example"),
                            "Emphasise the most common misconception about this topic.",
                        ),
                        StarterSlide(
                            "Summary and next steps",
                            listOf("Recap the main points", "Call to action"),
                            "Open the floor: what was new? what is still unclear?",
                        ),
                    ),
            ),
            DeckStarterKit(
                id = "workshop",
                title = "Workshop",
                description = "Goals, prerequisites, exercises and debrief",
                slides =
                    listOf(
                        StarterSlide(
                            "Welcome and goals",
                            listOf("What you will build", "How the session is organised"),
                            "Set expectations and mention the time budget for each exercise.",
                        ),
                        StarterSlide(
                            "Prerequisites",
                            listOf("Tools to install", "Repository to clone", "Useful references"),
                            "Check that everyone has a working environment before starting.",
                        ),
                        StarterSlide(
                            "Exercise 1",
                            listOf("Step-by-step instructions", "Expected result"),
                            "Walk through the first exercise together, then let participants continue on their own.",
                        ),
                        StarterSlide(
                            "Exercise 2",
                            listOf("Extend the first exercise", "Share your result"),
                            "Invite participants to compare solutions and highlight differences.",
                        ),
                        StarterSlide(
                            "Debrief",
                            listOf("What worked", "What was difficult", "Next steps"),
                            "Collect feedback and point to follow-up material.",
                        ),
                    ),
            ),
            DeckStarterKit(
                id = "showcase",
                title = "Product showcase",
                description = "Problem, solution, demo, results and next steps",
                slides =
                    listOf(
                        StarterSlide(
                            "The problem",
                            listOf("Who is affected", "Why it matters now"),
                            "Start with a concrete story the audience can relate to.",
                        ),
                        StarterSlide(
                            "Our solution",
                            listOf("Core capability", "Differentiators"),
                            "Keep the solution focused on outcomes, not implementation details.",
                        ),
                        StarterSlide(
                            "Demo",
                            listOf("Live walkthrough", "Key workflow"),
                            "Keep a backup recording in case the live demo fails.",
                        ),
                        StarterSlide(
                            "Results",
                            listOf("Measured impact", "Customer quote"),
                            "Use one strong metric and one human proof point.",
                        ),
                        StarterSlide(
                            "Next steps",
                            listOf("Roadmap", "How to try it"),
                            "End with a single clear call to action.",
                        ),
                    ),
            ),
            DeckStarterKit(
                id = "talk",
                title = "Conference talk",
                description = "Hook, context, key idea, evidence and call to action",
                slides =
                    listOf(
                        StarterSlide(
                            "Hook",
                            listOf("A striking fact or question"),
                            "Open with a strong question and pause for a moment.",
                        ),
                        StarterSlide(
                            "Context",
                            listOf("Why this topic matters", "Who this affects"),
                            "Frame the problem before introducing the solution.",
                        ),
                        StarterSlide(
                            "Key idea",
                            listOf("One memorable idea", "One concrete example"),
                            "Repeat the key idea at least twice during the talk.",
                        ),
                        StarterSlide(
                            "Evidence",
                            listOf("Data or experience", "Limits to acknowledge"),
                            "Be explicit about what the evidence does and does not show.",
                        ),
                        StarterSlide(
                            "Call to action",
                            listOf("What the audience should do next"),
                            "Close with one actionable takeaway.",
                        ),
                    ),
            ),
        )

    public fun find(id: String): DeckStarterKit? = KITS.firstOrNull { it.id.equals(id.trim(), ignoreCase = true) }

    public fun ids(): List<String> = KITS.map { it.id }

    public fun gallery(): String = KITS.joinToString("\n") { kit -> "${kit.id} — ${kit.title}: ${kit.description}" }

    public fun render(
        kit: DeckStarterKit,
        title: String,
        author: String? = null,
        language: String = "en",
    ): String =
        buildString {
            appendLine("= $title")
            appendLine()
            if (!author.isNullOrBlank()) appendLine(":author: $author")
            appendLine(":lang: $language")
            appendLine(":revealjs_theme: black")
            appendLine(":revealjs_transition: slide")
            appendLine(":revealjs_slideNumber: c/t")
            appendLine(":revealjs_history: true")
            appendLine(":source-highlighter: coderay")
            kit.slides.forEach { slide ->
                appendLine()
                appendLine("[.slide]")
                appendLine("== ${slide.heading}")
                appendLine()
                slide.bullets.forEach { bullet -> appendLine("* $bullet") }
                appendLine()
                appendLine("[NOTE.speaker]")
                appendLine("--")
                appendLine(slide.speakerNote)
                appendLine("--")
            }
        }
}

public object DeckSlug {
    public fun slugify(name: String): String =
        name
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
}
