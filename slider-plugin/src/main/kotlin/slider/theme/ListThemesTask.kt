package slider.theme

import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import slider.i18n.SliderMessages

/**
 * Lists the bundled `talaria` theme and every `*.css` file under
 * `slides/themes/`, writing a deterministic `build/slider/themes.json`.
 */
@DisableCachingByDefault(because = "Scans project theme CSS files; cheap and advisory.")
public abstract class ListThemesTask : DefaultTask() {
    @get:Optional
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    public abstract val themesDir: DirectoryProperty

    @get:OutputFile
    public abstract val reportFile: RegularFileProperty

    @TaskAction
    public fun listThemes() {
        val customFiles =
            if (themesDir.isPresent) {
                val dir = themesDir.get().asFile
                dir.listFiles().orEmpty().toList()
            } else {
                emptyList()
            }
        val bundled = bundledTalaria()
        val specs = (listOf(bundled) + ThemeContract.scan(customFiles)).distinctBy { it.id }.sortedBy { it.id }
        val report = reportFile.get().asFile
        report.parentFile.mkdirs()
        report.writeText(ThemeReport.toJson(specs))
        specs.forEach { spec ->
            ThemeContract.validate(spec).forEach { issue -> logger.warn("listThemes: theme '${spec.id}': $issue") }
        }
        logger.lifecycle("listThemes: ${specs.size} theme(s) -> ${report.absolutePath}")
    }

    private fun bundledTalaria(): ThemeSpec {
        val css =
            ListThemesTask::class.java
                .getResourceAsStream("/revealjs/theme/talaria.css")
                ?.bufferedReader()
                ?.use { it.readText() }
                ?: return ThemeSpec(ThemeContract.BUNDLED_TALARIA_ID, "Bundled Talaria/CCCP theme", "bundled")
        return ThemeContract.parse(css, ThemeContract.BUNDLED_TALARIA_ID, "bundled")
    }
}

public object ListThemesTaskRegistrar {
    public const val TASK_LIST_THEMES: String = "listThemes"

    public fun register(project: Project) {
        project.tasks.register<ListThemesTask>(TASK_LIST_THEMES) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.info", lang)
            description = SliderMessages.get("task.listThemes.description", lang)
            themesDir.set(project.layout.projectDirectory.dir("slides/themes"))
            reportFile.set(project.layout.buildDirectory.file("slider/themes.json"))
        }
    }
}
