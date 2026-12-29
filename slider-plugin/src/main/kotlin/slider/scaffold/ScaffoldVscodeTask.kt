package slider.scaffold

import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import org.gradle.work.DisableCachingByDefault
import slider.i18n.SliderMessages

/**
 * Generates `.vscode/tasks.json`, `.vscode/slider.code-snippets` and
 * `.vscode/extensions.json` for a slider consumer project.
 */
@DisableCachingByDefault(because = "Writes project-local VS Code workspace files; overwrites on demand.")
public abstract class ScaffoldVscodeTask : DefaultTask() {
    @get:Internal
    public abstract val projectDir: DirectoryProperty

    @TaskAction
    public fun scaffold() {
        val files = VscodeWorkspaceFiles.write(projectDir.get().asFile)
        logger.lifecycle("scaffoldVscode: ${files.size} file(s) written under ${projectDir.get().asFile.resolve(VscodeWorkspaceFiles.VSCODE_DIR)}")
    }
}

public object ScaffoldVscodeTaskRegistrar {
    public const val TASK_SCAFFOLD_VSCODE: String = "scaffoldVscode"

    public fun register(project: Project) {
        project.tasks.register<ScaffoldVscodeTask>(TASK_SCAFFOLD_VSCODE) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.setup", lang)
            description = SliderMessages.get("task.scaffoldVscode.description", lang)
            projectDir.set(project.layout.projectDirectory)
        }
    }
}
