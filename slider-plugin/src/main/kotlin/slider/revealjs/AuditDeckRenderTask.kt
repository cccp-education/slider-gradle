package slider.revealjs

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import slider.i18n.SliderMessages

/**
 * Audits the rendered Reveal.js HTML decks against deterministic a11y and
 * structure assertions ([DeckRenderAudit]). Advisory by default; set
 * `-Pdeck.renderAuditStrict=true` to fail the build on any finding.
 */
@DisableCachingByDefault(because = "Reads rendered HTML produced by another task")
public abstract class AuditDeckRenderTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val htmlDir: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val sourceDir: DirectoryProperty

    @get:Input
    public abstract val strict: Property<Boolean>

    @get:OutputFile
    public abstract val reportFile: RegularFileProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val contrastReportFiles: ConfigurableFileCollection

    @TaskAction
    public fun audit() {
        val contrastFile = contrastReportFiles.files.firstOrNull()
        val contrast = if (contrastFile != null && contrastFile.isFile) ContrastReport.parse(contrastFile.readText()) else emptyList()
        if (strict.get() && contrast.isEmpty()) {
            throw GradleException(
                "Deck render audit failed: WCAG contrast report missing or empty — " +
                    "run ContentPlaywrightFunctionalTest (ci/playwright-fixtures.sh)",
            )
        }
        val run = DeckRenderAuditRunner.run(htmlDir.get().asFile, sourceDir.get().asFile, contrast)
        val file = reportFile.get().asFile
        file.parentFile.mkdirs()
        file.writeText(run.lines.joinToString("\n", postfix = "\n"))
        logger.lifecycle("auditDeckRender: ${run.htmlCount} deck(s), ${run.findingCount} finding(s) -> ${file.absolutePath}")
        if (run.findingCount > 0 && strict.get()) {
            throw GradleException("Deck render audit failed with ${run.findingCount} finding(s):\n${run.lines.joinToString("\n")}")
        }
    }
}

public object DeckRenderAuditTaskRegistrar {
    public const val TASK_AUDIT_DECK_RENDER: String = "auditDeckRender"

    public fun register(project: Project) {
        project.tasks.register<AuditDeckRenderTask>(TASK_AUDIT_DECK_RENDER) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.verify", lang)
            description = SliderMessages.get("task.auditDeckRender.description", lang)
            dependsOn(RevealJsTaskRegistrar.TASK_ASCIIDOCTOR_REVEALJS)
            mustRunAfter(RevealJsTaskRegistrar.TASK_DASHBOARD_SLIDES_BUILD)
            htmlDir.set(project.layout.buildDirectory.dir("docs/asciidocRevealJs"))
            sourceDir.set(project.layout.projectDirectory.dir("slides/misc"))
            strict.set(
                project.providers
                    .gradleProperty("deck.renderAuditStrict")
                    .orNull
                    ?.toBooleanStrictOrNull()
                    ?: false,
            )
            reportFile.set(project.layout.buildDirectory.file("slider/render-audit.txt"))
            contrastReportFiles.from(project.layout.buildDirectory.file("slider/contrast-report.json"))
        }
    }
}
