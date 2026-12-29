package slider.translation

import codebase.koog.llm.service.LlmBuildService
import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.provider.Property
import org.gradle.api.services.ServiceReference
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.options.Option
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import slider.Slides.RevealJsSlides.TASK_TRANSLATE_DECK
import slider.ai.AssistantManager.aiProvider
import slider.ai.AssistantManager.resolveModel
import slider.i18n.SliderMessages

/**
 * Gradle task: `translateDeck`
 *
 * Takes a source deck (deck-context.yml + associated .adoc file) and
 * translates it into the 22 supported languages from the N0 `LanguageCatalog`
 * (or a custom subset via `-Ptarget.languages`).
 *
 * Required properties:
 *   `-Pdeck.context=<path>`     path to the source deck-context.yml
 *
 * Optional properties:
 *   `-Pdeck.adoc=<path>`        path to the source .adoc file (defaults
 *                               to the deck context's outputFile resolved
 *                               against slides/misc/)
 *   `-Ptarget.languages=en,zh`  comma-separated target ISO 639-1 codes
 *                               (defaults to all 22 LanguageCatalog codes)
 *   `-Pai.provider=<provider>`  ollama (default) | gemini | mistral | huggingface
 *
 * Usage:
 *   ./gradlew translateDeck -Pdeck.context=slides/misc/kotlin-deck-context.yml
 *   ./gradlew translateDeck -Pdeck.context=slides/misc/kotlin-deck-context.yml -Ptarget.languages=en,ar
 *
 * Outputs (in slides/misc/):
 *   - <slug>_<lang>-deck-context.yml  (translated DeckContext per language)
 *   - <slug>_<lang>-deck.adoc         (translated AsciiDoc per language)
 */
@DisableCachingByDefault(because = "LLM call is non-deterministic")
public abstract class TranslateDeckTask : DefaultTask() {
    @get:ServiceReference
    public abstract val llmService: Property<LlmBuildService>

    @set:Option(option = "deck.context", description = "Path to the source deck-context.yml")
    @get:Input
    public lateinit var deckContextPath: String

    @set:Option(option = "deck.adoc", description = "Path to the source .adoc file (optional)")
    @get:Input
    @get:Optional
    public var deckAdocPath: String? = null

    @set:Option(option = "target.languages", description = "Comma-separated target ISO 639-1 codes")
    @get:Input
    @get:Optional
    public var targetLanguagesRaw: String? = null

    @TaskAction
    public fun run() {
        val lang = SliderMessages.resolveLanguage(project)

        val source = TranslateDeckInputs.resolve(deckContextPath, deckAdocPath, targetLanguagesRaw, lang)
        val plan = DeckTranslationPlan.from(TranslationRequest(source.sourceDeck, source.targetLanguages))
        if (plan.tasks.isEmpty()) {
            val noOpAdapter =
                object : LanguageModelAdapter {
                    override fun translate(
                        deckContext: slider.DeckContext,
                        adocContent: String,
                        sourceLanguage: String,
                        targetLanguage: String,
                    ): String? = null
                }
            TranslateDeckRunner.run(
                source = source,
                adapter = noOpAdapter,
                lang = lang,
                log = logger::lifecycle,
                logError = logger::error,
            )
            return
        }
        slider.ai.AiOptIn.requireEnabled(project, TASK_TRANSLATE_DECK)
        val provider = project.aiProvider
        val model = project.resolveModel(provider, llmService)
        val adapter = OllamaLanguageModelAdapter(model)
        logger.lifecycle(SliderMessages.format("task.translateDeck.provider", lang, provider))

        TranslateDeckRunner.run(
            source = source,
            adapter = adapter,
            lang = lang,
            log = logger::lifecycle,
            logError = logger::error,
        )
    }
}

/**
 * Registers the `translateDeck` task on the project.
 */
public fun Project.registerTranslateDeckTask() {
    val llmServiceProvider =
        slider.ai.AssistantManager.run {
            this@registerTranslateDeckTask.registerLlmBuildService()
        }
    tasks.register<TranslateDeckTask>(TASK_TRANSLATE_DECK) {
        val lang = SliderMessages.resolveLanguage(this@registerTranslateDeckTask)
        group = SliderMessages.get("task.group.translator", lang)
        description = SliderMessages.get("task.translateDeck.description", lang)

        project.findProperty("deck.context")?.let { deckContextPath = it.toString() }
        project.findProperty("deck.adoc")?.let { deckAdocPath = it.toString() }
        project.findProperty("target.languages")?.let { targetLanguagesRaw = it.toString() }
        llmService.set(llmServiceProvider)
        usesService(llmServiceProvider)
    }
}
