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
 * Deliverable smoke (GBL-019 US-6 — slider): renders a real reduced deck with
 * the bundled AsciidoctorJ engine and asserts usage properties on the produced
 * HTML (non-blank, >= 2 slides, speaker notes, render audit green). Writes
 * `build/smoke/report.json`. Excluded from `check` (run explicitly).
 */
@DisableCachingByDefault(because = "Runs the real Reveal.js converter on a fixture deck")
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

        val rtlFixture =
            """
            = Slider Deliverable Smoke RTL
            :revealjs_theme: sky
            :revealjs_direction: rtl

            == Première diapositive
            [NOTE.speaker]
            --
            Note d'orateur.
            --

            Contenu.
            """.trimIndent()
        val rtlSettings =
            RevealJsRenderSettings.from(
                attributes = emptyMap(),
                rightToLeft = true,
                buildGradleFile = "smoke",
                capabilities = renderer.capabilities,
            )
        val rtlResult =
            renderer.render(
                RevealJsRequest(
                    source = AsciiDocSource(text = rtlFixture, path = "smoke-rtl.adoc", attributes = rtlSettings.attributes),
                    outputDir = renderDir,
                    options = rtlSettings.options,
                    language = "ar",
                ),
            )
        val rtlHtml = (rtlResult.htmlFile ?: throw GradleException("slider smoke produced no RTL HTML")).readText()
        val rtlAudit = DeckRenderAudit.audit("smoke-rtl.html", rtlHtml, rtlFixture)

        val checks =
            listOf(
                SmokeCheck("html-non-blank", html.isNotBlank(), "${html.length} chars"),
                SmokeCheck("reveal-container", html.contains("class=\"reveal\""), "reveal container"),
                SmokeCheck("at-least-two-slides", slideCount >= 2, "$slideCount section(s)"),
                SmokeCheck("speaker-notes", html.contains("class=\"notes\""), "aside.notes"),
                SmokeCheck("render-audit", audit.passed, audit.summary()),
                SmokeCheck("rtl-render", rtlResult.isRendered, "RTL deck rendered"),
                SmokeCheck("rtl-direction", rtlHtml.contains("rtl: true"), "rtl: true"),
                SmokeCheck("rtl-audit", rtlAudit.passed, rtlAudit.summary()),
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
