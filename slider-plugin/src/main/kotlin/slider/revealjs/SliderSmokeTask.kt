package slider.revealjs

import asciidoc.kernel.AsciiDocSource
import asciidoc.kernel.revealjs.AsciidoctorJRevealJsRenderer
import asciidoc.kernel.revealjs.RevealJsOptions
import asciidoc.kernel.revealjs.RevealJsOutcome
import asciidoc.kernel.revealjs.RevealJsRequest
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * Deliverable smoke (GBL-019 US-6 — slider): renders a real reduced deck and
 * every language of the N0 `LanguageCatalog` (22 languages, RTL `ar`/`ur`/`fa`)
 * with the bundled AsciidoctorJ engine and asserts usage properties on the
 * produced HTML (non-blank, >= 2 slides, speaker notes, render audit green,
 * document language, RTL direction). Writes `build/smoke/report.json`.
 * Excluded from `check` (run explicitly, wired in CI).
 */
@DisableCachingByDefault(because = "Runs the real Reveal.js converter on fixture decks")
abstract class SliderSmokeTask : DefaultTask() {
    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    @TaskAction
    fun smoke() {
        val output = outputDir.get().asFile
        val renderDir = output.resolve("render")
        renderDir.mkdirs()
        val fixture =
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
            """.trimIndent()

        val renderer = AsciidoctorJRevealJsRenderer.withBundledConverter()
        val result =
            renderer.render(
                RevealJsRequest(
                    source = AsciiDocSource(text = fixture, path = "smoke-deck.adoc"),
                    outputDir = renderDir,
                    options = RevealJsOptions(theme = "sky"),
                    language = "en",
                ),
            )
        if (result.outcome !is RevealJsOutcome.Rendered) {
            val reason = (result.outcome as? RevealJsOutcome.Degraded)?.reason ?: "render failed"
            throw GradleException("slider smoke render failed: $reason")
        }
        val htmlFile = result.htmlFile ?: throw GradleException("slider smoke produced no HTML")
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

        val checks =
            listOf(
                SmokeCheck("html-non-blank", html.isNotBlank(), "${html.length} chars"),
                SmokeCheck("reveal-container", html.contains("class=\"reveal\""), "reveal container"),
                SmokeCheck("at-least-two-slides", slideCount >= 2, "$slideCount section(s)"),
                SmokeCheck("speaker-notes", html.contains("class=\"notes\""), "aside.notes"),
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
        val reportFileObj = reportFile.get().asFile
        reportFileObj.parentFile.mkdirs()
        reportFileObj.writeText(renderReport(passed, checks))
        logger.lifecycle("smokeTest: passed=$passed (${checks.count { it.passed }}/${checks.size}) -> ${reportFileObj.absolutePath}")
        if (!passed) {
            throw GradleException("slider smoke failed:\n${checks.filterNot { it.passed }.joinToString("\n") { "${it.name}: ${it.detail}" }}")
        }
    }

    private data class SmokeCheck(
        val name: String,
        val passed: Boolean,
        val detail: String,
    )

    private fun renderReport(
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
