package slider.steps

import contracts.i18n.LanguageCatalog
import io.cucumber.java8.En
import org.assertj.core.api.Assertions.assertThat
import slider.AuthorContext
import slider.DeckContext
import slider.translation.DeckTranslationPlan
import slider.translation.DeckTranslator
import slider.translation.LanguageModelAdapter
import slider.translation.TranslationOutcome
import slider.translation.TranslationRequest
import slider.translation.variant.DeckIncompleteFinding
import slider.translation.variant.DeckRefusalFinding
import slider.translation.variant.DeckRepairResult
import slider.translation.variant.DeckVariantAnalyzer
import slider.translation.variant.DeckVariantLayout

class DeckTranslationSteps : En {
    private lateinit var sourceDeck: DeckContext
    private var caught: Throwable? = null
    private var request: TranslationRequest? = null
    private var plan: DeckTranslationPlan? = null
    private var outcome: TranslationOutcome? = null
    private var stubResponses: Map<String, String?> = emptyMap()
    private var sourceFileName: String = ""
    private var variantFileName: String? = null
    private var variantLanguage: String = "en"
    private var variantContent: String = ""
    private var sourceContent: String = ""
    private var defectCodes: List<String> = emptyList()
    private var repairResult: DeckRepairResult? = null
    private var refusals: List<DeckRefusalFinding> = emptyList()
    private var incompleteFindings: List<DeckIncompleteFinding> = emptyList()

    private val validAuthor = AuthorContext(name = "Test", email = "test@example.com")

    private fun deck(
        languageCode: String = "fr",
        subject: String = "Kotlin Coroutines",
        outputFile: String = "kotlin-deck.adoc",
    ) = DeckContext(
        subject = subject,
        audience = "developers",
        duration = 45,
        languageCode = languageCode,
        outputFile = outputFile,
        author = validAuthor,
    )

    private val sampleAdoc = """= Kotlin Coroutines
== Introduction
Welcome.
"""

    init {

        Given("a source deck in language {string}") { lang: String ->
            sourceDeck = deck(languageCode = lang)
        }

        Given("a source deck in language {string} with output file {string}") { lang: String, outFile: String ->
            sourceDeck = deck(languageCode = lang, outputFile = outFile)
        }

        Given("a source deck in language {string} with subject {string}") { lang: String, subject: String ->
            sourceDeck = deck(languageCode = lang, subject = subject)
        }

        Given("a stub LLM that returns content for {string}") { lang: String ->
            stubResponses = mapOf(lang to "= Translated content for $lang")
        }

        Given("a stub LLM that returns content for {string} and {string}") { lang1: String, lang2: String ->
            stubResponses =
                mapOf(
                    lang1 to "= Translated content for $lang1",
                    lang2 to "= Translated content for $lang2",
                )
        }

        Given("a stub LLM that returns content for {string} but null for {string}") { lang1: String, lang2: String ->
            stubResponses =
                mapOf(
                    lang1 to "= Translated content for $lang1",
                    lang2 to null,
                )
        }

        Given("a stub LLM that returns content for {string} and {string} but null for {string}") { lang1: String, lang2: String, lang3: String ->
            stubResponses =
                mapOf(
                    lang1 to "= Translated content for $lang1",
                    lang2 to "= Translated content for $lang2",
                    lang3 to null,
                )
        }

        Given("a stub LLM that returns null for {string}") { lang: String ->
            stubResponses = mapOf(lang to null)
        }

        When("a translation request is created with default targets") {
            request = TranslationRequest(sourceDeck = sourceDeck)
        }

        When("a translation request is created with targets {string}") { targets: String ->
            val langs = targets.split(",").map { it.trim() }
            request = TranslationRequest(sourceDeck = sourceDeck, targetLanguages = langs)
        }

        When("the translation request creation is attempted") {
            try {
                request = TranslationRequest(sourceDeck = sourceDeck)
            } catch (t: Throwable) {
                caught = t
            }
        }

        When("the translation request creation is attempted with targets {string}") { targets: String ->
            try {
                val langs = targets.split(",").map { it.trim() }
                request = TranslationRequest(sourceDeck = sourceDeck, targetLanguages = langs)
            } catch (t: Throwable) {
                caught = t
            }
        }

        When("the translation request creation is attempted with empty targets") {
            try {
                request = TranslationRequest(sourceDeck = sourceDeck, targetLanguages = emptyList())
            } catch (t: Throwable) {
                caught = t
            }
        }

        When("a translation plan is built from a request targeting {string}") { targets: String ->
            val langs = targets.split(",").map { it.trim() }
            val req = TranslationRequest(sourceDeck = sourceDeck, targetLanguages = langs)
            plan = DeckTranslationPlan.from(req)
        }

        When("a translation plan is built from a request targeting all supported languages") {
            val req = TranslationRequest(sourceDeck = sourceDeck)
            plan = DeckTranslationPlan.from(req)
        }

        When("the deck is translated into {string}") { targets: String ->
            val langs = targets.split(",").map { it.trim() }
            val req = TranslationRequest(sourceDeck = sourceDeck, targetLanguages = langs)
            val p = DeckTranslationPlan.from(req)
            val adapter = StubAdapter(stubResponses)
            val translator = DeckTranslator(adapter, sampleAdoc)
            outcome = translator.translate(p)
        }

        When("the deck is translated into {string} and {string}") { lang1: String, lang2: String ->
            val req = TranslationRequest(sourceDeck = sourceDeck, targetLanguages = listOf(lang1, lang2))
            val p = DeckTranslationPlan.from(req)
            val adapter = StubAdapter(stubResponses)
            val translator = DeckTranslator(adapter, sampleAdoc)
            outcome = translator.translate(p)
        }

        When("the deck is translated into {string}, {string}, and {string}") { lang1: String, lang2: String, lang3: String ->
            val req = TranslationRequest(sourceDeck = sourceDeck, targetLanguages = listOf(lang1, lang2, lang3))
            val p = DeckTranslationPlan.from(req)
            val adapter = StubAdapter(stubResponses)
            val translator = DeckTranslator(adapter, sampleAdoc)
            outcome = translator.translate(p)
        }

        Then("the request should target all LanguageCatalog supported codes") {
            assertThat(request!!.targetLanguages).containsExactlyInAnyOrderElementsOf(
                LanguageCatalog.supportedCodes().toList(),
            )
        }

        Then("the plan should contain all non-source language tasks") {
            val source = plan!!.sourceLanguage
            val expected = LanguageCatalog.supportedCodes().filter { it != source }
            assertThat(plan!!.tasks).hasSize(expected.size)
        }

        Then("the request should target exactly {int} languages") { count: Int ->
            assertThat(request!!.targetLanguages).hasSize(count)
        }

        Then("the request should target {string}") { lang: String ->
            assertThat(request!!.targetLanguages).contains(lang)
        }

        Then("the plan should contain {int} tasks") { count: Int ->
            assertThat(plan!!.tasks).hasSize(count)
        }

        Then("the plan should not contain a task from {string} to {string}") { from: String, to: String ->
            assertThat(plan!!.tasks.none { it.from == from && it.to == to }).isTrue()
        }

        Then("the plan source language should be {string}") { lang: String ->
            assertThat(plan!!.sourceLanguage).isEqualTo(lang)
        }

        Then("the translation creation should fail with a message containing {string}") { fragment: String ->
            assertThat(caught).isNotNull()
            assertThat(caught!!.message).contains(fragment)
        }

        Then("the outcome should have {int} translated results") { count: Int ->
            assertThat(outcome!!.translatedCount).isEqualTo(count)
        }

        Then("the outcome should have {int} failed results") { count: Int ->
            assertThat(outcome!!.failedCount).isEqualTo(count)
        }

        Then("the outcome should be all translated") {
            assertThat(outcome!!.isAllTranslated()).isTrue()
        }

        Then("the outcome should not be all translated") {
            assertThat(outcome!!.isAllTranslated()).isFalse()
        }

        Then("the translated deck for {string} should have language code {string}") { target: String, expectedCode: String ->
            val translated = outcome!!.translatedResults().find { it.targetLanguage == target }
            assertThat(translated).isNotNull()
            assertThat(translated!!.translatedDeck.languageCode).isEqualTo(expectedCode)
        }

        Then("the translated deck for {string} should have output file {string}") { target: String, expectedFile: String ->
            val translated = outcome!!.translatedResults().find { it.targetLanguage == target }
            assertThat(translated).isNotNull()
            assertThat(translated!!.translatedDeck.outputFile).isEqualTo(expectedFile)
        }

        Then("the translated deck for {string} should have subject {string}") { target: String, expectedSubject: String ->
            val translated = outcome!!.translatedResults().find { it.targetLanguage == target }
            assertThat(translated).isNotNull()
            assertThat(translated!!.translatedDeck.subject).isEqualTo(expectedSubject)
        }

        Then("the outcome summary should contain {string}") { fragment: String ->
            assertThat(outcome!!.summary()).contains(fragment)
        }

        Given("source deck file {string}") { name: String ->
            sourceFileName = name
        }

        Given("a variant in language {string} with content {string}") { lang: String, content: String ->
            variantLanguage = lang
            variantContent = content.replace("\\n", "\n")
        }

        Given("a source deck content {string}") { content: String ->
            sourceContent = content.replace("\\n", "\n")
        }

        When("the variant file name for {string} is computed") { target: String ->
            variantFileName = DeckVariantLayout.variantFileName(sourceFileName, target)
        }

        When("variant defects are analyzed") {
            defectCodes = DeckVariantAnalyzer.defects(variantLanguage, variantContent).map { it.code.name }
        }

        When("the variant is repaired") {
            repairResult = DeckVariantAnalyzer.repair(variantLanguage, variantContent)
        }

        When("the repaired variant is analyzed again") {
            defectCodes = DeckVariantAnalyzer.defects(variantLanguage, repairResult!!.content).map { it.code.name }
        }

        When("variant refusals are scanned") {
            refusals = DeckVariantAnalyzer.refusals(variantContent)
        }

        When("variant completeness is analyzed") {
            incompleteFindings = DeckVariantAnalyzer.incomplete(sourceContent, variantContent)
        }

        Then("the variant file name should be {string}") { expected: String ->
            assertThat(variantFileName).isEqualTo(expected)
        }

        Then("the variant should report defect {string}") { code: String ->
            assertThat(defectCodes).contains(code)
        }

        Then("the variant should not report defect {string}") { code: String ->
            assertThat(defectCodes).doesNotContain(code)
        }

        Then("the variant repair should report changed") {
            assertThat(repairResult!!.changed).isTrue()
        }

        Then("the variant repair should not report changed") {
            assertThat(repairResult!!.changed).isFalse()
        }

        Then("the repaired variant should contain {string}") { fragment: String ->
            assertThat(repairResult!!.content).contains(fragment)
        }

        Then("the repaired variant should not contain {string}") { fragment: String ->
            assertThat(repairResult!!.content).doesNotContain(fragment)
        }

        Then("the variant should report {int} refusal") { count: Int ->
            assertThat(refusals).hasSize(count)
        }

        Then("the variant should report {int} incomplete findings") { count: Int ->
            assertThat(incompleteFindings).hasSize(count)
        }
    }

    private class StubAdapter(
        private val responses: Map<String, String?>,
    ) : LanguageModelAdapter {
        override fun translate(
            deckContext: DeckContext,
            adocContent: String,
            sourceLanguage: String,
            targetLanguage: String,
        ): String? = responses[targetLanguage]
    }
}
