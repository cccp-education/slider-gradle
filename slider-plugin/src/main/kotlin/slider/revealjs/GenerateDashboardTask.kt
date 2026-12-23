package slider.revealjs

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Typed, cacheable task that writes the presentations hub (`slides.json` and
 * `index.html`) into the rendered output directory, or removes stale hub files
 * when the hub is disabled.
 */
@CacheableTask
abstract class GenerateDashboardTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Input
    abstract val dashboardEnabled: Property<Boolean>

    @get:Optional
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val dashboardTemplate: RegularFileProperty

    @TaskAction
    fun generate() {
        val output = outputDir.get().asFile
        output.mkdirs()
        val indexFile = output.resolve("index.html")
        val slidesJsonFile = output.resolve("slides.json")
        if (!dashboardEnabled.get()) {
            indexFile.delete()
            slidesJsonFile.delete()
            logger.lifecycle(
                "generateDashboard: disabled (enable with -Pslider.dashboard=true, " +
                    "slider { dashboard = true } or slides-context.yml dashboard: true)",
            )
            return
        }
        val metas = SlideMetadataScanner.scan(sourceDir.get().asFile)
        slidesJsonFile.writeText(DashboardJsonSerializer.serialize(metas))
        val template = dashboardTemplate.orNull?.asFile
        if (template != null) {
            template.copyTo(indexFile, overwrite = true)
        } else {
            indexFile.writeText(DashboardHtmlRenderer.render(metas))
        }
        logger.lifecycle("generateDashboard: ${metas.size} presentation(s) -> ${indexFile.absolutePath}")
    }
}
