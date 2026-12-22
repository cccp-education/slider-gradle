package slider.revealjs

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import slider.i18n.SliderMessages
import java.io.File

/**
 * Audits the rendered Reveal.js HTML decks against deterministic a11y and
 * structure assertions ([DeckRenderAudit]). Advisory by default; set
 * `-Pdeck.renderAuditStrict=true` to fail the build on any finding.
 */
@DisableCachingByDefault(because = "Reads rendered HTML produced by another task")
abstract class AuditDeckRenderTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val htmlDir: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDir: DirectoryProperty

    @get:Input
    abstract val strict: Property<Boolean>

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    @TaskAction
    fun audit() {
        val htmlRoot = htmlDir.get().asFile
        val sourceRoot = sourceDir.get().asFile
        val lines = mutableListOf<String>()
        var findings = 0
        val htmlFiles =
            htmlRoot
                .listFiles { file -> file.isFile && file.extension == "html" }
                .orEmpty()
                .sortedBy { it.name }
        htmlFiles.forEach { htmlFile ->
            val sourceFile = File(sourceRoot, htmlFile.name.removeSuffix(".html") + ".adoc")
            val source = if (sourceFile.isFile) sourceFile.readText() else null
            val report = DeckRenderAudit.audit(htmlFile.name, htmlFile.readText(), source)
            findings += report.findings.size
            lines += report.summary()
        }
        if (lines.isEmpty()) {
            lines += "NO_HTML $htmlRoot"
        }
        val file = reportFile.get().asFile
        file.parentFile.mkdirs()
        file.writeText(lines.joinToString("\n", postfix = "\n"))
        logger.lifecycle("auditDeckRender: ${htmlFiles.size} deck(s), $findings finding(s) -> ${file.absolutePath}")
        if (findings > 0 && strict.get()) {
            throw GradleException("Deck render audit failed with $findings finding(s):\n${lines.joinToString("\n")}")
        }
    }
}

object DeckRenderAuditTaskRegistrar {
    const val TASK_AUDIT_DECK_RENDER = "auditDeckRender"

    fun register(project: Project) {
        val lang = SliderMessages.resolveLanguage(project)
        project.tasks.register<AuditDeckRenderTask>(TASK_AUDIT_DECK_RENDER) {
            group = SliderMessages.get("task.group.verify", lang)
            description = SliderMessages.get("task.auditDeckRender.description", lang)
            dependsOn(RevealJsTaskRegistrar.TASK_ASCIIDOCTOR_REVEALJS)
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
        }
    }
}
