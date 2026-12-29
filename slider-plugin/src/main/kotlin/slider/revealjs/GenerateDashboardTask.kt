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
import slider.SliderConfig
import slider.config.PluginConfigurationResolver
import java.io.File

/**
 * Typed, cacheable task that writes the presentations hub (`slides.json` and
 * `index.html`) into the rendered output directory, or removes stale hub files
 * when the hub is disabled.
 *
 * The dashboard cascade (CLI/properties > DSL > YAML > default) is resolved at
 * execution time, keeping configuration free of YAML reads while the config
 * file and cascade inputs remain declared for caching/up-to-date checks.
 */
@CacheableTask
public abstract class GenerateDashboardTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val sourceDir: DirectoryProperty

    @get:OutputDirectory
    public abstract val outputDir: DirectoryProperty

    @get:Input
    public abstract val dashboardProperty: Property<String>

    @get:Optional
    @get:Input
    public abstract val dashboardDsl: Property<Boolean>

    @get:Input
    public abstract val configPath: Property<String>

    @get:Optional
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val configFile: RegularFileProperty

    @get:Optional
    @get:InputFile
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val dashboardTemplate: RegularFileProperty

    @TaskAction
    public fun generate() {
        val output = outputDir.get().asFile
        output.mkdirs()
        val indexFile = output.resolve("index.html")
        val slidesJsonFile = output.resolve("slides.json")
        val path = configPath.get()
        val yamlDashboard =
            if (path.isBlank()) {
                null
            } else {
                SliderConfig.readSlidesConfigurationFile { path }.dashboard
            }
        val enabled =
            PluginConfigurationResolver.resolveBoolean(
                property = dashboardProperty.get().takeIf { it.isNotBlank() },
                dsl = dashboardDsl.orNull,
                yaml = yamlDashboard,
                default = false,
            )
        val feedFile = output.resolve("feed.xml")
        val printCssFile = output.resolve("print.css")
        if (!enabled) {
            indexFile.delete()
            slidesJsonFile.delete()
            feedFile.delete()
            printCssFile.delete()
            staleLanguagePages(output).forEach { file -> file.delete() }
            logger.lifecycle(
                "generateDashboard: disabled (enable with -Pslider.dashboard=true, " +
                    "slider { dashboard = true } or slides-context.yml dashboard: true)",
            )
            return
        }
        val metas = SlideMetadataScanner.scan(sourceDir.get().asFile)
        slidesJsonFile.writeText(DashboardJsonSerializer.serialize(metas))
        feedFile.writeText(DashboardHubFiles.rss(metas))
        printCssFile.writeText(DashboardHubFiles.printCss())
        val languagePages = DashboardHubFiles.languagePages(metas)
        staleLanguagePages(output)
            .filterNot { file -> file.name in languagePages }
            .forEach { file -> file.delete() }
        languagePages.forEach { (name, html) -> output.resolve(name).writeText(html) }
        val template = dashboardTemplate.orNull?.asFile
        if (template != null) {
            template.copyTo(indexFile, overwrite = true)
        } else {
            indexFile.writeText(DashboardHtmlRenderer.render(metas))
        }
        logger.lifecycle("generateDashboard: ${metas.size} presentation(s) -> ${indexFile.absolutePath}")
    }

    private fun staleLanguagePages(output: File): List<File> =
        output
            .listFiles { file -> file.isFile && file.name.startsWith("lang-") && file.extension == "html" }
            .orEmpty()
            .toList()
}
