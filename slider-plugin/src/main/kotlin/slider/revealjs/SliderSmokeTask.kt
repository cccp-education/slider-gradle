package slider.revealjs

import asciidoc.kernel.revealjs.AsciidoctorJRevealJsRenderer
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
public abstract class SliderSmokeTask : DefaultTask() {
    @get:OutputDirectory
    public abstract val outputDir: DirectoryProperty

    @get:OutputFile
    public abstract val reportFile: RegularFileProperty

    @TaskAction
    public fun smoke() {
        smokeWith(AsciidoctorJRevealJsRenderer.withBundledConverter())
    }

    internal fun smokeWith(renderer: asciidoc.kernel.revealjs.RevealJsRenderer) {
        val result = SliderSmokeRunner.run(renderer, outputDir.get().asFile)
        val reportFileObj = reportFile.get().asFile
        reportFileObj.parentFile.mkdirs()
        reportFileObj.writeText(result.reportJson)
        logger.lifecycle("smokeTest: passed=${result.passed} (${result.checks.count { it.passed }}/${result.checks.size}) -> ${reportFileObj.absolutePath}")
        if (!result.passed) {
            throw GradleException(
                "slider smoke failed:\n${
                    result.checks.filterNot { it.passed }.joinToString("\n") { "${it.name}: ${it.detail}" }
                }",
            )
        }
    }
}
