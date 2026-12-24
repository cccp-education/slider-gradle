package slider.lint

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

/**
 * Author lint task (`lintDeck` advisory / `validateDeck` strict):
 * broken includes/images/links/xrefs, duplicate anchors and Asciidoctor
 * warnings promoted to findings, written to `build/slider/deck-lint.txt`.
 */
@DisableCachingByDefault(because = "Lint resolves include graphs and Asciidoctor diagnostics not fully captured as declared inputs.")
abstract class LintDeckTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceDir: DirectoryProperty

    @get:Input
    abstract val strict: Property<Boolean>

    @get:OutputFile
    abstract val reportFile: RegularFileProperty

    @TaskAction
    fun lint() {
        val root = sourceDir.get().asFile
        val decks =
            root
                .listFiles { file -> file.isFile && file.extension == "adoc" }
                .orEmpty()
                .sortedBy { it.name }
        val findings = mutableListOf<DeckLintFinding>()
        decks.forEach { deck ->
            findings += DeckAuthorLinter.lint(deck, root)
            findings += AsciidoctorWarningCollector.collect(deck, root)
        }
        val report = DeckLintReport(findings)
        val file = reportFile.get().asFile
        file.parentFile.mkdirs()
        file.writeText(report.render())
        logger.lifecycle("lintDeck: ${decks.size} deck(s), ${findings.size} finding(s) -> ${file.absolutePath}")
        if (findings.isNotEmpty() && strict.get()) {
            throw GradleException("Deck lint failed with ${findings.size} finding(s):\n${report.render()}")
        }
    }
}

object LintDeckTaskRegistrar {
    const val TASK_LINT_DECK: String = "lintDeck"
    const val TASK_VALIDATE_DECK: String = "validateDeck"
    const val LINT_STRICT_PROPERTY: String = "deck.lintStrict"

    fun register(project: Project) {
        val strictProperty =
            project.providers
                .gradleProperty(LINT_STRICT_PROPERTY)
                .orNull
                ?.toBooleanStrictOrNull()
                ?: false
        registerTask(project, TASK_LINT_DECK, strictProperty, "task.lintDeck.description", "slider/deck-lint.txt")
        registerTask(project, TASK_VALIDATE_DECK, true, "task.validateDeck.description", "slider/deck-lint-validate.txt")
    }

    private fun registerTask(
        project: Project,
        name: String,
        strictValue: Boolean,
        descriptionKey: String,
        reportPath: String,
    ) {
        project.tasks.register<LintDeckTask>(name) {
            val lang = SliderMessages.resolveLanguage(project)
            group = SliderMessages.get("task.group.verify", lang)
            description = SliderMessages.get(descriptionKey, lang)
            sourceDir.set(project.layout.projectDirectory.dir("slides/misc"))
            strict.set(strictValue)
            reportFile.set(project.layout.buildDirectory.file(reportPath))
        }
    }
}
