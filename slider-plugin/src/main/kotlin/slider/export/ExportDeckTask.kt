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
public abstract class ExportDeckTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val htmlDir: DirectoryProperty

    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val sourceDir: DirectoryProperty

    @get:OutputDirectory
    public abstract val outputDir: DirectoryProperty

    @get:Input
    public abstract val formats: Property<String>

    @get:Input
    public abstract val printTheme: Property<String>

    @get:Internal
    public var backendFactory: () -> DeckExportBackend = { PlaywrightDeckExportBackend() }

    @TaskAction
    public fun export() {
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
            val jsonReportFile = File(outputDir.get().asFile, "export-report.json")
            jsonReportFile.writeText(report.toJson() + "\n")
            logger.lifecycle("exportDeck: ${report.exportedCount} export(s) -> ${outputDir.get().asFile.absolutePath}")
        } finally {
            backend.close()
        }
    }
}

public object ExportDeckTaskRegistrar {
    public const val TASK_EXPORT_DECK: String = "exportDeck"

    public fun register(project: Project) {
        project.tasks.register<ExportDeckTask>(TASK_EXPORT_DECK) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.generate", lang)
            description = SliderMessages.get("task.exportDeck.description", lang)
            dependsOn(RevealJsTaskRegistrar.TASK_ASCIIDOCTOR_REVEALJS)
            // `generateDashboard` is a finalizer of asciidoctorRevealJs and also
            // writes into the rendered output directory (hub HTML/sidecars);
            // ordering it before export keeps Gradle's implicit-dependency check
            // green when the hub is enabled.
            mustRunAfter(RevealJsTaskRegistrar.TASK_DASHBOARD_SLIDES_BUILD)
            htmlDir.set(project.layout.buildDirectory.dir("docs/asciidocRevealJs"))
            sourceDir.set(project.layout.projectDirectory.dir("slides/misc"))
            outputDir.set(project.layout.buildDirectory.dir("slider/export"))
            val dslExport =
                project.extensions
                    .findByType(slider.extension.SliderExtension::class.java)
                    ?.export
            formats.set(
                ExportConfigResolver.resolveFormats(
                    project.findProperty(ExportConfigResolver.FORMATS_PROPERTY)?.toString(),
                    dslExport?.formats?.orNull,
                ),
            )
            printTheme.set(
                ExportConfigResolver.resolvePrintTheme(
                    project.findProperty(ExportConfigResolver.PRINT_THEME_PROPERTY)?.toString(),
                    dslExport?.printTheme?.orNull,
                ),
            )
        }
    }
}
