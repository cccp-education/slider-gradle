package slider.translation

import contracts.i18n.LanguageCatalog
import slider.DeckContext
import slider.SliderConfig.yamlMapper
import slider.i18n.SliderMessages
import java.io.File

public data class TranslateDeckSource(
    val contextFile: File,
    val sourceDeck: DeckContext,
    val adocFile: File,
    val adocContent: String,
    val targetLanguages: List<String>,
)

public object TranslateDeckInputs {
    public fun parseTargetLanguages(raw: String?): List<String> =
        raw
            ?.split(",")
            ?.map { it.trim().lowercase() }
            ?.filter { it.isNotEmpty() }
            ?: LanguageCatalog.supportedCodes().toList()

    public fun resolve(
        deckContextPath: String,
        deckAdocPath: String?,
        targetLanguagesRaw: String?,
        lang: String,
    ): TranslateDeckSource {
        val contextFile =
            File(deckContextPath)
                .also { require(it.exists()) { SliderMessages.format("translate.error.deckContextNotFound", lang, deckContextPath) } }

        val sourceDeck: DeckContext = yamlMapper.readValue(contextFile, DeckContext::class.java)
        sourceDeck.requireValidLanguage()

        val adocFile =
            deckAdocPath?.let(::File)
                ?: contextFile.parentFile.resolve(sourceDeck.outputFile)
        require(adocFile.exists()) {
            SliderMessages.format("translate.error.adocNotFound", lang, adocFile.absolutePath)
        }

        return TranslateDeckSource(
            contextFile = contextFile,
            sourceDeck = sourceDeck,
            adocFile = adocFile,
            adocContent = adocFile.readText(),
            targetLanguages = parseTargetLanguages(targetLanguagesRaw),
        )
    }
}

public object TranslateDeckWriter {
    public fun write(
        outcome: TranslationOutcome,
        outputDir: File,
    ): List<Pair<String, File>> {
        val written = mutableListOf<Pair<String, File>>()
        outcome.translatedResults().forEach { result ->
            val ctxFile =
                outputDir.resolve(
                    result.translatedDeck.outputFile.replace(".adoc", "-context.yml"),
                )
            yamlMapper.writeValue(ctxFile, result.translatedDeck)

            val adocOut = outputDir.resolve(result.translatedDeck.outputFile)
            adocOut.writeText(result.translatedAdoc)
            written += result.targetLanguage to adocOut
        }
        return written
    }
}
