package slider.revealjs

import asciidoc.kernel.AsciiDocSource
import asciidoc.kernel.revealjs.RevealJsOptions
import asciidoc.kernel.revealjs.RevealJsOutcome
import asciidoc.kernel.revealjs.RevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsRequest
import org.gradle.api.GradleException
import java.io.File

public data class SmokeCheck(
    val name: String,
    val passed: Boolean,
    val detail: String,
)

public data class SmokeRunResult(
    val passed: Boolean,
    val checks: List<SmokeCheck>,
    val reportJson: String,
)

/**
 * Deliverable smoke runner (GBL-019): renders the base deck and the whole
 * 22-language matrix through a [RevealJsRenderer] and evaluates the usage
 * properties. Pure orchestration over the renderer port — unit-testable with
 * a fake renderer.
 */
public object SliderSmokeRunner {
    private const val BASE_FIXTURE =
        """
        = Slider Deliverable Smoke
        :revealjs_theme: sky

        == First Slide
        [NOTE.speaker]
        --
        Speaker note one.
        --

        * Point A
        * Point B

        == Second Slide
        Content two.
        """

    public fun run(
        renderer: RevealJsRenderer,
        output: File,
    ): SmokeRunResult {
        val renderDir = output.resolve("render")
        renderDir.mkdirs()
        val fixture = BASE_FIXTURE.trimIndent()
        val baseResult =
            renderer.render(
                RevealJsRequest(
                    source = AsciiDocSource(text = fixture, path = "smoke-deck.adoc"),
                    outputDir = renderDir,
                    options = RevealJsOptions(theme = "sky"),
                    language = "en",
                ),
            )
        if (baseResult.outcome !is RevealJsOutcome.Rendered) {
            val reason = (baseResult.outcome as? RevealJsOutcome.Degraded)?.reason ?: "render failed"
            throw GradleException("slider smoke render failed: $reason")
        }
        val htmlFile = baseResult.htmlFile ?: throw GradleException("slider smoke produced no HTML")
        val html = htmlFile.readText()
        val audit = DeckRenderAudit.audit(htmlFile.name, html, fixture)
        val slideCount = Regex("<section").findAll(html).count()

        val languageCases = SliderSmokeLanguages.cases()
        val rendered = mutableListOf<SmokeLanguageCase>()
        val auditFailures = mutableListOf<String>()
        val langMismatches = mutableListOf<String>()
        val rtlFailures = mutableListOf<String>()
        languageCases.forEach { case ->
            val settings =
                RevealJsRenderSettings.from(
                    attributes = emptyMap(),
                    rightToLeft = case.rtl,
                    buildGradleFile = "smoke",
                    capabilities = renderer.capabilities,
                )
            val languageResult =
                renderer.render(
                    RevealJsRequest(
                        source =
                            AsciiDocSource(
                                text = case.fixture,
                                path = case.sourceFileName,
                                attributes = settings.attributes,
                            ),
                        outputDir = renderDir,
                        options = settings.options,
                        language = case.code,
                    ),
                )
            val languageHtml = languageResult.htmlFile
            if (languageResult.isRendered && languageHtml != null) {
                rendered += case
                val renderedHtml = languageHtml.readText()
                val languageAudit = DeckRenderAudit.audit(languageHtml.name, renderedHtml, case.fixture)
                if (!languageAudit.passed) {
                    auditFailures += languageAudit.summary()
                }
                if (!renderedHtml.contains(SliderSmokeLanguages.htmlLangMarker(case.code))) {
                    langMismatches += case.code
                }
                if (case.rtl && !renderedHtml.contains("rtl: true")) {
                    rtlFailures += case.code
                }
            }
        }
        val rtlCodes = SliderSmokeLanguages.rtlCodes(languageCases)
        val renderedCodes = rendered.map { it.code }.toSet()
        val missingRtl = rtlCodes.filterNot { it in renderedCodes }
        val expectedLanguages = languageCases.size
        val languageAuditDetail =
            if (auditFailures.isEmpty()) {
                "$expectedLanguages/$expectedLanguages audits green"
            } else {
                auditFailures.joinToString("; ")
            }
        val htmlLangDetail =
            if (langMismatches.isEmpty()) {
                "$expectedLanguages/$expectedLanguages <html lang> match"
            } else {
                "missing lang: ${langMismatches.joinToString(",")}"
            }
        val rtlDetail =
            if (rtlFailures.isEmpty() && missingRtl.isEmpty()) {
                "${rtlCodes.size}/${rtlCodes.size} RTL languages (${rtlCodes.joinToString(",")}) rendered with rtl: true"
            } else {
                "rtl failures=${rtlFailures.joinToString(",")} missing=${missingRtl.joinToString(",")}"
            }
        val referencedAssets =
            Regex("""reveal\.js/[A-Za-z0-9._/-]+\.[A-Za-z0-9]+""")
                .findAll(html)
                .map { match -> match.value }
                .distinct()
                .toList()
        val missingAssets = referencedAssets.filterNot { reference -> renderDir.resolve(reference).isFile }
        val runtimeAssetsDetail =
            if (missingAssets.isEmpty()) {
                "${referencedAssets.size} referenced reveal.js asset(s) copied"
            } else {
                "missing: ${missingAssets.joinToString(",")}"
            }
        val checks =
            listOf(
                SmokeCheck("html-non-blank", html.isNotBlank(), "${html.length} chars"),
                SmokeCheck("reveal-container", html.contains("class=\"reveal\""), "reveal container"),
                SmokeCheck("at-least-two-slides", slideCount >= 2, "$slideCount section(s)"),
                SmokeCheck("speaker-notes", html.contains("class=\"notes\""), "aside.notes"),
                SmokeCheck("runtime-assets", missingAssets.isEmpty(), runtimeAssetsDetail),
                SmokeCheck("render-audit", audit.passed, audit.summary()),
                SmokeCheck(
                    "languages-rendered",
                    rendered.size == expectedLanguages,
                    "${rendered.size}/$expectedLanguages languages rendered",
                ),
                SmokeCheck("languages-audit", auditFailures.isEmpty(), languageAuditDetail),
                SmokeCheck("languages-html-lang", langMismatches.isEmpty(), htmlLangDetail),
                SmokeCheck("rtl-languages", rtlFailures.isEmpty() && missingRtl.isEmpty(), rtlDetail),
            )
        val passed = checks.all { it.passed }
        return SmokeRunResult(passed, checks, renderReport(passed, checks))
    }

    public fun renderReport(
        passed: Boolean,
        checks: List<SmokeCheck>,
    ): String =
        buildString {
            appendLine("{")
            appendLine("  \"deliverable\": \"revealjs-html\",")
            appendLine("  \"passed\": $passed,")
            appendLine("  \"checks\": [")
            checks.forEachIndexed { index, check ->
                val comma = if (index == checks.lastIndex) "" else ","
                appendLine(
                    "    {\"name\": \"${check.name}\", \"passed\": ${check.passed}, \"detail\": \"${check.detail.replace("\"", "'")}\"}$comma",
                )
            }
            appendLine("  ]")
            appendLine("}")
        }
}
