package slider.translation

import slider.i18n.SliderMessages
import java.io.File

public data class TranslateDeckRun(
    val outcome: TranslationOutcome,
    val written: List<Pair<String, File>>,
)

public object TranslateDeckRunner {
    public fun run(
        source: TranslateDeckSource,
        adapter: LanguageModelAdapter,
        lang: String,
        outputDir: File = source.contextFile.parentFile,
        log: (String) -> Unit = {},
        logError: (String) -> Unit = {},
    ): TranslateDeckRun {
        val request =
            TranslationRequest(
                sourceDeck = source.sourceDeck,
                targetLanguages = source.targetLanguages,
            )
        val plan = DeckTranslationPlan.from(request)
        if (plan.tasks.isEmpty()) {
            log(SliderMessages.format("task.translateDeck.noTargets", lang, source.sourceDeck.languageCode))
            return TranslateDeckRun(TranslationOutcome.EMPTY, emptyList())
        }
        log(SliderMessages.format("task.translateDeck.translating", lang, source.sourceDeck.subject, plan.sourceLanguage, plan.tasks.size))
        log(SliderMessages.format("task.translateDeck.targets", lang, plan.tasks.map { it.to }))
        val outcome = DeckTranslator(adapter, source.adocContent).translate(plan)
        val written = TranslateDeckWriter.write(outcome, outputDir)
        written.forEach { (target, adocOut) ->
            log(SliderMessages.format("task.translateDeck.translated", lang, target, adocOut.name))
        }
        outcome.failures().forEach { failure ->
            logError(SliderMessages.format("task.translateDeck.failed", lang, failure.targetLanguage, failure.errorMessage))
        }
        log(SliderMessages.format("task.translateDeck.summary", lang, outcome.summary()))
        return TranslateDeckRun(outcome, written)
    }
}
