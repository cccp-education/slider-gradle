package slider.export

import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import slider.i18n.SliderMessages
import slider.revealjs.RevealJsTaskRegistrar
import java.io.File

/**
 * Unified export task: copies rendered HTML and exports PDF/PNG through the
 * configured [DeckExportBackend] (Playwright by default).
 */
@DisableCachingByDefault(because = "Exports rendered PDF/PNG artifacts through a browser; not deterministic across browser versions.")
abstract class ExportDeckTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val htmlDir: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Input
    abstract val formats: Property<String>

    @get:Input
    abstract val printTheme: Property<String>

    @get:Internal
    var backendFactory: () -> DeckExportBackend = { PlaywrightDeckExportBackend() }

    @TaskAction
    fun export() {
        val plan =
            DeckExportPlanner.plan(
                htmlRoot = htmlDir.get().asFile,
                sourceRoot = sourceDir.get().asFile,
                outputDir = outputDir.get().asFile,
                formats = DeckExportFormat.parse(formats.get()),
            )
        val backend = backendFactory()
        try {
            val report = DeckExportRunner.run(plan, backend, DeckPrintTheme.parse(printTheme.get()))
            val reportFile = File(outputDir.get().asFile, "export-report.txt")
            reportFile.parentFile.mkdirs()
            reportFile.writeText(report.render())
            logger.lifecycle("exportDeck: ${report.exportedCount} export(s) -> ${outputDir.get().asFile.absolutePath}")
        } finally {
            backend.close()
        }
    }
}

object ExportDeckTaskRegistrar {
    const val TASK_EXPORT_DECK = "exportDeck"

    fun register(project: Project) {
        project.tasks.register<ExportDeckTask>(TASK_EXPORT_DECK) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.generate", lang)
            description = SliderMessages.get("task.exportDeck.description", lang)
            dependsOn(RevealJsTaskRegistrar.TASK_ASCIIDOCTOR_REVEALJS)
            htmlDir.set(project.layout.buildDirectory.dir("docs/asciidocRevealJs"))
            sourceDir.set(project.layout.projectDirectory.dir("slides/misc"))
            outputDir.set(project.layout.buildDirectory.dir("slider/export"))
            formats.set(project.providers.gradleProperty("deck.exportFormats").orElse("html,pdf,png,pptx,handout,single,zip"))
            printTheme.set(project.providers.gradleProperty("deck.printTheme").orElse("print"))
        }
    }
}
